package com.yourcompany.billing.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection
import java.io.IOException

class PrinterManager(private val context: Context) {
    private var printer: EscPosPrinter? = null

    fun getPairedDevices(): List<BluetoothDevice> {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return emptyList()
        }
        return adapter.bondedDevices?.toList().orEmpty()
    }

    @Throws(IOException::class)
    fun connect(device: BluetoothDevice) {
        disconnect()
        val connection = BluetoothConnection(device)
        printer = EscPosPrinter(connection, 203, 48f, 32)
    }

    fun printBill(formattedText: String) {
        printer?.printFormattedText(formattedText)
    }

    fun disconnect() {
        printer?.disconnectPrinter()
        printer = null
    }
}
