package com.example.pokedexbinder

import android.app.Activity
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

// Card scanner text reading with Google ML Kit (on-device, works offline).
// The page calls AndroidOcr.read(id, jpegDataUrl, "lat,zh,ja,ko") and gets the
// result back through window.__ocrDone(id, json). Called from JavaScript, so
// Android Studio may wrongly say these methods are "never used".
class CardOcr(private val act: Activity, private val web: WebView) {

    private val readers: Map<String, TextRecognizer> by lazy {
        mapOf(
            "lat" to TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
            "zh" to TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()),
            "ja" to TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build()),
            "ko" to TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        )
    }

    @Suppress("unused")
    @JavascriptInterface
    fun available(): Boolean = true

    @Suppress("unused")
    @JavascriptInterface
    fun read(id: String, dataUrl: String, scripts: String) {
        val out = JSONObject()
        val bmp = try {
            val bytes = Base64.decode(dataUrl.substringAfter(','), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
        if (bmp == null) {
            deliver(id, out.put("error", "Could not read the image"))
            return
        }
        out.put("W", bmp.width).put("H", bmp.height)
        val img = InputImage.fromBitmap(bmp, 0)
        val keys = scripts.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val wanted = readers.filterKeys { keys.isEmpty() || it in keys }
        if (wanted.isEmpty()) {
            deliver(id, out)
            return
        }
        val left = AtomicInteger(wanted.size)
        for ((key, reader) in wanted) {
            reader.process(img)
                .addOnSuccessListener { t -> synchronized(out) { out.put(key, toJson(t)) } }
                .addOnFailureListener { e -> synchronized(out) { out.put(key, JSONObject().put("error", e.message ?: "failed")) } }
                .addOnCompleteListener { if (left.decrementAndGet() == 0) deliver(id, out) }
        }
    }

    private fun toJson(t: Text): JSONObject {
        val lines = JSONArray()
        for (block in t.textBlocks) for (line in block.lines) {
            val r = line.boundingBox
            lines.put(
                JSONObject().put("t", line.text)
                    .put("x", r?.left ?: 0).put("y", r?.top ?: 0)
                    .put("w", r?.width() ?: 0).put("h", r?.height() ?: 0)
            )
        }
        return JSONObject().put("text", t.text).put("lines", lines)
    }

    private fun deliver(id: String, o: JSONObject) {
        val js = "window.__ocrDone&&window.__ocrDone(" + JSONObject.quote(id) + "," + synchronized(o) { o.toString() } + ")"
        act.runOnUiThread { web.evaluateJavascript(js, null) }
    }
}
