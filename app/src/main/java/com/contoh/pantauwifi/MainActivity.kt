package com.contoh.pantauwifi

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import java.net.Inet4Address
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1
            )
        }
        findViewById<Button>(R.id.ping).setOnClickListener { ping(it as Button) }
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    @Suppress("DEPRECATION")
    private fun update() {
        val status = findViewById<TextView>(R.id.status)
        val info = findViewById<TextView>(R.id.info)
        val graph = findViewById<SignalGraph>(R.id.graph)
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)

        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            status.text = "Tidak terhubung ke WiFi"
            info.text = ""
            graph.add(null)
            return
        }

        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val w: WifiInfo = wifi.connectionInfo
        val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        status.text = if (online) "Terhubung, internet aktif" else "Terhubung, tanpa internet"

        val ssid = w.ssid.trim('"').takeUnless { it == "<unknown ssid>" }
            ?: "(aktifkan Lokasi dan izinkan aksesnya)"
        val quality = when {
            w.rssi >= -50 -> "Sangat baik"
            w.rssi >= -60 -> "Baik"
            w.rssi >= -70 -> "Cukup"
            else -> "Lemah"
        }
        val band = when (w.frequency) {
            in 2400..2500 -> "2,4 GHz"
            in 4900..5924 -> "5 GHz"
            in 5925..7125 -> "6 GHz"
            else -> "?"
        }
        val link = cm.getLinkProperties(network)
        val ip = link?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress ?: "-"
        val gateway = link?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress ?: "-"

        info.text = """
            Nama (SSID): $ssid
            Sinyal: ${w.rssi} dBm ($quality)
            Kecepatan link: ${w.linkSpeed} Mbps
            Frekuensi: ${w.frequency} MHz ($band)
            Alamat IP: $ip
            Gateway: $gateway
        """.trimIndent()
        graph.add(w.rssi)
    }

    private fun ping(button: Button) {
        val result = findViewById<TextView>(R.id.pingResult)
        button.isEnabled = false
        result.text = "Sedang menguji..."
        thread {
            val output = try {
                val p = ProcessBuilder("ping", "-c", "4", "-W", "2", "8.8.8.8")
                    .redirectErrorStream(true).start()
                val text = p.inputStream.bufferedReader().readText()
                p.waitFor()
                text
            } catch (e: Exception) {
                "Ping gagal: ${e.message}"
            }
            runOnUiThread {
                result.text = output
                button.isEnabled = true
            }
        }
    }
}
