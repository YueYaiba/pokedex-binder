package com.example.pokedexbinder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private var fileCb: ValueCallback<Array<Uri>>? = null

    // File picker (used by "Import backup" and "Background")
    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        fileCb?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        fileCb = null
    }

    // Camera for the card scanner: the page asks via getUserMedia, Android asks the user once
    private var camReq: PermissionRequest? = null
    private val camPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        camReq?.let { if (ok) it.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) else it.deny() }
        camReq = null
    }

    // Lets the page save the backup file into Downloads.
    // Called from the web page's JavaScript, so Android Studio wrongly says it is "never used".
    class Bridge(private val act: Activity) {
        // Binary files (backup .zip with card pictures) arrive in chunks: saveStart, saveChunk..., saveEnd
        private var out: java.io.OutputStream? = null
        private var outName = ""

        @Suppress("unused")
        @JavascriptInterface
        fun saveStart(name: String, mime: String): Boolean {
            try { out?.close() } catch (_: Exception) {}
            out = try {
                val v = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                act.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)?.let { act.contentResolver.openOutputStream(it) }
            } catch (_: Exception) { null }
            outName = name
            return out != null
        }

        @Suppress("unused")
        @JavascriptInterface
        fun saveChunk(base64: String) {
            try { out?.write(Base64.decode(base64, Base64.DEFAULT)) } catch (_: Exception) {}
        }

        @Suppress("unused")
        @JavascriptInterface
        fun saveEnd() {
            val ok = try { out?.close(); out != null } catch (_: Exception) { false }
            out = null
            val n = outName
            act.runOnUiThread { Toast.makeText(act, if (ok) "Saved to Downloads: $n" else "Could not save backup", Toast.LENGTH_LONG).show() }
        }

        @Suppress("unused")
        @JavascriptInterface
        fun saveText(name: String, text: String) {
            try {
                val v = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = act.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
                uri?.let { act.contentResolver.openOutputStream(it)?.use { o -> o.write(text.toByteArray()) } }
                act.runOnUiThread { Toast.makeText(act, "Saved to Downloads: $name", Toast.LENGTH_LONG).show() }
            } catch (_: Exception) {
                act.runOnUiThread { Toast.makeText(act, "Could not save backup", Toast.LENGTH_LONG).show() }
            }
        }
    }

    // JavaScript is required: the app is a web page. It only loads our own bundled index.html.
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)

        // Full screen: hide the status bar and navigation bar (swipe from the edge to show them briefly)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        // Keep the page clear of the camera notch / any bars that are showing
        ViewCompat.setOnApplyWindowInsetsListener(web) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true   // needed so progress is saved
        web.addJavascriptInterface(Bridge(this), "AndroidBridge")
        web.addJavascriptInterface(CardOcr(this, web), "AndroidOcr")   // card scanner text reading (ML Kit)
        web.webViewClient = WebViewClient()
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                w: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?
            ): Boolean {
                fileCb?.onReceiveValue(null)
                fileCb = cb
                picker.launch("*/*")
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (!request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
                        request.deny()
                    } else if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
                    } else {
                        camReq?.deny()
                        camReq = request
                        camPerm.launch(Manifest.permission.CAMERA)
                    }
                }
            }
        }

        // Back button / back gesture: go back in the page if possible, otherwise close the app
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) {
                    web.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        web.loadUrl("file:///android_asset/index.html")
    }

    private fun hideSystemBars() {
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.systemBars())
    }

    // Re-hide the bars after the file picker or a dialog closes
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }
}
