package com.yourcompany.billing

import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.yourcompany.billing.databinding.ActivityMainBinding
import com.yourcompany.billing.farmer.ui.crops.CropsFragment
import com.yourcompany.billing.farmer.ui.detail.CropDetailFragment
import com.yourcompany.billing.farmer.ui.overview.OverviewFragment
import com.yourcompany.billing.farmer.ui.settings.FarmerSettingsFragment

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var isLicenseValid: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        isLicenseValid = hasValidLicense()
        renderHeader()

        if (savedInstanceState == null) {
            if (isLicenseValid) {
                replaceRootFragment(OverviewFragment())
                binding.bottomNav.selectedItemId = R.id.menu_overview
            } else {
                replaceRootFragment(FarmerSettingsFragment())
                binding.bottomNav.selectedItemId = R.id.menu_settings
                Toast.makeText(this, R.string.license_required_message, Toast.LENGTH_LONG).show()
            }
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            if (!isLicenseValid && item.itemId != R.id.menu_settings) {
                Toast.makeText(this, R.string.license_required_message, Toast.LENGTH_SHORT).show()
                return@setOnItemSelectedListener false
            }

            when (item.itemId) {
                R.id.menu_overview -> replaceRootFragment(OverviewFragment())
                R.id.menu_crops -> replaceRootFragment(CropsFragment())
                R.id.menu_settings -> replaceRootFragment(FarmerSettingsFragment())
                else -> false
            }
        }
    }

    fun openCropDetail(cropId: Long) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, CropDetailFragment.newInstance(cropId))
            .addToBackStack("crop_detail")
            .commit()
    }

    override fun onResume() {
        super.onResume()
        isLicenseValid = hasValidLicense()
        renderHeader()
    }

    private fun renderHeader() {
        binding.tvAppName.text = getString(R.string.app_name)
        binding.tvAppSubtitle.text = if (isLicenseValid) {
            getString(R.string.header_subtitle_active)
        } else {
            getString(R.string.header_subtitle_license_required)
        }
    }

    private fun replaceRootFragment(fragment: Fragment): Boolean {
        supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }

    private fun hasValidLicense(): Boolean {
        return (application as BillingApp).farmerContainer.repository.hasValidLicenseLocally()
    }
}

