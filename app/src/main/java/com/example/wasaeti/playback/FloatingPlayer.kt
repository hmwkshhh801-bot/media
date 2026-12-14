package com.example.wasaeti.playback

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.wasaeti.MainActivity
import com.example.wasaeti.R

/**
 * A small floating video window that stays over other apps, the way the reference player
 * does it. It needs the draw-over-other-apps permission, and it drives the same media
 * session as the full player, so the film never stops or restarts when it moves here.
 */
object FloatingPlayer {

    private var window: FrameLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var controller: MediaController? = null
    private var playerView: PlayerView? = null

    fun canShow(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    /** The screen that asks the phone for the permission. */
    fun permissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:" + context.packageName),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun isShowing(): Boolean = window != null

    @SuppressLint("ClickableViewAccessibility")
    /** The player and its window may only be touched on the main thread. */
    private fun requireMain() {
        check(android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            "The floating window may only be touched on the main thread"
        }
    }

    fun show(context: Context) {
        requireMain()
        if (window != null) return
        if (!canShow(context)) return
        val app = context.applicationContext
        val manager = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = app.resources.displayMetrics
        val width = (metrics.widthPixels * 0.62f).toInt().coerceAtLeast(240)
        val height = (width * 9f / 16f).toInt()

        val root = FrameLayout(app)
        root.setBackgroundColor(Color.BLACK)
        // Nothing is drawn until the player really has the video, so the window can never
        // appear as an empty black box over the app.
        root.visibility = View.INVISIBLE

        val view = PlayerView(app).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            setShutterBackgroundColor(Color.BLACK)
            keepScreenOn = true
        }
        root.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        // The window carries its own controls: play or pause, the neighbouring videos,
        // closing it, and going back to the full player.
        val controls = android.widget.LinearLayout(app).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(120, 0, 0, 0))
            gravity = Gravity.CENTER
        }

        fun control(icon: Int, description: String, action: () -> Unit) {
            val button = ImageButton(app).apply {
                setImageResource(icon)
                background = null
                contentDescription = description
                setColorFilter(Color.WHITE)
                setOnClickListener { action() }
            }
            controls.addView(button, android.widget.LinearLayout.LayoutParams(dp(app, 38), dp(app, 34)))
        }

        control(android.R.drawable.ic_media_previous, app.getString(R.string.player_previous)) {
            controller?.let { if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem() }
        }
        val playButton = ImageButton(app).apply {
            setImageResource(android.R.drawable.ic_media_pause)
            background = null
            contentDescription = app.getString(R.string.player_pause)
            setColorFilter(Color.WHITE)
            setOnClickListener {
                controller?.let { player ->
                    if (player.isPlaying) player.pause() else player.play()
                }
            }
        }
        controls.addView(playButton, android.widget.LinearLayout.LayoutParams(dp(app, 38), dp(app, 34)))
        control(android.R.drawable.ic_media_next, app.getString(R.string.player_next)) {
            controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
        }
        control(android.R.drawable.ic_menu_close_clear_cancel, app.getString(R.string.player_close_float)) {
            hide(app)
        }
        root.addView(
            controls,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(app, 34),
            ).apply {
                gravity = Gravity.BOTTOM
            },
        )

        val layout = WindowManager.LayoutParams(
            width,
            height,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - width - dp(app, 12)
            y = dp(app, 80)
        }

        // Dragging moves the window, pinching resizes it, a double tap flips between a
        // small and a large window, and a single tap brings the app back.
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        val scaleDetector = android.view.ScaleGestureDetector(
            app,
            object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                    val widest = metrics.widthPixels
                    val next = (layout.width * detector.scaleFactor).toInt()
                        .coerceIn(dp(app, 160), widest)
                    layout.width = next
                    layout.height = (next * 9f / 16f).toInt()
                    runCatching { manager.updateViewLayout(root, layout) }
                    return true
                }
            },
        )

        val tapDetector = android.view.GestureDetector(
            app,
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
                    val videoId = controller?.currentMediaItem?.mediaId?.toLongOrNull()
                    runCatching {
                        app.startActivity(
                            Intent(app, MainActivity::class.java)
                                .putExtra(MainActivity.EXTRA_OPEN_PLAYER, videoId ?: 0L)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        )
                    }
                    hide(app)
                    return true
                }

                override fun onDoubleTap(event: MotionEvent): Boolean {
                    val widest = metrics.widthPixels
                    val small = (widest * 0.42f).toInt()
                    val large = (widest * 0.78f).toInt()
                    val next = if (layout.width > (widest * 0.6f)) small else large
                    layout.width = next
                    layout.height = (next * 9f / 16f).toInt()
                    runCatching { manager.updateViewLayout(root, layout) }
                    return true
                }
            },
        )

        root.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            if (!scaleDetector.isInProgress) tapDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = layout.x
                    startY = layout.y
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress) {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (kotlin.math.abs(dx) > dp(app, 6) || kotlin.math.abs(dy) > dp(app, 6)) {
                            moved = true
                            layout.x = startX + dx.toInt()
                            layout.y = startY + dy.toInt()
                            runCatching { manager.updateViewLayout(root, layout) }
                        }
                    }
                }
            }
            true
        }

        runCatching {
            manager.addView(root, layout)
        }.onFailure { return }

        window = root
        params = layout
        playerView = view

        // The same session the full player uses, so nothing restarts.
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                val built = runCatching { future.get() }.getOrNull()
                controller = built
                view.player = built
                built?.addListener(object : androidx.media3.common.Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == androidx.media3.common.Player.STATE_READY) {
                            root.visibility = View.VISIBLE
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        hide(app)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playButton.setImageResource(
                            if (isPlaying) {
                                android.R.drawable.ic_media_pause
                            } else {
                                android.R.drawable.ic_media_play
                            },
                        )
                    }
                })
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    fun hide(context: Context) {
        requireMain()
        val app = context.applicationContext
        val manager = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        playerView?.player = null
        playerView = null
        controller?.release()
        controller = null
        window?.let { view ->
            runCatching { manager.removeView(view) }
        }
        window = null
        params = null
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    /** True when the floating window is on screen and belongs to this app. */
    fun showing(): Boolean = window?.isAttachedToWindow == true
}
