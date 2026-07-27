package com.lawrenceplay.wifisnap

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.Q)
class WiFiConnector(private val context: Context) {

  private val connectivityManager =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private var activeCallback: ConnectivityManager.NetworkCallback? = null

  fun connect(
    ssid: String,
    password: String,
    onAvailable: () -> Unit,
    onUnavailable: () -> Unit,
    onLost: () -> Unit
  ) {
    release()

    val specifierBuilder = WifiNetworkSpecifier.Builder().setSsid(ssid)
    if (password.isNotBlank()) {
      specifierBuilder.setWpa2Passphrase(password)
    }

    val request = NetworkRequest.Builder()
      .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
      .setNetworkSpecifier(specifierBuilder.build())
      .build()

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        connectivityManager.bindProcessToNetwork(network)
        onAvailable()
      }

      override fun onUnavailable() {
        onUnavailable()
      }

      override fun onLost(network: Network) {
        onLost()
      }
    }

    activeCallback = callback
    connectivityManager.requestNetwork(request, callback)
  }

  fun release() {
    activeCallback?.let { callback ->
      try {
        connectivityManager.unregisterNetworkCallback(callback)
      } catch (_: IllegalArgumentException) {
        // Callback was not registered or already released.
      }
      connectivityManager.bindProcessToNetwork(null)
    }
    activeCallback = null
  }
}
