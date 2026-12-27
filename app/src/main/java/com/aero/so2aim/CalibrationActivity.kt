package com.aero.so2aim

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

class CalibrationActivity : AppCompatActivity() {
    private var srcBmp: Bitmap? = null
    private val cfg = HsvConfig()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OpenCVLoader.initLocal()
        setContentView(R.layout.activity_calibration)
        val loaded = HsvConfig.load(this)
        cfg.hMin = loaded.hMin; cfg.hMax = loaded.hMax
        cfg.sMin = loaded.sMin; cfg.sMax = loaded.sMax
        cfg.vMin = loaded.vMin; cfg.vMax = loaded.vMax

        fun bind(sbId: Int, tvId: Int, initial: Int, set: (Int) -> Unit) {
            val sb = findViewById<SeekBar>(sbId)
            val tv = findViewById<TextView>(tvId)
            sb.max = 255; sb.progress = initial; tv.text = "$initial"
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    tv.text = "$p"; set(p); refresh()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        bind(R.id.sbHMin, R.id.tvHMin, cfg.hMin) { cfg.hMin = it }
        bind(R.id.sbHMax, R.id.tvHMax, cfg.hMax) { cfg.hMax = it }
        bind(R.id.sbSMin, R.id.tvSMin, cfg.sMin) { cfg.sMin = it }
        bind(R.id.sbVMin, R.id.tvVMin, cfg.vMin) { cfg.vMin = it }

        findViewById<Button>(R.id.btnPick).setOnClickListener {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            }
            startActivityForResult(i, 2002)
        }
        findViewById<Button>(R.id.btnSave).setOnClickListener {
            cfg.smooth = loaded.smooth; cfg.fovFraction = loaded.fovFraction
            cfg.minArea = loaded.minArea; cfg.aimEnabled = loaded.aimEnabled
            cfg.save(this); finish()
        }
    }

    private fun refresh() {
        val b = srcBmp ?: return
        val mat = Mat()
        Utils.bitmapToMat(b, mat)
        val hsv = Mat()
        Imgproc.cvtColor(mat, hsv, Imgproc.COLOR_RGB2HSV)
        val lower = Mat(1, 1, hsv.type(), org.opencv.core.Scalar(cfg.hMin.toDouble(), cfg.sMin.toDouble(), cfg.vMin.toDouble()))
        val upper = Mat(1, 1, hsv.type(), org.opencv.core.Scalar(cfg.hMax.toDouble(), cfg.sMax.toDouble(), cfg.vMax.toDouble()))
        val mask = Mat()
        org.opencv.core.Core.inRange(hsv, lower, upper, mask)
        val out = Mat()
        mat.copyTo(out, mask)
        val res = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(out, res)
        findViewById<ImageView>(R.id.ivPreview).setImageBitmap(res)
        mat.release(); hsv.release(); lower.release(); upper.release(); mask.release(); out.release()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 2002 && resultCode == RESULT_OK && data?.data != null) {
            srcBmp = contentResolver.openInputStream(data.data!!)?.use { BitmapFactory.decodeStream(it) }
            refresh()
        }
    }
}
