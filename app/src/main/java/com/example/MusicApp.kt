package com.example
 
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter

@Composable
fun MusicApp(viewModel: MusicViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentRoute by remember { mutableStateOf("home") }
    val haptic = rememberAppHapticFeedback()

    val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        android.Manifest.permission.READ_MEDIA_AUDIO
    } else {
        android.Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }
    
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.checkPermissionAndScan()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        
        // Request Overlay permission
        if (!android.provider.Settings.canDrawOverlays(context)) {
            val intent = android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
        } else {
            // Request battery
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = android.net.Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }
        }
    }

    Scaffold(
        bottomBar = {
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 6.dp)
                    .height(52.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        BorderStroke(1.dp, Brush.linearGradient(
                            listOf(Color(0x2BFFFFFF), Color(0x0EFFFFFF))
                        )),
                        RoundedCornerShape(20.dp)
                    )
                    .background(Brush.linearGradient(
                        listOf(Color(0x1BFFFFFF), Color(0x06FFFFFF))
                    ))
                    .testTag("bottom_nav_bar")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val homeSelected = currentRoute == "home"
                    val homeColor = if (homeSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                haptic.click()
                                currentRoute = "home"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = "Home",
                                tint = homeColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Offline Music",
                                color = homeColor,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    val settingsSelected = currentRoute == "settings"
                    val settingsColor = if (settingsSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                haptic.click()
                                currentRoute = "settings"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = settingsColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Settings",
                                color = settingsColor,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x28BF5AF2), Color.Transparent),
                                center = Offset(size.width * 0.9f, size.height * 0.15f),
                                radius = size.width * 0.85f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x1C0A84FF), Color.Transparent),
                                center = Offset(size.width * 0.1f, size.height * 0.85f),
                                radius = size.width * 0.85f
                            )
                        )
                    }
                    .padding(innerPadding)
            ) {
                when (currentRoute) {
                    "home" -> HomeScreen(
                        viewModel = viewModel,
                        uiState = uiState,
                        onRequestPermission = { permissionLauncher.launch(permissionToRequest) }
                    )
                    "settings" -> SettingsScreen(viewModel, uiState)
                }

                uiState.currentSong?.let { song ->
                    NowPlayingMini(
                        song = song,
                        isPlaying = uiState.isPlaying,
                        onPlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.nextSong() },
                        onExpand = { viewModel.expandNowPlaying() },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            if (!uiState.isOverlayGranted) {
                DynamicIslandPill(viewModel, uiState)
            }
        }
    }

    if (uiState.isExpanded) {
        uiState.currentSong?.let { song ->
            NowPlayingExpanded(
                song = song,
                isPlaying = uiState.isPlaying,
                onPlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.nextSong() },
                onPrevious = { viewModel.previousSong() },
                onCollapse = { viewModel.collapseNowPlaying() },
                uiState = uiState,
                viewModel = viewModel
            )
        }
    }
}

