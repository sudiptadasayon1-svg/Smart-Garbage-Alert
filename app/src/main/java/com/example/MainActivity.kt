package com.example

import android.app.Application
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Complaint
import com.example.ui.theme.*
import com.example.viewmodel.ComplaintViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ComplaintViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppHost(viewModel = viewModel)
            }
        }
    }
}

// ----------------------------------------------------
// SIMULATED STATIC PRESETS
// ----------------------------------------------------
data class SimLocation(val name: String, val lat: Double, val lng: Double)
val SIM_LOCATIONS = listOf(
    SimLocation("741 Maple Ave, Greenwood District", 37.7812, -122.4156),
    SimLocation("256 Oak Lane, University Block", 37.7765, -122.4210),
    SimLocation("Civic Fountain Side, Grand Plaza", 37.7794, -122.4178),
    SimLocation("Industrial Zone, Berth Road 3", 37.7901, -122.4089),
    SimLocation("Sunrise Beach Recreation Pier", 37.7681, -122.4412),
    SimLocation("91 Downtown Shopping Plaza", 37.7749, -122.4194)
)

data class WastePhotoPreset(val key: String, val title: String, val emoji: String, val primaryColor: Color)
val WASTE_PHOTO_PRESETS = listOf(
    WastePhotoPreset("sim_overflowing", "Overfilled Bin", "🗑️", Color(0xFFF1C40F)),
    WastePhotoPreset("sim_hazardous", "Chemical Leak", "☣️", Color(0xFFE74C3C)),
    WastePhotoPreset("sim_plastic", "Plastic Litter", "🥤", Color(0xFF3498DB)),
    WastePhotoPreset("sim_litter", "Bulky Dump", "📦", Color(0xFF95A5A6)),
    WastePhotoPreset("sim_organic", "Food Waste", "🍎", Color(0xFF2ECC71))
)

