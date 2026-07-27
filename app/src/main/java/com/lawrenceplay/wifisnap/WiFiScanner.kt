package com.lawrenceplay.wifisnap

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager

class WiFiScanner(private val context: Context) {

  private val wifiManager =
    context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

  fun hasScanPermission(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.NEARBY_WIFI_DEVICES
      ) == PackageManager.PERMISSION_GRANTED
    }
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun scanNetworks(): List<ScannedNetwork> {
    if (!wifiManager.isWifiEnabled) {
      wifiManager.isWifiEnabled = true
    }

    wifiManager.startScan()

    return wifiManager.scanResults
      .mapNotNull { result ->
        val ssid = result.SSID?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
        if (ssid == null) return@mapNotNull null
        ScannedNetwork(
          ssid = ssid,
          signalLevel = result.level,
          isSecure = !result.capabilities.contains("OPEN", ignoreCase = true)
        )
      }
      .distinctBy { it.ssid }
      .sortedByDescending { it.signalLevel }
  }

  fun findNetwork(ssid: String, networks: List<ScannedNetwork>): ScannedNetwork? {
    val trimmed = ssid.trim()
    return networks.find { it.ssid == trimmed }
      ?: networks.find { it.ssid.equals(trimmed, ignoreCase = true) }
  }
}
