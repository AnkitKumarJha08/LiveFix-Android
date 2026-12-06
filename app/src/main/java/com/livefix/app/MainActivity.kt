package com.crowdpulse.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crowdpulse.app.model.CrowdReportResponse
import com.crowdpulse.app.model.VenueForecast
import com.crowdpulse.app.model.VenueLocationOut
import com.crowdpulse.app.viewmodel.CrowdPulseViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    background = Color(0xFF0B1120),
                    surface = Color(0xFF1E293B)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CrowdPulseAppRoot()
                }
            }
        }
    }
}

@Composable
fun CrowdPulseAppRoot(vm: CrowdPulseViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    if (!state.isAuthenticated) {
        AuthScreen(vm)
    } else {
        MainScaffold(vm)
    }
}

@Composable
fun AuthScreen(vm: CrowdPulseViewModel) {
    val state by vm.uiState.collectAsState()
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("USER") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Sensors, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(10.dp))
        Text("CrowdPulse", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Live Crowd & Waiting-Time Intelligence", fontSize = 13.sp, color = Color(0xFF94A3B8))
        Spacer(Modifier.height(24.dp))

        if (isRegister) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegister) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = role == "USER", onClick = { role = "USER" }, label = { Text("Student / Citizen") })
                FilterChip(selected = role == "ADMIN", onClick = { role = "ADMIN" }, label = { Text("Venue Admin") })
            }
        }

        state.authError?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Color(0xFFEF4444), fontSize = 12.sp)
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { if (isRegister) vm.register(name, email, password, role) else vm.login(email, password) },
            enabled = !state.authLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (isRegister) "Create Account" else "Sign In", fontWeight = FontWeight.Bold)
        }

        TextButton(onClick = { isRegister = !isRegister }) {
            Text(if (isRegister) "Already registered? Sign In" else "Need an account? Register")
        }

        OutlinedButton(
            onClick = { vm.enterGuestBrowseMode() },
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text("Explore Live Venues (Read-Only)")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(vm: CrowdPulseViewModel) {
    val state by vm.uiState.collectAsState()
    val isLive by vm.isSocketConnected.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var reportingVenue by remember { mutableStateOf<VenueLocationOut?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isAdmin = state.user?.role.equals("ADMIN", ignoreCase = true)

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("CrowdPulse", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isLive) Color(0xFF10B981) else Color(0xFFF59E0B))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.isOfflineFallback -> "Offline Cache Mode"
                                    isLive -> "Live Sync • ${state.user?.name ?: "Viewer"}"
                                    else -> "Connecting..."
                                },
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refreshVenues() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = { vm.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.ViewList, contentDescription = null) },
                    label = { Text("Live Feed") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                    label = { Text("Crowd Map") }
                )
                if (isAdmin) {
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                        label = { Text("Admin") }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> LiveFeedTab(
                    vm = vm,
                    onVenueClick = { vm.openVenueIntelligence(it) },
                    onReportClick = { reportingVenue = it }
                )
                1 -> CrowdMapTab(
                    venues = state.venues,
                    onVenueClick = { vm.openVenueIntelligence(it) }
                )
                2 -> AdminManageTab(vm = vm)
            }
        }
    }

    state.selectedVenue?.let { venue ->
        VenueIntelligenceSheet(
            venue = venue,
            alternatives = state.alternatives,
            reports = state.recentReports,
            forecast = state.forecast,
            onDismiss = { vm.closeVenueIntelligence() },
            onSelectAlternative = { vm.openVenueIntelligence(it) },
            onReportNow = {
                vm.closeVenueIntelligence()
                reportingVenue = venue
            }
        )
    }

    reportingVenue?.let { venue ->
        SubmitReportDialog(
            venue = venue,
            onDismiss = { reportingVenue = null },
            onSubmit = { level, queue, wait, comment ->
                vm.submitCrowdReport(venue.id, level, queue, wait, comment)
                reportingVenue = null
            }
        )
    }
}

@Composable
fun LiveFeedTab(
    vm: CrowdPulseViewModel,
    onVenueClick: (VenueLocationOut) -> Unit,
    onReportClick: (VenueLocationOut) -> Unit
) {
    val state by vm.uiState.collectAsState()
    val categories = listOf("All", "Canteen", "Library", "Hospital", "Mall", "Govt Office")

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = state.selectedCategory.equals(cat, ignoreCase = true),
                    onClick = { vm.refreshVenues(cat) },
                    label = { Text(cat) }
                )
            }
        }

        if (state.isLoading && state.venues.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.venues, key = { it.id }) { venue ->
                    VenueCard(
                        venue = venue,
                        onClick = { onVenueClick(venue) },
                        onReportClick = { onReportClick(venue) }
                    )
                }
            }
        }
    }
}

