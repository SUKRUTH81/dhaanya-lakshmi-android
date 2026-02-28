package com.yourcompany.billing.presentation.ui.cart

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.FragmentCartBinding
import com.yourcompany.billing.domain.model.CartItem
import com.yourcompany.billing.presentation.adapter.CartAdapter
import com.yourcompany.billing.presentation.viewmodel.BillingViewModel
import com.yourcompany.billing.presentation.viewmodel.BillingViewModelFactory
import com.yourcompany.billing.presentation.viewmodel.CartViewModel
import com.yourcompany.billing.utils.BillFormatter
import com.yourcompany.billing.utils.Prefs
import com.yourcompany.billing.utils.PrinterManager

class CartFragment : Fragment() {
    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    private val cartViewModel: CartViewModel by activityViewModels()
    private lateinit var billingViewModel: BillingViewModel
    private lateinit var printerManager: PrinterManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = BillingViewModelFactory(requireActivity().application)
        billingViewModel = ViewModelProvider(this, factory)[BillingViewModel::class.java]
        printerManager = PrinterManager(requireContext())

        val adapter = CartAdapter(
            onIncrease = { cartViewModel.updateQuantity(it.product, it.quantity + 1) },
            onDecrease = { cartViewModel.updateQuantity(it.product, it.quantity - 1) },
            onRemove = { cartViewModel.removeFromCart(it.product) }
        )

        binding.recyclerCart.apply {
            this.adapter = adapter
            layoutManager = LinearLayoutManager(requireContext())
        }

        val paymentMethods = listOf("Cash", "UPI", "Card")
        binding.spinnerPayment.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            paymentMethods
        )

        cartViewModel.cartItems.observe(viewLifecycleOwner) {
            adapter.submitList(it)
            binding.textCartEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }

        cartViewModel.total.observe(viewLifecycleOwner) {
            binding.textTotal.text = getString(R.string.total_format, it)
        }

        binding.buttonCompleteSale.setOnClickListener {
            val items = cartViewModel.cartItems.value.orEmpty()
            if (items.isEmpty()) {
                Toast.makeText(requireContext(), R.string.cart_is_empty, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val payment = binding.spinnerPayment.selectedItem?.toString().orEmpty().ifBlank { "Cash" }
            billingViewModel.completeSale(items, payment.lowercase())
        }

        billingViewModel.saleResult.observe(viewLifecycleOwner) { result ->
            if (result == null) return@observe
            result.onSuccess { sale ->
                val currentItems = cartViewModel.cartItems.value.orEmpty()
                val text = BillFormatter.buildBillText(
                    shopName = getString(R.string.shop_name_default),
                    saleId = sale.saleId,
                    items = currentItems,
                    total = sale.totalAmount,
                    dateMillis = System.currentTimeMillis()
                )
                val printMessage = tryAutoPrint(text, currentItems)
                cartViewModel.clearCart()
                Toast.makeText(requireContext(), getString(R.string.sale_completed, sale.saleId), Toast.LENGTH_LONG).show()
                Toast.makeText(requireContext(), printMessage, Toast.LENGTH_LONG).show()
            }
            result.onFailure {
                Toast.makeText(requireContext(), it.message ?: getString(R.string.sale_failed), Toast.LENGTH_LONG).show()
            }
            billingViewModel.clearSaleResult()
        }
    }

    private fun tryAutoPrint(formattedText: String, items: List<CartItem>): String {
        if (items.isEmpty()) return getString(R.string.print_skipped_error, "No bill items")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return getString(R.string.print_skipped_no_permission)
            }
        }

        val prefs = requireContext().getSharedPreferences(Prefs.FILE_NAME, 0)
        val mac = prefs.getString(Prefs.KEY_PRINTER_MAC, null)
        if (mac.isNullOrBlank()) {
            return getString(R.string.print_skipped_no_printer)
        }

        val device = printerManager.getPairedDevices().firstOrNull { it.address == mac }
            ?: return getString(R.string.print_skipped_not_paired)

        return try {
            printerManager.connect(device)
            printerManager.printBill(formattedText)
            getString(R.string.print_success)
        } catch (error: Exception) {
            getString(R.string.print_skipped_error, error.message ?: getString(R.string.print_failed))
        } finally {
            printerManager.disconnect()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
