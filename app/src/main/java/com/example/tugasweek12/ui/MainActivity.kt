package com.example.tugasweek12.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.example.tugasweek12.CulinaryAdapter
import com.example.tugasweek12.R
import com.example.tugasweek12.ai.GeminiAssistantService
import com.example.tugasweek12.data.CulinaryRepository
import com.example.tugasweek12.data.NearbyPlaceService
import com.example.tugasweek12.data.OsrmRoutingService
import com.example.tugasweek12.model.CulinarySpot
import com.example.tugasweek12.model.RouteInfo
import com.example.tugasweek12.sensor.LightSensorHelper
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.io.InputStream
import java.util.Locale

class MainActivity : AppCompatActivity(), LocationListener {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var tabContainer: FrameLayout

    // Tab Views
    private lateinit var viewMap: View
    private lateinit var viewGps: View
    private lateinit var viewCulinary: View
    private lateinit var viewAi: View

    // Map Tab Views
    private lateinit var mapView: MapView
    private lateinit var tvGpsStatus: TextView
    private lateinit var btnClearRoute: Button
    private lateinit var btnFetchOsmMap: Button
    private lateinit var fabCenter: FloatingActionButton

    // GPS Tab Views
    private lateinit var etLatitude: EditText
    private lateinit var etLongitude: EditText
    private lateinit var etMinTime: EditText
    private lateinit var etMinDistance: EditText
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnTutup: Button
    private lateinit var tvLightStatus: TextView

    // Culinary Tab Views
    private lateinit var btnFetchOsmCulinary: Button
    private lateinit var rvCulinary: RecyclerView

    // AI Tab Views
    private lateinit var etUserPrompt: EditText
    private lateinit var btnPickImage: Button
    private lateinit var btnSendAi: Button
    private lateinit var tvImageStatus: TextView
    private lateinit var tvAiResponse: TextView

    private lateinit var locationManager: LocationManager
    private lateinit var lightSensorHelper: LightSensorHelper
    private var userMarker: Marker? = null
    private var lastLocation: Location? = null
    private var currentRoutePolyline: Polyline? = null
    private var selectedImageBase64: String? = null

    private val defaultItsLocation = Location(LocationManager.GPS_PROVIDER).apply {
        latitude = -7.2823
        longitude = 112.7949
    }

    private val allCulinarySpots = mutableListOf<CulinarySpot>()
    private lateinit var culinaryAdapter: CulinaryAdapter

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream: InputStream? = contentResolver.openInputStream(it)
                val bytes = inputStream?.readBytes()
                inputStream?.close()
                if (bytes != null) {
                    selectedImageBase64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                    tvImageStatus.text = "📷 Foto berhasil dipilih & siap dianalisis AI."
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal memuat foto: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. OSMdroid Configuration (Must be before setContentView with valid unique User-Agent)
        val prefs = getSharedPreferences("osmdroid", MODE_PRIVATE)
        Configuration.getInstance().load(applicationContext, prefs)
        Configuration.getInstance().userAgentValue = "KulinerSakuAndroid/1.0 (com.example.kulinersaku)"
        Configuration.getInstance().osmdroidBasePath = File(applicationContext.filesDir, "osmdroid")
        Configuration.getInstance().osmdroidTileCache = File(applicationContext.filesDir, "osmdroid/tiles")

        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottomNav)
        tabContainer = findViewById(R.id.tabContainer)

        // Inflate 4 tabs
        viewMap = layoutInflater.inflate(R.layout.tab_map, tabContainer, false)
        viewGps = layoutInflater.inflate(R.layout.tab_gps, tabContainer, false)
        viewCulinary = layoutInflater.inflate(R.layout.tab_culinary, tabContainer, false)
        viewAi = layoutInflater.inflate(R.layout.tab_ai, tabContainer, false)

        // Initialize Map Tab
        mapView = viewMap.findViewById(R.id.mapView)
        tvGpsStatus = viewMap.findViewById(R.id.tvGpsStatus)
        btnClearRoute = viewMap.findViewById(R.id.btnClearRoute)
        btnFetchOsmMap = viewMap.findViewById(R.id.btnFetchOsmMap)
        fabCenter = viewMap.findViewById(R.id.fabCenter)

