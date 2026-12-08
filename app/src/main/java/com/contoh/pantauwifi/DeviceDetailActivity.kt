package com.contoh.pantauwifi

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceDetailActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_device_detail)
        val fmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID"))

        val ip = intent.getStringExtra("ip") ?: "-"
        val name = intent.getStringExtra("name") ?: "-"
        val mac = intent.getStringExtra("mac") ?: "-"
        val vendor = intent.getStringExtra("vendor") ?: "-"
        val key = intent.getStringExtra("key") ?: ""

        val info = DeviceStore(this).get(key)

        findViewById<TextView>(R.id.summary).text = buildString {
            append("IP: $ip\n")
            append("Nama: $name\n")
            append("MAC: $mac\n")
            append("Vendor (perkiraan): $vendor\n")
            if (info != null) {
                append("Pertama terdeteksi: ${fmt.format(Date(info.firstSeen))}\n")
                append("Status saat pindai terakhir: ${if (info.online) "Online" else "Offline"}")
            } else {
                append("Belum ada riwayat tersimpan untuk perangkat ini.")
            }
        }

        findViewById<TextView>(R.id.history).text =
            info?.history?.takeIf { it.isNotEmpty() }
                ?.reversed()
                ?.joinToString("\n") { (t, s) ->
                    val label = if (s == "online") "Online " else "Offline"
                    "${fmt.format(Date(t))} — $label"
                }
                ?: "(belum ada catatan perubahan status)"
    }
}
