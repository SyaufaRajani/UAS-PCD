package com.tomato.detector

import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.pytorch.IValue
import org.pytorch.LiteModuleLoader
import org.pytorch.Module
import org.pytorch.Tensor
import java.io.File
import kotlin.math.exp

class MainActivity : AppCompatActivity() {
    private lateinit var module: Module
    private lateinit var classes: List<String>
    private val S = 224
    private val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val std = floatArrayOf(0.229f, 0.224f, 0.225f)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); setContentView(R.layout.activity_main)
        // model dicopy dari assets ke storage internal (LiteModuleLoader butuh path file)
        val f = File(filesDir, "alexnet_tomato.ptl")
        if (!f.exists() || f.length() == 0L) assets.open("alexnet_tomato.ptl").use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        module = LiteModuleLoader.load(f.absolutePath)
        val arr = JSONArray(assets.open("classes.json").bufferedReader().readText())
        classes = List(arr.length()) { arr.getString(it) }

        val pickGallery = registerForActivityResult(ActivityResultContracts.GetContent()) { u: Uri? ->
            u?.let { contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s)?.let(::run) } } }
        val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bm -> bm?.let(::run) }
        findViewById<Button>(R.id.btnGallery).setOnClickListener { pickGallery.launch("image/*") }
        findViewById<Button>(R.id.btnCamera).setOnClickListener { takePhoto.launch(null) }
    }

    private fun run(src: Bitmap) {
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        val rs = Bitmap.createScaledBitmap(bmp, S, S, true)   // stretch, sama seperti saat training
        val px = IntArray(S * S); rs.getPixels(px, 0, S, 0, 0, S, S)
        val data = FloatArray(3 * S * S)
        for (i in px.indices) {
            data[i] = (((px[i] shr 16 and 255) / 255f) - mean[0]) / std[0]
            data[S * S + i] = (((px[i] shr 8 and 255) / 255f) - mean[1]) / std[1]
            data[2 * S * S + i] = (((px[i] and 255) / 255f) - mean[2]) / std[2]
        }
        val out = module.forward(IValue.from(Tensor.fromBlob(data, longArrayOf(1, 3, S.toLong(), S.toLong())))).toTensor().dataAsFloatArray
        val n = classes.size
        val mx = out.take(n).max(); val ex = out.take(n).map { exp((it - mx).toDouble()) }; val sum = ex.sum()
        val k = ex.indices.maxByOrNull { ex[it] }!!
        val x1 = minOf(out[n], out[n + 2]); val x2 = maxOf(out[n], out[n + 2])
        val y1 = minOf(out[n + 1], out[n + 3]); val y2 = maxOf(out[n + 1], out[n + 3])
        val c = Canvas(bmp); val w = bmp.width.toFloat(); val h = bmp.height.toFloat()
        val p = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = w / 100f }
        c.drawRect(x1 * w, y1 * h, x2 * w, y2 * h, p)
        findViewById<ImageView>(R.id.img).setImageBitmap(bmp)
        findViewById<TextView>(R.id.result).text = "%s (%.1f%%)".format(classes[k], 100 * ex[k] / sum)
    }
}
