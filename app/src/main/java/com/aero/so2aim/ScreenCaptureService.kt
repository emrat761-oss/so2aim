package com.aero.so2aim

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import java.nio.ByteBuffer

object ScreenCaptureServiceHolder {
    @Volatile var service: ScreenCaptureService? = null
}

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var vDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private lateinit var overlay: OverlayView
    private val handler = Handler(Looper.getMainLooper())
    private var cvReady = false
    private var frameSkip = 0
    @Volatile private var lastTarget: Target? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ScreenCaptureServiceHolder.service = this
        cvReady = OpenCVLoader.initLocal()
        startForeground(1, buildNotification())
        overlay = OverlayView(this)
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(overlay, lp)
    }

    private fun buildNotification(): Notification {
        val ch = NotificationChannel("cap", "Capture", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return Notification.Builder(this, "cap")
            .setContentTitle("SO2 Aim")
            .setContentText("Захват экрана активен")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra("resultCode", -1) ?: -1
        val data = intent?.getParcelableExtra<Intent>("data")
        if (resultCode == -1 || data == null) { stopSelf(); return START_NOT_STICKY }
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(resultCode, data)
        val dm = resources.displayMetrics
        val w = dm.widthPixels; val h = dm.heightPixels; val dpi = dm.densityDpi
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        vDisplay = projection?.createVirtualDisplay(
            "cap", w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, handler
        )
        reader?.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (frameSkip++ % 2 != 0) return@setOnImageAvailableListener
                val cfg = HsvConfig.load(this)
                if (!cfg.aimEnabled) return@setOnImageAvailableListener
                val plane = img.planes[0]
                val buf: ByteBuffer = plane.buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                val mat = Mat(img.height, img.width, CvType.CV_8UC4)
                mat.put(0, 0, bytes)
                val rgb = Mat()
                Imgproc.cvtColor(mat, rgb, Imgproc.COLOR_RGBA2RGB)
                val t = VisionPipeline.detect(rgb, cfg)
                lastTarget = t
                overlay.setTarget(t, img.width, img.height)
                mat.release(); rgb.release()
            } catch (_: Throwable) {
            } finally { img.close() }
        }, handler)
        return START_STICKY
    }

    fun currentTarget(): Target? = lastTarget

    override fun onDestroy() {
        ScreenCaptureServiceHolder.service = null
        vDisplay?.release(); reader?.close(); projection?.stop()
        try { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(overlay) } catch (_: Throwable) {}
        super.onDestroy()
    }
}
