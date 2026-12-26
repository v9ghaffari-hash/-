package com.asmaallah.gallery

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.abs

/** A completely offline, edge-to-edge gallery containing only the calligraphy artwork. */
class MainActivity : Activity() {

    // Item 1 is the user's supplied WebP reference, copied without any modification.
    private val artwork = intArrayOf(
        R.drawable.gallery_01,
        R.drawable.gallery_02,
        R.drawable.gallery_03,
        R.drawable.gallery_04,
        R.drawable.gallery_05,
        R.drawable.gallery_06,
        R.drawable.gallery_07,
        R.drawable.gallery_08,
        R.drawable.gallery_09,
        R.drawable.gallery_10,
        R.drawable.gallery_11
    )

    private var currentIndex = 0
    private val screenTimer = Handler(Looper.getMainLooper())
    private val preferences by lazy { getSharedPreferences("asmaallah_settings", Context.MODE_PRIVATE) }
    private var screenOnDurationMs: Long = 0L // 0 means keep awake indefinitely
    private val stopKeepingScreenOn = Runnable {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    private lateinit var artworkView: ImageView
    private lateinit var gestureDetector: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        screenOnDurationMs = preferences.getLong("screen_on_duration_ms", 0L)
        applyScreenOnDuration()
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.setBackgroundColor(Color.BLACK)
        hideSystemBars()

        artworkView = ImageView(this).apply {
            setBackgroundColor(Color.BLACK)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setImageResource(artwork[currentIndex])
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(
                artworkView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }

        gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(event: MotionEvent): Boolean = true

                override fun onLongPress(event: MotionEvent) {
                    showScreenOnDurationDialog()
                }

                override fun onFling(
                    start: MotionEvent?,
                    end: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    if (start == null) return false
                    val deltaX = end.x - start.x
                    val deltaY = end.y - start.y
                    val horizontalSwipe = abs(deltaX) > 90f && abs(deltaX) > abs(deltaY) * 1.2f
                    if (!horizontalSwipe) return false

                    if (deltaX < 0f) {
                        showNext()
                    } else {
                        showPrevious()
                    }
                    return true
                }
            }
        )

        // The image itself is the entire interface; a swipe changes the current artwork.
        // Hidden settings entry is handled by GestureDetector.onLongPress.
        // The normal gallery remains completely free of visible controls.

        root.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }

        // currentIndex is deliberately not restored from saved state: every fresh launch starts at item 1.
        setContentView(root)
    }

    override fun onStop() {
        super.onStop()
        screenTimer.removeCallbacks(stopKeepingScreenOn)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // When the app leaves the foreground, the next visit starts from the reference artwork.
        currentIndex = 0
        if (::artworkView.isInitialized) {
            artworkView.setImageResource(artwork[currentIndex])
        }
    }

    override fun onStart() {
        super.onStart()
        if (::artworkView.isInitialized) applyScreenOnDuration()
    }

    private fun applyScreenOnDuration() {
        screenTimer.removeCallbacks(stopKeepingScreenOn)
        if (screenOnDurationMs == 0L) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            screenTimer.postDelayed(stopKeepingScreenOn, screenOnDurationMs)
        }
    }

    private fun showScreenOnDurationDialog() {
        val options = arrayOf(
            "۵ دقیقه",
            "۱۵ دقیقه",
            "۳۰ دقیقه",
            "۱ ساعت",
            "۲ ساعت",
            "همیشه روشن"
        )
        val durations = longArrayOf(
            5L * 60_000L,
            15L * 60_000L,
            30L * 60_000L,
            60L * 60_000L,
            120L * 60_000L,
            0L
        )
        val selected = durations.indexOf(screenOnDurationMs).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("مدت روشن ماندن صفحه")
            .setSingleChoiceItems(options, selected) { dialog, which ->
                screenOnDurationMs = durations[which]
                preferences.edit().putLong("screen_on_duration_ms", screenOnDurationMs).apply()
                applyScreenOnDuration()
                dialog.dismiss()
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun showNext() {
        currentIndex = (currentIndex + 1) % artwork.size
        artworkView.setImageResource(artwork[currentIndex])
    }

    private fun showPrevious() {
        currentIndex = (currentIndex - 1 + artwork.size) % artwork.size
        artworkView.setImageResource(artwork[currentIndex])
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}
