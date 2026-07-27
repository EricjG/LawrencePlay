package com.lawrenceplay.wifisnap

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.lawrenceplay.wifisnap.databinding.ActivityMainBinding
import java.io.File

class MainActivity : AppCompatActivity() {

  private lateinit var binding: ActivityMainBinding
  private lateinit var textRecognitionHelper: TextRecognitionHelper
  private lateinit var wifiScanner: WiFiScanner
  private lateinit var wifiConnector: WiFiConnector
  private lateinit var networkAdapter: WiFiNetworkAdapter

  private var cameraImageUri: Uri? = null
  private var scannedNetworks: List<ScannedNetwork> = emptyList()

  private val takePictureLauncher = registerForActivityResult(
    ActivityResultContracts.TakePicture()
  ) { success ->
    if (success && cameraImageUri != null) {
      processImageUri(cameraImageUri!!)
    }
  }

  private val pickImageLauncher = registerForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri != null) processImageUri(uri)
  }

  private val permissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { results ->
    val granted = results.values.all { it }
    if (granted) {
      when (pendingPermissionAction) {
        PermissionAction.CAMERA -> launchCamera()
        PermissionAction.WIFI_SCAN -> performWifiScan()
        PermissionAction.CONNECT -> initiateConnection()
        null -> Unit
      }
    } else {
      Toast.makeText(this, "Permission required for this action", Toast.LENGTH_SHORT).show()
    }
    pendingPermissionAction = null
  }

  private enum class PermissionAction {
    CAMERA, WIFI_SCAN, CONNECT
  }

  private var pendingPermissionAction: PermissionAction? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)

    textRecognitionHelper = TextRecognitionHelper()
    wifiScanner = WiFiScanner(this)
    wifiConnector = WiFiConnector(this)

    networkAdapter = WiFiNetworkAdapter { network ->
      binding.ssidInput.setText(network.ssid)
    }
    binding.networkList.layoutManager = LinearLayoutManager(this)
    binding.networkList.adapter = networkAdapter

    binding.takePhotoButton.setOnClickListener { requestCameraAndLaunch() }
    binding.galleryButton.setOnClickListener { pickImageLauncher.launch("image/*") }
    binding.scanWifiButton.setOnClickListener { requestWifiScanPermissionAndScan() }
    binding.connectButton.setOnClickListener { requestConnectPermissionsAndConnect() }
  }

  override fun onDestroy() {
    super.onDestroy()
    textRecognitionHelper.close()
    wifiConnector.release()
  }

  private fun requestCameraAndLaunch() {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
      == PackageManager.PERMISSION_GRANTED
    ) {
      launchCamera()
    } else {
      pendingPermissionAction = PermissionAction.CAMERA
      permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
    }
  }

  private fun launchCamera() {
    val imageFile = File(cacheDir, "wifi_snap_${System.currentTimeMillis()}.jpg")
    cameraImageUri = FileProvider.getUriForFile(
      this,
      "${packageName}.fileprovider",
      imageFile
    )
    takePictureLauncher.launch(cameraImageUri)
  }

  private fun processImageUri(uri: Uri) {
    binding.statusText.setText(R.string.status_processing)
    binding.previewImage.visibility = View.VISIBLE
    binding.previewImage.setImageURI(uri)

    val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream)
    }

    if (bitmap == null) {
      binding.statusText.setText(R.string.status_not_found)
      Toast.makeText(this, "Could not load image", Toast.LENGTH_SHORT).show()
      return
    }

    textRecognitionHelper.recognize(
      bitmap,
      onSuccess = { rawText ->
        binding.rawTextInput.setText(rawText)
        val credentials = WiFiCredentialParser.parse(rawText)
        if (credentials != null) {
          binding.ssidInput.setText(credentials.ssid)
          binding.passwordInput.setText(credentials.password)
          binding.statusText.setText(R.string.status_found)
          if (wifiScanner.hasScanPermission()) {
            performWifiScan()
          }
        } else {
          binding.statusText.setText(R.string.status_not_found)
        }
      },
      onFailure = { error ->
        binding.statusText.setText(R.string.status_not_found)
        Toast.makeText(this, error.localizedMessage ?: "OCR failed", Toast.LENGTH_LONG).show()
      }
    )
  }

  private fun requestWifiScanPermissionAndScan() {
    val permissions = requiredWifiPermissions()
    if (permissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
      }
    ) {
      performWifiScan()
    } else {
      pendingPermissionAction = PermissionAction.WIFI_SCAN
      permissionLauncher.launch(permissions)
    }
  }

  private fun performWifiScan() {
    scannedNetworks = wifiScanner.scanNetworks()
    val targetSsid = binding.ssidInput.text?.toString()?.trim().orEmpty()
    networkAdapter.submitList(scannedNetworks, targetSsid.takeIf { it.isNotBlank() })

    if (targetSsid.isNotBlank()) {
      val match = wifiScanner.findNetwork(targetSsid, scannedNetworks)
      if (match != null) {
        binding.statusText.text = "Found \"${match.ssid}\" in scan results"
      } else {
        binding.statusText.text =
          "Network \"$targetSsid\" not in scan — it may be hidden or out of range"
      }
    }
  }

  private fun requestConnectPermissionsAndConnect() {
    val permissions = requiredWifiPermissions()
    if (permissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
      }
    ) {
      initiateConnection()
    } else {
      pendingPermissionAction = PermissionAction.CONNECT
      permissionLauncher.launch(permissions)
    }
  }

  private fun initiateConnection() {
    val ssid = binding.ssidInput.text?.toString()?.trim().orEmpty()
    val password = binding.passwordInput.text?.toString().orEmpty()

    if (ssid.isBlank()) {
      Toast.makeText(this, "SSID is required", Toast.LENGTH_SHORT).show()
      return
    }

    binding.statusText.setText(R.string.status_connecting)

    wifiConnector.connect(
      ssid = ssid,
      password = password,
      onAvailable = {
        binding.statusText.setText(R.string.status_connected)
        Toast.makeText(this, "Connected to $ssid", Toast.LENGTH_SHORT).show()
      },
      onUnavailable = {
        binding.statusText.setText(R.string.status_failed)
        Toast.makeText(
          this,
          "Could not connect. Confirm the system WiFi dialog if shown.",
          Toast.LENGTH_LONG
        ).show()
      },
      onLost = {
        binding.statusText.text = "Connection lost"
      }
    )
  }

  private fun requiredWifiPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
    } else {
      arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
      )
    }
  }
}
