package com.unyil.zodiaklive

import android.app.Activity
import android.app.Service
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
        webView.addJavascriptInterface(AndroidVoice(), "AndroidVoice")
        webView.addJavascriptInterface(AndroidBubble(), "AndroidBubble")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class AndroidBubble {
        @JavascriptInterface fun activate() {
            runOnUiThread {
                if (Settings.canDrawOverlays(this@MainActivity)) startBubble()
                else startActivityForResult(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                    overlayRequest
                )
            }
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

    inner class AndroidVoice {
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
    private var panelParams: WindowManager.LayoutParams? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        bubbleParams = WindowManager.LayoutParams(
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
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; px=bubbleParams.x; py=bubbleParams.y; dragged=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if (abs(dx)>8 || abs(dy)>8) dragged=true
                        bubbleParams.x=px+dx; bubbleParams.y=py+dy
                        try { wm.updateViewLayout(bubble, bubbleParams) } catch (_: Exception) { }
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!dragged) showPanel(); return true }
                }
                return true
            }
        })
        wm.addView(bubble, bubbleParams)
    }

    private fun showPanel() {
        if (panel != null) { hidePanel(); return }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 13, 36))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 4, 10, 4)
            setBackgroundColor(Color.rgb(45, 30, 75))
        }
        bar.addView(TextView(this).apply {
            text = "✨ UNYIL AI ZODIAK LIVE"
            textSize = 15f
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        bar.addView(Button(this).apply {
            text = "MINIM"
            isAllCaps = false
            setOnClickListener { hidePanel() }
        })
        bar.addView(Button(this).apply {
            text = "X"
            isAllCaps = false
            setOnClickListener { stopSelf() }
        })
        root.addView(bar)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(BubbleVoice(), "AndroidVoice")
            loadUrl("file:///android_asset/index.html#bubble")
        }
        root.addView(web, LinearLayout.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        panel = root
        panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        wm.addView(root, panelParams)
    }

    private val bubbleTts: TextToSpeech by lazy { TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) bubbleTts.language = Locale("id", "ID") } }

    inner class BubbleVoice {
        @JavascriptInterface fun speak(message: String) {
            try { bubbleTts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "unyil-bubble-speech") } catch (_: Exception) { }
        }
        @JavascriptInterface fun stop() {
            try { bubbleTts.stop() } catch (_: Exception) { }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        panel = null
        panelParams = null
    }

    override fun onDestroy() {
        try { bubbleTts.stop(); bubbleTts.shutdown() } catch (_: Exception) { }
        hidePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        bubble = null
        super.onDestroy()
    }
}