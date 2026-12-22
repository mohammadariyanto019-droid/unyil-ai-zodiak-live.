package com.unyil.zodiaklive

import android.app.Activity
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var webView: WebView
    private var tts: TextToSpeech? = null
    private val overlayRequest = 7412

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(AndroidVoice(this), "AndroidVoice")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
        if (Settings.canDrawOverlays(this)) startBubble() else {
            startActivityForResult(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")), overlayRequest)
        }
    }

    private fun startBubble() {
        try { startService(Intent(this, UnyilBubbleService::class.java)) } catch (_: Exception) { }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == overlayRequest && Settings.canDrawOverlays(this)) startBubble()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("id", "ID")
    }

    inner class AndroidVoice(private val context: Context) {
        @JavascriptInterface fun speak(message: String) {
            runOnUiThread { tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "unyil-speech") }
        }
        @JavascriptInterface fun stop() { runOnUiThread { tts?.stop() } }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}

class UnyilBubbleService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 16; y = 220 }
        bubble = TextView(this).apply {
            text = "UNYIL"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(92, 48, 170))
            gravity = Gravity.CENTER
            setPadding(18, 14, 18, 14)
            elevation = 12f
        }
        bubble?.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0f; var sy = 0f; var px = 0; var py = 0; var dragged = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; px=params.x; py=params.y; dragged=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if (abs(dx)>8 || abs(dy)>8) dragged=true
                        params.x=px+dx; params.y=py+dy
                        try { wm.updateViewLayout(bubble, params) } catch (_: Exception) { }
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!dragged) showPanel(); return true }
                }
                return true
            }
        })
        wm.addView(bubble, params)
    }

    private fun showPanel() {
        if (panel != null) { hidePanel(); return }
        val box = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(35, 27, 48))
            elevation=16f
        }
        box.addView(TextView(this).apply {
            text="UNYIL AI ZODIAK LIVE\nMenu gelembung"
            textSize=16f; setTextColor(Color.WHITE); setPadding(4,4,4,10)
        })
        addButton(box, "Buka ramalan & chat") { openApp() }
        addButton(box, "Pengaturan aplikasi") { openApp() }
        addButton(box, "Tutup menu") { hidePanel() }
        addButton(box, "Matikan gelembung") { stopSelf() }
        panel=box
        val p=WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity=Gravity.TOP or Gravity.START; x=params.x; y=params.y+72 }
        wm.addView(box,p)
    }

    private fun addButton(box: LinearLayout, label: String, action: () -> Unit) {
        box.addView(Button(this).apply { text=label; isAllCaps=false; setOnClickListener { action() } })
    }

    private fun openApp() {
        hidePanel()
        val i=packageManager.getLaunchIntentForPackage(packageName)
        i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        if (i != null) startActivity(i)
    }

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        panel=null
    }

    override fun onDestroy() {
        hidePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        bubble=null
        super.onDestroy()
    }
}