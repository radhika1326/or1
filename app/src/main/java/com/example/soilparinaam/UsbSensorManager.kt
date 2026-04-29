package com.example.soilparinaam

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class UsbSensorManager(private val context: Context) {

    companion object {
        private const val ACTION_USB_PERMISSION = "com.example.soilparinaam.USB_PERMISSION"
        private const val READ_INTERVAL_MS = 2000L
        private const val RECONNECT_INTERVAL_MS = 3000L
        private val READ_COMMAND = byteArrayOf(0x01, 0x03, 0x00, 0x00, 0x00, 0x08, 0x44, 0x0C)
    }

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var port: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private var readingJob: Job? = null
    private var watchdogJob: Job? = null
    private var isConnected = false
    private var receiverRegistered = false

    private val _soilData = MutableStateFlow<SoilData?>(null)
    val soilData: StateFlow<SoilData?> = _soilData

    private val _connectionStatus = MutableStateFlow("Sensor dhundh raha hai...")
    val connectionStatus: StateFlow<String> = _connectionStatus

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (granted) connectToSensor()
                    else _connectionStatus.value = "❌ Permission denied"
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    _connectionStatus.value = "🔌 Sensor hataya gaya — wapas lagao"
                    stopConnection()
                    startWatchdog()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    _connectionStatus.value = "🔍 Sensor mila — connect ho raha hai..."
                    scope.launch {
                        delay(1000)
                        requestPermissionAndConnect()
                    }
                }
            }
        }
    }

    fun initialize() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(ACTION_USB_PERMISSION)
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }
        requestPermissionAndConnect()
    }

    private fun requestPermissionAndConnect() {
        val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
        if (drivers.isEmpty()) {
            _connectionStatus.value = "🔌 Sensor lagao — OTG cable se"
            startWatchdog()
            return
        }
        val device = drivers[0].device
        if (usbManager.hasPermission(device)) {
            connectToSensor()
        } else {
            val pi = PendingIntent.getBroadcast(
                context, 0,
                Intent(ACTION_USB_PERMISSION),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            usbManager.requestPermission(device, pi)
            _connectionStatus.value = "⏳ Permission maang raha hai..."
        }
    }

    private fun connectToSensor() {
        try {
            val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
            if (drivers.isEmpty()) {
                _connectionStatus.value = "🔌 Sensor nahi mila"
                return
            }

            val driver = drivers[0]
            val connection = usbManager.openDevice(driver.device)
            if (connection == null) {
                _connectionStatus.value = "❌ Connection open nahi hua"
                return
            }

            val serialPort = driver.ports[0]
            serialPort.open(connection)
            serialPort.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            serialPort.dtr = true
            serialPort.rts = true

            port = serialPort
            isConnected = true
            _connectionStatus.value = "✅ Sensor connected — reading chal rahi hai"

            val buffer = ByteArray(256)

            ioManager = SerialInputOutputManager(serialPort, object : SerialInputOutputManager.Listener {
                override fun onNewData(data: ByteArray) {
                    val decoded = SoilDecoder.decode(data)
                    if (decoded != null) {
                        _soilData.value = decoded
                    }
                }
                override fun onRunError(e: Exception) {
                    if (isConnected) {
                        isConnected = false
                        _connectionStatus.value = "⚠️ Connection toot gaya — reconnect ho raha hai..."
                        stopConnection()
                        startWatchdog()
                    }
                }
            })
            ioManager?.start()

            // Har 2 second mein command bhejo
            readingJob?.cancel()
            readingJob = scope.launch {
                while (isActive && isConnected) {
                    try {
                        serialPort.write(READ_COMMAND, 1000)
                    } catch (e: Exception) {
                        if (isConnected) {
                            isConnected = false
                            _connectionStatus.value = "⚠️ Read error — reconnect ho raha hai..."
                            stopConnection()
                            startWatchdog()
                            break
                        }
                    }
                    delay(READ_INTERVAL_MS)
                }
            }

            watchdogJob?.cancel()

        } catch (e: Exception) {
            _connectionStatus.value = "❌ Error: ${e.message}"
            isConnected = false
            startWatchdog()
        }
    }

    private fun startWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            while (isActive && !isConnected) {
                delay(RECONNECT_INTERVAL_MS)
                val drivers = UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)
                if (drivers.isNotEmpty()) {
                    val device = drivers[0].device
                    if (usbManager.hasPermission(device)) {
                        _connectionStatus.value = "🔄 Reconnect ho raha hai..."
                        connectToSensor()
                    } else {
                        requestPermissionAndConnect()
                    }
                }
            }
        }
    }

    private fun stopConnection() {
        readingJob?.cancel()
        readingJob = null
        try { ioManager?.stop() } catch (e: Exception) { }
        ioManager = null
        try { port?.close() } catch (e: Exception) { }
        port = null
        isConnected = false
    }

    fun disconnect() {
        stopConnection()
        watchdogJob?.cancel()
        scope.cancel()
        if (receiverRegistered) {
            try { context.unregisterReceiver(usbReceiver) } catch (e: Exception) { }
            receiverRegistered = false
        }
        _connectionStatus.value = "Disconnected"
    }
}