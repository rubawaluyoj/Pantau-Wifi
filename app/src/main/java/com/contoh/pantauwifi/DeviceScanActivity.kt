package com.contoh.pantauwifi

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import java.io.File
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Memindai perangkat yang aktif di jaringan WiFi yang SEDANG DIPAKAI HP INI.
 * Tidak bisa dan tidak dimaksudkan untuk melihat perangkat di jaringan lain atau lokasi perangkat.
 */
class DeviceScanActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var adapter: ArrayAdapter<String>
    private var pool: ExecutorService? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        findViewById<ListView>(R.id.list).adapter = adapter
        findViewById<Button>(R.id.startScan).setOnClickListener { startScan(it as Button) }
    }

    override fun onDestroy() {
        pool?.shutdownNow()
        super.onDestroy()
    }

    private fun localBaseIp(): String? {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return null
        val caps = cm.getNetworkCapabilities(network) ?: return null
        if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return null
        val link = cm.getLinkProperties(network) ?: return null
        val ip = link.linkAddresses.firstOrNull { it.address is Inet4Address }?.address?.hostAddress
            ?: return null
        return ip.substringBeforeLast('.')
    }

    /** Membaca tabel ARP kernel untuk mencocokkan MAC dari IP. Tidak selalu bisa dibaca di Android baru. */
    private fun macFor(ip: String): String? = try {
        File("/proc/net/arp").readLines().drop(1).firstOrNull { it.startsWith("$ip ") }
            ?.split(Regex("\\s+"))?.getOrNull(3)
            ?.takeIf { it != "00:00:00:00:00:00" }
    } catch (e: Exception) {
        null
    }

    private fun isUp(ip: String): Boolean {
        val addr = InetAddress.getByName(ip)
        if (addr.isReachable(300)) return true
        for (port in intArrayOf(80, 443, 445, 22, 8080)) {
            try {
                Socket().use { it.connect(InetSocketAddress(addr, port), 120); return true }
            } catch (e: Exception) { /* port tertutup atau tidak ada respons, coba port lain */ }
        }
        return false
    }

    private fun startScan(button: Button) {
        val base = localBaseIp()
        val progress = findViewById<TextView>(R.id.progress)
        if (base == null) {
            progress.text = "Tidak terhubung ke WiFi."
            return
        }
        button.isEnabled = false
        adapter.clear()
        val done = AtomicInteger(0)
        progress.text = "Memindai 0/254..."
        val executor = Executors.newFixedThreadPool(48)
        pool = executor
        for (host in 1..254) {
            executor.execute {
                val ip = "$base.$host"
                val found = try { isUp(ip) } catch (e: Exception) { false }
                if (found) {
                    val name = try {
                        InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip }
                    } catch (e: Exception) { null } ?: "(nama tidak diketahui)"
                    val mac = macFor(ip) ?: "-"
                    handler.post { adapter.add("$ip — $name\nMAC: $mac") }
                }
                val n = done.incrementAndGet()
                handler.post { progress.text = "Memindai $n/254..." }
            }
        }
        executor.shutdown()
        thread_wait(executor, button, progress)
    }

    private fun thread_wait(executor: ExecutorService, button: Button, progress: TextView) {
        Thread {
            executor.awaitTermination(60, java.util.concurrent.TimeUnit.SECONDS)
            handler.post {
                button.isEnabled = true
                progress.text = "Selesai. Ditemukan ${adapter.count} perangkat aktif."
            }
        }.start()
    }
}
