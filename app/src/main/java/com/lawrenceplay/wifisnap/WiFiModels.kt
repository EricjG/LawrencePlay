package com.lawrenceplay.wifisnap

data class WiFiCredentials(
    val ssid: String,
    val password: String
)

data class ScannedNetwork(
    val ssid: String,
    val signalLevel: Int,
    val isSecure: Boolean
)
