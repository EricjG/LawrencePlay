package com.lawrenceplay.wifisnap

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

class WiFiNetworkAdapter(
  private val onNetworkClick: (ScannedNetwork) -> Unit
) : RecyclerView.Adapter<WiFiNetworkAdapter.NetworkViewHolder>() {

  private val networks = mutableListOf<ScannedNetwork>()
  private var highlightedSsid: String? = null

  fun submitList(items: List<ScannedNetwork>, matchSsid: String? = null) {
    networks.clear()
    networks.addAll(items)
    highlightedSsid = matchSsid
    notifyDataSetChanged()
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NetworkViewHolder {
    val view = LayoutInflater.from(parent.context)
      .inflate(R.layout.item_wifi_network, parent, false)
    return NetworkViewHolder(view as android.widget.LinearLayout)
  }

  override fun onBindViewHolder(holder: NetworkViewHolder, position: Int) {
    val network = networks[position]
    holder.bind(network, network.ssid == highlightedSsid)
    holder.itemView.setOnClickListener { onNetworkClick(network) }
  }

  override fun getItemCount(): Int = networks.size

  class NetworkViewHolder(
    private val container: android.widget.LinearLayout
  ) : RecyclerView.ViewHolder(container) {

    private val nameView: android.widget.TextView = container.findViewById(R.id.networkName)
    private val signalView: android.widget.TextView = container.findViewById(R.id.networkSignal)

    fun bind(network: ScannedNetwork, isMatch: Boolean) {
      val secureLabel = if (network.isSecure) "secured" else "open"
      nameView.text = if (isMatch) "✓ ${network.ssid}" else network.ssid
      signalView.text = "${network.signalLevel} dBm · $secureLabel"
      nameView.setTextColor(
        container.context.getColor(
          if (isMatch) R.color.success else R.color.on_surface
        )
      )
    }
  }
}
