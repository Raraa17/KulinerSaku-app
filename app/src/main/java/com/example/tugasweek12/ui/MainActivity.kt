package com.example.tugasweek12.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Typeface
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.Base64
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tugasweek12.CulinaryAdapter
import com.example.tugasweek12.R
import com.example.tugasweek12.ai.GeminiAssistantService
import com.example.tugasweek12.data.CulinaryRepository
import com.example.tugasweek12.data.NearbyPlaceService
import com.example.tugasweek12.data.OsrmRoutingService
import com.example.tugasweek12.model.CulinarySpot
import com.example.tugasweek12.model.RouteInfo
import com.example.tugasweek12.sensor.LightSensorHelper
import com.example.tugasweek12.sensor.MotionProximitySensorHelper
import com.example.tugasweek12.sensor.MotionState
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity(), LocationListener {

    private enum class CameraPurpose { AI_FOOD, PROFILE_AVATAR }

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var tabContainer: FrameLayout

    // Tab Views
    private lateinit var viewMap: View
    private lateinit var viewGps: View
    private lateinit var viewCulinary: View
    private lateinit var viewAi: View
    private lateinit var viewProfile: View

    // Map Tab Views
    private lateinit var mapView: MapView
    private lateinit var layoutMapBadges: LinearLayout
    private lateinit var etMapSearch: EditText
    private lateinit var tvGpsStatus: TextView
    private lateinit var tvMapLightStatus: TextView
    private lateinit var btnClearRoute: Button
    private lateinit var btnFetchOsmMap: Button
    private lateinit var fabCenter: FloatingActionButton
    private lateinit var cardMapInfo: MaterialCardView
    private lateinit var tvMapInfoTitle: TextView
    private lateinit var tvMapInfoMeta: TextView
    private lateinit var tvMapInfoWalkTime: TextView
    private lateinit var tvMapInfoPrice: TextView
    private lateinit var tvMapInfoRouteDetail: TextView
    private lateinit var btnMapInfoDetail: ImageButton
    private lateinit var btnMapInfoRoute: Button
    private lateinit var btnMapInfoClose: ImageButton

    // GPS Tab Views
    private lateinit var tvGpsTabStatus: TextView
    private lateinit var tvGpsTrackingDetail: TextView
    private lateinit var etLatitude: EditText
    private lateinit var etLongitude: EditText
    private lateinit var btnCopyCoordinates: Button
    private lateinit var btnCenterFromGps: Button
    private lateinit var etMinTime: EditText
    private lateinit var etMinDistance: EditText
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnTutup: Button
    private lateinit var tvLightStatus: TextView
    private lateinit var tvLightCategoryBadge: TextView
    private lateinit var tvLightFallbackNote: TextView
    private lateinit var tvMotionBadge: TextView
    private lateinit var tvMotionStatus: TextView
    private lateinit var tvMotionFallbackNote: TextView

    // Culinary Tab Views
    private lateinit var tvCulinarySummary: TextView
    private lateinit var chipFilterAll: Chip
    private lateinit var chipFilterKantin: Chip
    private lateinit var chipFilterCoffee: Chip
    private lateinit var chipFilterBudget: Chip
    private lateinit var btnFetchOsmCulinary: Button
    private lateinit var progressCulinary: LinearProgressIndicator
    private lateinit var rvCulinary: RecyclerView

    // AI Tab Views
    private lateinit var layoutAiHeader: LinearLayout
    private lateinit var tvAiContextGps: TextView
    private lateinit var tvAiContextMotion: TextView
    private lateinit var tvAiContextNearest: TextView
    private lateinit var tvAiContextCamera: TextView
    private lateinit var tvAiContextSelected: TextView
    private lateinit var chipPromptBudget: Chip
    private lateinit var chipPromptMenu: Chip
    private lateinit var chipPromptCafe: Chip
    private lateinit var chipPromptPhoto: Chip
    private lateinit var tvAiUserBubble: TextView
    private lateinit var etUserPrompt: EditText
    private lateinit var btnPickImage: ImageButton
    private lateinit var btnSendAi: ImageButton
    private lateinit var layoutImagePreview: LinearLayout
    private lateinit var ivSelectedPhoto: ImageView
    private lateinit var tvImageStatus: TextView
    private lateinit var btnRemoveImage: ImageButton
    private lateinit var progressAi: LinearProgressIndicator
    private lateinit var tvAiResponse: TextView
    private lateinit var layoutAiSpotActions: LinearLayout
    private lateinit var tvAiRecSpotName: TextView
    private lateinit var tvAiRecSpotMeta: TextView
    private lateinit var btnAiRecRoute: Button

    // Profile Tab Views
    private lateinit var ivProfileAvatar: ImageView
    private lateinit var chipThemeAuto: Chip
    private lateinit var chipThemeLight: Chip
    private lateinit var chipThemeDark: Chip

    private lateinit var locationManager: LocationManager
    private lateinit var lightSensorHelper: LightSensorHelper
    private lateinit var motionProximityHelper: MotionProximitySensorHelper
    private var userMarker: Marker? = null
    private var lastLocation: Location? = null
    private var lastGpsUpdateTime: String? = null
    private var isGpsTrackingActive = false
    private var currentRoutePolyline: Polyline? = null
    private var selectedSpot: CulinarySpot? = null
    private var selectedImageBase64: String? = null
    private var lastCameraStatusText: String = "Kamera siap (belum ada foto)"
    private var isCameraHardwareAvailable: Boolean = true
    private var isAiRequestRunning = false
    private var pendingCameraPurpose: CameraPurpose = CameraPurpose.AI_FOOD
    private var pendingCameraFile: File? = null
    private var currentFilterTag: String = "ALL"
    private var lastAutoThemeSwitchMs: Long = 0L

    private val defaultItsLocation = Location(LocationManager.GPS_PROVIDER).apply {
        latitude = -7.2823
        longitude = 112.7949
    }

    private val allCulinarySpots = mutableListOf<CulinarySpot>()
    private lateinit var culinaryAdapter: CulinaryAdapter
    private val mainHandler = Handler(Looper.getMainLooper())

    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { handleSelectedImageUri(it) }
        }

    private val cameraCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
            val file = pendingCameraFile
            if (success && file != null && file.exists()) {
                val bitmap = decodeBitmapWithExif(file)
                if (bitmap != null) {
                    when (pendingCameraPurpose) {
                        CameraPurpose.PROFILE_AVATAR -> saveAndDisplayProfileAvatar(bitmap)
                        CameraPurpose.AI_FOOD -> handleCapturedFoodBitmap(bitmap)
                    }
                } else {
                    Toast.makeText(this, "Gagal membaca hasil foto kamera.", Toast.LENGTH_SHORT).show()
                }
            }
        }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 100
        private const val CAMERA_PERMISSION_REQUEST_CODE = 101
        private const val MAX_IMAGE_DIM_PX = 1024
        private const val THEME_PREF_KEY = "theme_mode"
        private const val THEME_AUTO = "auto"
        private const val THEME_LIGHT = "light"
        private const val THEME_DARK = "dark"
        private const val PROFILE_AVATAR_FILENAME = "profile_avatar.jpg"
        private const val PROFILE_AVATAR_PATH_PREF = "profile_avatar_path"
        private const val AI_FOOD_FILENAME = "ai_food_capture.jpg"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedThemeModeBeforeInflate()
        super.onCreate(savedInstanceState)

        // 1. OSMdroid Configuration MUST run before inflating MapView / setContentView
        val prefs = getSharedPreferences("osmdroid", MODE_PRIVATE)
        val osmConfig = Configuration.getInstance()
        val uniqueUserAgent = "LokaRasaITS/1.0 (${packageName}; Android)"
        osmConfig.userAgentValue = uniqueUserAgent
        osmConfig.osmdroidBasePath = File(applicationContext.filesDir, "osmdroid")
        osmConfig.osmdroidTileCache = File(applicationContext.filesDir, "osmdroid/tiles_esri_v2")
        osmConfig.load(applicationContext, prefs)
        osmConfig.userAgentValue = uniqueUserAgent

        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottomNav)
        tabContainer = findViewById(R.id.tabContainer)

        // Inflate 5 tabs and attach once so MapView & tab states persist smoothly
        viewMap = layoutInflater.inflate(R.layout.tab_map, tabContainer, false)
        viewGps = layoutInflater.inflate(R.layout.tab_gps, tabContainer, false)
        viewCulinary = layoutInflater.inflate(R.layout.tab_culinary, tabContainer, false)
        viewAi = layoutInflater.inflate(R.layout.tab_ai, tabContainer, false)
        viewProfile = layoutInflater.inflate(R.layout.tab_profile, tabContainer, false)

        tabContainer.addView(viewMap)
        tabContainer.addView(viewGps)
        tabContainer.addView(viewCulinary)
        tabContainer.addView(viewAi)
        tabContainer.addView(viewProfile)

        bindMapTabViews()
        bindGpsTabViews()
        bindCulinaryTabViews()
        bindAiTabViews()
        bindProfileTab()
        applyWindowInsetsSafely()

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        // Sensor Cahaya: Mengatur Mode Terang / Gelap otomatis sesuai lux sekitar
        lightSensorHelper = LightSensorHelper(this) { lux, category ->
            updateLightSensorUi(lux, category, lightSensorHelper.isUsingFallback)
        }

        // Sensor Gerak: TYPE_ACCELEROMETER mendeteksi Diam / Sedang Berjalan
        motionProximityHelper = MotionProximitySensorHelper(
            context = this,
            onMotionChanged = { motion -> updateMotionUi(motion) },
            onProximityChanged = { _ -> }
        )

        isCameraHardwareAvailable = packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        updateCameraStatusUi()

        setupEsriMapView()

        // Populate curated real spots
        allCulinarySpots.addAll(CulinaryRepository.curatedSpots)

        // Setup RecyclerView
        rvCulinary.layoutManager = LinearLayoutManager(this)
        culinaryAdapter = CulinaryAdapter(
            allCulinarySpots.toList(),
            onDetailClick = { spot ->
                selectedSpot = spot
                updateAiContextCard()
                showDetailBottomSheet(spot)
            },
            onRouteClick = { spot ->
                selectedSpot = spot
                updateAiContextCard()
                bottomNav.selectedItemId = R.id.nav_map
                drawRouteToSpot(spot)
            }
        )
        rvCulinary.adapter = culinaryAdapter

        updateDistances(defaultItsLocation)
        userMarker = Marker(mapView).apply {
            position = GeoPoint(defaultItsLocation.latitude, defaultItsLocation.longitude)
            title = "Posisi Perkiraan (ITS)"
            icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_user_dot)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            mapView.overlays.add(this)
        }
        allCulinarySpots.firstOrNull()?.let { onSpotSelectedOnMap(it, animateCamera = false) }
        updateGpsStatusBadges(active = false)
        updateCulinarySummary()
        updateAiContextCard()
        updateProfileSummary()
        checkLocationPermission()

        // Default tab: Map
        switchTab(viewMap)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_map -> {
                    switchTab(viewMap)
                    true
                }
                R.id.nav_gps -> {
                    switchTab(viewGps)
                    true
                }
                R.id.nav_culinary -> {
                    switchTab(viewCulinary)
                    true
                }
                R.id.nav_ai -> {
                    updateAiContextCard()
                    switchTab(viewAi)
                    true
                }
                R.id.nav_profile -> {
                    updateProfileSummary()
                    switchTab(viewProfile)
                    true
                }
                else -> false
            }
        }

        setupListeners()
    }

    private fun setupEsriMapView() {
        val esriTileSource = object : OnlineTileSourceBase(
            "EsriWorldStreetMap",
            0,
            19,
            256,
            ".png",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
            "Esri World Street Map"
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                return "${baseUrl[0]}$z/$y/$x"
            }
        }
        mapView.setTileSource(esriTileSource)
        mapView.setUseDataConnection(true)
        mapView.setMultiTouchControls(true)
        mapView.setTilesScaledToDpi(true)
        mapView.isHorizontalMapRepetitionEnabled = true
        mapView.isVerticalMapRepetitionEnabled = false
        mapView.tileProvider.clearTileCache()
        mapView.post {
            mapView.controller.setZoom(16.0)
            mapView.controller.setCenter(GeoPoint(defaultItsLocation.latitude, defaultItsLocation.longitude))
            mapView.invalidate()
        }
    }

    private fun applySavedThemeModeBeforeInflate() {
        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        val mode = when (prefs.getString(THEME_PREF_KEY, THEME_AUTO)) {
            THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode && prefs.getString(THEME_PREF_KEY, THEME_AUTO) != THEME_AUTO) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }

    private fun applyWindowInsetsSafely() {
        val density = resources.displayMetrics.density
        val baseSidePad = (12 * density).toInt()
        val baseTopPad = (12 * density).toInt()

        val gpsHeader = viewGps.findViewById<View>(R.id.layoutGpsHeader)
        val culinaryHeader = viewCulinary.findViewById<View>(R.id.layoutCulinaryHeader)
        val profileHeader = viewProfile.findViewById<View>(R.id.layoutProfileHeader)

        ViewCompat.setOnApplyWindowInsetsListener(tabContainer) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            layoutMapBadges.setPadding(
                baseSidePad,
                bars.top + baseTopPad,
                baseSidePad,
                0
            )
            gpsHeader.setPadding(
                (18 * density).toInt(),
                bars.top + (18 * density).toInt(),
                (18 * density).toInt(),
                (38 * density).toInt()
            )
            culinaryHeader.setPadding(
                (18 * density).toInt(),
                bars.top + (18 * density).toInt(),
                (18 * density).toInt(),
                (18 * density).toInt()
            )
            layoutAiHeader.setPadding(
                (18 * density).toInt(),
                bars.top + (16 * density).toInt(),
                (18 * density).toInt(),
                (28 * density).toInt()
            )
            profileHeader.setPadding(
                (18 * density).toInt(),
                bars.top + (18 * density).toInt(),
                (18 * density).toInt(),
                (38 * density).toInt()
            )

            insets
        }
    }

    private fun bindMapTabViews() {
        mapView = viewMap.findViewById(R.id.mapView)
        layoutMapBadges = viewMap.findViewById(R.id.layoutMapBadges)
        etMapSearch = viewMap.findViewById(R.id.etMapSearch)
        tvGpsStatus = viewMap.findViewById(R.id.tvGpsStatus)
        tvMapLightStatus = viewMap.findViewById(R.id.tvMapLightStatus)
        btnClearRoute = viewMap.findViewById(R.id.btnClearRoute)
        btnFetchOsmMap = viewMap.findViewById(R.id.btnFetchOsmMap)
        fabCenter = viewMap.findViewById(R.id.fabCenter)
        cardMapInfo = viewMap.findViewById(R.id.cardMapInfo)
        tvMapInfoTitle = viewMap.findViewById(R.id.tvMapInfoTitle)
        tvMapInfoMeta = viewMap.findViewById(R.id.tvMapInfoMeta)
        tvMapInfoWalkTime = viewMap.findViewById(R.id.tvMapInfoWalkTime)
        tvMapInfoPrice = viewMap.findViewById(R.id.tvMapInfoPrice)
        tvMapInfoRouteDetail = viewMap.findViewById(R.id.tvMapInfoRouteDetail)
        btnMapInfoDetail = viewMap.findViewById(R.id.btnMapInfoDetail)
        btnMapInfoRoute = viewMap.findViewById(R.id.btnMapInfoRoute)
        btnMapInfoClose = viewMap.findViewById(R.id.btnMapInfoClose)
    }

    private fun bindGpsTabViews() {
        tvGpsTabStatus = viewGps.findViewById(R.id.tvGpsTabStatus)
        tvGpsTrackingDetail = viewGps.findViewById(R.id.tvGpsTrackingDetail)
        etLatitude = viewGps.findViewById(R.id.etLatitude)
        etLongitude = viewGps.findViewById(R.id.etLongitude)
        btnCopyCoordinates = viewGps.findViewById(R.id.btnCopyCoordinates)
        btnCenterFromGps = viewGps.findViewById(R.id.btnCenterFromGps)
        etMinTime = viewGps.findViewById(R.id.etMinTime)
        etMinDistance = viewGps.findViewById(R.id.etMinDistance)
        btnStart = viewGps.findViewById(R.id.btnStart)
        btnStop = viewGps.findViewById(R.id.btnStop)
        btnTutup = viewGps.findViewById(R.id.btnTutup)
        tvLightStatus = viewGps.findViewById(R.id.tvLightStatus)
        tvLightCategoryBadge = viewGps.findViewById(R.id.tvLightCategoryBadge)
        tvLightFallbackNote = viewGps.findViewById(R.id.tvLightFallbackNote)
        tvMotionBadge = viewGps.findViewById(R.id.tvMotionBadge)
        tvMotionStatus = viewGps.findViewById(R.id.tvMotionStatus)
        tvMotionFallbackNote = viewGps.findViewById(R.id.tvMotionFallbackNote)
    }

    private fun bindCulinaryTabViews() {
        tvCulinarySummary = viewCulinary.findViewById(R.id.tvCulinarySummary)
        chipFilterAll = viewCulinary.findViewById(R.id.chipFilterAll)
        chipFilterKantin = viewCulinary.findViewById(R.id.chipFilterKantin)
        chipFilterCoffee = viewCulinary.findViewById(R.id.chipFilterCoffee)
        chipFilterBudget = viewCulinary.findViewById(R.id.chipFilterBudget)
        btnFetchOsmCulinary = viewCulinary.findViewById(R.id.btnFetchOsmCulinary)
        progressCulinary = viewCulinary.findViewById(R.id.progressCulinary)
        rvCulinary = viewCulinary.findViewById(R.id.rvCulinary)
    }

    private fun bindAiTabViews() {
        layoutAiHeader = viewAi.findViewById(R.id.layoutAiHeader)
        tvAiContextGps = viewAi.findViewById(R.id.tvAiContextGps)
        tvAiContextMotion = viewAi.findViewById(R.id.tvAiContextMotion)
        tvAiContextNearest = viewAi.findViewById(R.id.tvAiContextNearest)
        tvAiContextCamera = viewAi.findViewById(R.id.tvAiContextCamera)
        tvAiContextSelected = viewAi.findViewById(R.id.tvAiContextSelected)
        chipPromptBudget = viewAi.findViewById(R.id.chipPromptBudget)
        chipPromptMenu = viewAi.findViewById(R.id.chipPromptMenu)
        chipPromptCafe = viewAi.findViewById(R.id.chipPromptCafe)
        chipPromptPhoto = viewAi.findViewById(R.id.chipPromptPhoto)
        tvAiUserBubble = viewAi.findViewById(R.id.tvAiUserBubble)
        etUserPrompt = viewAi.findViewById(R.id.etUserPrompt)
        btnPickImage = viewAi.findViewById(R.id.btnPickImage)
        btnSendAi = viewAi.findViewById(R.id.btnSendAi)
        layoutImagePreview = viewAi.findViewById(R.id.layoutImagePreview)
        ivSelectedPhoto = viewAi.findViewById(R.id.ivSelectedPhoto)
        tvImageStatus = viewAi.findViewById(R.id.tvImageStatus)
        btnRemoveImage = viewAi.findViewById(R.id.btnRemoveImage)
        progressAi = viewAi.findViewById(R.id.progressAi)
        tvAiResponse = viewAi.findViewById(R.id.tvAiResponse)
        layoutAiSpotActions = viewAi.findViewById(R.id.layoutAiSpotActions)
        tvAiRecSpotName = viewAi.findViewById(R.id.tvAiRecSpotName)
        tvAiRecSpotMeta = viewAi.findViewById(R.id.tvAiRecSpotMeta)
        btnAiRecRoute = viewAi.findViewById(R.id.btnAiRecRoute)

        if (!GeminiAssistantService.isApiKeyConfigured()) {
            tvAiResponse.text =
                "API Key Gemini belum diatur di local.properties (GEMINI_API_KEY). Tambahkan kunci terlebih dahulu untuk mencoba fitur Loka Rasa AI."
        }
    }

    private fun bindProfileTab() {
        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        ivProfileAvatar = viewProfile.findViewById(R.id.ivProfileAvatar)
        chipThemeAuto = viewProfile.findViewById(R.id.chipThemeAuto)
        chipThemeLight = viewProfile.findViewById(R.id.chipThemeLight)
        chipThemeDark = viewProfile.findViewById(R.id.chipThemeDark)

        loadSavedProfileAvatar()

        viewProfile.findViewById<TextView>(R.id.tvProfileName).text = prefs.getString("name", "Pengguna")
        viewProfile.findViewById<TextView>(R.id.tvProfileStatus).text =
            if (prefs.getBoolean("guest", true)) "Akun Tamu" else "Mahasiswa"

        val currentThemeMode = prefs.getString(THEME_PREF_KEY, THEME_AUTO)
        when (currentThemeMode) {
            THEME_LIGHT -> chipThemeLight.isChecked = true
            THEME_DARK -> chipThemeDark.isChecked = true
            else -> chipThemeAuto.isChecked = true
        }

        chipThemeAuto.setOnClickListener { setThemePreference(THEME_AUTO) }
        chipThemeLight.setOnClickListener { setThemePreference(THEME_LIGHT) }
        chipThemeDark.setOnClickListener { setThemePreference(THEME_DARK) }

        val takeProfilePhotoAction = { launchCameraWithPermission(CameraPurpose.PROFILE_AVATAR) }
        viewProfile.findViewById<View>(R.id.layoutProfileAvatar).setOnClickListener { takeProfilePhotoAction() }
        viewProfile.findViewById<View>(R.id.btnChangeProfilePhoto).setOnClickListener { takeProfilePhotoAction() }
        viewProfile.findViewById<View>(R.id.btnProfilePhotoAction).setOnClickListener { takeProfilePhotoAction() }

        viewProfile.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            val input = EditText(this).apply { setText(prefs.getString("name", "")); hint = "Nama pengguna" }
            MaterialAlertDialogBuilder(this).setTitle("Edit Profil").setView(input)
                .setNegativeButton("Batal", null).setPositiveButton("Simpan") { _, _ ->
                    val name = input.text.toString().trim().ifBlank { "Pengguna" }
                    prefs.edit().putString("name", name).apply()
                    viewProfile.findViewById<TextView>(R.id.tvProfileName).text = name
                }.show()
        }
        viewProfile.findViewById<View>(R.id.btnChangeAccount).setOnClickListener { returnToLogin(reset = false) }
        viewProfile.findViewById<View>(R.id.btnLogout).setOnClickListener { returnToLogin(reset = true) }
        viewProfile.findViewById<View>(R.id.btnExitApp).setOnClickListener { showExitConfirmationDialog() }
        updateProfileSummary()
    }

    private fun setThemePreference(modeKey: String) {
        getSharedPreferences("lokarasa_session", MODE_PRIVATE)
            .edit()
            .putString(THEME_PREF_KEY, modeKey)
            .apply()

        when (modeKey) {
            THEME_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            THEME_DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> {
                val target = if (lightSensorHelper.shouldUseDarkMode) {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }
                AppCompatDelegate.setDefaultNightMode(target)
            }
        }
        updateProfileSummary()
    }

    private fun loadSavedProfileAvatar() {
        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        val savedPath = prefs.getString(PROFILE_AVATAR_PATH_PREF, null)
        val avatarFile = if (!savedPath.isNullOrBlank()) {
            File(savedPath)
        } else {
            File(filesDir, PROFILE_AVATAR_FILENAME)
        }
        if (avatarFile.exists()) {
            val bitmap = decodeBitmapWithExif(avatarFile)
            if (bitmap != null) {
                ivProfileAvatar.setPadding(0, 0, 0, 0)
                ivProfileAvatar.setImageBitmap(bitmap)
            }
        }
    }

    private fun saveAndDisplayProfileAvatar(bitmap: Bitmap) {
        val scaled = scaleBitmapIfNeeded(bitmap)
        try {
            val avatarFile = File(filesDir, PROFILE_AVATAR_FILENAME)
            FileOutputStream(avatarFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            getSharedPreferences("lokarasa_session", MODE_PRIVATE)
                .edit()
                .putString(PROFILE_AVATAR_PATH_PREF, avatarFile.absolutePath)
                .apply()
            ivProfileAvatar.setPadding(0, 0, 0, 0)
            ivProfileAvatar.setImageBitmap(scaled)
            Toast.makeText(this, "Foto profil berhasil disimpan.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan foto profil: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupListeners() {
        btnStart.setOnClickListener { startGpsTracking() }
        btnStop.setOnClickListener { stopGpsTracking() }
        btnTutup.setOnClickListener { showExitConfirmationDialog() }
        btnCopyCoordinates.setOnClickListener { copyCurrentCoordinates() }
        btnCenterFromGps.setOnClickListener { centerMapFromGpsTab() }
        btnClearRoute.setOnClickListener { clearCurrentRoute() }

        val mapSearchAction = {
            val query = etMapSearch.text.toString().trim()
            if (query.isNotEmpty()) {
                val match = allCulinarySpots.firstOrNull {
                    it.name.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true) ||
                        it.menuList.any { m -> m.name.contains(query, ignoreCase = true) }
                }
                if (match != null) {
                    onSpotSelectedOnMap(match)
                } else {
                    val loc = lastLocation ?: defaultItsLocation
                    fetchRealtimeOsmSpots(loc.latitude, loc.longitude)
                }
            } else {
                val loc = lastLocation ?: defaultItsLocation
                fetchRealtimeOsmSpots(loc.latitude, loc.longitude)
            }
        }
        btnFetchOsmMap.setOnClickListener { mapSearchAction() }
        etMapSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                mapSearchAction()
                true
            } else {
                false
            }
        }

        btnFetchOsmCulinary.setOnClickListener {
            val loc = lastLocation ?: defaultItsLocation
            fetchRealtimeOsmSpots(loc.latitude, loc.longitude)
        }

        chipFilterAll.setOnClickListener { applyCulinaryFilter("ALL") }
        chipFilterKantin.setOnClickListener { applyCulinaryFilter("KANTIN") }
        chipFilterCoffee.setOnClickListener { applyCulinaryFilter("COFFEE") }
        chipFilterBudget.setOnClickListener { applyCulinaryFilter("BUDGET") }

        fabCenter.setOnClickListener {
            val loc = lastLocation ?: defaultItsLocation
            mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
            mapView.controller.setZoom(16.5)
            Toast.makeText(this, "Memusatkan peta ke posisi GPS", Toast.LENGTH_SHORT).show()
        }

        btnMapInfoClose.setOnClickListener { cardMapInfo.visibility = View.GONE }
        btnMapInfoDetail.setOnClickListener { selectedSpot?.let { showDetailBottomSheet(it) } }
        btnMapInfoRoute.setOnClickListener { selectedSpot?.let { drawRouteToSpot(it) } }

        // AI Quick Prompt Chips
        chipPromptBudget.setOnClickListener {
            applyQuickPrompt("Saya cari makanan hemat di bawah Rp 20.000 yang dekat dari lokasi sekarang.")
        }
        chipPromptMenu.setOnClickListener {
            val targetName = selectedSpot?.name
            val prompt = if (targetName != null) {
                "Menu apa yang paling direkomendasikan di $targetName dan bagaimana rutenya dari posisi saya?"
            } else {
                "Sebutkan menu andalan terbaik dari tempat kuliner terdekat di sekitar saya."
            }
            applyQuickPrompt(prompt)
        }
        chipPromptCafe.setOnClickListener {
            applyQuickPrompt("Rekomendasikan kafe terdekat yang nyaman untuk nugas beserta menu andalannya.")
        }
        chipPromptPhoto.setOnClickListener {
            showImageSourceChooser()
        }

        btnPickImage.setOnClickListener { showImageSourceChooser() }
        btnRemoveImage.setOnClickListener {
            selectedImageBase64 = null
            ivSelectedPhoto.setImageDrawable(null)
            layoutImagePreview.visibility = View.GONE
            lastCameraStatusText = if (isCameraHardwareAvailable) {
                "Foto: Belum dilampirkan"
            } else {
                "Kamera tidak tersedia"
            }
            updateCameraStatusUi()
        }

        btnSendAi.setOnClickListener { sendAiQuery() }
        btnAiRecRoute.setOnClickListener {
            val target = selectedSpot ?: allCulinarySpots.firstOrNull() ?: return@setOnClickListener
            bottomNav.selectedItemId = R.id.nav_map
            drawRouteToSpot(target)
        }
    }

    private fun applyCulinaryFilter(tag: String) {
        currentFilterTag = tag
        val filtered = when (tag) {
            "KANTIN" -> allCulinarySpots.filter {
                it.category.contains("Kantin", ignoreCase = true) ||
                    it.name.contains("Kantin", ignoreCase = true) ||
                    it.name.contains("Warteg", ignoreCase = true)
            }
            "COFFEE" -> allCulinarySpots.filter {
                it.category.contains("Kopi", ignoreCase = true) ||
                    it.category.contains("Kafe", ignoreCase = true) ||
                    it.category.contains("Kopitiam", ignoreCase = true) ||
                    it.category.contains("Nongkrong", ignoreCase = true)
            }
            "BUDGET" -> allCulinarySpots.filter {
                it.priceRange.contains("10k") ||
                    it.priceRange.contains("12k") ||
                    it.priceRange.contains("13k")
            }
            else -> allCulinarySpots.toList()
        }
        culinaryAdapter.submitList(filtered)
        tvCulinarySummary.text =
            "Menampilkan ${filtered.size} tempat makan sekitar ITS Surabaya, diurutkan dari terdekat."
    }

    private fun applyQuickPrompt(prompt: String) {
        etUserPrompt.setText(prompt)
        etUserPrompt.setSelection(prompt.length)
        if (!isAiRequestRunning) {
            sendAiQuery()
        }
    }

    private fun showImageSourceChooser() {
        val options = arrayOf("Ambil Foto dengan Kamera", "Pilih dari Galeri")
        MaterialAlertDialogBuilder(this)
            .setTitle("Lampirkan Foto Makanan")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchCameraWithPermission(CameraPurpose.AI_FOOD)
                    1 -> imagePickerLauncher.launch("image/*")
                }
            }
            .show()
    }

    private fun launchCameraWithPermission(purpose: CameraPurpose) {
        pendingCameraPurpose = purpose
        if (!isCameraHardwareAvailable) {
            Toast.makeText(this, "Perangkat ini tidak memiliki sensor kamera.", Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST_CODE
            )
            return
        }
        startCameraCapture()
    }

    private fun startCameraCapture() {
        try {
            val targetName = if (pendingCameraPurpose == CameraPurpose.PROFILE_AVATAR) {
                PROFILE_AVATAR_FILENAME
            } else {
                AI_FOOD_FILENAME
            }
            val outputFile = File(filesDir, targetName)
            pendingCameraFile = outputFile
            val photoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                outputFile
            )
            cameraCaptureLauncher.launch(photoUri)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka kamera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun decodeBitmapWithExif(file: File): Bitmap? {
        val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        return try {
            val exif = ExifInterface(file.absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                raw
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            }
        } catch (_: Exception) {
            raw
        }
    }

    private fun handleSelectedImageUri(uri: Uri) {
        try {
            val rawBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            if (decoded != null) {
                encodeAndShowPreview(decoded, "Foto galeri siap dianalisis AI.")
                lastCameraStatusText = "Foto galeri terlampir"
                updateCameraStatusUi()
            } else {
                Toast.makeText(this, "Format gambar tidak didukung.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal memuat foto: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleCapturedFoodBitmap(bitmap: Bitmap) {
        val scaled = scaleBitmapIfNeeded(bitmap)
        try {
            val foodFile = File(filesDir, AI_FOOD_FILENAME)
            FileOutputStream(foodFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
        } catch (_: Exception) {
        }
        encodeAndShowPreview(scaled, "Foto kamera siap dianalisis AI.")
        lastCameraStatusText = "Foto kamera terlampir (${scaled.width}x${scaled.height})"
        updateCameraStatusUi()
    }

    private fun encodeAndShowPreview(bitmap: Bitmap, statusLabel: String) {
        val scaled = scaleBitmapIfNeeded(bitmap)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        selectedImageBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

        ivSelectedPhoto.setImageBitmap(scaled)
        tvImageStatus.text = statusLabel
        layoutImagePreview.visibility = View.VISIBLE
    }

    private fun scaleBitmapIfNeeded(source: Bitmap): Bitmap {
        val maxDim = max(source.width, source.height)
        if (maxDim <= MAX_IMAGE_DIM_PX) return source
        val scale = MAX_IMAGE_DIM_PX.toFloat() / maxDim.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun sendAiQuery() {
        if (isAiRequestRunning) return

        val prompt = etUserPrompt.text.toString().trim()
        if (prompt.isEmpty() && selectedImageBase64 == null) {
            Toast.makeText(this, "Masukkan pertanyaan atau lampirkan foto makanan terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }

        val effectivePrompt = prompt.ifEmpty {
            "Analisis foto makanan/menu/suasana ini dan hubungkan dengan rekomendasi kuliner terdekat dari lokasi saya."
        }

        tvAiUserBubble.text = effectivePrompt
        tvAiUserBubble.visibility = View.VISIBLE
        etUserPrompt.setText("")

        isAiRequestRunning = true
        btnSendAi.isEnabled = false
        progressAi.visibility = View.VISIBLE
        layoutAiSpotActions.visibility = View.GONE
        tvAiResponse.text = "Menganalisis posisi GPS, status gerak, dan data kuliner sekitar..."

        val currentLoc = lastLocation ?: defaultItsLocation

        lifecycleScope.launch {
            val motion = motionProximityHelper.currentMotion
            val motionSummary = String.format(
                Locale.US,
                "%s (delta %.2f m/s², X=%.2f Y=%.2f Z=%.2f%s)",
                motion.statusLabel,
                motion.linearDelta,
                motion.x,
                motion.y,
                motion.z,
                if (motion.isFallback) ", fallback" else ""
            )

            val result = GeminiAssistantService.askGemini(
                lat = currentLoc.latitude,
                lon = currentLoc.longitude,
                isGpsActive = isGpsTrackingActive,
                hasGpsFix = lastLocation != null,
                motionSummary = motionSummary,
                cameraSummary = lastCameraStatusText,
                spots = allCulinarySpots,
                selectedSpot = selectedSpot,
                userPrompt = effectivePrompt,
                imageBase64 = selectedImageBase64
            )

            isAiRequestRunning = false
            btnSendAi.isEnabled = true
            progressAi.visibility = View.GONE
            if (result.isSuccess) {
                tvAiResponse.text = formatMarkdownBold(result.responseText)
                val recommended = selectedSpot ?: allCulinarySpots.firstOrNull()
                if (recommended != null) {
                    val distLabel = if (recommended.distanceMeters >= 0f) "${recommended.distanceMeters.toInt()} m" else "-"
                    tvAiRecSpotName.text = recommended.name
                    tvAiRecSpotMeta.text = "$distLabel • ${recommended.priceRange}"
                    layoutAiSpotActions.visibility = View.VISIBLE
                }
            } else {
                tvAiResponse.text = result.responseText
            }
        }
    }

    private fun formatMarkdownBold(raw: String): CharSequence {
        val builder = SpannableStringBuilder()
        var index = 0
        while (index < raw.length) {
            val start = raw.indexOf("**", index)
            if (start == -1) {
                builder.append(raw.substring(index))
                break
            }
            val end = raw.indexOf("**", start + 2)
            if (end == -1) {
                builder.append(raw.substring(index))
                break
            }
            builder.append(raw.substring(index, start))
            val boldStart = builder.length
            builder.append(raw.substring(start + 2, end))
            builder.setSpan(
                StyleSpan(Typeface.BOLD),
                boldStart,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            index = end + 2
        }
        return builder
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        lightSensorHelper.register()
        motionProximityHelper.register()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
        lightSensorHelper.unregister()
        motionProximityHelper.unregister()
    }

    private fun switchTab(targetView: View) {
        viewMap.visibility = if (targetView === viewMap) View.VISIBLE else View.GONE
        viewGps.visibility = if (targetView === viewGps) View.VISIBLE else View.GONE
        viewCulinary.visibility = if (targetView === viewCulinary) View.VISIBLE else View.GONE
        viewAi.visibility = if (targetView === viewAi) View.VISIBLE else View.GONE
        viewProfile.visibility = if (targetView === viewProfile) View.VISIBLE else View.GONE
    }

    private fun updateCameraStatusUi() {
        if (!::tvAiContextCamera.isInitialized) return
        tvAiContextCamera.text = lastCameraStatusText
        updateProfileSummary()
    }

    private fun updateLightSensorUi(lux: Float, category: String, isFallback: Boolean) {
        val luxFormatted = String.format(Locale.getDefault(), "%.1f lux", lux)
        val suffix = if (isFallback) " (Fallback)" else ""

        tvLightStatus.text = "$luxFormatted • $category$suffix"
        tvLightCategoryBadge.text = if (lux < 80f) "Mode Gelap" else "Mode Terang"
        tvLightFallbackNote.visibility = if (isFallback) View.VISIBLE else View.GONE

        tvMapLightStatus.text = "Cahaya: ${lux.toInt()} lux"
        updateProfileSummary()

        // Automatic Light / Dark Mode adaptation with hysteresis & debounce
        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        if (prefs.getString(THEME_PREF_KEY, THEME_AUTO) == THEME_AUTO) {
            val now = System.currentTimeMillis()
            val currentNightMode = AppCompatDelegate.getDefaultNightMode()
            val desiredMode = when {
                lux < 60f -> AppCompatDelegate.MODE_NIGHT_YES
                lux > 120f -> AppCompatDelegate.MODE_NIGHT_NO
                else -> currentNightMode
            }
            if (desiredMode != currentNightMode && (now - lastAutoThemeSwitchMs > 2500L)) {
                lastAutoThemeSwitchMs = now
                AppCompatDelegate.setDefaultNightMode(desiredMode)
            }
        }
    }

    private fun updateMotionUi(motion: MotionState) {
        tvMotionBadge.text = if (motion.isMoving) "Bergerak" else "Diam"
        tvMotionBadge.setBackgroundResource(
            if (motion.isMoving) R.drawable.bg_badge_accent else R.drawable.bg_badge_primary
        )
        tvMotionStatus.text = String.format(
            Locale.getDefault(),
            "%s • X: %.2f | Y: %.2f | Z: %.2f m/s²",
            motion.statusLabel,
            motion.x,
            motion.y,
            motion.z
        )
        tvMotionFallbackNote.visibility = if (motion.isFallback) View.VISIBLE else View.GONE
        updateAiContextCard()
        updateProfileSummary()
    }

    private fun updateGpsStatusBadges(active: Boolean) {
        if (active) {
            val hasFix = lastLocation != null
            tvGpsStatus.text = if (hasFix) "GPS: Aktif" else "GPS: Menunggu..."
            tvGpsStatus.setBackgroundResource(R.drawable.bg_badge_primary)
            tvGpsTabStatus.text = if (hasFix) "GPS Aktif" else "Menunggu Sinyal"
            tvGpsTabStatus.setBackgroundResource(R.drawable.bg_badge_primary)

            tvGpsTrackingDetail.text = if (hasFix) {
                val timeNote = lastGpsUpdateTime?.let { " • $it" } ?: ""
                "GPS Aktif$timeNote"
            } else {
                "Menunggu sinyal GPS..."
            }
        } else {
            tvGpsStatus.text = "GPS: Nonaktif"
            tvGpsStatus.setBackgroundResource(R.drawable.bg_badge_accent)
            tvGpsTabStatus.text = "GPS Dihentikan"
            tvGpsTabStatus.setBackgroundResource(R.drawable.bg_badge_accent)

            tvGpsTrackingDetail.text = if (lastLocation != null) {
                "GPS Dihentikan — Koordinat terakhir tersimpan"
            } else {
                "GPS Dihentikan — Tekan Start untuk melacak"
            }
        }
        updateAiContextCard()
        updateProfileSummary()
    }

    private fun updateProfileSummary() {
        if (!::viewProfile.isInitialized) return
        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        val themeLabel = when (prefs.getString(THEME_PREF_KEY, THEME_AUTO)) {
            THEME_LIGHT -> "Terang (Manual)"
            THEME_DARK -> "Gelap (Manual)"
            else -> "Otomatis (Sensor Cahaya)"
        }
        viewProfile.findViewById<TextView>(R.id.tvProfilePreferences).text =
            "Radius pencarian: 1.6 km\nMode perjalanan: Jalan kaki\nTema layar: $themeLabel"

        val gps = lastLocation?.let { String.format(Locale.US, "GPS: %.5f, %.5f", it.latitude, it.longitude) }
            ?: "GPS: belum tersedia"
        val cam = if (isCameraHardwareAvailable) "Sensor Kamera: siap ($lastCameraStatusText)" else "Sensor Kamera: tidak tersedia"
        val light = if (::lightSensorHelper.isInitialized) {
            "Sensor Cahaya: ${lightSensorHelper.currentLux.toInt()} lux (${lightSensorHelper.lightCategory})"
        } else {
            "Sensor Cahaya: memuat"
        }
        val motion = if (::motionProximityHelper.isInitialized) {
            "Sensor Gerak: ${motionProximityHelper.currentMotion.statusLabel}"
        } else {
            "Sensor Gerak: memuat"
        }
        viewProfile.findViewById<TextView>(R.id.tvProfileDevice).text =
            "$gps\n$cam\n$light\n$motion\nTempat kuliner tersedia: ${allCulinarySpots.size}"
    }

    private fun returnToLogin(reset: Boolean) {
        if (reset) getSharedPreferences("lokarasa_session", MODE_PRIVATE).edit().clear().apply()
        startActivity(Intent(this, WelcomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    private fun copyCurrentCoordinates() {
        val loc = lastLocation
        if (loc == null) {
            Toast.makeText(
                this,
                "Koordinat GPS belum tersedia. Tekan Start untuk mendapatkan posisi Anda.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val coordText = String.format(Locale.US, "%.6f, %.6f", loc.latitude, loc.longitude)
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Koordinat Loka Rasa", coordText))
        Toast.makeText(this, "Koordinat disalin: $coordText", Toast.LENGTH_SHORT).show()
    }

    private fun centerMapFromGpsTab() {
        val loc = lastLocation
        bottomNav.selectedItemId = R.id.nav_map
        if (loc != null) {
            val geoPoint = GeoPoint(loc.latitude, loc.longitude)
            mapView.controller.animateTo(geoPoint)
            mapView.controller.setZoom(17.0)
            Toast.makeText(this, "Peta dipusatkan ke posisi GPS Anda.", Toast.LENGTH_SHORT).show()
        } else {
            mapView.controller.animateTo(GeoPoint(defaultItsLocation.latitude, defaultItsLocation.longitude))
            mapView.controller.setZoom(16.0)
            Toast.makeText(
                this,
                "GPS belum terkunci; peta dipusatkan ke area Kampus ITS.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updateCulinarySummary() {
        applyCulinaryFilter(currentFilterTag)
    }

    private fun updateAiContextCard() {
        if (!::tvAiContextGps.isInitialized) return
        val loc = lastLocation
        tvAiContextGps.text = if (loc != null) {
            String.format(Locale.US, "Lokasi: %.4f, %.4f", loc.latitude, loc.longitude)
        } else {
            "Lokasi: Sekitar ITS"
        }

        val motion = motionProximityHelper.currentMotion
        tvAiContextMotion.text = "Gerak: ${motion.statusLabel}"
        tvAiContextCamera.text = lastCameraStatusText

        val nearest = allCulinarySpots.firstOrNull()
        tvAiContextNearest.text = if (nearest != null) {
            val distStr = if (nearest.distanceMeters >= 0f) "${nearest.distanceMeters.toInt()} m" else "-"
            "Terdekat: ${nearest.name} ($distStr)"
        } else {
            "Terdekat: Memuat..."
        }

        val sel = selectedSpot
        if (sel != null) {
            tvAiContextSelected.visibility = View.VISIBLE
            tvAiContextSelected.text = "Dipilih: ${sel.name} (${sel.category})"
        } else {
            tvAiContextSelected.visibility = View.GONE
        }
    }

    private fun refreshMapMarkers() {
        val markersToRemove = mapView.overlays.filterIsInstance<Marker>().filter { it != userMarker }
        mapView.overlays.removeAll(markersToRemove)

        for (spot in allCulinarySpots) {
            val isSelected = selectedSpot?.name == spot.name &&
                selectedSpot?.latitude == spot.latitude &&
                selectedSpot?.longitude == spot.longitude
            val pinDrawable = ContextCompat.getDrawable(
                this,
                if (isSelected) R.drawable.ic_pin_selected else R.drawable.ic_pin_kuliner
            )
            val marker = Marker(mapView).apply {
                position = GeoPoint(spot.latitude, spot.longitude)
                title = spot.name
                snippet = "${spot.category} • ${spot.priceRange}"
                icon = pinDrawable
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { clickedMarker, _ ->
                    clickedMarker.showInfoWindow()
                    onSpotSelectedOnMap(spot)
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    private fun onSpotSelectedOnMap(spot: CulinarySpot, animateCamera: Boolean = true) {
        selectedSpot = spot
        refreshMapMarkers()
        updateAiContextCard()

        val distMeters = if (spot.distanceMeters >= 0f) spot.distanceMeters else 0f
        val distLabel = if (distMeters < 1000f) {
            "${distMeters.toInt()} m"
        } else {
            String.format(Locale.getDefault(), "%.2f km", distMeters / 1000.0)
        }
        val walkMinutes = (distMeters / 75f).roundToInt().coerceAtLeast(1)

        tvMapInfoTitle.text = spot.name
        tvMapInfoMeta.text = "${spot.category} • ${spot.address}"
        tvMapInfoWalkTime.text = distLabel
        tvMapInfoRouteDetail.text = "$walkMinutes mnt jalan kaki"
        tvMapInfoPrice.text = spot.priceRange
        cardMapInfo.visibility = View.VISIBLE
        if (animateCamera) {
            mapView.controller.animateTo(GeoPoint(spot.latitude, spot.longitude))
        }
    }

    private fun fetchRealtimeOsmSpots(lat: Double, lon: Double) {
        progressCulinary.visibility = View.VISIBLE
        btnFetchOsmMap.isEnabled = false
        btnFetchOsmCulinary.isEnabled = false
        Toast.makeText(this, "Mencari tempat kuliner real-time dari Overpass API...", Toast.LENGTH_SHORT).show()

        NearbyPlaceService.fetchRealtimeSpots(lat, lon) { realtimeList, errorMsg ->
            mainHandler.post {
                progressCulinary.visibility = View.GONE
                btnFetchOsmMap.isEnabled = true
                btnFetchOsmCulinary.isEnabled = true

                if (realtimeList.isNotEmpty()) {
                    var addedCount = 0
                    for (rt in realtimeList) {
                        val isDuplicate = allCulinarySpots.any { existing ->
                            if (existing.name.equals(rt.name, ignoreCase = true)) {
                                true
                            } else {
                                val distResults = FloatArray(1)
                                Location.distanceBetween(
                                    existing.latitude,
                                    existing.longitude,
                                    rt.latitude,
                                    rt.longitude,
                                    distResults
                                )
                                distResults[0] < 25f && existing.name.contains(rt.name, ignoreCase = true)
                            }
                        }
                        if (!isDuplicate) {
                            allCulinarySpots.add(rt)
                            addedCount++
                        }
                    }
                    val currentLoc = lastLocation ?: defaultItsLocation
                    updateDistances(currentLoc)
                    refreshMapMarkers()
                    updateCulinarySummary()
                    updateAiContextCard()
                    updateProfileSummary()
                    Toast.makeText(
                        this,
                        "Berhasil memuat $addedCount tempat nyata baru dari OSM (total ${realtimeList.size} titik ditemukan).",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    val info = if (!errorMsg.isNullOrBlank()) {
                        "Gagal mengambil data OSM ($errorMsg). Menampilkan daftar kuliner nyata lokal."
                    } else {
                        "Tidak ada tempat kuliner OSM baru di sekitar radius ini."
                    }
                    Toast.makeText(this, info, Toast.LENGTH_LONG).show()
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

        val timeStr = etMinTime.text.toString().trim()
        val distStr = etMinDistance.text.toString().trim()
        val minTimeMs = timeStr.toLongOrNull()?.coerceAtLeast(500L) ?: 5000L
        val minDistanceM = distStr.toFloatOrNull()?.coerceAtLeast(0f) ?: 10f

        try {
            val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (gpsEnabled) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTimeMs, minDistanceM, this)
            }
            if (networkEnabled) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, minTimeMs, minDistanceM, this)
            }

            isGpsTrackingActive = true
            updateGpsStatusBadges(active = true)

            val cachedGps = if (gpsEnabled) locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null
            val cachedNet = if (networkEnabled) locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
            val initialFix = cachedGps ?: cachedNet
            if (initialFix != null) {
                onLocationChanged(initialFix)
            }

            Toast.makeText(this, "Tracking GPS aktif & berjalan...", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Security Exception: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopGpsTracking() {
        try {
            locationManager.removeUpdates(this)
            isGpsTrackingActive = false
            updateGpsStatusBadges(active = false)
            Toast.makeText(this, "Tracking GPS dihentikan", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onLocationChanged(location: Location) {
        lastLocation = location
        lastGpsUpdateTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val lat = location.latitude
        val lon = location.longitude

        etLatitude.setText(String.format(Locale.US, "%.6f", lat))
        etLongitude.setText(String.format(Locale.US, "%.6f", lon))

        val geoPoint = GeoPoint(lat, lon)
        mapView.controller.animateTo(geoPoint)

        if (userMarker == null) {
            userMarker = Marker(mapView).apply {
                title = "Posisi Saya"
                snippet = String.format(Locale.US, "Lat: %.6f, Lon: %.6f", lat, lon)
                icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_user_dot)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                mapView.overlays.add(this)
            }
        } else {
            userMarker?.title = "Posisi Saya"
            userMarker?.snippet = String.format(Locale.US, "Lat: %.6f, Lon: %.6f", lat, lon)
            userMarker?.icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_user_dot)
            userMarker?.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        }
        userMarker?.position = geoPoint
        mapView.invalidate()

        updateDistances(location)
        updateGpsStatusBadges(active = isGpsTrackingActive)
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
        applyCulinaryFilter(currentFilterTag)
        updateAiContextCard()
    }

    private fun drawRouteToSpot(spot: CulinarySpot) {
        selectedSpot = spot
        updateAiContextCard()
        val startLoc = lastLocation ?: defaultItsLocation
        Toast.makeText(this, "Menghitung rute jalan ke ${spot.name}...", Toast.LENGTH_SHORT).show()

        OsrmRoutingService.fetchRoute(
            startLat = startLoc.latitude,
            startLon = startLoc.longitude,
            endLat = spot.latitude,
            endLon = spot.longitude
        ) { routeInfo ->
            mainHandler.post {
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

        if (routeInfo.points.size >= 2) {
            try {
                val box = BoundingBox.fromGeoPoints(routeInfo.points)
                mapView.zoomToBoundingBox(box, true, 120)
            } catch (_: Exception) {
                mapView.controller.animateTo(GeoPoint(spot.latitude, spot.longitude))
            }
        }
        mapView.invalidate()

        btnClearRoute.visibility = View.VISIBLE

        val distKm = routeInfo.distanceMeters / 1000.0
        val durMin = (routeInfo.durationSeconds / 60.0).toInt().coerceAtLeast(1)

        val compactSteps = routeInfo.stepsSummary.replace("\n", " • ").trim()
        tvMapInfoTitle.text = spot.name
        tvMapInfoMeta.text = "${spot.category} • ${spot.address}"
        tvMapInfoWalkTime.text = String.format(Locale.getDefault(), "%.2f km", distKm)
        tvMapInfoRouteDetail.text = if (compactSteps.isNotEmpty()) "$durMin mnt • $compactSteps" else "$durMin mnt berkendara"
        tvMapInfoPrice.text = spot.priceRange
        cardMapInfo.visibility = View.VISIBLE

        showRouteSummaryDialog(spot, distKm, durMin, routeInfo.stepsSummary)
    }

    private fun showRouteSummaryDialog(spot: CulinarySpot, distKm: Double, durMin: Int, summarySteps: String) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_route_summary, null)

        val tvTitle: TextView = view.findViewById(R.id.tvRouteTitle)
        val tvInfo: TextView = view.findViewById(R.id.tvRouteInfo)
        val tvSteps: TextView = view.findViewById(R.id.tvRouteSteps)
        val btnGoogleMaps: Button = view.findViewById(R.id.btnGoogleMaps)
        val btnClose: Button = view.findViewById(R.id.btnClose)

        tvTitle.text = "Navigasi ke ${spot.name}"
        tvInfo.text = String.format(Locale.getDefault(), "Jarak: %.2f km  •  Estimasi: %d menit", distKm, durMin)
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
        cardMapInfo.visibility = View.GONE
        Toast.makeText(this, "Rute dibersihkan", Toast.LENGTH_SHORT).show()
    }

    private fun showDetailBottomSheet(spot: CulinarySpot) {
        selectedSpot = spot
        updateAiContextCard()

        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_culinary_detail, null)

        val tvName: TextView = view.findViewById(R.id.tvDetailName)
        val tvCategory: TextView = view.findViewById(R.id.tvDetailCategory)
        val tvDistance: TextView = view.findViewById(R.id.tvDetailDistance)
        val tvDesc: TextView = view.findViewById(R.id.tvDetailDesc)
        val tvAddress: TextView = view.findViewById(R.id.tvDetailAddress)
        val rvMenu: RecyclerView = view.findViewById(R.id.rvMenu)
        val btnRoute: Button = view.findViewById(R.id.btnDetailRoute)
        val btnAskAi: Button = view.findViewById(R.id.btnDetailAskAi)
        val btnClose: Button = view.findViewById(R.id.btnDetailClose)

        tvName.text = spot.name
        tvCategory.text = "${spot.category}  •  ${spot.priceRange}"
        tvDistance.text = if (spot.distanceMeters >= 0f) {
            val formattedDist = if (spot.distanceMeters < 1000f) {
                "${spot.distanceMeters.toInt()} m"
            } else {
                String.format(Locale.getDefault(), "%.2f km", spot.distanceMeters / 1000.0)
            }
            "Jarak dari posisi Anda: $formattedDist"
        } else {
            "Jarak dari posisi Anda: Menghitung..."
        }
        tvDesc.text = spot.description
        tvAddress.text = "Alamat: ${spot.address}"

        rvMenu.layoutManager = LinearLayoutManager(this)
        rvMenu.adapter = MenuAdapter(spot.menuList)

        btnRoute.setOnClickListener {
            dialog.dismiss()
            bottomNav.selectedItemId = R.id.nav_map
            drawRouteToSpot(spot)
        }

        btnAskAi.setOnClickListener {
            dialog.dismiss()
            selectedSpot = spot
            updateAiContextCard()
            bottomNav.selectedItemId = R.id.nav_ai
            val question = "Jelaskan rekomendasi menu terbaik di ${spot.name} dan saran rutenya dari posisi saya."
            etUserPrompt.setText(question)
            etUserPrompt.setSelection(question.length)
            if (!isAiRequestRunning) {
                sendAiQuery()
            }
        }

        btnClose.setOnClickListener { dialog.dismiss() }

        dialog.setContentView(view)
        dialog.show()
    }

    private fun showExitConfirmationDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Tutup Aplikasi Loka Rasa?")
            .setMessage("Pelacakan GPS (LocationManager) dan sensor perangkat akan dihentikan sebelum aplikasi ditutup.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, Tutup") { _, _ ->
                stopGpsTracking()
                lightSensorHelper.unregister()
                motionProximityHelper.unregister()
                finishAffinity()
            }
            .show()
    }

    override fun onProviderEnabled(provider: String) {
        updateGpsStatusBadges(active = isGpsTrackingActive)
        Toast.makeText(this, "Provider GPS diaktifkan: $provider", Toast.LENGTH_SHORT).show()
    }

    override fun onProviderDisabled(provider: String) {
        updateGpsStatusBadges(active = isGpsTrackingActive)
        Toast.makeText(this, "Provider GPS dinonaktifkan: $provider", Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        super.onStatusChanged(provider, status, extras)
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
        } else if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCameraCapture()
            } else {
                Toast.makeText(this, "Izin kamera ditolak. Anda tetap bisa memilih foto dari galeri.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
