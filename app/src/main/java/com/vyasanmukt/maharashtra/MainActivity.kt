package com.vyasanmukt.maharashtra

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // AppContent is the main entry point for your UI
            AppContent(activity = this)
        }
    }
}

/**
 * This is the main Composable that holds the state and logic for your WebView.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AppContent(activity: Activity) {
    // This state will hold the WebView instance once it's created.
    var webView: WebView? by remember { mutableStateOf(null) }
    // This state tracks whether the WebView can navigate backwards.
    var canGoBack by remember { mutableStateOf(false) }

    // AndroidView is the bridge to the classic Android View system.
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        // The factory block is called only once to create the view.
        factory = { context ->
            WebView(context).apply {
                // Apply all necessary settings inside the factory.
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // Crucial for localStorage in your JS
                settings.allowFileAccess = true
                settings.allowContentAccess = true

                // Set up the bridge for JavaScript to call Android code
                addJavascriptInterface(WebAppInterface(activity), "Android")

                // Set a WebViewClient to listen for page load events
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        super.onPageFinished(view, url)
                        // After a page finishes loading, update our state
                        canGoBack = view.canGoBack()
                    }
                }

                // Finally, load your local HTML file
                loadUrl("file:///android_asset/index.html")
            }.also {
                // Store the created WebView in our state variable
                webView = it
            }
        }
    )

    // This is the modern way to handle the back button in Jetpack Compose.
    // It will be enabled only when `canGoBack` is true.
    BackHandler(enabled = canGoBack) {
        // When the back button is pressed and this handler is enabled,
        // tell the WebView to go back.
        webView?.goBack()
    }
}

/**
 * This class provides the `closeApp` function to your JavaScript code.
 * It can be called from JS with `window.Android.closeApp()`.
 */
class WebAppInterface(private val activity: Activity) {
    @JavascriptInterface
    fun closeApp() {
        activity.finish()
    }
}

