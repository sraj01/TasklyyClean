package com.example.tasklyy

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.tasklyy.databinding.ActivityMapLocationPickerGoogleBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.GeoApiContext
import com.google.maps.GeocodingApi
import com.google.maps.model.AddressComponentType
import com.google.maps.model.GeocodingResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import com.google.maps.errors.ApiException // Import the base API exception
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MapLocationPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapLocationPickerGoogleBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var googleMap: GoogleMap? = null
    private var locationMarker: Marker? = null
    private var selectedLatLng: LatLng? = null
    private var selectedAddress: String? = null
    private var selectedTitle: String? = null


    private val geoApiContext: GeoApiContext by lazy {
        GeoApiContext.Builder()
            .apiKey(getString(R.string.google_maps_key))
            .build()
    }

    companion object {
        const val EXTRA_ADDRESS = "selected_address"
        const val EXTRA_TITLE = "selected_title"
        const val INITIAL_ADDRESS_HINT = "initial_address_hint"
        private const val DEFAULT_ZOOM_LEVEL = 16.0f
        private const val TAG = "MapLocationPicker"
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                getCurrentLocationAndCenterMap()
            } else {
                if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                    showSettingsRedirectDialog()
                } else {
                    Toast.makeText(this, "Location Permission Denied.", Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapLocationPickerGoogleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarMapPicker)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.map_fragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupClickListeners()
    }

    override fun onMapReady(map: GoogleMap) {
        this.googleMap = map
        checkLocationPermissionAndGetLocation()

        googleMap?.setOnMapClickListener { latLng ->
            handleMapInteraction(latLng)
        }
    }

    private fun setupClickListeners() {
        binding.fabMyLocation.setOnClickListener { checkLocationPermissionAndGetLocation() }
        binding.btnConfirmMapLocation.setOnClickListener { confirmSelection() }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.map_search_menu, menu)
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as SearchView

        searchView.queryHint = "Search for a location..."

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val userQuery = query?.trim()
                if (!userQuery.isNullOrBlank()) {
                    searchLocation(userQuery)
                    searchView.clearFocus()
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean = false
        })
        return true
    }

    private fun searchLocation(queryString: String) {
        binding.mapProgressBar.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val results: Array<GeocodingResult> =
                    GeocodingApi.geocode(geoApiContext, queryString).await()

                if (results.isNotEmpty()) {
                    val bestResult = results[0]
                    Log.d(TAG, "searchLocation: (${bestResult.formattedAddress})")
                    Log.d(TAG, "searchLocation: (${bestResult.placeId})")
                    val latLng =
                        LatLng(bestResult.geometry.location.lat, bestResult.geometry.location.lng)
                    val fullAddress = bestResult.formattedAddress
                    val title = getTitleFromResult(bestResult, queryString)

                    withContext(Dispatchers.Main) {
                        handleMapInteraction(latLng, title, fullAddress)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@MapLocationPickerActivity,
                            "Location not found.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Google Geocoding API search failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MapLocationPickerActivity,
                        "Search failed. Check network or API key.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                withContext(Dispatchers.Main) {
                    binding.mapProgressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun handleMapInteraction(
        latLng: LatLng,
        knownTitle: String? = null,
        knownAddress: String? = null
    ) {
        selectedLatLng = latLng
        if (knownTitle != null && knownAddress != null) {
            selectedTitle = knownTitle
            selectedAddress = knownAddress
            placeMarkerAndCenter(latLng, knownTitle, knownAddress)
        } else {
            reverseGeocode(latLng)
        }
    }

    private fun reverseGeocode(latLng: LatLng) {
        binding.mapProgressBar.visibility = View.VISIBLE
        val googleLatLng = com.google.maps.model.LatLng(latLng.latitude, latLng.longitude)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val results: Array<GeocodingResult> =
                    GeocodingApi.reverseGeocode(geoApiContext, googleLatLng).await()
                val bestResult = results.firstOrNull()
                val addressText = bestResult?.formattedAddress ?: "Unnamed Location"
                val titleText = getTitleFromResult(bestResult, addressText.split(",").first())

                withContext(Dispatchers.Main) {
                    selectedTitle = titleText
                    selectedAddress = addressText
                    placeMarkerAndCenter(latLng, titleText, addressText)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Google Geocoding API reverse geocode failed", e)
                val fallbackAddress =
                    "Lat: ${"%.4f".format(latLng.latitude)}, Lng: ${"%.4f".format(latLng.longitude)}"
                withContext(Dispatchers.Main) {
                    selectedTitle = fallbackAddress
                    selectedAddress = ""
                    placeMarkerAndCenter(latLng, fallbackAddress)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    binding.mapProgressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun getTitleFromResult(result: GeocodingResult?, fallback: String): String {
        if (result == null) return fallback
        return result.addressComponents.firstOrNull { it.types.contains(AddressComponentType.ESTABLISHMENT) }?.longName
            ?: result.addressComponents.firstOrNull { it.types.contains(AddressComponentType.POINT_OF_INTEREST) }?.longName
            ?: result.addressComponents.firstOrNull()?.longName
            ?: fallback
    }

    private fun placeMarkerAndCenter(latLng: LatLng, title: String?, subtitle: String? = null) {
        locationMarker?.remove()
        val markerOptions = MarkerOptions()
            .position(latLng)
            .title(title)
            .snippet(subtitle)
        locationMarker = googleMap?.addMarker(markerOptions)
        locationMarker?.showInfoWindow()
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, DEFAULT_ZOOM_LEVEL))
    }

    private fun checkLocationPermissionAndGetLocation() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                getCurrentLocationAndCenterMap()
            }

            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) -> {
                showPermissionRationaleDialog()
            }

            else -> {
                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    private fun getCurrentLocationAndCenterMap() {
        try {
            googleMap?.isMyLocationEnabled = true
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val currentLatLng = LatLng(location.latitude, location.longitude)
                    handleMapInteraction(currentLatLng)
                } else {
                    Toast.makeText(
                        this,
                        "Could not get current location. Ensure location is enabled.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }.addOnFailureListener {
                Log.e(TAG, "Failed to get current location", it)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while getting location.", e)
        }
    }

    private fun confirmSelection() {
        if (selectedAddress != null && selectedLatLng != null) {
            val resultIntent = Intent().apply {
                putExtra(EXTRA_TITLE, selectedTitle)
                putExtra(EXTRA_ADDRESS, selectedAddress)
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        } else {
            Toast.makeText(this, "Please select a location first", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                setResult(Activity.RESULT_CANCELED)
                finish()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showPermissionRationaleDialog() {
        AlertDialog.Builder(this)
            .setTitle("Location Permission Needed")
            .setMessage("This app needs the Location permission to show your current position on the map and find addresses.")
            .setPositiveButton("OK") { _, _ ->
                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSettingsRedirectDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permission Required")
            .setMessage("Location permission was permanently denied. To use this feature, please enable it in the app settings.")
            .setPositiveButton("Settings") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                val uri = Uri.fromParts("package", packageName, null)
                intent.data = uri
                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
