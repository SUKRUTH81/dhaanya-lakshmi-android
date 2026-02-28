package com.yourcompany.billing.presentation.ui.settings

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.FragmentSettingsBinding
import com.yourcompany.billing.presentation.viewmodel.BillingViewModelFactory
import com.yourcompany.billing.presentation.viewmodel.SettingsViewModel
import com.yourcompany.billing.utils.Prefs
import com.yourcompany.billing.utils.PrinterManager
import java.io.File

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var printerManager: PrinterManager

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            openPrinterPicker()
        } else {
            Toast.makeText(requireContext(), R.string.printer_permission_missing, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val factory = BillingViewModelFactory(requireActivity().application)
        settingsViewModel = ViewModelProvider(this, factory)[SettingsViewModel::class.java]
        printerManager = PrinterManager(requireContext())

        val deviceId = settingsViewModel.getDeviceId()
        binding.textDeviceId.text = deviceId
        binding.buttonCopyDeviceId.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("device_id", deviceId))
            Toast.makeText(requireContext(), R.string.device_id_copied, Toast.LENGTH_SHORT).show()
        }

        val prefs = requireContext().getSharedPreferences(Prefs.FILE_NAME, 0)
        val existingLicense = prefs.getString(Prefs.KEY_LICENSE, null)
        if (!existingLicense.isNullOrBlank()) {
            settingsViewModel.validateLicense(existingLicense)
            binding.editLicense.setText(existingLicense)
        }

        binding.buttonValidateLicense.setOnClickListener {
            val license = binding.editLicense.text.toString().trim()
            settingsViewModel.validateLicense(license)
        }

        settingsViewModel.licenseValid.observe(viewLifecycleOwner) { valid ->
            binding.textLicenseStatus.text = if (valid) {
                getString(R.string.license_valid)
            } else {
                getString(R.string.license_invalid)
            }
            Toast.makeText(
                requireContext(),
                if (valid) getString(R.string.license_valid) else getString(R.string.license_invalid),
                Toast.LENGTH_SHORT
            ).show()
            if (valid) {
                val license = binding.editLicense.text.toString().trim()
                if (license.isNotBlank()) {
                    prefs.edit().putString(Prefs.KEY_LICENSE, license).apply()
                }
            }
        }

        binding.buttonSelectPrinter.setOnClickListener {
            if (needsBluetoothPermission()) {
                requestBluetoothPermission()
            } else {
                openPrinterPicker()
            }
        }

        binding.buttonCreateBackup.setOnClickListener {
            settingsViewModel.createBackup()
            Toast.makeText(requireContext(), R.string.backup_created, Toast.LENGTH_SHORT).show()
        }

        val backupAdapter = ArrayAdapter<String>(requireContext(), android.R.layout.simple_list_item_1)
        binding.listBackups.adapter = backupAdapter
        binding.listBackups.setOnItemClickListener { _, _, position, _ ->
            val file = settingsViewModel.backups.value.orEmpty().getOrNull(position) ?: return@setOnItemClickListener
            confirmRestore(file)
        }

        settingsViewModel.backups.observe(viewLifecycleOwner) { files ->
            backupAdapter.clear()
            backupAdapter.addAll(files.map { it.name })
            backupAdapter.notifyDataSetChanged()
        }

        settingsViewModel.refreshBackups()
    }

    private fun openPrinterPicker() {
        val devices = printerManager.getPairedDevices()
        if (devices.isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_paired_printers, Toast.LENGTH_SHORT).show()
            return
        }

        val labels = devices.map { "${it.name ?: "Unknown"} (${it.address})" }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_printer)
            .setItems(labels.toTypedArray()) { _, index ->
                val selected = devices[index]
                requireContext().getSharedPreferences(Prefs.FILE_NAME, 0)
                    .edit()
                    .putString(Prefs.KEY_PRINTER_MAC, selected.address)
                    .apply()
                Toast.makeText(requireContext(), getString(R.string.printer_saved, selected.address), Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun confirmRestore(file: File) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.restore_backup)
            .setMessage(getString(R.string.restore_backup_message, file.name))
            .setPositiveButton(R.string.restore) { _, _ ->
                settingsViewModel.restoreBackup(file)
                Toast.makeText(requireContext(), R.string.restore_complete_restart, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun needsBluetoothPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return false
        }
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.BLUETOOTH_CONNECT
        ) != PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.BLUETOOTH_SCAN
        ) != PackageManager.PERMISSION_GRANTED
    }

    private fun requestBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bluetoothPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
