package dev.personal.glyphlab

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.RectF
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder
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
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        private val frameRunnable = object : Runnable {
            override fun run() {
                val currentMovie = movie ?: return
                if (!shouldPlay()) {
                    animationScheduled = false
                    drawMovieFrame(currentMovie)
                    return
                }
                drawMovieFrame(currentMovie)
                handler.postDelayed(this, GIF_FRAME_INTERVAL_MS)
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
                    bitmap = BitmapFactory.decodeFile(file.absolutePath)
                        ?: throw IllegalStateException("Could not decode image")
                    drawCurrentAsset()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not load wallpaper asset", e)
                releaseAsset()
            }
        }

        private fun startVideo(file: java.io.File, holder: SurfaceHolder) {
            videoLoading = true
            videoPrepared = false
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
                handler.post {
                    if (generation != assetGeneration || !surfaceReady) {
                        decoded?.stop()
                        return@post
                    }
                    gifLoading = false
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
                        handler.post(frameRunnable)
                    }
                } else {
                    stopAnimation()
                    drawCurrentAsset()
                }
            } else {
                drawCurrentAsset()
            }
        }

        private fun shouldPlay(): Boolean =
            surfaceReady && (visible || WallpaperStore.keepRunningWhenLocked(this@VideoWallpaperService))

        private fun videoVolume(): Float = if (
            WallpaperStore.soundEnabled(this@VideoWallpaperService) &&
            (visible || WallpaperStore.soundWhileLocked(this@VideoWallpaperService))
        ) 1f else 0f

        private fun stopAnimation() {
            if (animationScheduled) {
                handler.removeCallbacks(frameRunnable)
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
                currentMovie.setBounds(
                    ((canvas.width - drawWidth) / 2f).toInt(),
                    ((canvas.height - drawHeight) / 2f).toInt(),
                    ((canvas.width + drawWidth) / 2f).toInt(),
                    ((canvas.height + drawHeight) / 2f).toInt(),
                )
                currentMovie.draw(canvas)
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
                canvas.drawBitmap(
                    currentBitmap,
                    null,
                    RectF(
                        (canvas.width - drawWidth) / 2f,
                        (canvas.height - drawHeight) / 2f,
                        (canvas.width + drawWidth) / 2f,
                        (canvas.height + drawHeight) / 2f,
                    ),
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
            movie?.stop()
            movie = null
            bitmap?.let { if (!it.isRecycled) it.recycle() }
            bitmap = null
        }
    }

    private companion object {
        const val TAG = "VideoWallpaper"
        const val GIF_FRAME_INTERVAL_MS = 33L
        const val SURFACE_RETRY_DELAY_MS = 100L
    }
}
