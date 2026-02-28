package com.yourcompany.billing.utils

import android.content.Context
import com.yourcompany.billing.data.local.BillingDatabase
import java.io.File

class BackupManager(private val context: Context) {
    private val dbName = "billing_db"
    private val dbFile: File = context.getDatabasePath(dbName)
    private val backupDir: File = File(context.getExternalFilesDir(null), "BillingBackups")

    init {
        if (!backupDir.exists()) {
            backupDir.mkdirs()
        }
    }

    fun createBackup(): File? {
        return try {
            val backupFile = File(backupDir, "backup_${System.currentTimeMillis()}.db")
            dbFile.copyTo(backupFile, overwrite = true)

            val wal = File(dbFile.path + "-wal")
            if (wal.exists()) {
                wal.copyTo(File(backupDir, backupFile.nameWithoutExtension + ".wal"), overwrite = true)
            }
            val shm = File(dbFile.path + "-shm")
            if (shm.exists()) {
                shm.copyTo(File(backupDir, backupFile.nameWithoutExtension + ".shm"), overwrite = true)
            }
            backupFile
        } catch (_: Exception) {
            null
        }
    }

    fun listBackups(): List<File> {
        return backupDir
            .listFiles { file -> file.extension.equals("db", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    fun restoreBackup(backupFile: File): Boolean {
        return try {
            BillingDatabase.destroyInstance()
            if (dbFile.exists()) dbFile.delete()
            backupFile.copyTo(dbFile, overwrite = true)

            val wal = File(dbFile.path + "-wal")
            if (wal.exists()) wal.delete()
            val shm = File(dbFile.path + "-shm")
            if (shm.exists()) shm.delete()

            val backupWal = File(backupDir, backupFile.nameWithoutExtension + ".wal")
            if (backupWal.exists()) {
                backupWal.copyTo(File(dbFile.path + "-wal"), overwrite = true)
            }
            val backupShm = File(backupDir, backupFile.nameWithoutExtension + ".shm")
            if (backupShm.exists()) {
                backupShm.copyTo(File(dbFile.path + "-shm"), overwrite = true)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