        // Handle System Status Bar Inset for GPS Status Badge
        ViewCompat.setOnApplyWindowInsetsListener(tvGpsStatus) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val params = v.layoutParams as RelativeLayout.LayoutParams
            params.topMargin = systemBars.top + 20
            v.layoutParams = params
            insets
        }

        // Initialize GPS Tab
        etLatitude = viewGps.findViewById(R.id.etLatitude)
        etLongitude = viewGps.findViewById(R.id.etLongitude)
        etMinTime = viewGps.findViewById(R.id.etMinTime)
        etMinDistance = viewGps.findViewById(R.id.etMinDistance)
        btnStart = viewGps.findViewById(R.id.btnStart)
        btnStop = viewGps.findViewById(R.id.btnStop)
        btnTutup = viewGps.findViewById(R.id.btnTutup)
        tvLightStatus = viewGps.findViewById(R.id.tvLightStatus)

        // Initialize Culinary Tab
        btnFetchOsmCulinary = viewCulinary.findViewById(R.id.btnFetchOsmCulinary)
        rvCulinary = viewCulinary.findViewById(R.id.rvCulinary)

        // Initialize AI Tab
        etUserPrompt = viewAi.findViewById(R.id.etUserPrompt)
        btnPickImage = viewAi.findViewById(R.id.btnPickImage)
        btnSendAi = viewAi.findViewById(R.id.btnSendAi)
        tvImageStatus = viewAi.findViewById(R.id.tvImageStatus)
        tvAiResponse = viewAi.findViewById(R.id.tvAiResponse)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        // Setup Light Sensor Helper
        lightSensorHelper = LightSensorHelper(this) { lux, category ->
            tvLightStatus.text = String.format(Locale.getDefault(), "Intensitas: %.1f lux (%s)", lux, category)
        }

        // Setup Map View (MAPNIK with data connection enabled)
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setUseDataConnection(true)
        mapView.setMultiTouchControls(true)
        mapView.tileProvider.clearTileCache()
        mapView.controller.setZoom(16.0)
        mapView.controller.setCenter(GeoPoint(defaultItsLocation.latitude, defaultItsLocation.longitude))

        // Populate curated spots
        allCulinarySpots.addAll(CulinaryRepository.curatedSpots)

        // Setup RecyclerView
        rvCulinary.layoutManager = LinearLayoutManager(this)
        culinaryAdapter = CulinaryAdapter(
            allCulinarySpots,
            onDetailClick = { spot: CulinarySpot -> showDetailBottomSheet(spot) },
            onRouteClick = { spot: CulinarySpot ->
                bottomNav.selectedItemId = R.id.nav_map
                drawRouteToSpot(spot)
            }
        )
        rvCulinary.adapter = culinaryAdapter

        refreshMapMarkers()
        checkLocationPermission()
        updateDistances(defaultItsLocation)

        // Switch default tab to Map
        switchTab(viewMap)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_map -> { switchTab(viewMap); true }
                R.id.nav_gps -> { switchTab(viewGps); true }
                R.id.nav_culinary -> { switchTab(viewCulinary); true }
                R.id.nav_ai -> { switchTab(viewAi); true }
                else -> false
            }
        }

        // Action Listeners
        btnStart.setOnClickListener { startGpsTracking() }
        btnStop.setOnClickListener { stopGpsTracking() }
        btnTutup.setOnClickListener { stopGpsTracking(); finishAffinity() }
        btnClearRoute.setOnClickListener { clearCurrentRoute() }

        val fetchOsmAction = {
            val loc = lastLocation ?: defaultItsLocation
            fetchRealtimeOsmSpots(loc.latitude, loc.longitude)
        }
        btnFetchOsmMap.setOnClickListener { fetchOsmAction() }
        btnFetchOsmCulinary.setOnClickListener { fetchOsmAction() }

        fabCenter.setOnClickListener {
            val loc = lastLocation ?: defaultItsLocation
            mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
            Toast.makeText(this, "Memusatkan peta ke posisi GPS", Toast.LENGTH_SHORT).show()
        }

        btnPickImage.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        btnSendAi.setOnClickListener {
            val prompt = etUserPrompt.text.toString().trim()
            if (prompt.isEmpty() && selectedImageBase64 == null) {
                Toast.makeText(this, "Masukkan pertanyaan atau pilih foto terlebih dahulu.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            tvAiResponse.text = "🤖 LokaRasa AI sedang menganalisis lokasi & sensor cahaya..."
            btnSendAi.isEnabled = false

            val currentLoc = lastLocation
            val isGpsActive = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            val hasGpsFix = currentLoc != null
            val effectiveLoc = currentLoc ?: defaultItsLocation

            lifecycleScope.launch {
                val result = GeminiAssistantService.askGemini(
                    lat = effectiveLoc.latitude,
                    lon = effectiveLoc.longitude,
                    isGpsActive = isGpsActive,
                    hasGpsFix = hasGpsFix,
                    lux = lightSensorHelper.currentLux,
                    lightCategory = lightSensorHelper.lightCategory,
                    isLightFallback = false,
                    spots = allCulinarySpots,
                    selectedSpot = null,
                    userPrompt = if (prompt.isEmpty()) "Analisis foto makanan/tempat ini dan berikan ulasan kuliner!" else prompt,
                    imageBase64 = selectedImageBase64
                )
                btnSendAi.isEnabled = true
                if (result.isSuccess) {
                    tvAiResponse.text = result.responseText
                } else {
                    tvAiResponse.text = "⚠️ ${result.responseText}"
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lightSensorHelper.register()
    }

    override fun onPause() {
        super.onPause()
        lightSensorHelper.unregister()
    }

    private fun switchTab(targetView: View) {
        tabContainer.removeAllViews()
        tabContainer.addView(targetView)
    }

    private fun refreshMapMarkers() {
        val markersToRemove = mapView.overlays.filterIsInstance<Marker>().filter { it != userMarker }
        mapView.overlays.removeAll(markersToRemove)

        for (spot in allCulinarySpots) {
            val badgePrefix = if (spot.isRealtimeOsm) "🌐 [OSM] " else "⭐ "
            val marker = Marker(mapView).apply {
                position = GeoPoint(spot.latitude, spot.longitude)
                title = badgePrefix + spot.name
                snippet = "${spot.category} • ${spot.priceRange}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { clickedMarker, _ ->
                    clickedMarker.showInfoWindow()
                    showDetailBottomSheet(spot)
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    private fun fetchRealtimeOsmSpots(lat: Double, lon: Double) {
        Toast.makeText(this, "Mengambil tempat kuliner real-time dari Overpass API...", Toast.LENGTH_SHORT).show()
        NearbyPlaceService.fetchRealtimeSpots(lat, lon) { realtimeList, errorMsg ->
            Handler(Looper.getMainLooper()).post {
                if (realtimeList.isNotEmpty()) {
                    for (rt in realtimeList) {
                        if (allCulinarySpots.none { it.name.equals(rt.name, ignoreCase = true) }) {
                            allCulinarySpots.add(rt)
                        }
                    }
                    val currentLoc = lastLocation ?: defaultItsLocation
                    updateDistances(currentLoc)
                    refreshMapMarkers()
                    Toast.makeText(this, "Berhasil memuat ${realtimeList.size} tempat real-time dari OSM!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, errorMsg ?: "Tidak ada tempat real-time baru di sekitar radius ini.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun startGpsTracking() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "Izin lokasi belum diberikan!", Toast.LENGTH_SHORT).show()
            checkLocationPermission()
            return
        }

        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) &&
            !locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        ) {
            Toast.makeText(this, "GPS tidak aktif! Harap nyalakan GPS Anda.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        val timeStr = etMinTime.text.toString()
        val distStr = etMinDistance.text.toString()
        val minTimeMs = if (timeStr.isNotEmpty()) timeStr.toLong() else 3000L
        val minDistanceM = if (distStr.isNotEmpty()) distStr.toFloat() else 5f

        try {
            val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                LocationManager.GPS_PROVIDER
            } else {
                LocationManager.NETWORK_PROVIDER
            }

            locationManager.requestLocationUpdates(provider, minTimeMs, minDistanceM, this)
            tvGpsStatus.text = "GPS: Aktif 🟢"
            tvGpsStatus.setBackgroundResource(R.drawable.badge_background)
            Toast.makeText(this, "Tracking GPS aktif & berjalan...", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Security Exception: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopGpsTracking() {
        try {
            locationManager.removeUpdates(this)
            tvGpsStatus.text = "GPS: Nonaktif 🔴"
            Toast.makeText(this, "Tracking GPS dihentikan", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onLocationChanged(location: Location) {
        lastLocation = location
        val lat = location.latitude
        val lon = location.longitude

        etLatitude.setText(lat.toString())
        etLongitude.setText(lon.toString())

        val geoPoint = GeoPoint(lat, lon)
        mapView.controller.animateTo(geoPoint)

        if (userMarker == null) {
            userMarker = Marker(mapView).apply {
                title = "Posisi Saya"
                snippet = "Lat: $lat, Lon: $lon"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                mapView.overlays.add(this)
            }
        }
        userMarker?.position = geoPoint
        mapView.invalidate()

        updateDistances(location)
    }

    private fun updateDistances(location: Location) {
        for (spot in allCulinarySpots) {
            val spotLoc = Location("spot").apply {
                latitude = spot.latitude
                longitude = spot.longitude
            }
            spot.distanceMeters = location.distanceTo(spotLoc)
        }
        allCulinarySpots.sortBy { it.distanceMeters }
        culinaryAdapter.notifyDataSetChanged()
    }

    private fun drawRouteToSpot(spot: CulinarySpot) {
        val startLoc = lastLocation ?: defaultItsLocation
        Toast.makeText(this, "Menghitung rute jalan ke ${spot.name}...", Toast.LENGTH_SHORT).show()

        OsrmRoutingService.fetchRoute(
            startLat = startLoc.latitude,
            startLon = startLoc.longitude,
            endLat = spot.latitude,
            endLon = spot.longitude
        ) { routeInfo ->
            Handler(Looper.getMainLooper()).post {
                showRouteOnMap(routeInfo, spot)
            }
        }
    }

    private fun showRouteOnMap(routeInfo: RouteInfo, spot: CulinarySpot) {
        currentRoutePolyline?.let { mapView.overlays.remove(it) }

        val polyline = Polyline().apply {
            setPoints(routeInfo.points)
            outlinePaint.color = ContextCompat.getColor(this@MainActivity, R.color.color_accent)
            outlinePaint.strokeWidth = 12f
        }

        currentRoutePolyline = polyline
        mapView.overlays.add(polyline)
        mapView.invalidate()

        btnClearRoute.visibility = View.VISIBLE

        val distKm = routeInfo.distanceMeters / 1000.0
        val durMin = routeInfo.durationSeconds / 60.0

        showRouteSummaryDialog(spot, distKm, durMin, routeInfo.stepsSummary)
    }

    private fun showRouteSummaryDialog(spot: CulinarySpot, distKm: Double, durMin: Double, summarySteps: String) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_route_summary, null)

        val tvTitle: TextView = view.findViewById(R.id.tvRouteTitle)
        val tvInfo: TextView = view.findViewById(R.id.tvRouteInfo)
        val tvSteps: TextView = view.findViewById(R.id.tvRouteSteps)
        val btnGoogleMaps: Button = view.findViewById(R.id.btnGoogleMaps)
        val btnClose: Button = view.findViewById(R.id.btnClose)

        tvTitle.text = "Navigasi ke ${spot.name}"
        tvInfo.text = String.format(Locale.getDefault(), "Jarak: %.2f km  •  Estimasi: %d menit", distKm, durMin.toInt())
        tvSteps.text = summarySteps.ifEmpty { "Ikuti jalur utama yang ditandai garis di peta." }

        btnGoogleMaps.setOnClickListener {
            val gmmIntentUri = Uri.parse("google.navigation:q=${spot.latitude},${spot.longitude}&mode=d")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).setPackage("com.google.android.apps.maps")
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${spot.latitude},${spot.longitude}")
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            }
            dialog.dismiss()
        }

        btnClose.setOnClickListener { dialog.dismiss() }

        dialog.setContentView(view)
        dialog.show()
    }

    private fun clearCurrentRoute() {
        currentRoutePolyline?.let {
            mapView.overlays.remove(it)
            mapView.invalidate()
        }
        currentRoutePolyline = null
        btnClearRoute.visibility = View.GONE
        Toast.makeText(this, "Rute dibersihkan", Toast.LENGTH_SHORT).show()
    }

    private fun showDetailBottomSheet(spot: CulinarySpot) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_culinary_detail, null)

        val tvName: TextView = view.findViewById(R.id.tvDetailName)
        val tvCategory: TextView = view.findViewById(R.id.tvDetailCategory)
        val tvDesc: TextView = view.findViewById(R.id.tvDetailDesc)
        val tvAddress: TextView = view.findViewById(R.id.tvDetailAddress)
        val rvMenu: RecyclerView = view.findViewById(R.id.rvMenu)
        val btnRoute: Button = view.findViewById(R.id.btnDetailRoute)
        val btnClose: Button = view.findViewById(R.id.btnDetailClose)

        tvName.text = spot.name
        tvCategory.text = "${spot.category}  •  ${spot.priceRange}"
        tvDesc.text = spot.description
        tvAddress.text = "📍 ${spot.address}"

        rvMenu.layoutManager = LinearLayoutManager(this)
        rvMenu.adapter = MenuAdapter(spot.menuList)

        btnRoute.setOnClickListener {
            dialog.dismiss()
            bottomNav.selectedItemId = R.id.nav_map
            drawRouteToSpot(spot)
        }

        btnClose.setOnClickListener { dialog.dismiss() }

        dialog.setContentView(view)
        dialog.show()
    }

    override fun onProviderEnabled(provider: String) {
        tvGpsStatus.text = "GPS: Aktif 🟢"
        Toast.makeText(this, "Provider GPS diaktifkan: $provider", Toast.LENGTH_SHORT).show()
    }

    override fun onProviderDisabled(provider: String) {
        tvGpsStatus.text = "GPS: Nonaktif 🔴"
        Toast.makeText(this, "Provider GPS dinonaktifkan: $provider", Toast.LENGTH_SHORT).show()
    }

    @Suppress("DEPRECATION")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        super.onStatusChanged(provider, status, extras)
        Toast.makeText(this, "Status provider $provider berubah", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Izin lokasi diberikan!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Izin lokasi ditolak!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
