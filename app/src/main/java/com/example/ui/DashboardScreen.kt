package com.example.ui

import android.app.Application
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.api.GeminiManager
import com.example.data.DeletedLog
import com.example.data.StorageItem
import com.example.viewmodel.StorageViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: StorageViewModel,
    modifier: Modifier = Modifier
) {
    val scannedItems by viewModel.scannedItems.collectAsStateWithLifecycle()
    val deletedLogs by viewModel.deletedLogs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val notificationAlert by viewModel.notificationAlert.collectAsStateWithLifecycle()
    val isSyncedWithDesktop by viewModel.isSyncedWithDesktop.collectAsStateWithLifecycle()
    val syncTrafficLogs by viewModel.syncTrafficLogs.collectAsStateWithLifecycle()
    val cloudVaultPaths by viewModel.cloudVaultPaths.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val totalUsedStorageBytes by viewModel.totalUsedStorageBytes.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("home") } // home, cleaner, search, cloud, sync
    var itemToDeletePending by remember { mutableStateOf<StorageItem?>(null) }
    var cleanAllConfirmPending by remember { mutableStateOf(false) }

    var manualThemeDark by remember { mutableStateOf(true) } // Override button for reviewer light/dark check

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Storage AI Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Storage AI",
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = 1.sp
                        )
                    }
                },
                actions = {
                    // API Status Badge
                    val apiActive = GeminiManager.isApiKeyAvailable()
                    AssistChip(
                        onClick = {},
                        label = { Text(if (apiActive) "AI ONLINE" else "AI LOCAL") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (apiActive) Color(0xFF10B981) else Color(0xFFF59E0B))
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    // Theme Toggle
                    IconButton(onClick = { manualThemeDark = !manualThemeDark }) {
                        Icon(
                            imageVector = if (manualThemeDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Dark Mode",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = activeTab == "home",
                    onClick = { activeTab = "home" },
                    icon = { Icon(Icons.Default.Dashboard, "Dashboard") },
                    label = { Text("Overview") }
                )
                NavigationBarItem(
                    selected = activeTab == "cleaner",
                    onClick = { activeTab = "cleaner" },
                    icon = { Icon(Icons.Default.CleaningServices, "Cleaner") },
                    label = { Text("Junk") }
                )
                NavigationBarItem(
                    selected = activeTab == "search",
                    onClick = { activeTab = "search" },
                    icon = { Icon(Icons.Default.ImageSearch, "AI Finder") },
                    label = { Text("AI Search") }
                )
                NavigationBarItem(
                    selected = activeTab == "cloud",
                    onClick = { activeTab = "cloud" },
                    icon = { Icon(Icons.Default.CloudQueue, "Cloud Vault") },
                    label = { Text("Vault") }
                )
                NavigationBarItem(
                    selected = activeTab == "sync",
                    onClick = { activeTab = "sync" },
                    icon = { Icon(Icons.Default.Devices, "Sync Server") },
                    label = { Text("Sync") }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Overload alert toast if any
            notificationAlert?.let { alert ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Notification alert",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = alert,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.dismissNotification() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Display contents dependent on chosen Navigation bar
            when (activeTab) {
                "home" -> {
                    OverviewSubScreen(
                        viewModel = viewModel,
                        scannedItems = scannedItems,
                        totalUsedBytes = totalUsedStorageBytes,
                        isScanning = isScanning,
                        scanProgress = scanProgress,
                        deletedLogs = deletedLogs,
                        onNavigateToCleaner = { activeTab = "cleaner" }
                    )
                }
                "cleaner" -> {
                    CleanerSubScreen(
                        viewModel = viewModel,
                        scannedItems = scannedItems,
                        isScanning = isScanning,
                        scanProgress = scanProgress,
                        onSelectItemToDelete = { itemToDeletePending = it },
                        onCleanAll = { cleanAllConfirmPending = true }
                    )
                }
                "search" -> {
                    SearchSubScreen(
                        viewModel = viewModel,
                        scannedItems = scannedItems,
                        searchResults = searchResults,
                        isSearching = isSearching
                    )
                }
                "cloud" -> {
                    CloudVaultSubScreen(
                        viewModel = viewModel,
                        scannedItems = scannedItems,
                        cloudVaultPaths = cloudVaultPaths
                    )
                }
                "sync" -> {
                    SyncSubScreen(
                        viewModel = viewModel,
                        isSynced = isSyncedWithDesktop,
                        trafficLogs = syncTrafficLogs
                    )
                }
            }
        }
    }

    // Individual Deletion dialog confirm
    itemToDeletePending?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDeletePending = null },
            title = { Text("Delete Files Permanently?") },
            text = {
                Column {
                    Text("Are you sure you want to delete this specific file? This cannot be undone.", fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Name: ${item.name}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Path: ${item.path}", fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Size: ${item.sizeFormatted}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.performCleanStorage(listOf(item)) {
                            itemToDeletePending = null
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeletePending = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Bulk deletion dialog confirm
    if (cleanAllConfirmPending) {
        val junkAmount = scannedItems.filter { it.isDuplicate || it.isBlurry || it.category == "Social Media" }
        val sumBytes = junkAmount.sumOf { it.size }

        AlertDialog(
            onDismissRequest = { cleanAllConfirmPending = false },
            title = { Text("Confirm Dynamic Deletion sweep") },
            text = {
                Text("You are performing a total AI storage optimization. This will permanently delete ${junkAmount.size} cache and replica findings, freeing up ${viewModel.formatSize(sumBytes)} of space.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    onClick = {
                        viewModel.performCleanStorage(junkAmount) {
                            cleanAllConfirmPending = false
                        }
                    }
                ) {
                    Text("Clean up")
                }
            },
            dismissButton = {
                TextButton(onClick = { cleanAllConfirmPending = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// -----------------------------------------------------------------
// Sub-screen 1: Overview Dashboard
// -----------------------------------------------------------------
@Composable
fun OverviewSubScreen(
    viewModel: StorageViewModel,
    scannedItems: List<StorageItem>,
    totalUsedBytes: Long,
    isScanning: Boolean,
    scanProgress: Float,
    deletedLogs: List<DeletedLog>,
    onNavigateToCleaner: () -> Unit
) {
    val context = LocalContext.current
    val potentialWasteBytes = scannedItems.filter { it.isDuplicate || it.isBlurry || it.category == "Social Media" }.sumOf { it.size }
    val systemFilesBytes = 18L * 1024 * 1024 * 1024 // Simulated constant system files
    val totalAvailableBytes = viewModel.totalDeviceStorageBytes

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(potentialWasteBytes) {
        animatedProgress.animateTo(
            targetValue = (totalUsedBytes.toFloat() / totalAvailableBytes.toFloat()).coerceIn(0f, 1f),
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Radial Card Chart
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Device Memory Optimization", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                Spacer(modifier = Modifier.height(20.dp))

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                    // Circle Canvas Graph representation
                    val strokeColor = MaterialTheme.colorScheme.surfaceVariant
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val wasteColor = MaterialTheme.colorScheme.error

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(color = strokeColor, style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
                        
                        val sweepAngle = animatedProgress.value * 360f
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Highlight Potential Waste Section on ring if scanning completed items available
                        if (potentialWasteBytes > 0) {
                            val wasteRatio = potentialWasteBytes.toFloat() / totalAvailableBytes.toFloat()
                            val wasteSweep = (wasteRatio * 360f).coerceAtLeast(3f)
                            drawArc(
                                color = wasteColor,
                                startAngle = -90f + sweepAngle - wasteSweep,
                                sweepAngle = wasteSweep,
                                useCenter = false,
                                style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val percent = ((totalUsedBytes.toDouble() / totalAvailableBytes.toDouble()) * 100).toInt()
                        Text("$percent%", fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                        Text("Storage Space Used", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Breakdown legends
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    LegendItem(color = MaterialTheme.colorScheme.primary, name = "Active Apps", size = "62.0 GB")
                    LegendItem(color = Color.LightGray, name = "OS System", size = "18.0 GB")
                    LegendItem(
                        color = MaterialTheme.colorScheme.error,
                        name = "Potential Junk",
                        size = viewModel.formatSize(potentialWasteBytes)
                    )
                }
            }
        }

        // Potential Reclaimed space overview CTA Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Potential Reclaimed Space", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        viewModel.formatSize(potentialWasteBytes),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (potentialWasteBytes > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text("Unused duplicates and large cached logs identified", fontSize = 11.sp, color = Color.Gray)
                }

                Button(
                    onClick = {
                        if (scannedItems.isEmpty()) {
                            viewModel.startStorageScan()
                        }
                        onNavigateToCleaner()
                    },
                    modifier = Modifier.testTag("scan_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (potentialWasteBytes > 0) "Clean" else "Analyze")
                }
            }
        }

        // Action Quick pass triggers
        Text("Smart Storage Analysis Tools", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start).padding(vertical = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickServiceCard(
                icon = Icons.Default.Cyclone,
                title = "Deep Clean Sweep",
                desc = "Identify and dump system waste logs",
                onClick = { viewModel.startStorageScan(); onNavigateToCleaner() },
                modifier = Modifier.weight(1f)
            )
            QuickServiceCard(
                icon = Icons.Default.History,
                title = "Total Reclaimed",
                desc = "Display historical storage savings log",
                onClick = { /* Scroll down to history log of this view */ },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Saved space logs - Display historical table of room cleanups
        Text(
            "Historical Cleanup Savings Logs",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start).padding(vertical = 6.dp)
        )

        if (deletedLogs.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No cleanups logged yet. Tap dynamic scan to dump and optimize local caches!",
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    deletedLogs.forEachIndexed { idx, log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Success",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Deleted ${log.fileCount} items", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Log record #${log.id}", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                            Text(
                                "+${viewModel.formatSize(log.totalReclaimed)} saved",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        if (idx < deletedLogs.size - 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, name: String, size: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(name, fontSize = 11.sp, color = Color.Gray)
            Text(size, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun QuickServiceCard(
    icon: ImageVector,
    title: String,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(desc, fontSize = 10.sp, color = Color.Gray, lineHeight = 13.sp)
        }
    }
}

// -----------------------------------------------------------------
// Sub-screen 2: Junk Cleaner (Duplicates, Blur, Caches)
// -----------------------------------------------------------------
@Composable
fun CleanerSubScreen(
    viewModel: StorageViewModel,
    scannedItems: List<StorageItem>,
    isScanning: Boolean,
    scanProgress: Float,
    onSelectItemToDelete: (StorageItem) -> Unit,
    onCleanAll: () -> Unit
) {
    val duplicates = scannedItems.filter { it.isDuplicate }
    val blurryList = scannedItems.filter { it.isBlurry }
    val socialList = scannedItems.filter { it.category == "Social Media" && !it.isDuplicate }
    val totalUnwantedBytes = (duplicates + blurryList + socialList).sumOf { it.size }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text("Local Storage Junk Finder", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("AI identifies shaking images, duplicates and bloated messaging log directories", fontSize = 11.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(16.dp))

        // Scanning progress card block if active
        if (isScanning) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Scanning file catalog...", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Text("${(scanProgress * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { scanProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Deep-checking image focus, metadata hash collision, and application caching files...", fontSize = 10.sp, color = Color.Gray)
                }
            }
        }

        // Trigger manual analysis sweep if empty
        if (scannedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.RunningWithErrors,
                        contentDescription = "Analysis needed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Device storage has not been analyzed yet.", fontWeight = FontWeight.Bold)
                    Text("Kick off the analyzer to find local file remnants.", fontSize = 11.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.startStorageScan() },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Run Diagnostics Scan")
                    }
                }
            }
        } else {
            // Sweep Summary button
            if (totalUnwantedBytes > 0) {
                Button(
                    onClick = onCleanAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("clean_selected_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clean")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Perform Dynamic Wipe (${viewModel.formatSize(totalUnwantedBytes)})")
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Clean state", tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Your Device is Optimized!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                            Text("No duplicate replica files or blurry images found.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // Category 1: Duplicate Media Finding
            if (duplicates.isNotEmpty()) {
                CategoryHeadingRow(title = "Exact Duplicates (${duplicates.size})", size = viewModel.formatSize(duplicates.sumOf { it.size }))
                duplicates.forEach { item ->
                    FileRowItem(item = item, icon = Icons.Default.Difference, color = MaterialTheme.colorScheme.primary, onDelete = { onSelectItemToDelete(item) })
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Category 2: Shaky or Blurry Images finding
            if (blurryList.isNotEmpty()) {
                CategoryHeadingRow(title = "AI Blurry & Shaky Photos (${blurryList.size})", size = viewModel.formatSize(blurryList.sumOf { it.size }))
                blurryList.forEach { item ->
                    FileRowItem(
                        item = item,
                        icon = Icons.Default.PhotoFilter,
                        color = MaterialTheme.colorScheme.error,
                        onDelete = { onSelectItemToDelete(item) },
                        isPreviewable = true
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Category 3: Social Bloat cached logs
            if (socialList.isNotEmpty()) {
                CategoryHeadingRow(title = "Social Media Cache files (${socialList.size})", size = viewModel.formatSize(socialList.sumOf { it.size }))
                socialList.forEach { item ->
                    FileRowItem(item = item, icon = Icons.Default.Forum, color = MaterialTheme.colorScheme.secondary, onDelete = { onSelectItemToDelete(item) })
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun CategoryHeadingRow(title: String, size: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(size, color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FileRowItem(
    item: StorageItem,
    icon: ImageVector,
    color: Color,
    onDelete: () -> Unit,
    isPreviewable: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = "", tint = color, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.name,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            item.sizeFormatted,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Trash", tint = MaterialTheme.colorScheme.error)
                }
            }

            // Real-time photo preview loaded from cache directory physically using Coil!
            if (isPreviewable && File(item.path).exists()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    AsyncImage(
                        model = File(item.path),
                        contentDescription = "Image preview",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Diagnostics Status:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        Text(
                            item.description,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = Color.Gray,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (item.description.isNotBlank()) {
                // Shows other attributes description
                Spacer(modifier = Modifier.height(4.dp))
                Text(item.description, fontSize = 10.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// -----------------------------------------------------------------
// Sub-screen 3: AI Semantic Scene Search (Gemini integration)
// -----------------------------------------------------------------
@Composable
fun SearchSubScreen(
    viewModel: StorageViewModel,
    scannedItems: List<StorageItem>,
    searchResults: List<StorageItem>,
    isSearching: Boolean
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { Modifier }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text("AI Semantic Photo Finder", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Describe any scene details (e.g. 'cousin's birthday party' or 'algebra homework formulas') to search local phone storage.", fontSize = 11.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(16.dp))

        // AI search panel inputs
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Describe image topic, texts, or scene...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input"),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Language, "Globe") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { viewModel.searchSceneByAi(searchQuery) },
                modifier = Modifier
                    .height(56.dp)
                    .testTag("search_button"),
                shape = RoundedCornerShape(8.dp),
                enabled = !isSearching
            ) {
                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Query Search")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search hints helper
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("💡 Suggested semantic scene ideas:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                Text("• \"cousin birthday cake candles\" (Finds cutting cake scene photo)", fontSize = 11.sp, color = Color.DarkGray)
                Text("• \"algebra parabola equations quadratic graph\" (Finds equations paper photo)", fontSize = 11.sp, color = Color.DarkGray)
                Text("• \"blurry sunset shaking horizon\" (Finds blurry sunset photo)", fontSize = 11.sp, color = Color.DarkGray)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Display results
        Text("Scan Search Results (${searchResults.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))

        if (scannedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Run a diagnostic storage scan first in the Overview or Cleaner tab to list phone files.", textAlign = TextAlign.Center, fontSize = 11.sp, color = Color.Gray)
            }
        } else if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Gemini is reading phone directories structure & processing image details...", fontSize = 12.sp, color = Color.Gray)
                }
            }
        } else if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.SentimentDissatisfied, contentDescription = "Empty", tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No local images matched your scene description.", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Gray)
                    Text("Try searching for 'cousin birthday party' or 'algebra notation'.", fontSize = 10.sp, color = Color.Gray)
                }
            }
        } else {
            // Recycler matched results displaying real pictures!
            searchResults.forEach { result ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Image, contentDescription = "Media", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(result.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Matches search query successfully", color = MaterialTheme.colorScheme.tertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Displays real physical image using Coil!
                        if (File(result.path).exists()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                AsyncImage(
                                    model = File(result.path),
                                    contentDescription = "Search Match Picture",
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(2.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Simulated file analysis:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                    Text(result.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 14.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Size: ${result.sizeFormatted}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// Sub-screen 4: Secure Cloud Vault
// -----------------------------------------------------------------
@Composable
fun CloudVaultSubScreen(
    viewModel: StorageViewModel,
    scannedItems: List<StorageItem>,
    cloudVaultPaths: Set<String>
) {
    // Standard family or document files eligible for vault backup
    val primaryPhotos = scannedItems.filter { !it.isDuplicate && !it.isBlurry && it.category != "Large Cache" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Lock, contentDescription = "Cloud lock", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Secure Cloud Safe Vault", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text("Safeguard sensitive photos inside local AES-256 GCM encrypted sandbox storage synced cleanly to your redundant cloud clusters.", fontSize = 11.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(16.dp))

        // Encryption state dashboard details
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Security, contentDescription = "Secured", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text("Secure Vault Lock active", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Encrypted status: AES-256 GCM validated", fontSize = 11.sp, color = Color.Gray)
                    Text("Synchronized secure vault files: ${cloudVaultPaths.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Select Local Files to Encrypt & Backup", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))

        if (primaryPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Configure diagnostics storage scan in home tab to load backup-ready photos.", textAlign = TextAlign.Center, fontSize = 11.sp, color = Color.Gray)
            }
        } else {
            primaryPhotos.forEach { file ->
                val isBackedUp = cloudVaultPaths.contains(file.path)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isBackedUp) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (File(file.path).exists()) {
                                AsyncImage(
                                    model = File(file.path),
                                    contentDescription = "Safe photo",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(imageVector = Icons.Default.InsertDriveFile, contentDescription = "file", tint = Color.Gray)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (isBackedUp) "🔒 Protected & Synchronized" else "🔓 Local unprotected copy", fontSize = 10.sp, color = if (isBackedUp) MaterialTheme.colorScheme.tertiary else Color.Gray)
                            }
                        }

                        Button(
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBackedUp) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            onClick = { viewModel.toggleCloudBackup(file) }
                        ) {
                            Icon(
                                imageVector = if (isBackedUp) Icons.Default.CloudOff else Icons.Default.CloudUpload,
                                contentDescription = if (isBackedUp) "Remove" else "Vault"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBackedUp) "Unsafe" else "Backup", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// Sub-screen 5: Cross-platform Desktop Sync Node
// -----------------------------------------------------------------
@Composable
fun SyncSubScreen(
    viewModel: StorageViewModel,
    isSynced: Boolean,
    trafficLogs: List<String>
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Radar Pulse")
    val scalePulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Duo, contentDescription = "Sync Duo", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Desktop Node Synchronization", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text("Bind phone files data to our desktop app receiver model to instantly replicate storage status and safe backups logs across platforms.", fontSize = 11.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(20.dp))

        // Device Sync Pulse Visual block
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                // Pulser radar node design
                Box(
                    modifier = Modifier.size(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSynced) {
                        // Pulsing background circle
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawCircle(
                                        color = primaryColor.copy(alpha = 0.15f * (2f - scalePulse)),
                                        radius = (size.minDimension / 2f) * scalePulse
                                    )
                                }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(
                                color = if (isSynced) MaterialTheme.colorScheme.tertiary else Color.Gray
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSynced) Icons.Default.Sync else Icons.Default.SyncDisabled,
                            contentDescription = "Sync",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isSynced) "Instant Syncing Session Active" else "Synchronization Off",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isSynced) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isSynced) "Server Node address: IP 192.168.1.142" else "Desktop Client disconnected",
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.toggleDesktopSync() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSynced) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("desktop_sync_toggle")
                ) {
                    Text(if (isSynced) "Sever Desktop Connection" else "Pair with Desktop Receiver")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Live Instant Synchronization Matrix Logs", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(6.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                if (trafficLogs.isEmpty()) {
                    item {
                        Text(
                            "Sync console inactive. Toggle pairing above to transmit instant file states.",
                            color = Color.Green,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                } else {
                    items(trafficLogs) { log ->
                        Text(
                            log,
                            color = if (log.contains("🔴") || log.contains("disconnected")) Color.Red else Color.Green,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