@Composable
fun HomeScreen(
    viewModel: MusicViewModel,
    uiState: MusicUiState,
    onRequestPermission: () -> Unit
) {
    val haptic = rememberAppHapticFeedback()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Offline Library",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (uiState.permissionGranted) {
                    Text(
                        text = "${uiState.sortedSongs.size} tracks available offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Storage access required",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // High Quality Global Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x19FFFFFF),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "High Quality",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "320 KBPS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(8.dp))

                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = {
                        haptic.click()
                        menuExpanded = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E))
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Sort by Name", color = if (uiState.sortOrder == SongSortOrder.NAME) MaterialTheme.colorScheme.primary else Color.White) },
                            onClick = {
                                haptic.majorClick()
                                viewModel.setSortOrder(SongSortOrder.NAME)
                                menuExpanded = false
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Sort by Size", color = if (uiState.sortOrder == SongSortOrder.SIZE) MaterialTheme.colorScheme.primary else Color.White) },
                            onClick = {
                                haptic.majorClick()
                                viewModel.setSortOrder(SongSortOrder.SIZE)
                                menuExpanded = false
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Sort by Date", color = if (uiState.sortOrder == SongSortOrder.DATE) MaterialTheme.colorScheme.primary else Color.White) },
                            onClick = {
                                haptic.majorClick()
                                viewModel.setSortOrder(SongSortOrder.DATE)
                                menuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        if (!uiState.permissionGranted) {
            // Permission Required UI
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Access Local Media Storage",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "The Music App scans your phone's internal storage for active audio files. Please grant permission so we can automatically catalog and stream your high-quality music library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Button(
                        onClick = {
                            haptic.majorClick()
                            onRequestPermission()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("grant_permission_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Grant Storage Access",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        } else if (uiState.isLoading) {
            // Loading State UI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Scanning device for music database...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        } else if (uiState.sortedSongs.isEmpty()) {
            // Empty State UI (explain requirements clearly)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "No Offline Audio Found",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Ensure you have copied sound tracks (like .mp3, .m4a, .wav, etc.) onto your phone's internal memory (Music or Download directory).\n\nRequirements:\n• Track length: Between 30s and 6 minutes\n• Music attribute: cataloged as standard audio data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic.success()
                                viewModel.scanSongs(true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scan_storage_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Scan Storage",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        } else {
            // Sorting Segment Controls
            Text(
                text = "Sort Tracks By",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val orders = listOf(
                    Triple(SongSortOrder.NAME, "Name", Icons.Default.Title),
                    Triple(SongSortOrder.SIZE, "File Size", Icons.Default.Folder),
                    Triple(SongSortOrder.DATE, "Date Added", Icons.Default.CalendarToday)
                )

                orders.forEach { (orderFlag, label, icon) ->
                    val isSelected = uiState.sortOrder == orderFlag
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setSortOrder(orderFlag) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.Black,
                            selectedLeadingIconColor = Color.Black,
                            containerColor = Color(0x0CFFFFFF),
                            labelColor = Color.White.copy(alpha = 0.7f),
                            iconColor = Color.White.copy(alpha = 0.6f)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color(0x1FFFFFFF),
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            borderWidth = 1.dp
                        ),
                        modifier = Modifier.testTag("sort_chip_${orderFlag.name.lowercase()}")
                    )
                }
            }

            // Track List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(uiState.sortedSongs) { index, song ->
                    val isActive = uiState.currentSong?.id == song.id
                    TrackRowItem(
                        song = song,
                        index = index + 1,
                        isActive = isActive,
                        isPlaying = isActive && uiState.isPlaying,
                        onClick = { viewModel.playSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
fun TrackRowItem(
    song: Song,
    index: Int,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val haptic = rememberAppHapticFeedback()
    val cardBorderColor = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else Color(0x1AFFFFFF)
    val cardBgColor = if (isActive) Color(0x19FFFFFF) else Color(0x08FFFFFF)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, cardBorderColor, RoundedCornerShape(18.dp))
            .clickable {
                haptic.majorClick()
                onClick()
            }
            .testTag("track_row_${song.id}"),
        colors = CardDefaults.cardColors(
            containerColor = cardBgColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track Index / Loading Graphic
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    // Equalizer wave simulation
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(14.dp)
                    ) {
                        EqualizerBar(500)
                        EqualizerBar(300)
                        EqualizerBar(700)
                    }
                } else {
                    Text(
                        text = String.format("%02d", index),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            // Cover Art Overlayed with Offline Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                SongCoverImage(
                    song = song,
                    modifier = Modifier.fillMaxSize()
                )
                // Downloader completed icon label
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        .padding(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = "Offline Playback Ready",
                        tint = Color(0xFF81C784),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Text Info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Metadata Info Row (File Size & Date Added)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = song.formattedSize,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "Added: ${song.formattedDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Duration Marker
            Text(
                text = song.duration,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EqualizerBar(duration: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")
    val heightScale by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "height"
    )

    Box(
        modifier = Modifier
            .width(2.5.dp)
            .fillMaxHeight(heightScale)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
    )
}

@Composable
fun NowPlayingMini(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberAppHapticFeedback()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(72.dp)
            .border(
                BorderStroke(1.dp, Brush.linearGradient(
                    listOf(Color(0x35FFFFFF), Color(0x10FFFFFF))
                )),
                RoundedCornerShape(20.dp)
            )
            .clickable {
                haptic.majorClick()
                onExpand()
            }
            .testTag("mini_player"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x1DFFFFFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SongCoverImage(
                song = song,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = "Downloaded Offline",
                        tint = Color(0xFF81C784),
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 2.dp)
                    )
                    Text(
                        text = "Downloaded • ${song.formattedSize}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    haptic.click()
                    onPlayPause()
                },
                modifier = Modifier.testTag("mini_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(
                onClick = {
                    haptic.click()
                    onNext()
                },
                modifier = Modifier.testTag("mini_next")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun NowPlayingExpanded(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCollapse: () -> Unit,
    uiState: MusicUiState,
    viewModel: MusicViewModel
) {
    var dragOffset by remember { mutableStateOf(0f) }
    var hasHapticTriggeredForThreshold by remember { mutableStateOf(false) }
    val haptic = rememberAppHapticFeedback()

    val draggableState = rememberDraggableState { delta ->
        dragOffset += delta
        if (dragOffset > 250f) {
            if (!hasHapticTriggeredForThreshold) {
                haptic.thresholdActivated()
                hasHapticTriggeredForThreshold = true
            }
        } else {
            hasHapticTriggeredForThreshold = false
        }
    }

    // Audio Quality switch state representation
    var is320kbps by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .draggable(
                state = draggableState,
                orientation = Orientation.Vertical,
                onDragStopped = {
                    if (dragOffset > 250f) {
                        haptic.success()
                        onCollapse()
                    }
                    dragOffset = 0f
                    hasHapticTriggeredForThreshold = false
                }
            )
            .offset(y = dragOffset.coerceAtLeast(0f).dp)
            .testTag("expanded_player")
    ) {
        // Dynamic Ambient Cover Art Background glow mirroring Apple Music
        SongCoverImage(
            song = song,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.28f }
        )

        // Vignette dark cover to feather into pure Amoled corners
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xEB000000)),
                        radius = 1600f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(WindowInsets.navigationBars.asPaddingValues())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptic.click()
                    onCollapse()
                }) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        modifier = Modifier.size(36.dp),
                        tint = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.graphicsLayer { alpha = 0.8f }
                    )
                    Text(
                        text = "Offline Mode Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
                IconButton(onClick = {
                    haptic.majorClick()
                    is320kbps = !is320kbps
                }) {
                    Icon(
                        imageVector = Icons.Default.HighQuality,
                        contentDescription = "HQ Mode",
                        tint = if (is320kbps) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            // Cover Art Frame (sleek circular/rounded visual design)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(30.dp))
                    .border(BorderStroke(1.dp, Color(0x40FFFFFF)), RoundedCornerShape(30.dp))
            ) {
                SongCoverImage(
                    song = song,
                    modifier = Modifier.fillMaxSize()
                )
                
                // Overlay Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DownloadDone,
                            contentDescription = "Offline Source",
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "OFFLINE (${song.formattedSize})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            // Metadata Detail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorited",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Audio Quality Stream Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "High Quality Badge",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (is320kbps) "320 KBPS CAPABLE" else "STANDARD STREAM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Interactive Progress Bar
            val positionSafe = if (uiState.currentPositionMs >= 0) uiState.currentPositionMs else 0L
            val durationSafe = if (uiState.durationMs > 0) uiState.durationMs else 1L
            val actualProgress = (positionSafe.toFloat() / durationSafe.toFloat()).coerceIn(0f, 1f)

            var isDragging by remember { mutableStateOf(false) }
            var dragProgress by remember { mutableStateOf(0f) }
            var lastTickStep by remember { mutableStateOf(-1) }
            val displayProgress = if (isDragging) dragProgress else actualProgress

            Slider(
                value = displayProgress,
                onValueChange = { percent -> 
                    isDragging = true
                    dragProgress = percent
                    val currentStep = (percent * 50).toInt()
                    if (currentStep != lastTickStep) {
                        haptic.tick()
                        lastTickStep = currentStep
                    }
                },
                onValueChangeFinished = {
                    isDragging = false
                    haptic.majorClick()
                    viewModel.seekTo((dragProgress * durationSafe).toLong())
                    lastTickStep = -1
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(java.util.Locale.getDefault(), "%d:%02d", (positionSafe / 1000) / 60, (positionSafe / 1000) % 60),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(java.util.Locale.getDefault(), "%d:%02d", (durationSafe / 1000) / 60, (durationSafe / 1000) % 60),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(0.15f))

            // Control Buttons (skip, shuffle, play/pause, next, repeat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptic.click()
                }) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(onClick = {
                    haptic.click()
                    onPrevious()
                }) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Song",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable {
                            haptic.success()
                            onPlayPause()
                        }
                        .testTag("expanded_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                IconButton(onClick = {
                    haptic.click()
                    onNext()
                }) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Song",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(44.dp)
                    )
                }

                IconButton(onClick = {
                    haptic.click()
                }) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))
        }
    }
}

@Composable
fun SongCoverImage(song: Song, modifier: Modifier = Modifier) {
    var isError by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (!isError && song.coverUrl.isNotEmpty() && song.coverUrl.contains("content://")) {
            Image(
                painter = rememberAsyncImagePainter(
                    model = song.coverUrl,
                    onError = { isError = true }
                ),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val titleHash = song.title.hashCode()
            val artistHash = song.artist.hashCode()
            val hue1 = Math.abs(titleHash % 360).toFloat()
            val hue2 = Math.abs((artistHash + 120) % 360).toFloat()

            val color1 = remember(song.id) { Color.hsv(hue1, 0.65f, 0.55f) }
            val color2 = remember(song.id) { Color.hsv(hue2, 0.75f, 0.35f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(color1, color2, Color.Black)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x0AFFFFFF))
                )
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.5f),
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}
