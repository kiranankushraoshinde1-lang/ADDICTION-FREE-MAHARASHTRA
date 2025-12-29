package com.example.addictionfreemaharashtra

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

// The main screen (Activity) of your app
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WebViewScreen(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * A Javascript interface to allow the web app to interact with the native Android app.
 */
private class WebAppInterface(private val activity: Activity) {
    /**
     * Finishes the activity and removes the task, effectively closing the app.
     */
    @Suppress("unused")
    @JavascriptInterface
    fun closeApp() {
        activity.finishAndRemoveTask()
    }
}

// A function to wrap the Android WebView
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(modifier: Modifier = Modifier) {
    var webView: WebView? by remember { mutableStateOf(null) }
    var canGoBack by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activity = context.findActivity()!!

    // Add a lifecycle observer to properly pause and resume the WebView
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webView?.onResume()
                Lifecycle.Event.ON_PAUSE -> webView?.onPause()
                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true

                // --- Data Persistence Settings ---
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        canGoBack = view?.canGoBack() ?: false
                    }

                    // Use the modern signature for URL loading
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url
                        if (url != null && url.scheme == "tel") {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, url)
                                ctx.startActivity(intent)
                            } catch (e: Exception) {
                                // Log the error if the dialer can't be opened
                                android.util.Log.e("WebViewActivity", "Failed to open dialer", e)
                            }
                            return true // Mark the URL as handled
                        }
                        return false // Let the WebView handle other URLs
                    }
                }
                webChromeClient = WebChromeClient()

                addJavascriptInterface(WebAppInterface(activity), "Android")

                loadUrl("file:///android_asset/index.html")
            }.also {
                webView = it
            }
        }
    )

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }
}

/**
 * A helper function to find the current Activity from a Composable's Context.
 */
fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
