package com.lyang.fitness.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Offscreen OpenGL ES 3.0 thumbnail renderer for real 3D exercise previews.
 *
 * Uses a single dedicated background EGL PBuffer + exercise-player's internal Stage renderer,
 * with 2-level caching (in-memory [LruCache] + persistent WebP disk cache) so scrolling
 * and reopening the Exercise Library stays 120fps with zero GLSurfaceViews in lists.
 */
object ExerciseThumbnailRenderer {
    private const val THUMB_WIDTH = 168
    private const val THUMB_HEIGHT = 200
    private const val CACHE_DIR_NAME = "exercise_3d_thumbs_v2"

    @Volatile
    private var paused: Boolean = false
    private val pauseLock = Object()

    fun setPaused(isPaused: Boolean) {
        if (paused == isPaused) return
        paused = isPaused
        if (!isPaused) {
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
        }
    }

    private fun awaitUnpaused() {
        if (!paused) return
        synchronized(pauseLock) {
            while (paused) {
                runCatching { pauseLock.wait(250L) }
            }
        }
    }

    private val memoryCache = LruCache<String, ImageBitmap>(120)
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ImageBitmap?>>()
    private val glExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "Lyang3DThumbGL").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }

    // GL-thread-only state
    private var eglInitialized = false
    private var eglFailed = false
    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var stageRenderer: GLSurfaceView.Renderer? = null
    private var pixelBuffer: ByteBuffer? = null
    private var rowPixels: IntArray? = null
    private var flippedPixels: IntArray? = null
    private val pictureCache = mutableMapOf<ExerciseSex, Any>()

    private class PlayerBridge(
        val filesMethod: Method,
        val pictureMethod: Method,
        val pictureCompanion: Any,
        val pictureDecodeMethod: Method,
        val sceneCtor: Constructor<*>,
        val stageEventsClass: Class<*>,
        val stageCtor: Constructor<*>,
        val stageSetTheme: Method,
        val stageSetAccent: Method,
        val stageSetMuscle: Method,
        val stageGetPlayback: Method,
        val playbackSetPlaying: Method,
        val stageShow: Method,
        val stageSeek: Method,
    )

    private val bridge: PlayerBridge? by lazy {
        runCatching {
            val clipFilesCls = Class.forName("app.talktofit.exerciseplayer.ClipFiles")
            val pictureCls = Class.forName("app.talktofit.exerciseplayer.Picture")
            val pictureCompanionCls = Class.forName("app.talktofit.exerciseplayer.Picture\$Companion")
            val sceneCls = Class.forName("app.talktofit.exerciseplayer.Scene")
            val stageCls = Class.forName("app.talktofit.exerciseplayer.Stage")
            val stageEventsCls = Class.forName("app.talktofit.exerciseplayer.Stage\$Events")
            val playbackCls = Class.forName("app.talktofit.exerciseplayer.Playback")

            val pictureCompanion = pictureCls.getField("Companion").get(null)
                ?: return@runCatching null

            PlayerBridge(
                filesMethod = ExerciseLibrary::class.java.getDeclaredMethod(
                    "files\$player",
                    String::class.java,
                    ExerciseSex::class.java,
                ).apply { isAccessible = true },
                pictureMethod = ExerciseLibrary::class.java.getDeclaredMethod(
                    "picture\$player",
                    ExerciseSex::class.java,
                ).apply { isAccessible = true },
                pictureCompanion = pictureCompanion,
                pictureDecodeMethod = pictureCompanionCls.getMethod("decode", ByteArray::class.java),
                sceneCtor = sceneCls.getConstructor(clipFilesCls, pictureCls, List::class.java),
                stageEventsClass = stageEventsCls,
                stageCtor = stageCls.getConstructor(stageEventsCls),
                stageSetTheme = stageCls.getMethod("setTheme", ExerciseTheme::class.java),
                stageSetAccent = stageCls.getMethod("setAccent", Int::class.javaPrimitiveType),
                stageSetMuscle = stageCls.getMethod("setMuscle", Int::class.javaPrimitiveType),
                stageGetPlayback = stageCls.getMethod("getPlayback"),
                playbackSetPlaying = playbackCls.getMethod("setPlaying", Boolean::class.javaPrimitiveType),
                stageShow = stageCls.getMethod("show", sceneCls),
                stageSeek = stageCls.getMethod("seek", Int::class.javaPrimitiveType),
            )
        }.getOrNull()
    }

    fun cacheKey(exerciseId: String, sex: ExerciseSex, isDark: Boolean): String {
        val sexTag = if (sex == ExerciseSex.FEMALE) "f" else "m"
        val themeTag = if (isDark) "d" else "l"
        return "${exerciseId}_${sexTag}_${themeTag}"
    }

    fun getCached(exerciseId: String, sex: ExerciseSex, isDark: Boolean): ImageBitmap? {
        return memoryCache.get(cacheKey(exerciseId, sex, isDark))
    }

    suspend fun loadOrRender(
        context: Context,
        library: ExerciseLibrary,
        exercise: Exercise,
        sex: ExerciseSex,
        isDark: Boolean,
        accentArgb: Int,
    ): ImageBitmap? {
        val key = cacheKey(exercise.id, sex, isDark)
        memoryCache.get(key)?.let { return it }

        val existing = inFlight[key]
        if (existing != null) return existing.await()

        val deferred = CompletableDeferred<ImageBitmap?>()
        val prev = inFlight.putIfAbsent(key, deferred)
        if (prev != null) return prev.await()

        try {
            // 1. Try disk cache first on IO dispatcher
            val cacheFile = diskFile(context, key)
            val fromDisk = withContext(Dispatchers.IO) {
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath)?.asImageBitmap() }.getOrNull()
                } else {
                    null
                }
            }
            if (fromDisk != null) {
                memoryCache.put(key, fromDisk)
                deferred.complete(fromDisk)
                return fromDisk
            }

            // 2. Render offscreen on dedicated GL thread (cancellable & yields GPU to UI animations)
            val rendered = CompletableDeferred<Bitmap?>()
            glExecutor.execute {
                if (rendered.isCancelled || deferred.isCancelled) {
                    rendered.complete(null)
                    return@execute
                }
                awaitUnpaused()
                if (rendered.isCancelled || deferred.isCancelled) {
                    rendered.complete(null)
                    return@execute
                }
                val bmp = runCatching {
                    renderOnGlThread(
                        library = library,
                        exercise = exercise,
                        sex = sex,
                        isDark = isDark,
                        accentArgb = accentArgb,
                    )
                }.getOrNull()
                rendered.complete(bmp)
                // Brief breather so Android's UI RenderThread always gets GPU time between thumbnails
                runCatching { Thread.sleep(16L) }
            }
            val bitmap = rendered.await()
            val imageBitmap = bitmap?.asImageBitmap()
            if (bitmap != null && imageBitmap != null) {
                memoryCache.put(key, imageBitmap)
                withContext(Dispatchers.IO) {
                    runCatching {
                        cacheFile.parentFile?.mkdirs()
                        FileOutputStream(cacheFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, out)
                        }
                    }
                }
            }
            deferred.complete(imageBitmap)
            return imageBitmap
        } catch (_: Throwable) {
            deferred.complete(null)
            return null
        } finally {
            inFlight.remove(key, deferred)
        }
    }

    private fun diskFile(context: Context, key: String): File {
        val safeName = key.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(File(context.cacheDir, CACHE_DIR_NAME), "$safeName.webp")
    }

    private fun ensureEglInitialized(b: PlayerBridge): Boolean {
        if (eglInitialized) return true
        if (eglFailed) return false

        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) {
            eglFailed = true
            return false
        }
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
            eglFailed = true
            return false
        }

        val config = chooseEglConfig(display, depthBits = 24)
            ?: chooseEglConfig(display, depthBits = 16)
        if (config == null) {
            eglFailed = true
            return false
        }

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
            EGL14.EGL_NONE,
        )
        val glContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        if (glContext == null || glContext == EGL14.EGL_NO_CONTEXT) {
            eglFailed = true
            return false
        }

        val surfaceAttribs = intArrayOf(
            EGL14.EGL_WIDTH, THUMB_WIDTH,
            EGL14.EGL_HEIGHT, THUMB_HEIGHT,
            EGL14.EGL_NONE,
        )
        val surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttribs, 0)
        if (surface == null || surface == EGL14.EGL_NO_SURFACE) {
            EGL14.eglDestroyContext(display, glContext)
            eglFailed = true
            return false
        }

        if (!EGL14.eglMakeCurrent(display, surface, surface, glContext)) {
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, glContext)
            eglFailed = true
            return false
        }

        eglDisplay = display
        eglContext = glContext
        eglSurface = surface

        val eventsProxy = Proxy.newProxyInstance(
            b.stageEventsClass.classLoader,
            arrayOf(b.stageEventsClass),
        ) { _, _, _ -> null }

        val createdRenderer = b.stageCtor.newInstance(eventsProxy) as? GLSurfaceView.Renderer
        if (createdRenderer == null) {
            eglFailed = true
            return false
        }
        createdRenderer.onSurfaceCreated(null, null)
        createdRenderer.onSurfaceChanged(null, THUMB_WIDTH, THUMB_HEIGHT)
        stageRenderer = createdRenderer

        pixelBuffer = ByteBuffer.allocateDirect(THUMB_WIDTH * THUMB_HEIGHT * 4)
            .order(ByteOrder.nativeOrder())
        rowPixels = IntArray(THUMB_WIDTH * THUMB_HEIGHT)
        flippedPixels = IntArray(THUMB_WIDTH * THUMB_HEIGHT)

        eglInitialized = true
        return true
    }

    private fun chooseEglConfig(display: EGLDisplay, depthBits: Int): EGLConfig? {
        val attribs = intArrayOf(
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, depthBits,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfig = IntArray(1)
        return if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, numConfig, 0) && numConfig[0] > 0) {
            configs[0]
        } else {
            null
        }
    }

    private fun renderOnGlThread(
        library: ExerciseLibrary,
        exercise: Exercise,
        sex: ExerciseSex,
        isDark: Boolean,
        accentArgb: Int,
    ): Bitmap? {
        val b = bridge ?: return null
        if (!ensureEglInitialized(b)) return null
        val renderer = stageRenderer ?: return null
        val buf = pixelBuffer ?: return null
        val rawInts = rowPixels ?: return null
        val outInts = flippedPixels ?: return null

        val clipFiles = b.filesMethod.invoke(library, exercise.id, sex) ?: return null
        val picture = pictureCache.getOrPut(sex) {
            val bytes = b.pictureMethod.invoke(library, sex) as ByteArray
            b.pictureDecodeMethod.invoke(b.pictureCompanion, bytes)!!
        }
        val opacity = exercise.muscles.map { 0.8f * it.share }
        val scene = b.sceneCtor.newInstance(clipFiles, picture, opacity)

        b.stageSetTheme.invoke(renderer, if (isDark) ExerciseTheme.DARK else ExerciseTheme.LIGHT)
        b.stageSetAccent.invoke(renderer, accentArgb)
        b.stageSetMuscle.invoke(renderer, 0)
        val playback = b.stageGetPlayback.invoke(renderer)
        if (playback != null) {
            b.playbackSetPlaying.invoke(playback, false)
        }
        b.stageShow.invoke(renderer, scene)

        // Pick a clear mid-exercise action pose (approx 35% into the rep)
        val maxFrame = (exercise.frames - 1).coerceAtLeast(0)
        val targetFrame = ((exercise.frames * 35) / 100).coerceIn(0, maxFrame)
        b.stageSeek.invoke(renderer, targetFrame)
        renderer.onDrawFrame(null)

        buf.rewind()
        GLES30.glReadPixels(
            0,
            0,
            THUMB_WIDTH,
            THUMB_HEIGHT,
            GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE,
            buf,
        )
        buf.rewind()
        buf.asIntBuffer().get(rawInts)

        // Flip vertically (OpenGL bottom-left -> Android top-left) and convert ABGR -> ARGB
        for (y in 0 until THUMB_HEIGHT) {
            val srcRow = y * THUMB_WIDTH
            val dstRow = (THUMB_HEIGHT - 1 - y) * THUMB_WIDTH
            for (x in 0 until THUMB_WIDTH) {
                val rgba = rawInts[srcRow + x]
                val r = rgba and 0xFF
                val g = (rgba ushr 8) and 0xFF
                val bCh = (rgba ushr 16) and 0xFF
                val a = (rgba ushr 24) and 0xFF
                outInts[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or bCh
            }
        }

        val bitmap = Bitmap.createBitmap(THUMB_WIDTH, THUMB_HEIGHT, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(outInts, 0, THUMB_WIDTH, 0, 0, THUMB_WIDTH, THUMB_HEIGHT)
        return bitmap
    }
}