// ----------------------------------------------------
// MAIN CONTROL HOST WITH THEMATIC TABS
// ----------------------------------------------------
@Composable
fun MainAppHost(viewModel: ComplaintViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val complaints by viewModel.complaints.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (currentUser == null) {
        AuthScreen(viewModel = viewModel)
    } else {
        var currentTab by remember { mutableStateOf("home") } // "home", "report", "map", "officer"
        var isAuthorityMode by remember { mutableStateOf(false) }
        var selectedComplaintForDetails by remember { mutableStateOf<Complaint?>(null) }

        // Prefills from Map Coordinate Drops
        var prefilledLat by remember { mutableStateOf<Double?>(null) }
        var prefilledLng by remember { mutableStateOf<Double?>(null) }
        var prefilledAddress by remember { mutableStateOf<String?>(null) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.dp, GeoBorderLight),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NavigationBarItem(
                            selected = currentTab == "home",
                            onClick = { currentTab = "home" },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = currentTab == "report",
                            onClick = {
                                prefilledLat = null
                                prefilledLng = null
                                prefilledAddress = null
                                currentTab = "report"
                            },
                            icon = { Icon(Icons.Default.AddAPhoto, contentDescription = "Report") },
                            label = { Text("Report", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_report")
                        )
                        NavigationBarItem(
                            selected = currentTab == "map",
                            onClick = { currentTab = "map" },
                            icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
                            label = { Text("Radar Map", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_map")
                        )
                        NavigationBarItem(
                            selected = currentTab == "officer",
                            onClick = { currentTab = "officer" },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Officer") },
                            label = { Text("Officer Mode", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("nav_officer")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(GeoBackgroundLight)
            ) {
                // Outer transition for tab sheets
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tab_fade"
                ) { tab ->
                    when (tab) {
                        "home" -> HomeScreen(
                            complaints = complaints,
                            userPoints = currentUser?.points ?: 0,
                            userName = currentUser?.name ?: "Citizen",
                            userEmail = currentUser?.email ?: "",
                            onReportShortcutClicked = {
                                prefilledLat = null
                                prefilledLng = null
                                prefilledAddress = null
                                currentTab = "report"
                            },
                            onComplaintSelected = { selectedComplaintForDetails = it }
                        )
                        "report" -> ReportFormScreen(
                            viewModel = viewModel,
                            prefilledLat = prefilledLat,
                            prefilledLng = prefilledLng,
                            prefilledAddress = prefilledAddress,
                            onSuccess = {
                                Toast.makeText(context, "Complaint filed! +10 Points awarded!", Toast.LENGTH_LONG).show()
                                currentTab = "home"
                            }
                        )
                        "map" -> SimulatedRadarMapScreen(
                            complaints = complaints,
                            onReportAtCoords = { lat, lng, addr ->
                                prefilledLat = lat
                                prefilledLng = lng
                                prefilledAddress = addr
                                currentTab = "report"
                            },
                            onComplaintSelected = { selectedComplaintForDetails = it }
                        )
                        "officer" -> OfficerConsoleScreen(
                            complaints = complaints,
                            viewModel = viewModel,
                            onComplaintSelected = { selectedComplaintForDetails = it }
                        )
                    }
                }

                // Global details alert modal
                selectedComplaintForDetails?.let { original ->
                    // Resolve live data since status might update in officer mode
                    val live = complaints.find { it.id == original.id } ?: original
                    ComplaintDetailsDialog(
                        complaint = live,
                        isAuthorityMode = (currentTab == "officer"),
                        onStatusUpdated = { status, comment ->
                            viewModel.updateComplaintStatus(live.id, status, comment)
                            Toast.makeText(context, "Municipal ticket marked as $status", Toast.LENGTH_SHORT).show()
                        },
                        onDelete = {
                            viewModel.deleteComplaint(live)
                            selectedComplaintForDetails = null
                            Toast.makeText(context, "Ticket cleared from records.", Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { selectedComplaintForDetails = null }
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 1: LOGIN & SIGN UP VIEW
// ----------------------------------------------------
@Composable
fun AuthScreen(viewModel: ComplaintViewModel) {
    var isSignUp by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Fields
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GeoBackgroundLight)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant Geometric Accent Header
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(GeoPrimaryContainerLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CleanHands,
                    contentDescription = "App Icon Logo",
                    tint = GeoPrimaryLight,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "City Sanitary Radar",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = GeoPrimaryLight
            )

            Text(
                text = if (isSignUp) "Register to report city waste concerns" else "Log in to track municipal sanitary tickets",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = GeoSecondaryTextLight,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            if (isSignUp) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Complete Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Citizen Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (isSignUp) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Access Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_pass_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading) {
                CircularProgressIndicator(color = GeoPrimaryLight)
            } else {
                Button(
                    onClick = {
                        isLoading = true
                        if (isSignUp) {
                            viewModel.signUp(name, email, phone, password) { success, msg ->
                                isLoading = false
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        } else {
                            viewModel.login(email, password) { success, msg ->
                                isLoading = false
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auth_action_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GeoPrimaryLight)
                ) {
                    Text(
                        text = if (isSignUp) "Create Clean-City Account" else "Authenticate Securely",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = { isSignUp = !isSignUp },
                    modifier = Modifier.testTag("auth_toggle")
                ) {
                    Text(
                        text = if (isSignUp) "Already registered? Sign In Instead" else "Need an account? Sign Up As Citizen",
                        fontSize = 12.sp,
                        color = GeoPrimaryLight,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 2: MAIN HOME CONSOLE
// ----------------------------------------------------
@Composable
fun HomeScreen(
    complaints: List<Complaint>,
    userPoints: Int,
    userName: String,
    userEmail: String,
    onReportShortcutClicked: () -> Unit,
    onComplaintSelected: (Complaint) -> Unit
) {
    val pending = complaints.count { it.status == "Pending" }
    val progress = complaints.count { it.status == "In Progress" }
    val solved = complaints.count { it.status == "Solved" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Geometric Ribbon Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(22.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome Back,",
                            fontSize = 12.sp,
                            color = GeoSecondaryTextLight
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = userName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoPrimaryLight
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Municipal Registry Connected",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }

                    // Gamification Circle Badge
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(GeoSecondaryContainerLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$userPoints",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = GeoOnSecondaryContainerLight
                            )
                            Text(
                                text = "Pts",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GeoOnSecondaryContainerLight
                            )
                        }
                    }
                }
            }
        }

        // Action Quick Report Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onReportShortcutClicked() }
                    .clip(RoundedCornerShape(22.dp))
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(22.dp)),
                colors = CardDefaults.cardColors(containerColor = GeoPrimaryContainerLight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GeoPrimaryLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "camera",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Report Waste Incident",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoOnPrimaryContainerLight
                        )
                        Text(
                            text = "Select preset waste photo & auto-GPS tag",
                            fontSize = 11.sp,
                            color = GeoOnPrimaryContainerLight.copy(alpha = 0.8f)
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ArrowForwardIos,
                        contentDescription = "Forward arrow",
                        modifier = Modifier.size(16.dp),
                        tint = GeoOnPrimaryContainerLight
                    )
                }
            }
        }

        // Live Municipal Analytics Metrics Dashboard
        item {
            Column {
                Text(
                    text = "City Sanitary Metrics Overview",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(title = "Open Hubs", count = "$pending", color = StatusPending, bg = StatusPendingBg, modifier = Modifier.weight(1f))
                    MetricBox(title = "In Cleaning", count = "$progress", color = StatusInProgress, bg = StatusInProgressBg, modifier = Modifier.weight(1f))
                    MetricBox(title = "Completed", count = "$solved", color = Color(0xFF1E88E5), bg = StatusSolvedBg, modifier = Modifier.weight(1f))
                }
            }
        }

        // List of Active Reports
        item {
            Text(
                text = "Citizens Active Sanitary Tickets",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        val activeList = complaints.filter { it.citizenEmail == userEmail }
        if (activeList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(16.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "isolated folder icon",
                            tint = Color.LightGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No tickets reported yet. Click above to file your first report to gain Points!",
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = GeoSecondaryTextLight
                        )
                    }
                }
            }
        } else {
            items(activeList) { ticket ->
                TicketItemCard(ticket = ticket, onSelect = { onComplaintSelected(ticket) })
            }
        }

        // Extra empty cell spacer to maintain layout
        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun MetricBox(title: String, count: String, color: Color, bg: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = count, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Text(text = title, fontSize = 10.sp, color = GeoSecondaryTextLight, fontWeight = FontWeight.Bold)
        }
    }
}

// ----------------------------------------------------
// SCREEN 3: REPORT SUBMISSION CONSOLE
// ----------------------------------------------------
@Composable
fun ReportFormScreen(
    viewModel: ComplaintViewModel,
    prefilledLat: Double?,
    prefilledLng: Double?,
    prefilledAddress: String?,
    onSuccess: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WASTE_PHOTO_PRESETS.first().title) }
    var selectedPresetIndex by remember { mutableStateOf(0) }
    var severity by remember { mutableStateOf("Medium") }

    // Geolocation Setup
    var currentAddress by remember { mutableStateOf(prefilledAddress ?: SIM_LOCATIONS.first().name) }
    var currentLat by remember { mutableStateOf(prefilledLat ?: SIM_LOCATIONS.first().lat) }
    var currentLng by remember { mutableStateOf(prefilledLng ?: SIM_LOCATIONS.first().lng) }
    var isDetectingLocation by remember { mutableStateOf(false) }

    // Sim Camera
    var isSnappingPhoto by remember { mutableStateOf(false) }
    var capturedPhotoKey by remember { mutableStateOf(WASTE_PHOTO_PRESETS.first().key) }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GeoBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "File Sanitary Violation Ticket",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = GeoPrimaryLight,
                modifier = Modifier.padding(top = 12.dp)
            )

            // Step 1: Simulator Camera capture block
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. Simulated Camera Capture",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFEEEEEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSnappingPhoto) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = GeoPrimaryLight)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Engaging virtual digital matrix sensors...", fontSize = 11.sp, color = Color.Gray)
                            }
                        } else {
                            val preset = WASTE_PHOTO_PRESETS[selectedPresetIndex]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(preset.emoji, fontSize = 48.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Preset Photo Captured: ${preset.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = preset.primaryColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WASTE_PHOTO_PRESETS.forEachIndexed { index, preset ->
                            val isChosen = selectedPresetIndex == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        BorderStroke(
                                            width = if (isChosen) 2.dp else 1.dp,
                                            color = if (isChosen) GeoPrimaryLight else GeoBorderLight
                                        ),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .background(if (isChosen) GeoPrimaryContainerLight else Color.White)
                                    .clickable {
                                        coroutineScope.launch {
                                            isSnappingPhoto = true
                                            delay(800)
                                            selectedPresetIndex = index
                                            selectedCategory = preset.title
                                            capturedPhotoKey = preset.key
                                            isSnappingPhoto = false
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(preset.emoji, fontSize = 20.sp)
                                    Text(preset.title.substringBefore(" "), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Information form
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Complaint Specification",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Incident Summary Title (e.g. Overfilled commercial trash)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_title_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Detailed sanitation description with landmarks") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("report_desc_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Severity Selector pills
                    Text(
                        text = "Assessed Threat/Urgency Severity",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Low", "Medium", "High", "Critical").forEach { level ->
                            val isSel = severity == level
                            val pillBg = if (isSel) GeoPrimaryLight else GeoBackgroundLight
                            val pillColor = if (isSel) Color.White else GeoSecondaryTextLight
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pillBg)
                                    .clickable { severity = level }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = level, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = pillColor)
                            }
                        }
                    }
                }
            }

            // Step 3: Location Dropdown Auto Detect
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "3. Auto-location GIS Detection",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Current Municipal Address tag:", fontSize = 10.sp, color = Color.Gray)
                            Text(text = currentAddress, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            Text(text = "Lat: ${currentLat} | Lng: ${currentLng}", fontSize = 10.sp, color = Color.Blue)
                        }

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isDetectingLocation = true
                                    delay(1000)
                                    val randomLoc = SIM_LOCATIONS.random()
                                    currentAddress = randomLoc.name
                                    currentLat = randomLoc.lat
                                    currentLng = randomLoc.lng
                                    isDetectingLocation = false
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GeoSecondaryLight)
                        ) {
                            if (isDetectingLocation) {
                                SizedBox(size = 14.dp) { CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White) }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MyLocation, contentDescription = "compass", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("GPS Lookup", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Drop down options to simulated coordinate presets:", fontSize = 10.sp, color = Color.Gray)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SIM_LOCATIONS.forEach { landmark ->
                            val matches = currentAddress == landmark.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (matches) GeoSecondaryContainerLight else GeoBackgroundLight)
                                    .clickable {
                                        currentAddress = landmark.name
                                        currentLat = landmark.lat
                                        currentLng = landmark.lng
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = landmark.name.substringBefore(","),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (matches) GeoOnSecondaryContainerLight else Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }

            // Primary submission trigger
            Button(
                onClick = {
                    if (title.isBlank() || description.isBlank()) {
                        Toast.makeText(context, "Please supply both title and issue descriptions.", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.reportComplaint(
                            title = title,
                            description = description,
                            category = selectedCategory,
                            severity = severity,
                            citizenName = "Alex Rivers",
                            contactNo = "+1 (555) 0124",
                            address = currentAddress,
                            latitude = currentLat,
                            longitude = currentLng,
                            photoUrl = capturedPhotoKey,
                            onSuccess = onSuccess
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(bottom = 12.dp)
                    .testTag("report_submit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GeoPrimaryLight)
            ) {
                Text(text = "Transmit Sanitary Report Ticket", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun SizedBox(size: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(size)) { content() }
}

// ----------------------------------------------------
// SCREEN 4: INTERACTIVE GEOMETRIC RADAR MAP CANVAS
// ----------------------------------------------------
@Composable
fun SimulatedRadarMapScreen(
    complaints: List<Complaint>,
    onReportAtCoords: (Double, Double, String) -> Unit,
    onComplaintSelected: (Complaint) -> Unit
) {
    var selectedOnMap by remember { mutableStateOf<Complaint?>(null) }
    var mockStatusFilter by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "City Sanitary Radar Map",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GeoPrimaryLight
                )
                Text(
                    text = "Pure geometric mapping of complaints & hot areas.",
                    fontSize = 11.sp,
                    color = GeoSecondaryTextLight
                )
            }

            // Radar Map Legend trigger
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Red)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Incidents", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Pending", "In Progress", "Solved").forEach { filter ->
                val active = mockStatusFilter == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) GeoPrimaryLight else Color.White)
                        .border(
                            BorderStroke(1.dp, if (active) GeoPrimaryLight else GeoBorderLight),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { mockStatusFilter = filter }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else GeoSecondaryTextLight
                    )
                }
            }
        }

        // Real Interactive Custom Vector Drawing Map Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(20.dp))
                .background(Color(0xFFE5F1FC)) // Fresh City blue layout canvas base color
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height

                // Draw secondary forest/park vector polygons
                drawRoundRect(
                    color = Color(0xFFD4EDDA),
                    topLeft = Offset(width * 0.1f, height * 0.15f),
                    size = androidx.compose.ui.geometry.Size(width * 0.4f, height * 0.2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
                )

                drawCircle(
                    color = Color(0xFFAFD6F5),
                    radius = width * 0.16f,
                    center = Offset(width * 0.75f, height * 0.7f)
                )

                // Draw solid geometric municipal arterial highway grids
                drawLine(Color.White, start = Offset(0f, height * 0.5f), end = Offset(width, height * 0.5f), strokeWidth = 24f)
                drawLine(Color.White, start = Offset(width * 0.5f, 0f), end = Offset(width * 0.5f, height), strokeWidth = 24f)

                // Draw dashed grid markers
                drawLine(GeoBorderLight, start = Offset(0f, height * 0.5f), end = Offset(width, height * 0.5f), strokeWidth = 2f)
                drawLine(GeoBorderLight, start = Offset(width * 0.5f, 0f), end = Offset(width * 0.5f, height), strokeWidth = 2f)
            }

            // Scatter complaints as plotted interactive icon markers over our Canvas blueprint layout
            val filteredList = complaints.filter { mockStatusFilter == "All" || it.status == mockStatusFilter }
            filteredList.forEachIndexed { i, complaint ->
                // Map coordinates using static scaling multipliers
                val xMul = when (i % 6) {
                    0 -> 0.15f
                    1 -> 0.45f
                    2 -> 0.72f
                    3 -> 0.22f
                    4 -> 0.82f
                    else -> 0.55f
                }
                val yMul = when (i % 6) {
                    0 -> 0.25f
                    1 -> 0.35f
                    2 -> 0.65f
                    3 -> 0.78f
                    4 -> 0.18f
                    else -> 0.52f
                }

                val pinColor = when (complaint.status) {
                    "Pending" -> SeverityHigh
                    "In Progress" -> StatusInProgress
                    "Solved" -> Color(0xFF2ECC71)
                    else -> Color.Gray
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    IconButton(
                        onClick = { selectedOnMap = complaint },
                        modifier = Modifier
                            .offset(
                                x = (xMul * 300).dp,
                                y = (yMul * 400).dp
                            )
                            .size(32.dp)
                            .testTag("radar_marker_${complaint.id}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Active GPS Incident Pin",
                                tint = pinColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Bottom overlay pop-up card for clicked pin
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedOnMap != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                selectedOnMap?.let { landmark ->
                    val liveLandmark = complaints.find { it.id == landmark.id } ?: landmark
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(16.dp))
                            .clickable { onComplaintSelected(liveLandmark) },
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini Status Identifier
                            val presetMatched = WASTE_PHOTO_PRESETS.find { it.key == liveLandmark.photoUrl }
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GeoTertiaryContainerLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(presetMatched?.emoji ?: "🗑️", fontSize = 28.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = liveLandmark.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = liveLandmark.address,
                                    fontSize = 11.sp,
                                    color = GeoSecondaryTextLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when (liveLandmark.status) {
                                                "Pending" -> StatusPendingBg
                                                "In Progress" -> StatusInProgressBg
                                                else -> StatusSolvedBg
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Status: ${liveLandmark.status}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (liveLandmark.status) {
                                            "Pending" -> StatusPending
                                            "In Progress" -> StatusInProgress
                                            else -> Color(0xFF27AE60)
                                        }
                                    )
                                }
                            }

                            IconButton(
                                onClick = { selectedOnMap = null },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(GeoBackgroundLight, CircleShape)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "dismiss", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Tap city preset coordinates shortcut trigger
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Press to initiate report matching preset coordinate grid spot:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SIM_LOCATIONS.take(3).forEach { spot ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(GeoPrimaryContainerLight)
                                .clickable { onReportAtCoords(spot.lat, spot.lng, spot.name) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = spot.name.split(",")[0],
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GeoOnPrimaryContainerLight,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// SCREEN 5: OFFICER ADMINISTRATIVE CONTROL CONSOLE
// ----------------------------------------------------
@Composable
fun OfficerConsoleScreen(
    complaints: List<Complaint>,
    viewModel: ComplaintViewModel,
    onComplaintSelected: (Complaint) -> Unit
) {
    var searchField by remember { mutableStateOf("") }
    var officerStatusFilter by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Warning Admin Badge Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFFAEB))
                .border(BorderStroke(1.dp, Color(0xFFFEEFC3)), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Security, contentDescription = "Shield", tint = Color(0xFFD97706))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "City Sanitary Authority Console",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF92400E)
            )
        }

        OutlinedTextField(
            value = searchField,
            onValueChange = { searchField = it },
            placeholder = { Text("Filter tickets by citizen name, address...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "glass") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("officer_search_bar"),
            shape = RoundedCornerShape(10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Pending", "In Progress", "Solved").forEach { stat ->
                val active = officerStatusFilter == stat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) GeoPrimaryLight else Color.White)
                        .clickable { officerStatusFilter = stat }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stat,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else GeoSecondaryTextLight
                    )
                }
            }
        }

        // Action reports list
        val filtered = complaints.filter {
            (officerStatusFilter == "All" || it.status == officerStatusFilter) &&
                    (searchField.isBlank() || it.title.contains(searchField, ignoreCase = true) || it.address.contains(searchField, ignoreCase = true) || it.citizenName.contains(searchField, ignoreCase = true))
        }

        Text(
            text = "Active Dispatch Operations (${filtered.size})",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No municipal tickets matches search filter grid parameters.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered) { item ->
                    TicketItemCard(ticket = item, onSelect = { onComplaintSelected(item) })
                }
            }
        }
    }
}

