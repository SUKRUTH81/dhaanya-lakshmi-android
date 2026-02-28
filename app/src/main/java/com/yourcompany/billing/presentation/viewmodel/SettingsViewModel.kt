package com.yourcompany.billing.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourcompany.billing.utils.BackupManager
import com.yourcompany.billing.utils.LicenseValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class SettingsViewModel(private val appContext: Context) : ViewModel() {
    private val backupManager = BackupManager(appContext)

    private val _backups = MutableLiveData<List<File>>(emptyList())
    val backups: LiveData<List<File>> = _backups

    private val _licenseValid = MutableLiveData<Boolean>(false)
    val licenseValid: LiveData<Boolean> = _licenseValid

    fun refreshBackups() {
        _backups.value = backupManager.listBackups()
    }

    fun createBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            backupManager.createBackup()
            _backups.postValue(backupManager.listBackups())
        }
    }

    fun restoreBackup(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            backupManager.restoreBackup(file)
            _backups.postValue(backupManager.listBackups())
        }
    }

    fun validateLicense(inputKey: String) {
        val deviceId = LicenseValidator.getDeviceId(appContext)
        _licenseValid.value = LicenseValidator.validateLicense(deviceId, inputKey)
    }

    fun getDeviceId(): String {
        return LicenseValidator.getDeviceId(appContext)
    }
}
