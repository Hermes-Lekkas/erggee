package com.example

import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.Context
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class DynamicIslandOverlayService : LifecycleService(), SavedStateRegistryOwner, ViewModelStoreOwner {

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    
    // We recreate a mini-state here by binding to MusicPlaybackService
    // Because we don't have the Application ViewModel directly easily unless we inject or recreate
    // We can just rely on the MusicPlaybackService State!

    private val _uiState = MutableStateFlow(MusicUiState())
    private var playbackService: MusicPlaybackService? = null
    private var isBound = false
    private var isViewAdded = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicPlaybackService.LocalBinder
            playbackService = binder.getService()
            isBound = true
            lifecycleScope.launch {
                binder.getService().serviceState.collect { sState ->
                    _uiState.update { ui ->
                        ui.copy(
                            currentSong = sState.currentSong,
                            isPlaying = sState.isPlaying,
                            currentPositionMs = sState.currentPositionMs,
                            durationMs = sState.durationMs
                        )
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isBound = false
        }
    }

    private val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
        _uiState.update { 
            it.copy(
                dynamicIslandEnabled = prefs.getBoolean("di_enabled", true),
                dynamicIslandPlacement = try { DynamicIslandPlacement.valueOf(prefs.getString("di_placement", "AUTOMATIC_CAMERA_CUTOUT") ?: "AUTOMATIC_CAMERA_CUTOUT") } catch (e: Exception) { DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT },
                dynamicIslandOffset = prefs.getFloat("di_offset_y", 0f),
                dynamicIslandOffsetX = prefs.getFloat("di_offset_x", 0f),
                dynamicIslandWidthPercent = prefs.getFloat("di_width", 100f),
                dynamicIslandHeightPercent = prefs.getFloat("di_height", 100f)
            )
        }
    }

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
        
    override val viewModelStore: ViewModelStore
        get() = store

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        // Load preferences
        val prefs = getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        
        _uiState.update { 
            it.copy(
                dynamicIslandEnabled = prefs.getBoolean("di_enabled", true),
                dynamicIslandPlacement = try { DynamicIslandPlacement.valueOf(prefs.getString("di_placement", "AUTOMATIC_CAMERA_CUTOUT") ?: "AUTOMATIC_CAMERA_CUTOUT") } catch (e: Exception) { DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT },
                dynamicIslandOffset = prefs.getFloat("di_offset_y", 0f),
                dynamicIslandOffsetX = prefs.getFloat("di_offset_x", 0f),
                dynamicIslandWidthPercent = prefs.getFloat("di_width", 100f),
                dynamicIslandHeightPercent = prefs.getFloat("di_height", 100f)
            )
        }
        
        val intent = Intent(this, MusicPlaybackService::class.java)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        startService(intent)
        
        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@DynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DynamicIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@DynamicIslandOverlayService)
            fitsSystemWindows = false
            setContent {
                val state by _uiState.collectAsState()
                
                if (state.dynamicIslandEnabled && state.currentSong != null) {
                    DynamicIslandPillDirect(
                        uiState = state,
                        isOverlayMode = true,
                        onTogglePlayPause = { playbackService?.togglePlayPause() },
                        onNext = { playbackService?.nextSong() },
                        onPrevious = { playbackService?.previousSong() }
                    )
                }
            }
        }
        
        lifecycleScope.launch {
            _uiState.collect { state ->
                updateOverlayVisibility(state)
            }
        }
    }
    
    private fun updateOverlayVisibility(state: MusicUiState) {
        val isPermGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(this)
        } else {
            true
        }
        val shouldShow = state.dynamicIslandEnabled && state.currentSong != null && isPermGranted
        
        if (shouldShow && !isViewAdded) {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = if (state.dynamicIslandPlacement == DynamicIslandPlacement.FLOATING_BOTTOM)
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                else
                    Gravity.TOP or Gravity.CENTER_HORIZONTAL
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            try {
                windowManager?.addView(composeView, params)
                isViewAdded = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (!shouldShow && isViewAdded) {
            try {
                windowManager?.removeView(composeView)
                isViewAdded = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (shouldShow && isViewAdded) {
            val params = composeView?.layoutParams as? WindowManager.LayoutParams
            if (params != null) {
                val newGravity = if (state.dynamicIslandPlacement == DynamicIslandPlacement.FLOATING_BOTTOM)
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                else
                    Gravity.TOP or Gravity.CENTER_HORIZONTAL
                
                if (params.gravity != newGravity) {
                    params.gravity = newGravity
                    try {
                        windowManager?.updateViewLayout(composeView, params)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        val prefs = getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        
        if (isBound) { unbindService(serviceConnection); isBound = false }
        if (isViewAdded && composeView != null) {
            try {
                windowManager?.removeView(composeView)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isViewAdded = false
        }
        store.clear()
    }
}
