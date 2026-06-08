package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun DynamicIslandPill(
    viewModel: MusicViewModel,
    uiState: MusicUiState,
    modifier: Modifier = Modifier
) {
    DynamicIslandPillDirect(
        uiState = uiState,
        modifier = modifier,
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNext = { viewModel.nextSong() },
        onPrevious = { viewModel.previousSong() },
        onExpand = { viewModel.expandNowPlaying() }
    )
}

@Composable
fun DynamicIslandPillDirect(
    uiState: MusicUiState,
    modifier: Modifier = Modifier,
    isOverlayMode: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onExpand: () -> Unit = {}
) {
    val song = uiState.currentSong ?: return
    if (!uiState.dynamicIslandEnabled) return

    var isLocalExpanded by remember { mutableStateOf(false) }
    val haptic = rememberAppHapticFeedback()

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    // Multipliers for width and height from state customization
    val widthFactor = uiState.dynamicIslandWidthPercent / 100f
    val heightFactor = uiState.dynamicIslandHeightPercent / 100f

    // Spring animations for fluid morphing shapes tailored for high refresh rate (60-120Hz)
    val widthSpec = spring<androidx.compose.ui.unit.Dp>(stiffness = 650f, dampingRatio = 0.65f)
    val heightSpec = spring<androidx.compose.ui.unit.Dp>(stiffness = 650f, dampingRatio = 0.65f)
    val cornerSpec = spring<androidx.compose.ui.unit.Dp>(stiffness = 650f, dampingRatio = 0.65f)

    val expandedWidth = ((screenWidth * 0.95f).coerceAtMost(420.dp)) * widthFactor
    val compactWidth = (((screenWidth * 0.55f).coerceAtLeast(180.dp)).coerceAtMost(285.dp)) * widthFactor

    val targetWidth = if (isLocalExpanded) expandedWidth else compactWidth
    val targetHeight = (if (isLocalExpanded) 96.dp else 42.dp) * heightFactor
    val targetCornerRadius = (if (isLocalExpanded) 32.dp else 21.dp) * heightFactor

    val width by animateDpAsState(targetValue = targetWidth, animationSpec = widthSpec, label = "width")
    val height by animateDpAsState(targetValue = targetHeight, animationSpec = heightSpec, label = "height")
    val cornerRadius by animateDpAsState(targetValue = targetCornerRadius, animationSpec = cornerSpec, label = "corner")

    // Determine safe layout offset based on selected placement preset
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Automatically resolve hardware camera cutout
    val view = androidx.compose.ui.platform.LocalView.current
    var cutoutRect by remember { mutableStateOf<android.graphics.Rect?>(null) }

    LaunchedEffect(view) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            view.rootWindowInsets?.displayCutout?.let { cutout ->
                cutoutRect = cutout.boundingRects.firstOrNull { it.top < 300 }
            }
            view.setOnApplyWindowInsetsListener { v, insets ->
                val cutout = insets.displayCutout
                if (cutout != null && cutout.boundingRects.isNotEmpty()) {
                    cutoutRect = cutout.boundingRects.firstOrNull { it.top < 300 }
                }
                v.onApplyWindowInsets(insets)
            }
        }
    }

    val density = LocalDensity.current
    val cutoutX = remember(cutoutRect) { cutoutRect?.let { with(density) { it.centerX().toDp() } } }
    val cutoutY = remember(cutoutRect) { cutoutRect?.let { with(density) { it.centerY().toDp() } } }
    val cutoutH = remember(cutoutRect) { cutoutRect?.let { with(density) { it.height().toDp() } } }

    val baseModifier = if (isOverlayMode) modifier.fillMaxWidth() else modifier.fillMaxSize()
    Box(
        modifier = baseModifier
            .testTag("dynamic_island_container")
    ) {
        val placementModifier = when (uiState.dynamicIslandPlacement) {
            DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT -> {
                val yBase = cutoutY?.let { it - (targetHeight / 2) } ?: 4.dp
                val xBase = cutoutX?.let { it - (width / 2) } ?: ((screenWidth - width) / 2)
                
                // Keep coordinates completely within standard screen boundaries to prevent clipping errors
                val safeX = (xBase + uiState.dynamicIslandOffsetX.dp).coerceIn(0.dp, (screenWidth - width).coerceAtLeast(0.dp))
                val safeY = (yBase + uiState.dynamicIslandOffset.dp)
                
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = safeX, top = safeY.coerceAtLeast(0.dp))
            }
            DynamicIslandPlacement.CENTER_BELOW_NOTCH -> {
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = uiState.dynamicIslandOffsetX.dp)
                    .padding(
                        top = (topInset + (cutoutH ?: 0.dp) + uiState.dynamicIslandOffset.dp).coerceAtLeast(0.dp),
                        bottom = 16.dp
                    )
            }
            DynamicIslandPlacement.STATUS_BAR_OVERLAP -> {
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = uiState.dynamicIslandOffsetX.dp)
                    .padding(
                        top = (4.dp + uiState.dynamicIslandOffset.dp).coerceAtLeast(0.dp),
                        bottom = 16.dp
                    )
            }
            DynamicIslandPlacement.FLOATING_BOTTOM -> {
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = uiState.dynamicIslandOffsetX.dp)
                    .padding(
                        bottom = (bottomInset + 84.dp + uiState.dynamicIslandOffset.dp).coerceAtLeast(0.dp),
                        top = 16.dp
                    )
            }
        }

        Box(
            modifier = Modifier
                .then(placementModifier)
                .width(width)
                .height(height)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color.Black)
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.04f)
                            )
                        )
                    ),
                    RoundedCornerShape(cornerRadius)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.majorClick()
                    isLocalExpanded = !isLocalExpanded
                }
                .testTag("dynamic_island_pill")
        ) {
            // Background blur proxy layer - AMOLED black
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )

            // Content Cross-fade based on expanded state
            if (!isLocalExpanded) {
                // COMPACT MINI PILL STATE
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left: Small Album cover art preview matching the small size of the pill
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        SongCoverImage(
                            song = song,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Right: Animated sound waves
                    AudioWaveformAnimator(
                        isPlaying = uiState.isPlaying,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .width(26.dp)
                            .height(14.dp)
                    )
                }
            } else {
                // EXPANDED CONTROLS DYNAMIC CARD STATE
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Larger round-square album cover art preview
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        SongCoverImage(
                            song = song,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Center: Full Track metadata and controls
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = song.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        // Small indicator of current bitrate / output
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "320kbps Lossless Offline Playback",
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Right: Play/Pause, Next playback controls, and Fullscreen toggle icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptic.click()
                                onTogglePlayPause()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.click()
                                onNext()
                            },
                            modifier = Modifier.size(34.dp)
                            ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Track",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.majorClick()
                                isLocalExpanded = false
                                onExpand()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInFull,
                                contentDescription = "Expand Player",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioWaveformAnimator(isPlaying: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val heights = listOf(
        infiniteTransition.animateFloat(
            initialValue = 0.20f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(animation = tween(430, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h1"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.35f, targetValue = 0.80f,
            animationSpec = infiniteRepeatable(animation = tween(310, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h2"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.15f, targetValue = 0.90f,
            animationSpec = infiniteRepeatable(animation = tween(490, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h3"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.25f, targetValue = 0.75f,
            animationSpec = infiniteRepeatable(animation = tween(380, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h4"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.40f, targetValue = 0.85f,
            animationSpec = infiniteRepeatable(animation = tween(330, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h5"
        ),
        infiniteTransition.animateFloat(
            initialValue = 0.10f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(animation = tween(460, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), repeatMode = RepeatMode.Reverse), label = "h6"
        )
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { animValue ->
            val scaleY = if (isPlaying) animValue.value else 0.15f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(scaleY)
                    .background(tint, CircleShape)
            )
        }
    }
}
