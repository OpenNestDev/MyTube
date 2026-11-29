package io.github.aedev.flow.ui.screens.settings.integrations

import io.github.aedev.flow.data.account.AccountSync
import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.YouTubeAccount

/**
 * Google sign-in in a WebView. Once it lands back on music.youtube.com with a SAPISID cookie, the
 * cookies and the page's DATASYNC_ID are copied into [YouTubeAccount], and the WebView jar is
 * cleared again: the PoToken WebView shares it, and BotGuard should keep grading the anonymous
 * visitor rather than the signed-in account.
 */
class YouTubeLoginActivity : ComponentActivity() {
    private var done = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)

        val web =
            WebView(this).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient =
                    object : WebViewClient() {
                        override fun onPageFinished(
                            view: WebView,
                            url: String,
                        ) {
                            if (done || !url.startsWith(SIGNED_IN_ORIGIN)) return
                            val jar = cookies.getCookie(url) ?: return
                            if ("SAPISID=" !in jar) return
                            done = true
                            view.evaluateJavascript(DATASYNC_ID_JS) { result ->
                                val dataSyncId = result?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
                                YouTubeAccount.save(applicationContext, jar, dataSyncId)
                                AccountSync.autoSync(applicationContext, force = true)
                                cookies.removeAllCookies(null)
                                cookies.flush()
                                Toast.makeText(this@YouTubeLoginActivity, R.string.youtube_account_signed_in, Toast.LENGTH_SHORT).show()
                                setResult(RESULT_OK)
                                finish()
                            }
                        }
                    }
            }
        ViewCompat.setOnApplyWindowInsetsListener(web) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(web)
        if (savedInstanceState == null) web.loadUrl(SIGN_IN_URL)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (web.canGoBack()) web.goBack() else finish()
                }
            },
        )
    }

    private companion object {
        const val SIGNED_IN_ORIGIN = "https://music.youtube.com"
        const val SIGN_IN_URL = "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com"
        const val DATASYNC_ID_JS = "(function(){try{return yt.config_.DATASYNC_ID}catch(e){return ''}})()"
    }
}
