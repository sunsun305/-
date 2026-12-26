package jp.sunsun305.kobunstudy

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(32, 43, 54)
        window.navigationBarColor = Color.rgb(32, 43, 54)

        textToSpeech = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) textToSpeech?.language = Locale.JAPAN
        }

        webView = WebView(this).apply {
            setBackgroundColor(Color.rgb(245, 242, 234))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return true
                    return !url.startsWith("file:///android_asset/")
                }
            }
            addJavascriptInterface(SpeechBridge(), "StudyBridge")
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(webView)
    }

    inner class SpeechBridge {
        @JavascriptInterface
        fun speak(text: String, ratePercent: Int) {
            runOnUiThread {
                if (!ttsReady || text.isBlank()) return@runOnUiThread
                textToSpeech?.setSpeechRate(ratePercent.coerceIn(65, 145) / 100f)
                textToSpeech?.speak(
                    text.take(1500),
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "kobun-" + System.currentTimeMillis()
                )
            }
        }

        @JavascriptInterface
        fun stop() {
            runOnUiThread { textToSpeech?.stop() }
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "if (window.onNativeBack) { window.onNativeBack(); }",
                null
            )
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
