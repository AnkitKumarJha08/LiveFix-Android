package com.livefix.app.ui.theme

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.livefix.app.model.Issue
import com.livefix.app.network.RetrofitClient
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    userEmail: String,
    userRole: String,
    onReportClick: () -> Unit
) {
    var issues by remember { mutableStateOf<List<Issue>>(emptyList()) }
    var filterMineOnly by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadIssues() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                issues = RetrofitClient.api.getIssues()
            } catch (e: Exception) {
                errorMessage = "Server unreachable: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { loadIssues() }

    DisposableEffect(Unit) {
        val ws = RetrofitClient.connectWebSocket { loadIssues() }
        onDispose { ws.close(1000, "Screen closed") }
    }

    val displayedIssues = if (filterMineOnly) {
        issues.filter { it.citizen_email.equals(userEmail, ignoreCase = true) }
    } else {
        issues
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("LiveFix Civic Feed", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Role: ${userRole.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { loadIssues() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onReportClick,
                icon = { Icon(Icons.Default.AddAPhoto, contentDescription = null) },
                text = { Text("Report Issue") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // Filter Toggle Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                FilterChip(
                    selected = !filterMineOnly,
                    onClick = { filterMineOnly = false },
                    label = { Text("All City Issues (${issues.size})") }
                )
                FilterChip(
                    selected = filterMineOnly,
                    onClick = { filterMineOnly = true },
                    label = { Text("My Reports") }
                )
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { loadIssues() }) { Text("Retry") }
                    }
                }
                displayedIssues.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No civic issues found. Tap 'Report Issue' to submit one!")
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        itemsIndexed(displayedIssues, key = { _, item -> item.id }) { index, issue ->
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(300, delayMillis = index * 40)) +
                                        slideInVertically(tween(300)) { it / 4 }
                            ) {
                                IssueCard(issue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IssueCard(issue: Issue) {
    val progressTarget = when (issue.status.uppercase()) {
        "PENDING" -> 0.25f
        "ASSIGNED" -> 0.50f
        "IN_PROGRESS" -> 0.75f
        "RESOLVED" -> 1.0f
        else -> 0.25f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "progressAnim"
    )

    val badgeColor by animateColorAsState(
        targetValue = when (issue.status.uppercase()) {
            "RESOLVED" -> Color(0xFF10B981)
            "IN_PROGRESS" -> Color(0xFFF59E0B)
            "ASSIGNED" -> Color(0xFF3B82F6)
            else -> Color(0xFF64748B)
        },
        label = "badgeColorAnim"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(issue.category, fontWeight = FontWeight.SemiBold) }
                )
                Surface(
                    color = badgeColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = issue.status,
                        color = badgeColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "#${issue.id} • ${issue.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (issue.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = issue.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }

            // Animated Work Progress Bar
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Work Progress", style = MaterialTheme.typography.labelSmall)
                Text("${(animatedProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = badgeColor,
            )

            if (!issue.worker_name.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "👷 Assigned Worker: ${issue.worker_name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!issue.work_notes.isNullOrBlank()) {
                Text(
                    text = "📝 Worker Note: ${issue.work_notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
            }

            // Before & After Photos
            if (!issue.image_url.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Reported Photo:", style = MaterialTheme.typography.labelSmall)
                AsyncImage(
                    model = RetrofitClient.BASE_URL.trimEnd('/') + issue.image_url,
                    contentDescription = "Before Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            if (!issue.resolved_image_url.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("✅ Resolution Proof Photo:", style = MaterialTheme.typography.labelSmall, color = Color(0xFF10B981))
                AsyncImage(
                    model = RetrofitClient.BASE_URL.trimEnd('/') + issue.resolved_image_url,
                    contentDescription = "Resolved Proof Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "📍 %.5f, %.5f".format(issue.latitude, issue.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}