package com.yourcompany.billing.farmer.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.yourcompany.billing.BillingApp
import com.yourcompany.billing.R
import com.yourcompany.billing.databinding.FragmentFarmerSettingsBinding
import com.yourcompany.billing.farmer.util.LocaleManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FarmerSettingsFragment : Fragment() {
    private var _binding: FragmentFarmerSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFarmerSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val repository = (requireActivity().application as BillingApp).farmerContainer.repository
        val currentAndroidId = repository.getAndroidId()
        binding.tvAndroidId.text = currentAndroidId

        binding.etFarmerName.setText(repository.getFarmerName())
        binding.etFarmerPhone.setText(repository.getFarmerPhone())
        binding.etServerUrl.setText(repository.getServerUrl())
        updateLicenseStatus(repository.hasValidLicenseLocally())
        updateLastSync(repository.getLastSyncEpochMillis())

        val languageCodes = listOf("te", "en", "hi")
        val languageLabels = listOf(
            getString(R.string.lang_telugu),
            getString(R.string.lang_english),
            getString(R.string.lang_hindi)
        )
        binding.spinnerLanguage.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            languageLabels
        )

        val currentLang = repository.getLanguageCode()
        val selectedIndex = languageCodes.indexOf(currentLang).coerceAtLeast(0)
        binding.spinnerLanguage.setSelection(selectedIndex)

        binding.btnCopyId.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("android_id", currentAndroidId))
            Toast.makeText(requireContext(), R.string.device_id_copied, Toast.LENGTH_SHORT).show()
        }

        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etFarmerName.text?.toString().orEmpty()
            val phone = binding.etFarmerPhone.text?.toString().orEmpty()
            viewLifecycleOwner.lifecycleScope.launch {
                repository.saveFarmerProfile(name, phone)
                Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSaveSettings.setOnClickListener {
            val selectedLanguage = languageCodes[binding.spinnerLanguage.selectedItemPosition]
            val serverUrl = binding.etServerUrl.text?.toString().orEmpty()

            repository.setServerUrl(serverUrl)
            if (repository.getLanguageCode() != selectedLanguage) {
                repository.setLanguageCode(selectedLanguage)
                LocaleManager.applyLanguage(selectedLanguage)
                requireActivity().recreate()
            } else {
                Toast.makeText(requireContext(), R.string.settings_saved, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnActivateLicense.setOnClickListener {
            val licenseKey = binding.etLicenseKey.text?.toString().orEmpty().trim()
            if (licenseKey.isBlank()) {
                Toast.makeText(requireContext(), R.string.enter_license_key, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnActivateLicense.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val result = repository.activateLicense(licenseKey)
                binding.btnActivateLicense.isEnabled = true
                if (result.getOrDefault(false)) {
                    val isValid = repository.validateStoredLicense()
                    updateLicenseStatus(isValid)
                    Toast.makeText(requireContext(), R.string.license_activated, Toast.LENGTH_SHORT).show()
                } else {
                    updateLicenseStatus(false)
                    val error = result.exceptionOrNull()?.message ?: getString(R.string.license_activation_failed)
                    Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.btnSyncNow.setOnClickListener {
            binding.btnSyncNow.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val syncResult = repository.syncNow()
                binding.btnSyncNow.isEnabled = true
                if (syncResult.isSuccess) {
                    updateLastSync(repository.getLastSyncEpochMillis())
                    Toast.makeText(requireContext(), R.string.sync_success, Toast.LENGTH_SHORT).show()
                } else {
                    val error = syncResult.exceptionOrNull()?.message ?: getString(R.string.sync_failed)
                    Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val valid = repository.validateStoredLicense()
            updateLicenseStatus(valid)
        }
    }

    private fun updateLicenseStatus(isValid: Boolean) {
        binding.tvLicenseStatus.text = if (isValid) {
            getString(R.string.license_valid)
        } else {
            getString(R.string.license_invalid)
        }
        binding.tvLicenseStatus.setTextColor(
            androidx.core.content.ContextCompat.getColor(
                requireContext(),
                if (isValid) R.color.colorSuccess else R.color.colorDanger
            )
        )
    }

    private fun updateLastSync(epochMillis: Long) {
        if (epochMillis <= 0L) {
            binding.tvLastSync.text = getString(R.string.last_sync_never)
            return
        }
        val locale = resources.configuration.locales[0] ?: Locale.getDefault()
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)
        binding.tvLastSync.text = getString(R.string.last_sync_value, formatter.format(Date(epochMillis)))
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

