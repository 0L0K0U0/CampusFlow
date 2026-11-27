package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.MoodleConfig
import com.example.data.remote.MoodleApiClient
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import java.util.UUID

private enum class MoodleAuthMode {
    WEB,
    TOKEN,
    CREDENTIALS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodleLoginScreen(
    currentConfig: MoodleConfig,
    onSaveToken: (baseUrl: String, token: String) -> Unit,
    onSaveCredentials: (baseUrl: String, username: String, password: String) -> Unit,
    onPrepareExternalSso: (baseUrl: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var baseUrlInput by remember(currentConfig.baseUrl) {
        mutableStateOf(currentConfig.baseUrl)
    }
    var authMode by remember { mutableStateOf(MoodleAuthMode.WEB) }
    var tokenInput by remember(currentConfig.token) { mutableStateOf(currentConfig.token) }
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var activeWebUrl by remember { mutableStateOf<String?>(null) }
    var activeBaseUrl by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeWebUrl != null) {
            activeWebUrl = null
        } else {
            onBack()
        }
    }

    AnimatedContent(
        targetState = activeWebUrl,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "moodle_webview_switch",
        modifier = modifier.fillMaxSize()
    ) { webLaunchUrl ->
        if (webLaunchUrl != null && activeBaseUrl != null) {
            MoodleEmbeddedWebLogin(
                initialUrl = webLaunchUrl,
                baseUrl = activeBaseUrl!!,
                onTokenCaptured = { capturedToken ->
                    onSaveToken(activeBaseUrl!!, capturedToken)
                    activeWebUrl = null
                    onBack()
                },
                onClose = { activeWebUrl = null }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("moodle_login_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "moodle_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("moodle_login_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backLabel
                                )
                            }
                            Surface(
                                shape = LocalCampusVisualConfig.current.cornerShape,
                                color = MoodleOrange.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = MoodleOrange,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Text(
                                text = strings.moodleCardTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Mode selector chips cleanly wrapping on small screens
                    item(key = "mode_selector") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(MoodleAuthMode.WEB, strings.moodleAuthModeWeb, Icons.Default.Language),
                                Triple(MoodleAuthMode.TOKEN, strings.moodleAuthModeToken, Icons.Default.Key),
                                Triple(MoodleAuthMode.CREDENTIALS, strings.moodleAuthModeCreds, Icons.Default.Lock)
                            ).forEach { (mode, label, icon) ->
                                val selected = authMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { authMode = mode },
                                    colors = adaptiveFilterChipColors(),
                                    border = adaptiveFilterChipBorder(selected),
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("moodle_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // School Moodle URL card
                    item(key = "url_card") {
                        AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = baseUrlInput,
                                    onValueChange = {
                                        baseUrlInput = it
                                        urlError = null
                                    },
                                    label = { Text(strings.moodleUrlLabel) },
                                    placeholder = { Text(strings.moodleUrlPlaceholder) },
                                    isError = urlError != null,
                                    supportingText = urlError?.let { err -> { Text(err) } },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("moodle_url_input")
                                )

                                when (authMode) {
                                    MoodleAuthMode.WEB -> {
                                        Text(
                                            text = strings.moodleWebLoginHint,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = {
                                                val parsed = runCatching {
                                                    MoodleApiClient.normalizeHttpsUrl(baseUrlInput)
                                                }
                                                parsed.onSuccess { cleanBase ->
                                                    baseUrlInput = cleanBase
                                                    activeBaseUrl = cleanBase
                                                    val passport = UUID.randomUUID().toString().take(12)
                                                    activeWebUrl = MoodleApiClient.buildMobileLaunchUrl(cleanBase, passport)
                                                }.onFailure {
                                                    urlError = it.message ?: "Invalid Moodle URL"
                                                }
                                            },
                                            shape = LocalCampusVisualConfig.current.cornerShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("moodle_open_web_btn")
                                        ) {
                                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(strings.moodleOpenWebLoginBtn)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val parsed = runCatching {
                                                    MoodleApiClient.normalizeHttpsUrl(baseUrlInput)
                                                }
                                                parsed.onSuccess { cleanBase ->
                                                    baseUrlInput = cleanBase
                                                    onPrepareExternalSso(cleanBase)
                                                    val passport = UUID.randomUUID().toString().take(12)
                                                    launchExternalMoodleSso(
                                                        context,
                                                        MoodleApiClient.buildMobileLaunchUrl(cleanBase, passport)
                                                    )
                                                }.onFailure {
                                                    urlError = it.message ?: "Invalid Moodle URL"
                                                }
                                            },
                                            shape = LocalCampusVisualConfig.current.cornerShape,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(strings.moodleOpenBrowserSsoBtn)
                                        }
                                    }

                                    MoodleAuthMode.TOKEN -> {
                                        OutlinedTextField(
                                            value = tokenInput,
                                            onValueChange = { tokenInput = it },
                                            label = { Text(strings.moodleTokenLabel) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("moodle_token_input")
                                        )
                                        Button(
                                            onClick = {
                                                val parsed = runCatching {
                                                    MoodleApiClient.normalizeHttpsUrl(baseUrlInput)
                                                }
                                                parsed.onSuccess { cleanBase ->
                                                    onSaveToken(cleanBase, tokenInput)
                                                    onBack()
                                                }.onFailure {
                                                    urlError = it.message ?: "Invalid Moodle URL"
                                                }
                                            },
                                            enabled = baseUrlInput.isNotBlank() && tokenInput.isNotBlank(),
                                            shape = LocalCampusVisualConfig.current.cornerShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.moodleAuthorizeSave)
                                        }
                                    }

                                    MoodleAuthMode.CREDENTIALS -> {
                                        OutlinedTextField(
                                            value = usernameInput,
                                            onValueChange = { usernameInput = it },
                                            label = { Text(strings.moodleUsernameLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = passwordInput,
                                            onValueChange = { passwordInput = it },
                                            label = { Text(strings.moodlePasswordLabel) },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                val parsed = runCatching {
                                                    MoodleApiClient.normalizeHttpsUrl(baseUrlInput)
                                                }
                                                parsed.onSuccess { cleanBase ->
                                                    onSaveCredentials(cleanBase, usernameInput, passwordInput)
                                                    onBack()
                                                }.onFailure {
                                                    urlError = it.message ?: "Invalid Moodle URL"
                                                }
                                            },
                                            enabled = baseUrlInput.isNotBlank() && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                                            shape = LocalCampusVisualConfig.current.cornerShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.moodleAuthorizeSave)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MoodleEmbeddedWebLogin(
    initialUrl: String,
    baseUrl: String,
    onTokenCaptured: (String) -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var triedLoginFallback by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                    Text(
                        text = currentUrl,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.syncNowAction)
                    }
                }
                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            if (target.startsWith("campusflow://") || target.startsWith("moodlemobile://")) {
                                val tok = MoodleApiClient.extractTokenFromLaunchRedirect(target)
                                if (!tok.isNullOrBlank()) {
                                    onTokenCaptured(tok)
                                    return true
                                }
                            }
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (!url.isNullOrBlank()) currentUrl = url
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            val loaded = url.orEmpty()
                            // If school Moodle doesn't support tool_mobile launch.php, fall back cleanly to standard login page
                            if (loaded.contains("tool/mobile/launch.php") && !triedLoginFallback) {
                                view?.evaluateJavascript(
                                    "(function(){ var t=(document.body&&document.body.innerText)||''; return t.toLowerCase(); })()"
                                ) { rawText ->
                                    val lower = rawText.orEmpty()
                                    if (lower.contains("404") || lower.contains("not found") || lower.contains("disabled") || lower.contains("error/")) {
                                        triedLoginFallback = true
                                        view.loadUrl("$baseUrl/login/index.php")
                                    }
                                }
                            }
                            // Automatically inspect security keys page if user opened it
                            if (loaded.contains("managetoken.php") || loaded.contains("security.php")) {
                                extractTokenFromDom(view, onTokenCaptured)
                            }
                        }
                    }

                    loadUrl(initialUrl)
                    webViewRef = this
                }
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.moodleWebHintBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        val view = webViewRef
                        if (view != null) {
                            extractTokenFromDom(view) { found ->
                                onTokenCaptured(found)
                            }
                            if (!currentUrl.contains("managetoken.php")) {
                                view.loadUrl("$baseUrl/user/managetoken.php")
                            }
                        }
                    },
                    shape = LocalCampusVisualConfig.current.cornerShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moodle_extract_token_btn")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.moodleExtractTokenBtn)
                }
            }
        }
    }
}

private fun extractTokenFromDom(webView: WebView?, onTokenFound: (String) -> Unit) {
    val js = """
        (function() {
          var rows = document.querySelectorAll('tr');
          for (var i = 0; i < rows.length; i++) {
            var txt = (rows[i].innerText || '').toLowerCase();
            if (txt.indexOf('moodle mobile') >= 0 || txt.indexOf('mobile web service') >= 0) {
              var m = (rows[i].innerText || '').match(/\b[a-f0-9]{32}\b/i);
              if (m) return m[0];
            }
          }
          var bodyTxt = (document.body && document.body.innerText) || '';
          var anyMatch = bodyTxt.match(/\b[a-f0-9]{32}\b/i);
          return anyMatch ? anyMatch[0] : '';
        })()
    """.trimIndent()
    webView?.evaluateJavascript(js) { res ->
        val cleaned = res?.trim('"')?.trim().orEmpty()
        if (cleaned.matches(Regex("^[a-fA-F0-9]{32}$"))) {
            onTokenFound(cleaned)
        }
    }
}

private fun launchExternalMoodleSso(context: Context, url: String) {
    val uri = Uri.parse(url)
    runCatching {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
    }.onFailure {
        runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
