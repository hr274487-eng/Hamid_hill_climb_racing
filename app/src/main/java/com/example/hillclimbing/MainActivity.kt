package com.example.hillclimbing

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.hillclimbing.ui.theme.HillClimbingTheme

class MainActivity : ComponentActivity() {

    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemUI()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView?.canGoBack() == true) {
                    webView?.goBack()
                } else {
                    finish()
                }
            }
        })

        setContent {
            HillClimbingTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GameWebViewScreen(
                        onWebViewCreated = { webView = it }
                    )
                }
            }
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        webView?.onResume()
    }

    override fun onPause() {
        webView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GameWebViewScreen(
    onWebViewCreated: (WebView) -> Unit
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    databaseEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = true
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    textZoom = 100
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript(
                            """
                            (function() {
                                var style = document.createElement('style');
                                style.innerHTML = `
                                    ::-webkit-scrollbar {
                                        width: 6px;
                                        height: 6px;
                                    }
                                    ::-webkit-scrollbar-track {
                                        background: rgba(0, 0, 0, 0.3) !important;
                                        border-radius: 3px !important;
                                    }
                                    ::-webkit-scrollbar-thumb {
                                        background: #ffd700 !important;
                                        border-radius: 3px !important;
                                    }
                                    .locked-stage-overlay {
                                        position: absolute;
                                        top: 0;
                                        left: 0;
                                        width: 100%;
                                        height: 100%;
                                        background-color: rgba(0, 0, 0, 0.6);
                                        border-radius: inherit;
                                        display: flex;
                                        flex-direction: column;
                                        justify-content: center;
                                        align-items: center;
                                        z-index: 10;
                                        pointer-events: auto;
                                    }
                                    .locked-stage-text {
                                        color: #FFD700;
                                        font-weight: bold;
                                        font-size: clamp(10px, 2.2vw, 16px);
                                        text-align: center;
                                        margin-top: 4px;
                                        text-shadow: 0 2px 4px rgba(0,0,0,0.8);
                                    }
                                `;
                                document.head.appendChild(style);

                                var lockedTimer = null;
                                function processLockedStages() {
                                    if (document.querySelector('canvas[class*="w-full h-full"]')) return;
                                    var elements = document.querySelectorAll('.selection-card-side');
                                    elements.forEach(function(el) {
                                        var text = el.textContent || '';
                                        if ((text.includes('CITY') || text.includes('DESERT')) && 
                                            text.includes('LOCKED') && 
                                            !el.dataset.lockedProcessed && 
                                            !text.includes('GREEN HILLS')) {
                                            
                                            if (el.clientHeight > 80 && !el.querySelector('.locked-stage-overlay')) {
                                                el.style.position = 'relative';
                                                var overlay = document.createElement('div');
                                                overlay.className = 'locked-stage-overlay';
                                                overlay.innerHTML = `
                                                    <div style="font-size: clamp(18px, 3.5vw, 26px);">🔒</div>
                                                    <div class="locked-stage-text">COMING SOON</div>
                                                `;
                                                overlay.onclick = function(e) {
                                                    e.stopPropagation();
                                                    e.preventDefault();
                                                    return false;
                                                };
                                                el.appendChild(overlay);
                                                el.dataset.lockedProcessed = 'true';
                                            }
                                        }
                                    });
                                }

                                var observer = new MutationObserver(function() {
                                    if (lockedTimer) return;
                                    lockedTimer = setTimeout(function() {
                                        lockedTimer = null;
                                        processLockedStages();
                                    }, 250);
                                });
                                observer.observe(document.body, { childList: true, subtree: true });
                                setTimeout(processLockedStages, 500);
                            })();
                            """.trimIndent(),
                            null
                        )
                    }
                }

                loadUrl("file:///android_asset/index.html")
                onWebViewCreated(this)
            }
        }
    )
}