@Composable
fun VenueCard(
    venue: VenueLocationOut,
    onClick: () -> Unit,
    onReportClick: () -> Unit
) {
    val badgeColor = when {
        venue.crowdScore < 35.0 -> Color(0xFF10B981)
        venue.crowdScore < 65.0 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(venue.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "${venue.category} • ${venue.distanceKm} km • ${venue.lastUpdated}",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
                Surface(color = badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = "${venue.severityLabel} (${venue.crowdScore.toInt()}%)",
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (venue.crowdScore.toFloat() / 100f).coerceIn(0f, 1f) },
                color = badgeColor,
                trackColor = Color(0xFF334155),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("~${venue.estimatedWaitMins} min wait (${venue.activeCounters} counters)", fontSize = 12.sp)
                }
                FilledTonalButton(onClick = onReportClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Text("Check In", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CrowdMapTab(venues: List<VenueLocationOut>, onVenueClick: (VenueLocationOut) -> Unit) {
    val startPos = venues.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(23.0775, 76.8513)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startPos, 15f)
    }

    GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = cameraState) {
        venues.forEach { v ->
            val pos = LatLng(v.latitude, v.longitude)
            val color = when {
                v.crowdScore < 35.0 -> Color(0xFF10B981)
                v.crowdScore < 65.0 -> Color(0xFFF59E0B)
                else -> Color(0xFFEF4444)
            }
            Circle(
                center = pos,
                radius = 50.0 + v.crowdScore,
                fillColor = color.copy(alpha = 0.25f),
                strokeColor = color,
                strokeWidth = 3f
            )
            Marker(
                state = MarkerState(position = pos),
                title = v.name,
                snippet = "Wait: ${v.estimatedWaitMins}m • Score: ${v.crowdScore.toInt()}%",
                onInfoWindowClick = { onVenueClick(v) }
            )
        }
    }
}

@Composable
fun AdminManageTab(vm: CrowdPulseViewModel) {
    val state by vm.uiState.collectAsState()
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Canteen") }
    var address by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("23.0775") }
    var lng by remember { mutableStateOf("76.8513") }
    var counters by remember { mutableStateOf("3") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text("Add Monitored Venue", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Venue Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Canteen, Library, Hospital...)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = lat, onValueChange = { lat = it }, label = { Text("Lat") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = lng, onValueChange = { lng = it }, label = { Text("Lng") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = counters, onValueChange = { counters = it }, label = { Text("Counters") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val parsedLat = lat.toDoubleOrNull() ?: return@Button
                    val parsedLng = lng.toDoubleOrNull() ?: return@Button
                    val parsedCounters = counters.toIntOrNull() ?: 2
                    vm.createLocationAdmin(name, category, address, parsedLat, parsedLng, parsedCounters)
                    name = ""
                    address = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create Venue")
            }
        }

        item {
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text("Existing Venues (${state.venues.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        items(state.venues, key = { it.id }) { venue ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(venue.name, fontWeight = FontWeight.SemiBold)
                        Text("${venue.category} • ${venue.address}", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }
                    IconButton(onClick = { vm.deleteLocationAdmin(venue.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueIntelligenceSheet(
    venue: VenueLocationOut,
    alternatives: List<VenueLocationOut>,
    reports: List<CrowdReportResponse>,
    forecast: VenueForecast?,
    onDismiss: () -> Unit,
    onSelectAlternative: (VenueLocationOut) -> Unit,
    onReportNow: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(venue.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(venue.address, fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }
                    Button(onClick = onReportNow) { Text("Report") }
                }
            }

            forecast?.let { fc ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("6-Hour Predictive Intelligence", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "Best time to visit: ${fc.bestTimeToVisit} (~${fc.expectedMinWaitMins} min wait)",
                                color = Color(0xFF10B981),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().height(95.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                fc.hourlyForecast.forEach { slot ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${slot.predictedWaitMins}m", fontSize = 10.sp)
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height((slot.predictedScore.toFloat().coerceIn(10f, 100f) * 0.6f).dp)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(Color(0xFF38BDF8))
                                        )
                                        Text(slot.hourLabel, fontSize = 10.sp, color = Color(0xFF94A3B8))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (alternatives.isNotEmpty()) {
                item {
                    Text("Less Crowded Alternatives Nearby", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                items(alternatives) { alt ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectAlternative(alt) }
                    ) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(alt.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("${alt.distanceKm} km away", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            }
                            Text("~${alt.estimatedWaitMins} min", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (reports.isNotEmpty()) {
                item { Text("Recent Crowd Check-Ins", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                items(reports) { rep ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("${rep.userName} • Queue: ${rep.queueLength} ppl • ${rep.createdAt}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        rep.comment?.let { Text(it, fontSize = 12.sp, color = Color(0xFF94A3B8)) }
                    }
                }
            }
        }
    }
}

@Composable
fun SubmitReportDialog(
    venue: VenueLocationOut,
    onDismiss: () -> Unit,
    onSubmit: (Int, Int, Int?, String?) -> Unit
) {
    var level by remember { mutableIntStateOf(2) }
    var queue by remember { mutableFloatStateOf(8f) }
    var wait by remember { mutableFloatStateOf(10f) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Crowd: ${venue.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "Low", 2 to "Mod", 3 to "High", 4 to "Full").forEach { (lvl, label) ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(label) })
                    }
                }
                Text("Queue Length: ${queue.toInt()} people")
                Slider(value = queue, onValueChange = { queue = it }, valueRange = 0f..60f)
                Text("Observed Wait: ${wait.toInt()} mins")
                Slider(value = wait, onValueChange = { wait = it }, valueRange = 0f..60f)
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Quick note (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(level, queue.toInt(), wait.toInt(), comment) }) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}