package dev.personal.glyphlab

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.RectF
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Renders the selected video, image, or GIF behind the home and lock screen.
 */
class VideoWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = WallpaperEngine()

    @Suppress("DEPRECATION")
    private inner class WallpaperEngine : Engine() {
        private var player: MediaPlayer? = null
        private var bitmap: Bitmap? = null
        private var movie: AnimatedImageDrawable? = null
        private var surfaceHolder: SurfaceHolder? = null
        private var surfaceReady = false
        private var visible = false
        private var animationScheduled = false
        private var videoLoading = false
        private var videoPrepared = false
        private var gifLoading = false
        private var assetGeneration = 0L

        private val handler = Handler(Looper.getMainLooper())
        private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        /** Screen state, tracked from broadcasts so per-frame checks never need an IPC. */
        private var screenOn = true
        private var screenReceiverRegistered = false
        private val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> screenOn = false
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> screenOn = true
                }
                refreshPlaybackState()
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            screenOn = getSystemService(PowerManager::class.java)?.isInteractive ?: true
            registerReceiver(
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_USER_PRESENT)
                },
                RECEIVER_NOT_EXPORTED,
            )
            screenReceiverRegistered = true
        }

        /** Where Smart crop keeps the picture (0..1 of its width/height); centre for everything else. */
        private var focusX = 0.5f
        private var focusY = 0.5f
        private var drawingFrame = false

        private fun smartCropEnabled(): Boolean =
            WallpaperStore.fitMode(this@VideoWallpaperService) == WallpaperFitMode.SMART_CROP

        /** GIF frames are drawn when the decoder says a new frame is ready, not on a fixed 33 ms timer. */
        private val gifCallback = object : android.graphics.drawable.Drawable.Callback {
            override fun invalidateDrawable(who: android.graphics.drawable.Drawable) {
                val current = movie ?: return
                if (drawingFrame || !animationScheduled || !shouldPlay()) return
                drawingFrame = true
                try {
                    drawMovieFrame(current)
                } finally {
                    drawingFrame = false
                }
            }

            override fun scheduleDrawable(who: android.graphics.drawable.Drawable, what: Runnable, whenMs: Long) {
                handler.postAtTime(what, who, whenMs)
            }

            override fun unscheduleDrawable(who: android.graphics.drawable.Drawable, what: Runnable) {
                handler.removeCallbacks(what, who)
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceHolder = holder
            surfaceReady = true
            // Android's preview surface can be created before the first visibility callback.
            visible = true
            startOrAttachAsset(holder)
            handler.post { refreshPlaybackState() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceHolder = holder
            surfaceReady = true
            if (player == null) {
                drawCurrentAsset()
                handler.post { if (surfaceReady) drawCurrentAsset() }
            }
            refreshPlaybackState()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            surfaceHolder = holder
            surfaceReady = true
            visible = true
            if (player == null && movie == null && bitmap == null) {
                startOrAttachAsset(holder)
            } else {
                if (!videoPrepared && player == null) drawCurrentAsset()
                refreshPlaybackState()
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible && player == null && movie == null && bitmap == null) {
                surfaceHolder?.let { startOrAttachAsset(it) }
            } else {
                refreshPlaybackState()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            surfaceHolder = null
            releaseAsset()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            if (screenReceiverRegistered) {
                unregisterReceiver(screenReceiver)
                screenReceiverRegistered = false
            }
            ioScope.cancel()
            releaseAsset()
            super.onDestroy()
        }

        private fun startOrAttachAsset(holder: SurfaceHolder) {
            val file = WallpaperStore.currentFile(this@VideoWallpaperService) ?: return
            val mimeType = WallpaperStore.mimeType(this@VideoWallpaperService).orEmpty()
            if (mimeType.startsWith("video/") && (player != null || videoLoading)) return
            if (mimeType == "image/gif" && (movie != null || gifLoading)) return
            releaseAsset()
            try {
                if (mimeType.startsWith("video/")) {
                    startVideo(file, holder)
                } else if (mimeType == "image/gif") {
                    startGif(file)
                } else {
                    startImageLoad(file, assetGeneration)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not load wallpaper asset", e)
                releaseAsset()
            }
        }

        /** Decodes and runs Smart crop focus off the main thread, bounded to the longer screen edge. */
        private fun startImageLoad(file: java.io.File, generation: Long) {
            ioScope.launch {
                val metrics = resources.displayMetrics
                val target = max(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)
                val decoded = try {
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        // Hardware bitmaps cannot be drawn by lockCanvas() or read by Smart crop.
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        // Sampling keeps the aspect ratio while still covering the screen.
                        var sample = 1
                        while (min(info.size.width, info.size.height) / (sample * 2) >= target) sample *= 2
                        decoder.setTargetSampleSize(sample)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Could not decode image", e)
                    null
                }
                val focus = if (decoded != null && smartCropEnabled()) {
                    runCatching { WallpaperFocus.find(decoded) }.getOrNull()
                } else {
                    null
                }
                withContext(Dispatchers.Main.immediate) {
                    if (generation != assetGeneration || !surfaceReady) {
                        decoded?.recycle()
                        return@withContext
                    }
                    bitmap?.let { if (!it.isRecycled) it.recycle() }
                    bitmap = decoded
                    focusX = focus?.first ?: 0.5f
                    focusY = focus?.second ?: 0.5f
                    if (decoded != null) drawCurrentAsset()
                }
            }
        }

        private fun startVideo(file: java.io.File, holder: SurfaceHolder) {
            videoLoading = true
            videoPrepared = false
            val generation = assetGeneration
            ioScope.launch {
                val firstFrame = if (smartCropEnabled()) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0)
                    } catch (_: Exception) {
                        null
                    } finally {
                        retriever.release()
                    }
                } else {
                    null
                }
                val focus = firstFrame?.let { runCatching { WallpaperFocus.find(it) }.getOrNull() }
                firstFrame?.recycle()
                withContext(Dispatchers.Main.immediate) {
                    if (generation != assetGeneration || !surfaceReady) return@withContext
                    focusX = focus?.first ?: 0.5f
                    focusY = focus?.second ?: 0.5f
                    startVideoPlayer(file, holder)
                }
            }
        }

        private fun startVideoPlayer(file: java.io.File, holder: SurfaceHolder) {
            try {
                player = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    isLooping = true
                    setVideoScalingMode(
                        when (WallpaperStore.fitMode(this@VideoWallpaperService)) {
                            WallpaperFitMode.FIT -> MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT
                            WallpaperFitMode.FILL, WallpaperFitMode.SMART_CROP ->
                                MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                        },
                    )
                    setVolume(videoVolume(), videoVolume())
                    setOnPreparedListener { prepared ->
                        if (player === prepared) {
                            videoLoading = false
                            videoPrepared = true
                            prepared.setSurface(holder.surface)
                            bitmap?.let { if (!it.isRecycled) it.recycle() }
                            bitmap = null
                            if (shouldPlay()) {
                                try {
                                    prepared.start()
                                } catch (e: Exception) {
                                    Log.e(TAG, "Playback could not start after prepare", e)
                                }
                            }
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.e(TAG, "Video playback failed: $what/$extra")
                        videoLoading = false
                        releaseAsset()
                        true
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                videoLoading = false
                Log.e(TAG, "Could not start video wallpaper", e)
                releaseAsset()
            }
        }

        private fun startGif(file: java.io.File) {
            gifLoading = true
            val generation = assetGeneration
            Thread {
                val decoded = try {
                    ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) as? AnimatedImageDrawable
                } catch (e: Exception) {
                    Log.e(TAG, "Could not decode GIF", e)
                    null
                }
                // Focus comes from the first frame, drawn small; worked out here, off the main thread.
                val gifFocus = decoded?.let { firstFrameFocus(it) }
                handler.post {
                    if (generation != assetGeneration || !surfaceReady) {
                        decoded?.stop()
                        return@post
                    }
                    gifLoading = false
                    focusX = gifFocus?.first ?: 0.5f
                    focusY = gifFocus?.second ?: 0.5f
                    decoded?.callback = gifCallback
                    movie = decoded
                    if (movie == null) {
                        Log.e(TAG, "Could not decode GIF")
                        return@post
                    }
                    movie?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    refreshPlaybackState()
                }
            }.start()
        }

        private fun refreshPlaybackState() {
            val current = player
            if (current != null) {
                if (!videoPrepared) return
                val volume = videoVolume()
                try {
                    current.setVolume(volume, volume)
                } catch (e: Exception) {
                    Log.w(TAG, "Could not update wallpaper volume", e)
                }
                val shouldPlay = shouldPlay()
                try {
                    if (shouldPlay && !current.isPlaying) {
                        current.start()
                    } else if (!shouldPlay && current.isPlaying) {
                        current.pause()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Could not toggle video playback", e)
                }
                return
            }

            if (movie != null) {
                if (shouldPlay()) {
                    if (!animationScheduled) {
                        movie?.start()
                        animationScheduled = true
                        drawCurrentAsset()
                    }
                } else {
                    stopAnimation()
                    drawCurrentAsset()
                }
            } else {
                drawCurrentAsset()
            }
        }

        /**
         * Battery: decode/draw only when someone can see (or hear) it.
         * - Visible: always play.
         * - "Keep running when locked": keep playing on the lock screen only, never behind apps
         *   on an unlocked phone.
         * - Screen off: nothing can be seen, so stop, unless a video's sound is meant to keep
         *   playing while locked.
         */
        private fun shouldPlay(): Boolean {
            if (!surfaceReady) return false
            if (visible) return true
            val context = this@VideoWallpaperService
            if (!WallpaperStore.keepRunningWhenLocked(context)) return false
            val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: false
            if (!locked) return false
            if (!screenOn) {
                return player != null &&
                    WallpaperStore.soundEnabled(context) &&
                    WallpaperStore.soundWhileLocked(context)
            }
            return true
        }

        private fun videoVolume(): Float = if (
            WallpaperStore.soundEnabled(this@VideoWallpaperService) &&
            (visible || WallpaperStore.soundWhileLocked(this@VideoWallpaperService))
        ) 1f else 0f

        private fun stopAnimation() {
            if (animationScheduled) {
                animationScheduled = false
                movie?.stop()
            }
        }

        private fun drawCurrentAsset() {
            movie?.let { drawMovieFrame(it) }
                ?: bitmap?.let { drawBitmapFrame(it) }
        }

        private fun drawMovieFrame(currentMovie: AnimatedImageDrawable) {
            drawToSurface { canvas ->
                val drawWidth = currentMovie.intrinsicWidth * scaleFor(
                    canvas.width,
                    canvas.height,
                    currentMovie.intrinsicWidth,
                    currentMovie.intrinsicHeight,
                )
                val scale = drawWidth / currentMovie.intrinsicWidth.coerceAtLeast(1)
                val drawHeight = currentMovie.intrinsicHeight * scale
                val left = ((canvas.width - drawWidth) * offsetFraction(focusX)).toInt()
                val top = ((canvas.height - drawHeight) * offsetFraction(focusY)).toInt()
                currentMovie.setBounds(left, top, left + drawWidth.toInt(), top + drawHeight.toInt())
                currentMovie.draw(canvas)
            }
        }

        /** Fit stays centred; the crop modes slide the cut by the focus (same rule as the preview). */
        private fun offsetFraction(focus: Float): Float =
            if (WallpaperStore.fitMode(this@VideoWallpaperService) == WallpaperFitMode.FIT) 0.5f else focus

        private fun firstFrameFocus(gif: AnimatedImageDrawable): Pair<Float, Float>? {
            if (WallpaperStore.fitMode(this@VideoWallpaperService) != WallpaperFitMode.SMART_CROP) return null
            val w = gif.intrinsicWidth.coerceAtLeast(1)
            val h = gif.intrinsicHeight.coerceAtLeast(1)
            val k = min(1f, 256f / max(w, h))
            val frame = Bitmap.createBitmap((w * k).toInt().coerceAtLeast(2), (h * k).toInt().coerceAtLeast(2), Bitmap.Config.ARGB_8888)
            return try {
                gif.setBounds(0, 0, frame.width, frame.height)
                gif.draw(Canvas(frame))
                WallpaperFocus.find(frame)
            } finally {
                frame.recycle()
            }
        }

        private fun scaleFor(canvasWidth: Int, canvasHeight: Int, mediaWidth: Int, mediaHeight: Int): Float {
            val widthScale = canvasWidth.toFloat() / mediaWidth.coerceAtLeast(1)
            val heightScale = canvasHeight.toFloat() / mediaHeight.coerceAtLeast(1)
            return when (WallpaperStore.fitMode(this@VideoWallpaperService)) {
                WallpaperFitMode.FIT -> min(widthScale, heightScale)
                WallpaperFitMode.FILL, WallpaperFitMode.SMART_CROP -> max(widthScale, heightScale)
            }
        }

        private fun drawBitmapFrame(currentBitmap: Bitmap) {
            drawToSurface { canvas ->
                val scale = scaleFor(
                    canvas.width,
                    canvas.height,
                    currentBitmap.width,
                    currentBitmap.height,
                )
                val drawWidth = currentBitmap.width * scale
                val drawHeight = currentBitmap.height * scale
                val left = (canvas.width - drawWidth) * offsetFraction(focusX)
                val top = (canvas.height - drawHeight) * offsetFraction(focusY)
                canvas.drawBitmap(
                    currentBitmap,
                    null,
                    RectF(left, top, left + drawWidth, top + drawHeight),
                    paint,
                )
            }
        }

        private fun drawToSurface(draw: (Canvas) -> Unit) {
            val holder = surfaceHolder ?: return
            if (!holder.surface.isValid) {
                handler.postDelayed({ if (surfaceReady) drawCurrentAsset() }, SURFACE_RETRY_DELAY_MS)
                return
            }
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                canvas?.drawColor(Color.BLACK)
                canvas?.let(draw)
            } catch (e: Exception) {
                Log.w(TAG, "Could not draw wallpaper frame", e)
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas)
            }
        }

        private fun releaseAsset() {
            assetGeneration++
            gifLoading = false
            stopAnimation()
            player?.let {
                try {
                    it.stop()
                } catch (e: Exception) {
                    Log.w(TAG, "Player was already stopped", e)
                }
                it.release()
            }
            player = null
            videoLoading = false
            videoPrepared = false
            movie?.callback = null
            movie?.stop()
            movie = null
            bitmap?.let { if (!it.isRecycled) it.recycle() }
            bitmap = null
        }
    }

    private companion object {
        const val TAG = "VideoWallpaper"
        const val SURFACE_RETRY_DELAY_MS = 100L
    }
}
