package com.yourcompany.billing.presentation.ui.products

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.yourcompany.billing.R
import com.yourcompany.billing.data.local.entity.Product
import com.yourcompany.billing.databinding.DialogAddProductBinding
import com.yourcompany.billing.databinding.FragmentProductsBinding
import com.yourcompany.billing.presentation.adapter.ProductAdapter
import com.yourcompany.billing.presentation.viewmodel.BillingViewModelFactory
import com.yourcompany.billing.presentation.viewmodel.CartViewModel
import com.yourcompany.billing.presentation.viewmodel.ProductViewModel

class ProductListFragment : Fragment() {
    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private lateinit var productViewModel: ProductViewModel
    private val cartViewModel: CartViewModel by activityViewModels()

    private lateinit var productAdapter: ProductAdapter
    private var allProducts: List<Product> = emptyList()
    private var selectedImageUri: Uri? = null
    private var activeDialogBinding: DialogAddProductBinding? = null

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedImageUri = uri
            activeDialogBinding?.let { dialogBinding ->
                renderDialogPreview(dialogBinding)
                dialogBinding.buttonPickImage.text = getString(R.string.change_photo)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = BillingViewModelFactory(requireActivity().application)
        productViewModel = ViewModelProvider(this, factory)[ProductViewModel::class.java]

        productAdapter = ProductAdapter(
            onAddClicked = { product ->
                if (product.stock <= 0) {
                    Toast.makeText(requireContext(), R.string.out_of_stock, Toast.LENGTH_SHORT).show()
                } else {
                    cartViewModel.addToCart(product)
                    Toast.makeText(requireContext(), R.string.added_to_cart, Toast.LENGTH_SHORT).show()
                }
            },
            onEditClicked = { product -> showAddEditDialog(product) }
        )

        binding.recyclerProducts.apply {
            adapter = productAdapter
            layoutManager = GridLayoutManager(requireContext(), 2)
        }

        productViewModel.allProducts.observe(viewLifecycleOwner) { products ->
            allProducts = products
            applyFilter()
        }

        binding.buttonAddProduct.setOnClickListener { showAddEditDialog(null) }
        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter()
            }
        })
    }

    private fun applyFilter() {
        val query = binding.editSearch.text?.toString().orEmpty().trim()

        val list = allProducts.filter { product ->
            val matchesText = query.isBlank() ||
                product.name.contains(query, ignoreCase = true) ||
                product.barcode.orEmpty().contains(query, ignoreCase = true)
            matchesText
        }

        productAdapter.submitList(list)
        binding.textProductEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddEditDialog(existing: Product?) {
        val dialogBinding = DialogAddProductBinding.inflate(layoutInflater)
        activeDialogBinding = dialogBinding
        selectedImageUri = existing?.imageUri?.let(Uri::parse)

        if (existing != null) {
            dialogBinding.editName.setText(existing.name)
            dialogBinding.editPrice.setText(existing.price.toString())
            dialogBinding.editStock.setText(existing.stock.toString())
            dialogBinding.editBarcode.setText(existing.barcode.orEmpty())
            dialogBinding.editCategory.setText(existing.category.orEmpty())
        }

        dialogBinding.buttonPickImage.text = if (selectedImageUri == null) {
            getString(R.string.add_photo)
        } else {
            getString(R.string.change_photo)
        }

        renderDialogPreview(dialogBinding)

        dialogBinding.editName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (selectedImageUri == null) {
                    val text = s?.toString().orEmpty()
                    dialogBinding.textImageFallback.text =
                        getString(R.string.product_image_fallback, text.ifBlank { getString(R.string.no_photo_selected) }.take(24))
                }
            }
        })

        dialogBinding.buttonPickImage.setOnClickListener {
            imagePickerLauncher.launch(arrayOf("image/*"))
        }

        dialogBinding.buttonRemoveImage.setOnClickListener {
            selectedImageUri = null
            dialogBinding.buttonPickImage.text = getString(R.string.add_photo)
            renderDialogPreview(dialogBinding)
        }

        val title = if (existing == null) getString(R.string.add_product) else getString(R.string.edit_product)

        val builder = AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)

        if (existing != null) {
            builder.setNeutralButton(R.string.delete) { _, _ ->
                productViewModel.deleteProduct(existing)
            }
        }

        val dialog = builder.create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.editName.text.toString().trim()
                val price = dialogBinding.editPrice.text.toString().toDoubleOrNull()
                val stock = dialogBinding.editStock.text.toString().toIntOrNull()
                val barcode = dialogBinding.editBarcode.text.toString().trim().ifBlank { null }
                val category = dialogBinding.editCategory.text.toString().trim().ifBlank { null }

                if (name.isBlank() || price == null || stock == null || stock < 0 || price < 0) {
                    Toast.makeText(requireContext(), R.string.invalid_product_input, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val imageUri = selectedImageUri?.toString()

                if (existing == null) {
                    productViewModel.insertProduct(
                        Product(
                            name = name,
                            price = price,
                            stock = stock,
                            barcode = barcode,
                            category = category,
                            imageUri = imageUri
                        )
                    )
                } else {
                    productViewModel.updateProduct(
                        existing.copy(
                            name = name,
                            price = price,
                            stock = stock,
                            barcode = barcode,
                            category = category,
                            imageUri = imageUri
                        )
                    )
                }
                dialog.dismiss()
            }
        }

        dialog.setOnDismissListener {
            activeDialogBinding = null
            selectedImageUri = null
        }

        dialog.show()
    }

    private fun renderDialogPreview(binding: DialogAddProductBinding) {
        val fallbackText = binding.editName.text?.toString().orEmpty()
            .ifBlank { getString(R.string.no_photo_selected) }
            .take(24)

        binding.textImageFallback.text = getString(R.string.product_image_fallback, fallbackText)

        val uri = selectedImageUri
        if (uri == null) {
            binding.imagePreview.isVisible = false
            binding.textImageFallback.isVisible = true
            return
        }

        runCatching {
            binding.imagePreview.setImageURI(uri)
        }.onSuccess {
            binding.imagePreview.isVisible = true
            binding.textImageFallback.isVisible = false
        }.onFailure {
            binding.imagePreview.isVisible = false
            binding.textImageFallback.isVisible = true
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