// ----------------------------------------------------
// SHARED DRY: INCIDENT LIST ITEM CARD COMPOSABLE
// ----------------------------------------------------
@Composable
fun TicketItemCard(ticket: Complaint, onSelect: () -> Unit) {
    val photoPreset = WASTE_PHOTO_PRESETS.find { it.key == ticket.photoUrl }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .clip(RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, GeoBorderLight), RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GeoTertiaryContainerLight),
                contentAlignment = Alignment.Center
            ) {
                Text(photoPreset?.emoji ?: "🗑️", fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when (ticket.severity) {
                                    "Critical" -> SeverityCritical.copy(alpha = 0.15f)
                                    "High" -> SeverityHigh.copy(alpha = 0.15f)
                                    else -> SeverityMedium.copy(alpha = 0.15f)
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ticket.severity,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (ticket.severity) {
                                "Critical" -> SeverityCritical
                                "High" -> SeverityHigh
                                else -> SeverityMedium
                            }
                        )
                    }

                    Text(
                        text = "ID #${ticket.id}",
                        fontSize = 10.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = ticket.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = ticket.address,
                    fontSize = 11.sp,
                    color = GeoSecondaryTextLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when (ticket.status) {
                                    "Pending" -> StatusPending
                                    "In Progress" -> StatusInProgress
                                    else -> Color(0xFF2ECC71)
                                }
                            )
                    )
                    Text(
                        text = ticket.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoSecondaryTextLight
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// DETAIL MODAL & MUNICIPAL DISPATCH COMMENT FORM
// ----------------------------------------------------
@Composable
fun ComplaintDetailsDialog(
    complaint: Complaint,
    isAuthorityMode: Boolean,
    onStatusUpdated: (String, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var adminComment by remember { mutableStateOf(complaint.statusComment) }
    var updatedStatus by remember { mutableStateOf(complaint.status) }
    val presetPic = WASTE_PHOTO_PRESETS.find { it.key == complaint.photoUrl }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        confirmButton = {},
        dismissButton = {},
        shape = RoundedCornerShape(24.dp),
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Headline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Municipal Ticket Info", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GeoPrimaryLight)
                    IconButton(onClick = { onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "close")
                    }
                }

                // Geometric presets snapshot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GeoPrimaryContainerLight),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(presetPic?.emoji ?: "🗑️", fontSize = 42.sp)
                        Text(complaint.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GeoOnPrimaryContainerLight)
                    }
                }

                // Specs
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailLine(label = "Category Type", value = complaint.category)
                    DetailLine(label = "Location Address", value = complaint.address)
                    DetailLine(label = "Danger Urgency", value = complaint.severity)
                    DetailLine(label = "Reporting Citizen", value = complaint.citizenName)
                    DetailLine(label = "Citizen Contact", value = complaint.contactNo)
                }

                HorizontalDivider(color = GeoBorderLight)

                Text(
                    text = "Description Details:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
                Text(
                    text = complaint.description,
                    fontSize = 12.sp,
                    color = Color.Black
                )

                HorizontalDivider(color = GeoBorderLight)

                // High fidelity milestone timeline of reported concern status
                Text(
                    text = "Real-Time Verification Milestone Timeline",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimelineNode(isPassed = true, label = "Complaint Lodged", sub = "Automatically registered in Room Local SQLite db.")
                    TimelineNode(
                        isPassed = (complaint.status == "In Progress" || complaint.status == "Solved"),
                        label = "Assigned Cleanup Dispatcher",
                        sub = "City administration accepted operational responsibility."
                    )
                    TimelineNode(
                        isPassed = (complaint.status == "Solved"),
                        label = "Resolved & Verified Clean",
                        sub = "Citizen's report verified. +30 Points fully funded!"
                    )
                }

                if (complaint.statusComment.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(GeoBackgroundLight)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Official Verification Note:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GeoPrimaryLight)
                            Text(complaint.statusComment, fontSize = 11.sp, color = Color.DarkGray)
                        }
                    }
                }

                // If administrative authority mode is active, allow state transitions
                if (isAuthorityMode) {
                    HorizontalDivider(color = GeoBorderLight)
                    Text(text = "Modify Operational Dispatch State", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Pending", "In Progress", "Solved").forEach { st ->
                            val sActive = updatedStatus == st
                            val cardBg = if (sActive) GeoPrimaryLight else GeoBackgroundLight
                            val textC = if (sActive) Color.White else GeoSecondaryTextLight
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cardBg)
                                    .clickable { updatedStatus = st }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(st, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textC)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = adminComment,
                        onValueChange = { adminComment = it },
                        placeholder = { Text("Write sanitation comment (e.g., Street sweeper truck dispatched)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_comment_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            onStatusUpdated(updatedStatus, adminComment)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("admin_confirm_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GeoPrimaryLight)
                    ) {
                        Text("Update Incident Record State", fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    TextButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_delete_button"),
                        colors = ButtonDefaults.textButtonColors(contentColor = SeverityCritical)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = "rubbish bin icon", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Purge Complaint From Database", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = Color.Gray)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

@Composable
fun TimelineNode(isPassed: Boolean, label: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .size(12.dp)
                .clip(CircleShape)
                .background(if (isPassed) Color(0xFF2ECC71) else Color.LightGray)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isPassed) Color.Black else Color.Gray)
            Text(text = sub, fontSize = 9.sp, color = Color.Gray)
        }
    }
}
