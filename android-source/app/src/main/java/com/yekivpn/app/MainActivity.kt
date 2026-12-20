// YekiVPN 0.9.6 — Aether visual system and animated connection core.
// Production build: preserve the approved Energy Core startup, app-key activation and VPN runtime.
package com.yekivpn.app

import android.os.Bundle
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import org.json.JSONObject
import org.json.JSONArray
import libXray.LibXray
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

private val Ink = Color(0xFF090C0B)
private val Panel = Color(0xFF141A17)
private val Panel2 = Color(0xFF202A24)
private val Violet = Color(0xFFB7F36B)
private val VioletBright = Color(0xFFD5FF91)
private val Cyan = Color(0xFF69DDBD)
private val TextMain = Color(0xFFF3F5EF)
private val TextMuted = Color(0xFFA3ADA5)
private val StrokeDark = Color(0xFF2B3830)
private val Green = Color(0xFFB7F36B)
private const val APP_ACTIVATE_URL = "https://api.yekibaraihame.ir/v1/app/activate"

private data class ServerEntry(
    val tag: String,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val outboundJson: String,
    val latencyMs: Long? = null,
    val online: Boolean? = null
)

private data class SubscriptionUsage(val upload: Long, val download: Long, val total: Long) {
    val used: Long get() = upload + download
    val remaining: Long get() = (total - used).coerceAtLeast(0L)
}
private data class SubscriptionPayload(val text: String, val usage: SubscriptionUsage?)

private suspend fun readSubscriptionPayload(rawUrl: String): SubscriptionPayload = withContext(Dispatchers.IO) {
    val parsed = URL(rawUrl)
    require(parsed.protocol.equals("https", true)) { "لینک اشتراک امن نیست." }
    val c = (parsed.openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000; readTimeout = 25000; instanceFollowRedirects = true
        setRequestProperty("Accept", "text/plain, application/json;q=0.9, */*;q=0.8")
        setRequestProperty("User-Agent", "YekiVPN-Android/0.7.0")
    }
    try {
        val code = c.responseCode
        require(c.url.protocol.equals("https", true)) { "تغییر مسیر ناامن رد شد." }
        if (code !in 200..299) throw IllegalStateException("دریافت اشتراک ناموفق بود (HTTP $code).")
        val bytes = c.inputStream.use { input ->
            val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192); var total = 0
            while (true) { val n = input.read(buf); if (n < 0) break; total += n
                if (total > 2 * 1024 * 1024) throw IllegalStateException("حجم اشتراک بیش از حد مجاز است.")
                out.write(buf, 0, n)
            }; out.toByteArray()
        }
        val text = String(bytes, Charsets.UTF_8).trim().also { require(it.isNotBlank()) { "اشتراک خالی است." } }
        val header = (c.getHeaderField("subscription-userinfo") ?: c.getHeaderField("x-subscription-userinfo")).orEmpty()
        val values = header.split(';', ',', ' ').mapNotNull { part ->
            val pair = part.trim().split('=', limit = 2)
            if (pair.size == 2) pair[0].lowercase() to pair[1].trim().toLongOrNull() else null
        }.toMap()
        val total = values["total"] ?: 0L
        val usage = if (total > 0L) SubscriptionUsage(values["upload"] ?: 0L, values["download"] ?: 0L, total) else null
        SubscriptionPayload(text, usage)
    } finally { c.disconnect() }
}

private fun parseServerCatalog(subscriptionText: String): List<ServerEntry> {
    val req = JSONObject().put("apiVersion", 3).put("method", "convertShareLinksToXrayJson")
        .put("payload", JSONObject().put("text", subscriptionText))
    val response = JSONObject(LibXray.invoke(req.toString()))
    if (!response.optBoolean("success", false)) throw IllegalStateException("تبدیل اشتراک ناموفق بود: ${response.optString("error")}")
    val outbounds = response.optJSONObject("data")?.optJSONArray("outbounds")
        ?: throw IllegalStateException("فهرست سرورها در اشتراک پیدا نشد.")
    val result = mutableListOf<ServerEntry>()
    for (i in 0 until outbounds.length()) {
        val ob = outbounds.optJSONObject(i) ?: continue
        val protocol = ob.optString("protocol")
        if (protocol in setOf("freedom", "blackhole", "dns")) continue
        val tag = ob.optString("tag").ifBlank { "yeki-node-$i" }
        val settings = ob.optJSONObject("settings") ?: JSONObject()
        val vnext = settings.optJSONArray("vnext")?.optJSONObject(0)
        val server = settings.optJSONArray("servers")?.optJSONObject(0)
        val host = vnext?.optString("address").orEmpty().ifBlank { server?.optString("address").orEmpty() }
        val port = (vnext?.optInt("port") ?: 0).takeIf { it > 0 } ?: (server?.optInt("port") ?: 0)
        val normalized = JSONObject().put("outbounds", JSONArray().put(JSONObject(ob.toString())))
        result += ServerEntry(tag, tag, protocol.uppercase(), host, port, normalized.toString())
    }
    val unique = result.distinctBy { it.tag }
    if (unique.isEmpty()) throw IllegalStateException("اشتراک هیچ سرور قابل استفاده‌ای ندارد؛ فهرست قبلی حفظ شد.")
    return unique
}

private suspend fun pingServerCatalog(
    servers: List<ServerEntry>,
    onProgress: suspend (List<ServerEntry>) -> Unit = {}
): List<ServerEntry> = withContext(Dispatchers.IO) {
    val output = servers.toMutableList()
    // libXray pingBatch accepts at most five outbounds and probes each batch concurrently.
    for (start in servers.indices step 5) {
        val batch = servers.drop(start).take(5)
        val configs = JSONArray()
        batch.forEach { item -> configs.put(JSONObject().put("xrayJson", item.outboundJson).put("outboundTag", item.tag)) }
        val req = JSONObject().put("apiVersion", 3).put("method", "pingBatch")
            .put("payload", JSONObject().put("configs", configs).put("timeout", 5).put("url", "https://cp.cloudflare.com/"))
        val response = JSONObject(LibXray.invoke(req.toString()))
        if (!response.optBoolean("success", false)) {
            throw IllegalStateException(response.optString("error", "آزمون پینگ ناموفق بود."))
        }
        val results = response.optJSONObject("data")?.optJSONArray("results")
        for (i in batch.indices) {
            val r = results?.optJSONObject(i)
            val delay = r?.optLong("delay", 10000L) ?: 10000L
            // libXray documents 0 ms as a valid result; 10000 means error, 11000 timeout.
            val ok = r?.optBoolean("success", false) == true && delay in 0..9999
            val index = start + i
            output[index] = output[index].copy(
                latencyMs = if (ok) delay else null,
                online = if (r == null) null else ok
            )
        }
        // Publish each completed batch immediately instead of waiting for every server.
        withContext(Dispatchers.Main) { onProgress(output.toList()) }
    }
    output
}

private fun bestServer(servers: List<ServerEntry>): ServerEntry? =
    servers.minWithOrNull(compareBy<ServerEntry> { when (it.online) { true -> 0; null -> 1; false -> 2 } }.thenBy { it.latencyMs ?: Long.MAX_VALUE })

private fun encodeServerCache(items: List<ServerEntry>): String {
    val array = JSONArray()
    items.forEach { item -> array.put(JSONObject().put("tag", item.tag).put("name", item.name)
        .put("protocol", item.protocol).put("host", item.host).put("port", item.port)
        .put("outboundJson", item.outboundJson).put("latencyMs", item.latencyMs ?: JSONObject.NULL)
        .put("online", item.online ?: JSONObject.NULL)) }
    return array.toString()
}

private fun decodeServerCache(raw: String?): List<ServerEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val a = JSONArray(raw); (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            ServerEntry(o.optString("tag"), o.optString("name"), o.optString("protocol"),
                o.optString("host"), o.optInt("port"), o.optString("outboundJson"),
                if (o.isNull("latencyMs")) null else o.optLong("latencyMs"),
                if (o.isNull("online")) null else o.optBoolean("online"))
        }
    } catch (_: Exception) { emptyList() }
}

private data class ActivationResult(
    val id: String,
    val serviceName: String,
    val trafficGb: String,
    val subscriptionUrl: String
)

private fun subscriptionId(url: String): String = Integer.toHexString(url.hashCode())

private fun encodeSubscriptions(items: List<ActivationResult>): String {
    val array = JSONArray()
    items.forEach { item ->
        array.put(JSONObject().put("id", item.id).put("serviceName", item.serviceName)
            .put("trafficGb", item.trafficGb).put("subscriptionUrl", item.subscriptionUrl))
    }
    return array.toString()
}

private fun decodeSubscriptions(raw: String?): List<ActivationResult> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val url = o.optString("subscriptionUrl")
            if (!url.startsWith("https://")) null else ActivationResult(
                o.optString("id").ifBlank { subscriptionId(url) },
                o.optString("serviceName", "Yeki VPN"),
                o.optString("trafficGb", "—"), url
            )
        }.distinctBy { it.id }
    } catch (_: Exception) { emptyList() }
}

private class ActivationException(val httpCode: Int, val serverDetail: String) : Exception(serverDetail)

private suspend fun activateAppKey(appKey: String): ActivationResult = withContext(Dispatchers.IO) {
    val connection = (URL(APP_ACTIVATE_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15000
        readTimeout = 20000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }
    try {
        val payload = JSONObject().put("app_key", appKey.trim()).toString().toByteArray(Charsets.UTF_8)
        connection.outputStream.use { it.write(payload) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = try { JSONObject(body) } catch (_: Exception) { JSONObject() }
        if (code !in 200..299) {
            throw ActivationException(code, json.optString("detail", ""))
        }
        if (json.optString("status") != "active") {
            throw ActivationException(code, "پاسخ فعال‌سازی نامعتبر است")
        }
        val subscriptionUrl = json.optString("subscription_url")
        if (!subscriptionUrl.startsWith("https://")) {
            throw ActivationException(code, "لینک اشتراک معتبر از سرور دریافت نشد")
        }
        ActivationResult(
            id = subscriptionId(subscriptionUrl),
            serviceName = json.optString("service_name", "Yeki VPN"),
            trafficGb = json.opt("traffic_gb")?.toString()?.takeIf { it != "null" } ?: "—",
            subscriptionUrl = subscriptionUrl
        )
    } finally {
        connection.disconnect()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 13)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 13)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
        setContent { YekiApp() }
    }
}

private enum class Tab { HOME, SERVERS, SUBSCRIPTION, SETTINGS }

@Composable
private fun YekiApp() {
    val context = LocalContext.current
    val vpnState by YekiVpnRuntime.state.collectAsState()
    val prefs = remember { context.getSharedPreferences("yeki_vpn_state", android.content.Context.MODE_PRIVATE) }
    var english by remember { mutableStateOf(prefs.getBoolean("app_language_english", false)) }
    activeTheme = prefs.getString("app_theme", "yeki") ?: "yeki"
    var selectedTheme by remember { mutableStateOf(activeTheme) }
    var subscriptionUsage by remember { mutableStateOf<SubscriptionUsage?>(null) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var key by remember { mutableStateOf("") }
    var selectedServer by remember { mutableStateOf("smart") }
    var favoriteServers by remember { mutableStateOf(prefs.getStringSet("favorite_servers", emptySet())?.toSet() ?: emptySet()) }
    var subscriptions by remember {
        mutableStateOf(
            decodeSubscriptions(prefs.getString("subscriptions_v2", null)).ifEmpty {
                prefs.getString("subscription_url", null)?.takeIf { it.startsWith("https://") }?.let { url ->
                    listOf(ActivationResult(subscriptionId(url),
                        prefs.getString("service_name", "Yeki VPN") ?: "Yeki VPN",
                        prefs.getString("traffic_gb", "—") ?: "—", url))
                } ?: emptyList()
            }
        )
    }
    var selectedSubscriptionId by remember {
        mutableStateOf(prefs.getString("selected_subscription_id", null)
            ?.takeIf { id -> subscriptions.any { it.id == id } } ?: subscriptions.firstOrNull()?.id)
    }
    val activation = subscriptions.firstOrNull { it.id == selectedSubscriptionId }
    var servers by remember { mutableStateOf(activation?.let { decodeServerCache(prefs.getString("server_catalog_${it.id}", null)) } ?: emptyList()) }
    var refreshingServers by remember { mutableStateOf(false) }
    var lastServerSync by remember { mutableStateOf(activation?.let { prefs.getString("last_server_sync_${it.id}", null) }) }
    var message by remember { mutableStateOf<String?>(null) }
    var startupReady by remember { mutableStateOf(false) }
    var appUpdateAvailable by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        prefs.edit().putString("subscriptions_v2", encodeSubscriptions(subscriptions))
            .putString("selected_subscription_id", selectedSubscriptionId)
            .remove("subscription_url").remove("service_name").remove("traffic_gb")
            .remove("server_catalog").remove("last_server_sync").apply()
    }
    val vpnPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val subscriptionUrl = activation?.subscriptionUrl
            if (!subscriptionUrl.isNullOrBlank()) {
                val serviceIntent = Intent(context, YekiVpnService::class.java)
                    .setAction(YekiVpnService.ACTION_START)
                    .putExtra(YekiVpnService.EXTRA_SUBSCRIPTION_URL, subscriptionUrl)
                    .putExtra(YekiVpnService.EXTRA_OUTBOUND_TAG, if (selectedServer == "smart") bestServer(servers)?.tag else selectedServer)
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        }
    }
    var activationError by remember { mutableStateOf<String?>(null) }
    var activating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val activateFromWelcome: () -> Unit = {
        if (key.isBlank()) {
            activationError = tx(english, "ابتدا کلید فعال‌سازی را وارد کن.", "Enter your activation key first.")
        } else if (!activating) {
            scope.launch {
                activating = true
                activationError = null
                try {
                    val activated = activateAppKey(key)
                    if (vpnState.status == "connected" || vpnState.status == "connecting") {
                        context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                    }
                    val existingIndex = subscriptions.indexOfFirst { it.id == activated.id }
                    subscriptions = if (existingIndex >= 0) subscriptions.map { if (it.id == activated.id) activated else it }
                        else subscriptions + activated
                    selectedSubscriptionId = activated.id
                    servers = decodeServerCache(prefs.getString("server_catalog_" + activated.id, null))
                    selectedServer = "smart"
                    lastServerSync = prefs.getString("last_server_sync_" + activated.id, null)
                    prefs.edit().putString("subscriptions_v2", encodeSubscriptions(subscriptions))
                        .putString("selected_subscription_id", activated.id).apply()
                    key = ""
                    startupReady = true
                } catch (e: ActivationException) {
                    activationError = when (e.httpCode) {
                        401 -> tx(english, "کلید نامعتبر است یا غیرفعال شده.", "This key is invalid or inactive.")
                        403 -> tx(english, "سرویس VPN این کلید فعال نیست یا اعتبارش تمام شده.", "The VPN service is inactive or expired.")
                        503 -> tx(english, "فعلاً امکان بررسی سرویس وجود ندارد. کمی بعد دوباره تلاش کن.", "Service verification is temporarily unavailable. Try again shortly.")
                        else -> tx(english, "خطا در فعال‌سازی (HTTP " + e.httpCode + ").", "Activation failed (HTTP " + e.httpCode + ").")
                    }
                } catch (_: Exception) {
                    activationError = tx(english, "ارتباط با سرور برقرار نشد. اینترنت و اتصال را بررسی کن.", "Could not reach the server. Check your internet connection.")
                } finally {
                    activating = false
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        try {
            val latest = fetchLatestYekiRelease()
            val installed = if (android.os.Build.VERSION.SDK_INT >= 33) context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0)).versionName ?: "0.8.0" else @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.8.0"
            if (latest != null && compareYekiVersions(latest.version, installed) > 0) {
                appUpdateAvailable = true
                message = "نسخه جدید YekiVPN آماده است؛ برای دریافت و نصب، بخش تنظیمات را باز کن."
            }
        } catch (_: Exception) { /* Update checks must never interrupt VPN startup. */ }
    }
    var startupMinimumElapsed by remember { mutableStateOf(false) }
    var startupInitializationFinished by remember { mutableStateOf(false) }
    fun completeStartupInitialization() {
        startupInitializationFinished = true
        if (startupMinimumElapsed) startupReady = true
    }
    LaunchedEffect(Unit) {
        // Keep the cinematic boot sequence visible for a deliberate minimum duration.
        delay(6800)
        startupMinimumElapsed = true
        if (startupInitializationFinished) startupReady = true
    }
    LaunchedEffect(activation?.id) {
        if (activation == null) completeStartupInitialization()
    }
    val currentVpnStatus by rememberUpdatedState(vpnState.status)
    val currentSelectedServer by rememberUpdatedState(selectedServer)
    LaunchedEffect(activation?.id, activation?.subscriptionUrl) {
        val selected = activation ?: return@LaunchedEffect
        val url = selected.subscriptionUrl
        // Refresh on activation/app entry and periodically while the app is in use.
        while (true) {
            refreshingServers = true
            try {
                val payload = withContext(Dispatchers.IO) { readSubscriptionPayload(url) }
                subscriptionUsage = payload.usage
                val parsed = withContext(Dispatchers.IO) { parseServerCatalog(payload.text) }
                val cached = decodeServerCache(prefs.getString("server_catalog_${selected.id}", null))
                val initial = parsed.map { fresh -> cached.firstOrNull { it.tag == fresh.tag }?.let {
                    fresh.copy(latencyMs = it.latencyMs, online = it.online)
                } ?: fresh }
                // Show the refreshed server list immediately; latency results stream in batch by batch.
                servers = initial
                prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(initial)).apply()
                if (!startupReady) completeStartupInitialization()
                val measured = if (currentVpnStatus != "connected" && currentVpnStatus != "connecting") {
                    pingServerCatalog(initial) { progress ->
                        servers = progress
                        prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(progress)).apply()
                    }
                } else initial
                servers = measured
                prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(measured)).apply()
                if (currentSelectedServer != "smart" && parsed.none { it.tag == currentSelectedServer }) selectedServer = "smart"
                lastServerSync = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                prefs.edit().putString("last_server_sync_${selected.id}", lastServerSync).apply()
            } catch (e: Exception) {
                if (servers.isEmpty()) message = "همگام‌سازی سرورها ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                if (!startupReady) completeStartupInitialization()
            } finally { refreshingServers = false }
            delay(15 * 60 * 1000L)
        }
    }
    LaunchedEffect(vpnState.status, vpnState.message) {
        if (vpnState.status == "error" && !vpnState.message.isNullOrBlank()) message = vpnState.message
    }
    // Keep the app's geometry RTL so switching language never mirrors the whole interface.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = if (activeTheme == "light") lightColorScheme(
            background = RBg, surface = RPanel, primary = RBlue, onPrimary = Color.White,
            onBackground = RInk, onSurface = RInk, secondary = RGreen, tertiary = RAmber
        ) else darkColorScheme(
            background = RBg, surface = RPanel, primary = RBlue, onPrimary = Color(0xFF061018),
            onBackground = RInk, onSurface = RInk, secondary = RGreen, tertiary = RAmber
        )) {
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FontFamily(Font(R.font.vazirmatn)))) {
            Box(Modifier.fillMaxSize().background(RBg)) {
                if (activation == null) {
                    YekiAtelierWelcomeScreen(
                        english = english,
                        key = key,
                        activating = activating,
                        activationError = activationError,
                        onKey = { key = it; activationError = null },
                        onActivate = activateFromWelcome,
                        onLanguage = {
                            english = !english
                            prefs.edit().putBoolean("app_language_english", english).apply()
                        }
                    )
                } else if (!startupReady) {
                    YekiStartupScreen(english, startupReady)
                } else {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    YekiAtelierTopHeader(english) {
                        english = !english
                        prefs.edit().putBoolean("app_language_english", english).apply()
                    }
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = { (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 14 }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 18 }) },
                        label = "main-tab"
                    ) { target ->
                        when (target) {
                            Tab.HOME -> YekiAtelierHomeScreen(
                                english,
                                if (selectedServer == "smart") tx(english, "هوشمند · بهترین سرور", "Smart · Best available") else servers.firstOrNull { it.tag == selectedServer }?.name ?: tx(english, "انتخاب سرور", "Select a server"),
                                servers.size, vpnState.status,
                                onServers = { tab = Tab.SERVERS },
                                onActivate = { tab = Tab.SUBSCRIPTION },
                                onConnect = {
                                    if (vpnState.status == "connected" || vpnState.status == "connecting") {
                                        context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                    } else if (activation == null) {
                                        tab = Tab.SUBSCRIPTION
                                    } else {
                                        val chosenTag = if (selectedServer == "smart") bestServer(servers)?.tag else selectedServer
                                        if (selectedServer == "smart" && chosenTag == null) {
                                            message = "هنوز پینگ معتبر نداریم؛ در صفحه سرورها به‌روزرسانی را بزن یا یک سرور را دستی انتخاب کن."
                                            tab = Tab.SERVERS
                                        } else {
                                            val prepareIntent = VpnService.prepare(context)
                                            if (prepareIntent != null) vpnPermissionLauncher.launch(prepareIntent)
                                            else {
                                                val serviceIntent = Intent(context, YekiVpnService::class.java)
                                                    .setAction(YekiVpnService.ACTION_START)
                                                    .putExtra(YekiVpnService.EXTRA_SUBSCRIPTION_URL, activation!!.subscriptionUrl)
                                                    .putExtra(YekiVpnService.EXTRA_OUTBOUND_TAG, chosenTag)
                                                ContextCompat.startForegroundService(context, serviceIntent)
                                            }
                                        }
                                    }
                                }
                            )
                            Tab.SERVERS -> RedesignedServersScreen(
                                english, selectedServer, servers, refreshingServers, lastServerSync, vpnState.status, favoriteServers,
                                onToggleFavorite = { tag ->
                                    favoriteServers = if (tag in favoriteServers) favoriteServers - tag else favoriteServers + tag
                                    prefs.edit().putStringSet("favorite_servers", favoriteServers).apply()
                                },
                                onRefresh = {
                                    val url = activation?.subscriptionUrl
                                    if (url == null) { message = "ابتدا اشتراک را فعال کن." }
                                    else if (!refreshingServers) scope.launch {
                                        refreshingServers = true
                                        try {
                                            val selected = activation ?: throw IllegalStateException("ابتدا اشتراک را فعال کن.")
                                            val payload = withContext(Dispatchers.IO) { readSubscriptionPayload(url) }
                subscriptionUsage = payload.usage
                val parsed = withContext(Dispatchers.IO) { parseServerCatalog(payload.text) }
                                            val initial = parsed.map { fresh -> servers.firstOrNull { it.tag == fresh.tag }?.let {
                                                fresh.copy(latencyMs = it.latencyMs, online = it.online)
                                            } ?: fresh }
                                            // Display the new server list before latency probes finish.
                                            servers = initial
                                            prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(initial)).apply()
                                            val canMeasurePing = vpnState.status != "connected" && vpnState.status != "connecting"
                                            val measured = if (canMeasurePing) {
                                                pingServerCatalog(initial) { progress ->
                                                    servers = progress
                                                    prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(progress)).apply()
                                                }
                                            } else initial
                                            servers = measured
                                            prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(measured)).apply()
                                            if (selectedServer != "smart" && parsed.none { it.tag == selectedServer }) selectedServer = "smart"
                                            lastServerSync = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                                            prefs.edit().putString("last_server_sync_${activation?.id}", lastServerSync).apply()
                                            message = if (canMeasurePing) {
                                                "فهرست اشتراک به‌روز شد؛ ${parsed.size} سرور دریافت شد و پینگ‌ها ثبت شدند."
                                            } else {
                                                "فهرست اشتراک به‌روز شد؛ ${parsed.size} سرور دریافت شد. برای پینگ تازه، اتصال VPN را موقتاً قطع کن."
                                            }
                                        } catch (e: Exception) { message = "به‌روزرسانی ناموفق بود: ${e.message ?: "خطای نامشخص"}" }
                                        finally { refreshingServers = false }
                                    }
                                },
                                onSelect = { selectedServer = it }
                            )
                            Tab.SUBSCRIPTION -> RedesignedSubscriptionScreen(
                                english = english,
                                key = key,
                                activation = activation,
                                subscriptions = subscriptions,
                                selectedSubscriptionId = selectedSubscriptionId,
                                usage = subscriptionUsage,
                                onSelectSubscription = { id ->
                                    if (vpnState.status == "connected" || vpnState.status == "connecting") {
                                        context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                    }
                                    selectedSubscriptionId = id
                                    selectedServer = "smart"
                                    val chosen = subscriptions.firstOrNull { it.id == id }
                                    servers = chosen?.let { decodeServerCache(prefs.getString("server_catalog_${it.id}", null)) } ?: emptyList()
                                    lastServerSync = chosen?.let { prefs.getString("last_server_sync_${it.id}", null) }
                                    prefs.edit().putString("selected_subscription_id", id).apply()
                                },
                                onRemoveSubscription = { id ->
                                    if (selectedSubscriptionId == id && (vpnState.status == "connected" || vpnState.status == "connecting")) {
                                        context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                    }
                                    subscriptions = subscriptions.filterNot { it.id == id }
                                    prefs.edit().putString("subscriptions_v2", encodeSubscriptions(subscriptions))
                                        .remove("server_catalog_${id}").remove("last_server_sync_${id}").apply()
                                    if (selectedSubscriptionId == id) {
                                        selectedSubscriptionId = subscriptions.firstOrNull()?.id
                                        val chosen = subscriptions.firstOrNull()
                                        servers = chosen?.let { decodeServerCache(prefs.getString("server_catalog_${it.id}", null)) } ?: emptyList()
                                        lastServerSync = chosen?.let { prefs.getString("last_server_sync_${it.id}", null) }
                                        selectedServer = "smart"
                                        prefs.edit().putString("selected_subscription_id", selectedSubscriptionId).apply()
                                    }
                                },
                                activating = activating,
                                activationError = activationError,
                                onKey = { key = it; activationError = null },
                                onClear = {
                                    activation?.let { selected ->
                                        subscriptions = subscriptions.filterNot { it.id == selected.id }
                                        prefs.edit().putString("subscriptions_v2", encodeSubscriptions(subscriptions))
                                            .remove("server_catalog_${selected.id}").remove("last_server_sync_${selected.id}").apply()
                                        selectedSubscriptionId = subscriptions.firstOrNull()?.id
                                        prefs.edit().putString("selected_subscription_id", selectedSubscriptionId).apply()
                                        val next = subscriptions.firstOrNull()
                                        servers = next?.let { decodeServerCache(prefs.getString("server_catalog_${it.id}", null)) } ?: emptyList()
                                        lastServerSync = next?.let { prefs.getString("last_server_sync_${it.id}", null) }
                                    }
                                    key = ""
                                    activationError = null
                                    selectedServer = "smart"
                                },
                                onActivate = {
                                    if (key.isBlank()) {
                                        activationError = tx(english, "ابتدا کلید فعال‌سازی را وارد کن.", "Enter your activation key first.")
                                    } else if (!activating) {
                                        scope.launch {
                                            activating = true
                                            activationError = null
                                            try {
                                                val activated = activateAppKey(key)
                                                if (vpnState.status == "connected" || vpnState.status == "connecting") {
                                                    context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                                }
                                                val existingIndex = subscriptions.indexOfFirst { it.id == activated.id }
                                                subscriptions = if (existingIndex >= 0) subscriptions.map { if (it.id == activated.id) activated else it }
                                                    else subscriptions + activated
                                                selectedSubscriptionId = activated.id
                                                servers = decodeServerCache(prefs.getString("server_catalog_${activated.id}", null))
                                                selectedServer = "smart"
                                                lastServerSync = prefs.getString("last_server_sync_${activated.id}", null)
                                                prefs.edit().putString("subscriptions_v2", encodeSubscriptions(subscriptions))
                                                    .putString("selected_subscription_id", activated.id).apply()
                                                key = ""
                                            } catch (e: ActivationException) {
                                                activationError = when (e.httpCode) {
                                                    401 -> tx(english, "کلید نامعتبر است یا غیرفعال شده.", "This key is invalid or inactive.")
                                                    403 -> tx(english, "سرویس VPN این کلید فعال نیست یا اعتبارش تمام شده.", "The VPN service is inactive or expired.")
                                                    503 -> tx(english, "فعلاً امکان بررسی سرویس وجود ندارد. کمی بعد دوباره تلاش کن.", "Service verification is temporarily unavailable. Try again shortly.")
                                                    else -> tx(english, "خطا در فعال‌سازی (HTTP ${e.httpCode}).", "Activation failed (HTTP ${e.httpCode}).")
                                                }
                                            } catch (_: Exception) {
                                                activationError = tx(english, "ارتباط با سرور برقرار نشد. اینترنت و اتصال را بررسی کن.", "Could not reach the server. Check your internet connection.")
                                            } finally {
                                                activating = false
                                            }
                                        }
                                    }
                                }
                            )
                            Tab.SETTINGS -> RedesignedSettingsScreen(english, selectedTheme, onLanguage = {
                english = !english
                prefs.edit().putBoolean("app_language_english", english).apply()
            }, onTheme = { theme ->
                selectedTheme = theme
                activeTheme = theme
                prefs.edit().putString("app_theme", theme).apply()
            })
                        }
                    }
                    YekiAtelierBottomNavigation(tab, english) { tab = it }
                }
                }
                message?.let { msg ->
                    Surface(Modifier.align(Alignment.TopCenter).padding(start = 16.dp, end = 16.dp, top = 78.dp).fillMaxWidth(), color = Color(0xFF151D30), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark), shadowElevation = 14.dp) {
                        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, null, tint = VioletBright, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp)); Text(msg, color = TextMain, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            if (appUpdateAvailable) TextButton(onClick = { tab = Tab.SETTINGS; message = null; appUpdateAvailable = false }) { Text(tx(english, "به‌روزرسانی", "Update"), color = VioletBright, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = { message = null }) { Text(tx(english, "باشه", "OK"), color = VioletBright) }
                        }
                    }
                }
            }
            }
        }
    }
}

private fun formatBytes(value: Long): String {
    if (value <= 0L) return "0 MB"
    val gb = value / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) String.format(java.util.Locale.US, "%.2f GB", gb)
    else String.format(java.util.Locale.US, "%.0f MB", value / (1024.0 * 1024.0))
}
private fun tx(en: Boolean, fa: String, us: String) = if (en) us else fa
private fun txEnFirst(en: Boolean, us: String, fa: String) = if (en) us else fa

@Composable
private fun TopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(43.dp).shadow(9.dp, RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFFB7F36B), Color(0xFF69DDBD)))), contentAlignment = Alignment.Center) {
            Text("Y", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("YEKI VPN", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Text(tx(english, "دنیای خصوصی تو", "YOUR PRIVATE WORLD"), color = TextMuted, fontSize = 8.sp, letterSpacing = 1.5.sp)
        }
        Surface(onClick = onLanguage, color = Panel2, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
            Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Language, null, tint = Violet, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (english) "EN" else "FA", color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomeScreen(english: Boolean, server: String?, serverCount: Int, connectionStatus: String, onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 5.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tx(english, "خوش اومدی 👋", "WELCOME BACK 👋"), color = Violet, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(tx(english, "دنیای بدون مرزت", "Your world, without limits."), color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(tx(english, "آماده‌ای با خیال راحت وصل بشی؟", "A faster, safer connection starts here."), color = TextMuted, fontSize = 11.sp)
                }
                Box(Modifier.size(42.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Shield, null, tint = Violet, modifier = Modifier.size(23.dp))
                }
            }
        }
        item { ConnectionCard(english, connectionStatus, onConnect) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tx(english, "مقصد اتصال", "YOUR DESTINATION"), color = TextMain, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text(tx(english, "با یک لمس، بهترین مسیر را انتخاب کن", "Pick your route in one tap"), color = TextMuted, fontSize = 10.sp)
                }
                TextButton(onClick = onServers) { Text(tx(english, "همه سرورها", "See all"), color = Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
            Surface(onClick = onServers, color = Panel, shape = RoundedCornerShape(21.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark), shadowElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Panel2), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Public, null, tint = Violet, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server ?: tx(english, "اتصال هوشمند", "Smart Connect"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(tx(english, "$serverCount سرور در اشتراک تو", "$serverCount servers in your plan"), color = TextMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Violet)
                }
            }
        }
        item {
            Surface(onClick = onActivate, color = Color(0xFF1B251D), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF526442))) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Key, null, tint = Violet, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tx(english, "مدیریت اشتراک", "Manage subscription"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(tx(english, "فعال‌سازی کلید و مشاهده وضعیت", "Activate your key and view status"), color = TextMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = Violet)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniInfoCard(Modifier.weight(1f), Icons.Default.Security, tx(english, "حریم خصوصی", "PRIVATE"), tx(english, "ارتباط رمزنگاری‌شده", "Encrypted connection"))
                MiniInfoCard(Modifier.weight(1f), Icons.Default.Bolt, tx(english, "اتصال هوشمند", "SMART ROUTE"), tx(english, "انتخاب مسیر سریع‌تر", "Find a faster route"))
            }
        }
    }
}

@Composable
private fun ConnectionCard(english: Boolean, connectionStatus: String, onConnect: () -> Unit) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val accent = if (connected) Green else if (connectionStatus == "error") Color(0xFFE45B75) else Cyan
    Surface(
        color = Panel,
        shape = RoundedCornerShape(26.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2C3B59)),
        shadowElevation = 8.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (connectionStatus) {
                        "connected" -> tx(english, "تونل امن فعال است", "SECURE TUNNEL ACTIVE")
                        "connecting" -> tx(english, "در حال اتصال", "CONNECTING")
                        "error" -> tx(english, "خطا در اتصال", "CONNECTION ERROR")
                        else -> tx(english, "محافظت آماده فعال‌سازی", "PROTECTION READY")
                    },
                    color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
                Spacer(Modifier.weight(1f))
                Text("YEKI / CORE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when (connectionStatus) {
                            "connected" -> tx(english, "اتصال برقرار است", "You are protected")
                            "connecting" -> tx(english, "در حال ساخت تونل...", "Building secure tunnel...")
                            "error" -> tx(english, "اتصال برقرار نشد", "Connection failed")
                            else -> tx(english, "آماده‌ای؟", "Ready when you are.")
                        },
                        color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (connected) tx(english, "برای قطع اتصال لمس کن", "Tap to disconnect")
                        else if (connecting) tx(english, "چند لحظه صبر کن", "Please wait")
                        else tx(english, "یک لمس برای اتصال امن و خصوصی", "One tap for a private connection"),
                        color = TextMuted, fontSize = 11.sp
                    )
                }
                Surface(
                    onClick = onConnect,
                    enabled = !connecting,
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(if (connected) Green else Violet, if (connected) Color(0xFF5B9C4D) else Cyan))
                    ), contentAlignment = Alignment.Center) {
                        if (connecting) CircularProgressIndicator(Modifier.size(27.dp), color = Color.White, strokeWidth = 2.5.dp)
                        else Icon(Icons.Default.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(31.dp))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = StrokeDark)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tx(english, "رمزنگاری‌شده", "ENCRYPTED"), color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                Text(tx(english, "موتور Xray", "XRAY ENGINE"), color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                Text(tx(english, "Yeki Secure", "YEKI SECURE"), color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
@Composable
private fun ServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean,
    lastSync: String?, vpnStatus: String, favorites: Set<String>,
    onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit, onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var onlineOnly by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    val visibleServers = remember(servers, query, onlineOnly, favoritesOnly, favorites) {
        servers.filter { (!onlineOnly || it.online == true) && (!favoritesOnly || it.tag in favorites) && (query.isBlank() || it.name.contains(query, true) || it.host.contains(query, true) || it.protocol.contains(query, true)) }
            .sortedWith(compareBy<ServerEntry> { if (it.online == true) 0 else if (it.online == null) 1 else 2 }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { PageTitle(tx(english, "شبکه جهانی", "GLOBAL NETWORK"), tx(english, "انتخاب سرور", "Choose a server"), tx(english, "سرورها از اشتراک فعال دریافت و با تغییرات پنل همگام می‌شوند.", "Servers sync from your active subscription and panel changes.")) }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tx(english, "همگام‌سازی اشتراک", "SUBSCRIPTION SYNC"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(if (lastSync != null) tx(english, "آخرین بررسی: $lastSync", "Last sync: $lastSync") else tx(english, "هنوز همگام‌سازی نشده", "Not synced yet"), color = TextMuted, fontSize = 10.sp)
                        }
                        OutlinedButton(onClick = onRefresh, enabled = !refreshing) {
                            if (refreshing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.Refresh, null)
                            Spacer(Modifier.width(6.dp)); Text(tx(english, "به‌روزرسانی", "Refresh"))
                        }
                    }
                    if (vpnStatus == "connected" || vpnStatus == "connecting") Text(tx(english, "برای اندازه‌گیری پینگ دقیق، ابتدا VPN را قطع کن.", "Disconnect VPN to run accurate latency tests."), color = Cyan, fontSize = 10.sp)
                    Text(tx(english, "${servers.size} سرور در اشتراک", "${servers.size} servers in subscription"), color = VioletBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { ServerPlaceholder(english, "⚡", tx(english, "اتصال هوشمند", "Smart Connect"), tx(english, "انتخاب کم‌تأخیرترین سرور سالم", "Choose the fastest healthy server"), selected == "smart") { onSelect("smart") } }
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(tx(english, "جست‌وجوی کشور، سرور یا پروتکل", "Search location, server or protocol"), color = TextMuted, fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = VioletBright) }, shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Violet, unfocusedBorderColor = StrokeDark, focusedTextColor = TextMain, unfocusedTextColor = TextMain))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = onlineOnly, onClick = { onlineOnly = !onlineOnly }, label = { Text(tx(english, "پینگ موفق", "Ping OK")) }, leadingIcon = { Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp)) })
                FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly }, label = { Text(tx(english, "علاقه‌مندی‌ها", "Favorites")) }, leadingIcon = { Icon(Icons.Default.Star, null, modifier = Modifier.size(16.dp)) })
            }
        }
        if (servers.isEmpty()) item {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Public, null, tint = VioletBright, modifier = Modifier.size(38.dp))
                    Text(tx(english, "فهرست سرورها در دسترس نیست", "Server list unavailable"), color = TextMain, fontWeight = FontWeight.Bold)
                    Text(tx(english, "اشتراک را فعال کن و به‌روزرسانی را بزن.", "Activate your subscription and tap Refresh."), color = TextMuted, fontSize = 10.sp)
                }
            }
        }
        if (servers.isNotEmpty() && visibleServers.isEmpty()) item { Text(tx(english, "نتیجه‌ای پیدا نشد.", "No matching servers found."), color = TextMuted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(18.dp), textAlign = TextAlign.Center) }
        items(visibleServers.size) { i ->
            val server = visibleServers[i]
            val latency = server.latencyMs?.let { "${it} ms" } ?: if (server.online == false) tx(english, "بدون پاسخ", "No response") else tx(english, "پینگ نامشخص", "Ping unknown")
            Surface(onClick = { onSelect(server.tag) }, color = if (selected == server.tag) Color(0xFF1D2940) else Panel,
                shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (selected == server.tag) Violet else StrokeDark)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Dns, null, tint = VioletBright, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server.name, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${server.protocol}  •  ${server.host}:${server.port}", color = TextMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onToggleFavorite(server.tag) }) {
                        Icon(if (server.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null,
                            tint = if (server.tag in favorites) Color(0xFFFFC857) else TextMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(latency, color = if (server.online == true) Green else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        if (selected == server.tag) Icon(Icons.Default.CheckCircle, null, tint = VioletBright, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerPlaceholder(english: Boolean, emoji: String, title: String, sub: String, chosen: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (chosen) Color(0xFF1D2940) else Panel, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (chosen) Violet else StrokeDark)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 25.sp); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Text(sub, color = TextMuted, fontSize = 10.sp) }
            if (chosen) Icon(Icons.Default.CheckCircle, null, tint = VioletBright) else Icon(Icons.Default.ChevronRight, null, tint = TextMuted)
        }
    }
}

@Composable
private fun SubscriptionScreen(english: Boolean, key: String, activation: ActivationResult?, activating: Boolean, activationError: String?, onKey: (String) -> Unit, onActivate: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item { PageTitle(tx(english, "حساب کاربری", "YOUR ACCOUNT"), tx(english, "اشتراک Yeki VPN", "Yeki VPN subscription"), tx(english, "کلید فعال‌سازی را از ربات تلگرام دریافت کن.", "Get your activation key from the Telegram bot.")) }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(Color(0xFF1D2940), Color(0xFF1B251D), Panel2))).border(1.dp, Color(0xFF344563), RoundedCornerShape(23.dp)).padding(19.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.WorkspacePremium, null, tint = VioletBright); Spacer(Modifier.width(8.dp)); Text(tx(english, "وضعیت اشتراک", "SUBSCRIPTION STATUS"), color = VioletBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp) }
                    Spacer(Modifier.height(17.dp)); Text(if (activation != null) tx(english, "اشتراک فعال است", "SUBSCRIPTION ACTIVE") else tx(english, "هنوز فعال نشده", "NOT ACTIVATED"), color = if (activation != null) Green else TextMain, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(5.dp)); Text(if (activation != null) activation.serviceName else tx(english, "پس از تأیید کلید، جزئیات پلن و اعتبار اینجا نمایش داده می‌شود.", "After key verification, your plan and remaining validity will appear here."), color = TextMuted, fontSize = 10.sp, lineHeight = 16.sp)
                    Spacer(Modifier.height(18.dp)); HorizontalDivider(color = Color(0xFF344563)); Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { StatLabel(tx(english, "حجم کل", "TOTAL DATA"), if (activation != null) "${activation.trafficGb} GB" else "—"); StatLabel(tx(english, "وضعیت", "STATUS"), if (activation != null) tx(english, "فعال", "Active") else "—"); StatLabel(tx(english, "سرورها", "SERVERS"), tx(english, "همگام", "Synced")) }
                }
            }
        }
        item {
            Text(tx(english, "کلید فعال‌سازی", "ACTIVATION KEY"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(tx(english, "کلید را دقیقاً همان‌طور که از ربات دریافت کردی وارد کن.", "Enter the key exactly as received from the bot."), color = TextMuted, fontSize = 10.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("YEKI-XXXX-XXXX", color = TextMuted) }, leadingIcon = { Icon(Icons.Default.Key, null, tint = VioletBright) }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters), shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Violet, unfocusedBorderColor = StrokeDark, focusedTextColor = TextMain, unfocusedTextColor = TextMain, cursorColor = VioletBright))
            Spacer(Modifier.height(10.dp)); Button(onClick = onActivate, enabled = !activating, modifier = Modifier.fillMaxWidth().height(49.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { if (activating) CircularProgressIndicator(Modifier.size(19.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.Verified, null); Spacer(Modifier.width(8.dp)); Text(if (activating) tx(english, "در حال بررسی...", "Verifying...") else tx(english, "بررسی و فعال‌سازی", "Verify & activate"), fontWeight = FontWeight.Bold) }
            if (activationError != null) { Spacer(Modifier.height(9.dp)); Text(activationError, color = Color(0xFFD94F4F), fontSize = 11.sp, lineHeight = 16.sp) }
        }
        if (activation != null) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp)) {
                        Text(tx(english, "لینک اشتراک", "SUBSCRIPTION LINK"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(activation.subscriptionUrl, color = Cyan, fontSize = 10.sp, lineHeight = 15.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(activation.subscriptionUrl)) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(7.dp)); Text(tx(english, "کپی لینک اشتراک", "Copy subscription link")) }
                    }
                }
            }
        }
        item { InfoRow(Icons.Default.Lock, tx(english, "امنیت کلید", "Key security"), tx(english, "کلید فقط از طریق ارتباط امن با سرویس اعتبارسنجی بررسی خواهد شد.", "Your key will be verified through a secure activation service.")) }
        item { InfoRow(Icons.Default.Send, tx(english, "دریافت اشتراک", "Get subscription"), tx(english, "ربات تلگرام، کلید و لینک اشتراک را در اختیار شما قرار می‌دهد.", "The Telegram bot will provide both your activation key and subscription link.")) }
    }
}

@Composable
private fun SettingsScreen(english: Boolean, onLanguage: () -> Unit) {
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PageTitle(tx(english, "شخصی‌سازی", "PREFERENCES"), tx(english, "تنظیمات برنامه", "App settings"), tx(english, "مدیریت تجربه استفاده از Yeki VPN.", "Manage your Yeki VPN experience.")) }
        item { SettingRow(Icons.Default.Language, tx(english, "زبان برنامه", "App language"), if (english) "English" else "فارسی", onLanguage) }
        item { SettingRow(Icons.Default.SupportAgent, tx(english, "پشتیبانی", "Support"), "@AJIBMASTM", {
            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/AJIBMASTM")))
        }) }
        item { SettingRow(Icons.Default.HelpOutline, tx(english, "راهنمای اتصال", "Connection guide"), tx(english, "مراحل فعال‌سازی و اتصال", "Activation and connection steps"), { showGuide = true }) }
        item { AppUpdateCard(english) }
        item { SettingRow(Icons.Default.Info, tx(english, "درباره Yeki VPN", "About Yeki VPN"), "Version 0.8.0", { showAbout = true }) }
        item { Text("YEKI VPN  •  YOUR PRIVATE WORLD", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) }
    }
    if (showGuide) AlertDialog(onDismissRequest = { showGuide = false }, title = { Text(tx(english, "راهنمای استفاده", "Quick guide"), color = TextMain) },
        text = { Text(tx(english, "۱. کلید را از ربات تلگرام دریافت کن و در بخش اشتراک وارد کن.\n۲. گزینه بررسی و فعال‌سازی را بزن.\n۳. از بخش سرورها، Smart Connect یا یک سرور آنلاین را انتخاب کن.\n۴. به خانه برگرد و اتصال را بزن.\n۵. برای دریافت تغییرات پنل، فهرست سرورها را به‌روزرسانی کن.", "1. Get your key from the Telegram bot and enter it under Subscription.\n2. Verify and activate it.\n3. Choose Smart Connect or an online server.\n4. Return Home and tap Connect.\n5. Refresh the server list to fetch panel changes."), color = TextMuted) }, confirmButton = { TextButton(onClick = { showGuide = false }) { Text(tx(english, "متوجه شدم", "Got it"), color = VioletBright) } })
    if (showAbout) AlertDialog(onDismissRequest = { showAbout = false }, title = { Text("YEKI VPN", color = TextMain) },
        text = { Text(tx(english, "اتصال خصوصی با موتور Xray و مدیریت اشتراک از طریق ربات تلگرام.\nنسخه 0.8.0", "Private connectivity powered by Xray, with subscription management through the Telegram bot.\nVersion 0.8.0"), color = TextMuted) }, confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK", color = VioletBright) } })
}

@Composable
private fun PageTitle(eyebrow: String, title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(eyebrow, color = VioletBright, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(5.dp)); Text(title, color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(5.dp)); Text(subtitle, color = TextMuted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) { Column { Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text(subtitle, color = TextMuted, fontSize = 10.sp) } }

@Composable
private fun MiniInfoCard(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
        Column(Modifier.padding(14.dp)) { Icon(icon, null, tint = VioletBright, modifier = Modifier.size(20.dp)); Spacer(Modifier.height(10.dp)); Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 11.sp); Text(sub, color = TextMuted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun StatLabel(label: String, value: String) { Column { Text(label, color = TextMuted, fontSize = 9.sp); Spacer(Modifier.height(4.dp)); Text(value, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp) } }

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = VioletBright); Spacer(Modifier.width(12.dp)); Column { Text(title, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(detail, color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp) } }
    }
}

@Composable
private fun SettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = VioletBright, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold); Text(value, color = TextMuted, fontSize = 10.sp) }; Icon(Icons.Default.ChevronRight, null, tint = TextMuted) }
    }
}

@Composable
private fun BottomNavigation(current: Tab, english: Boolean, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 7.dp)
            .shadow(12.dp, RoundedCornerShape(25.dp))
            .clip(RoundedCornerShape(25.dp))
            .background(Color.White.copy(alpha = .94f))
            .border(1.dp, Color(0xFFF0E0D3), RoundedCornerShape(25.dp))
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomItem(Icons.Default.Home, tx(english, "خانه", "Home"), current == Tab.HOME) { onSelect(Tab.HOME) }
        BottomItem(Icons.Default.Public, tx(english, "سرورها", "Servers"), current == Tab.SERVERS) { onSelect(Tab.SERVERS) }
        BottomItem(Icons.Default.CreditCard, tx(english, "اشتراک", "Plan"), current == Tab.SUBSCRIPTION) { onSelect(Tab.SUBSCRIPTION) }
        BottomItem(Icons.Default.Settings, tx(english, "تنظیمات", "Settings"), current == Tab.SETTINGS) { onSelect(Tab.SETTINGS) }
    }
}

@Composable
private fun BottomItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .background(if (selected) Color(0xFFFFE9D8) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (selected) Violet else TextMuted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected) Violet else TextMuted, fontSize = 9.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
    }
}

private var activeTheme by mutableStateOf("yeki")
private val RBg get() = when (activeTheme) { "light" -> Color(0xFFF3F6F8); "forest" -> Color(0xFF0B1712); "midnight" -> Color(0xFF080817); else -> Color(0xFF070B12) }
private val RInk get() = if (activeTheme == "light") Color(0xFF17232D) else Color(0xFFF3F7FA)
private val RMuted get() = if (activeTheme == "light") Color(0xFF657481) else Color(0xFF81909E)
private val RBlue get() = when (activeTheme) { "light" -> Color(0xFF087F9C); "forest" -> Color(0xFF74DFA8); "midnight" -> Color(0xFFB69CFF); else -> Color(0xFF54D6FF) }
private val RLine get() = if (activeTheme == "light") Color(0xFFD6E0E7) else if (activeTheme == "forest") Color(0xFF254637) else Color(0xFF1B2B38)
private val RGreen get() = if (activeTheme == "light") Color(0xFF16845B) else if (activeTheme == "forest") Color(0xFF78DDA5) else Color(0xFFB7F36B)
private val RPanel get() = if (activeTheme == "light") Color(0xFFFFFFFF) else if (activeTheme == "forest") Color(0xFF102219) else if (activeTheme == "midnight") Color(0xFF121226) else Color(0xFF0D1620)
private val RPanel2 get() = if (activeTheme == "light") Color(0xFFE8EEF3) else if (activeTheme == "forest") Color(0xFF193426) else if (activeTheme == "midnight") Color(0xFF1B1B35) else Color(0xFF111F2B)
private val RAmber get() = if (activeTheme == "light") Color(0xFF9B5B00) else Color(0xFFFFC66D)

@Composable
private fun NeonLabel(text: String, color: Color = RBlue) {
    Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
}

@Composable
private fun RedesignedTopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(RBg).padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(RBlue, RGreen))), contentAlignment = Alignment.Center) {
            Text("Y", color = Color(0xFF061018), fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("YEKI", color = RInk, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.6.sp)
            Text("PRIVATE NETWORK / CORE", color = RMuted, fontSize = 8.sp, letterSpacing = 1.1.sp)
        }
        Surface(onClick = onLanguage, color = RPanel2, shape = RoundedCornerShape(10.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
            Text(if (english) "FA" else "EN", Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = RBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RedesignedHomeScreen(english: Boolean, server: String?, serverCount: Int, connectionStatus: String, onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val signal = if (connected) RGreen else if (failed) Color(0xFFFF6E78) else RBlue
    LazyColumn(Modifier.fillMaxSize().background(RBg), contentPadding = PaddingValues(horizontal = 21.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    NeonLabel(if (english) "SECURE TUNNEL" else "تونل امن")
                    Text(if (connected) txEnFirst(english, "You are protected.", "اتصال تو محافظت می‌شود.") else txEnFirst(english, "Own your connection.", "کنترل اتصال دست خودته."), color = RInk, fontSize = 23.sp, fontWeight = FontWeight.Black)
                }
                Surface(color = RPanel2, shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                    Icon(Icons.Default.Shield, null, tint = signal, modifier = Modifier.padding(12.dp).size(21.dp))
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 1.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(252.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * .43f
                    drawCircle(Color(0xFF102536), r, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(Color(0xFF173344), r * .79f, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(signal.copy(alpha = .09f), r * .66f, c)
                    drawCircle(signal.copy(alpha = .30f), r * .66f, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(signal.copy(alpha = .55f), r * .94f, c, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(RBlue, 3.dp.toPx(), Offset(c.x, c.y - r))
                    drawCircle(RGreen, 2.5.dp.toPx(), Offset(c.x + r * .72f, c.y + r * .65f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = onConnect, enabled = !connecting, shape = CircleShape, color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(2.dp, signal), modifier = Modifier.size(112.dp)) {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(signal.copy(alpha = .25f), Color(0xFF0C1822)))), contentAlignment = Alignment.Center) {
                            if (connecting) CircularProgressIndicator(Modifier.size(34.dp), color = RBlue, strokeWidth = 2.5.dp)
                            else Icon(if (connected) Icons.Default.PowerOff else Icons.Default.PowerSettingsNew, null, tint = signal, modifier = Modifier.size(39.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(if (connected) txEnFirst(english, "PROTECTED", "محافظت فعال") else if (connecting) txEnFirst(english, "CONNECTING", "در حال اتصال") else if (failed) txEnFirst(english, "CONNECTION FAILED", "اتصال ناموفق") else txEnFirst(english, "TAP TO CONNECT", "برای اتصال لمس کن"), color = signal, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(RPanel).border(1.dp, RLine, RoundedCornerShape(13.dp)).padding(13.dp)) {
                    NeonLabel(if (english) "NETWORK" else "شبکه")
                    Spacer(Modifier.height(5.dp))
                    Text("XRAY", color = RInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (connected) txEnFirst(english, "Encrypted", "رمزنگاری‌شده") else txEnFirst(english, "Standby", "آماده‌به‌کار"), color = RMuted, fontSize = 9.sp)
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(RPanel).border(1.dp, RLine, RoundedCornerShape(13.dp)).padding(13.dp)) {
                    NeonLabel(if (english) "AVAILABLE NODES" else "سرورهای اشتراک")
                    Spacer(Modifier.height(5.dp))
                    Text(serverCount.toString(), color = RInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (english) "Live catalog" else "فهرست به‌روز", color = RMuted, fontSize = 9.sp)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        NeonLabel(if (english) "ACTIVE ROUTE" else "مسیر انتخاب‌شده")
                        Text(server ?: txEnFirst(english, "Smart Connect", "اتصال هوشمند"), color = RInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onServers) { Text(txEnFirst(english, "CHANGE", "تغییر"), color = RBlue, fontSize = 10.sp, fontWeight = FontWeight.Black) }
                }
                Surface(onClick = onServers, color = RPanel, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Public, null, tint = RBlue, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(txEnFirst(english, "Routing control", "مدیریت مسیر اتصال"), color = RInk, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(txEnFirst(english, "Smart selection or choose manually", "انتخاب هوشمند یا انتخاب دستی"), color = RMuted, fontSize = 9.sp)
                        }
                        Icon(Icons.Default.ArrowForward, null, tint = RMuted, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        item {
            Surface(onClick = onActivate, color = Color(0xFF101E27), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF244352))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Key, null, tint = RGreen, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "Subscription access", "دسترسی اشتراک"), color = RInk, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(txEnFirst(english, "Activate key and manage your service", "فعال‌سازی کلید و مدیریت سرویس"), color = RMuted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = RGreen)
                }
            }
        }
    }
}

@Composable
private fun CosmicPanel(modifier: Modifier = Modifier, accent: Color = RBlue, content: @Composable ColumnScope.() -> Unit) {
    val t=rememberInfiniteTransition(label="cosmic-panel")
    val angle by t.animateFloat(0f,360f,infiniteRepeatable(tween(16000),RepeatMode.Restart),label="panel-angle")
    val pulse by t.animateFloat(.99f,1.01f,infiniteRepeatable(tween(2100),RepeatMode.Reverse),label="panel-pulse")
    Box(modifier.fillMaxWidth().graphicsLayer{scaleX=pulse;scaleY=pulse}.clip(RoundedCornerShape(22.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF102638),Color(0xFF0B1723),Color(0xFF14291F))))
        .border(1.dp,accent.copy(alpha=.38f),RoundedCornerShape(22.dp))) {
        Canvas(Modifier.matchParentSize()) {
            val r=size.minDimension*.31f;val c=Offset(size.width-r*.6f,r*.62f)
            rotate(angle,c){drawArc(Brush.sweepGradient(listOf(Color.Transparent,accent.copy(alpha=.35f),Color.Transparent)),10f,82f,false,Offset(c.x-r,c.y-r),androidx.compose.ui.geometry.Size(r*2,r*2),style=Stroke(1.3.dp.toPx(),cap=StrokeCap.Round))}
            drawCircle(accent.copy(alpha=.035f),r*.7f,c)
        }
        Column(Modifier.fillMaxWidth().padding(15.dp),content=content)
    }
}
@Composable
private fun CosmicPulseDot(color:Color) {
    val t=rememberInfiniteTransition(label="cosmic-dot")
    val p by t.animateFloat(.65f,1.3f,infiniteRepeatable(tween(800),RepeatMode.Reverse),label="dot-pulse")
    Box(Modifier.size(8.dp).graphicsLayer{scaleX=p;scaleY=p}.clip(CircleShape).background(color))
}

@Composable
private fun RedesignedServersScreen(
    english: Boolean,
    selected: String,
    servers: List<ServerEntry>,
    refreshing: Boolean,
    lastSync: String?,
    vpnStatus: String,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val online = servers.count { it.online == true }
    val offline = servers.count { it.online == false }
    val pending = servers.size - online - offline
    val fastest = servers.filter { it.online == true && it.latencyMs != null }.minByOrNull { it.latencyMs!! }
    val visible = remember(servers, query, filter, favorites) {
        servers.filter {
            (query.isBlank() || it.name.contains(query, true) || it.host.contains(query, true) || it.protocol.contains(query, true)) &&
                (filter == "all" || (filter == "online" && it.online == true) || (filter == "favorites" && it.tag in favorites))
        }.sortedWith(compareBy<ServerEntry> { if (it.online == true) 0 else if (it.online == null) 1 else 2 }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
    }
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierBackground),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Text(if (english) "NETWORK / DESTINATIONS" else "شبکه / مقصدها", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(8.dp))
            Text(if (english) "Choose your\\nroute." else "مقصدت را\\nانتخاب کن.", color = AtelierPaper, fontSize = 31.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(if (english) "Live status from your subscription." else "وضعیت زنده سرورها از اشتراک تو.", color = AtelierMuted, fontSize = 10.sp)
            Spacer(Modifier.height(18.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(
                    Triple(online.toString(), if (english) "ONLINE" else "پاسخ‌گو", Color(0xFF83D7A7)),
                    Triple(pending.toString(), if (english) "PENDING" else "در انتظار", AtelierOrange),
                    Triple(offline.toString(), if (english) "OFFLINE" else "قطع", Color(0xFFFF806B))
                ).forEachIndexed { index, item ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.first, color = item.third, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        Text(item.second, color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    }
                    if (index != 2) Box(Modifier.width(1.dp).height(32.dp).background(AtelierLine))
                }
            }
            HorizontalDivider(color = AtelierLine)
            Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "FASTEST TESTED ROUTE" else "سریع‌ترین مسیر تست‌شده", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(fastest?.name ?: if (english) "Waiting for scan" else "در انتظار بررسی", color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(fastest?.latencyMs?.let { it.toString() + " ms" } ?: "—", color = AtelierOrange, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(lastSync?.let { (if (english) "Last scan · " else "آخرین بررسی · ") + it } ?: if (english) "Route catalog" else "فهرست مسیرها", color = AtelierMuted, fontSize = 8.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onRefresh, enabled = !refreshing) {
                    if (refreshing) CircularProgressIndicator(Modifier.size(14.dp), color = AtelierOrange, strokeWidth = 2.dp)
                    else Icon(Icons.Default.Refresh, null, tint = AtelierOrange, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (refreshing) (if (english) "SCANNING" else "در حال بررسی") else (if (english) "REFRESH" else "به‌روزرسانی"), color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
            if (vpnStatus == "connected" || vpnStatus == "connecting") {
                Text(if (english) "Disconnect before a fresh latency scan." else "برای تست پینگ تازه، ابتدا اتصال را قطع کن.", color = AtelierOrange, fontSize = 9.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Row(
                Modifier.fillMaxWidth().clickable { onSelect("smart") }.padding(vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "RECOMMENDED" else "پیشنهاد Yeki", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                    Text(if (english) "Smart route" else "مسیر هوشمند", color = AtelierPaper, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text(if (english) "Automatically choose the fastest tested node." else "انتخاب خودکار سریع‌ترین سرور تست‌شده.", color = AtelierMuted, fontSize = 9.sp)
                }
                if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = AtelierOrange, modifier = Modifier.size(21.dp))
                else Icon(Icons.Default.ArrowOutward, null, tint = AtelierMuted, modifier = Modifier.size(18.dp))
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Spacer(Modifier.height(13.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(if (english) "Search country, host or protocol" else "جست‌وجوی کشور، آدرس یا پروتکل", color = AtelierMuted, fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = AtelierOrange) },
                trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, null, tint = AtelierMuted) } },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AtelierOrange, unfocusedBorderColor = AtelierLine,
                    focusedTextColor = AtelierPaper, unfocusedTextColor = AtelierPaper,
                    focusedContainerColor = Color(0xFF171915), unfocusedContainerColor = Color(0xFF171915),
                    cursorColor = AtelierOrange
                )
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(17.dp)) {
                listOf("all" to (if (english) "ALL" else "همه"), "online" to (if (english) "ONLINE" else "پاسخ‌گو"), "favorites" to (if (english) "SAVED" else "نشان‌شده")).forEach { (id, label) ->
                    val active = filter == id
                    Column(Modifier.clickable { filter = id }.padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(label, color = if (active) AtelierOrange else AtelierMuted, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Box(Modifier.width(25.dp).height(2.dp).background(if (active) AtelierOrange else Color.Transparent))
                    }
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
        if (visible.isEmpty()) {
            item {
                Text(if (english) "No matching destinations." else "مقصدی با این مشخصات پیدا نشد.", color = AtelierPaper, fontSize = 12.sp, modifier = Modifier.padding(vertical = 22.dp))
            }
        }
        items(visible.size, key = { visible[it].tag }) { index ->
            val node = visible[index]
            val chosen = selected == node.tag
            val tint = if (node.online == true) Color(0xFF83D7A7) else if (node.online == false) Color(0xFFFF806B) else AtelierOrange
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(node.tag) }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(node.name, color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (chosen) Text(if (english) "ACTIVE" else "فعال", color = AtelierOrange, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                    Text(node.protocol.uppercase() + "  /  " + node.host + ":" + node.port, color = AtelierMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when (node.online) {
                            true -> if (english) "ONLINE" else "پاسخ‌گو"
                            false -> if (english) "OFFLINE" else "بی‌پاسخ"
                            else -> if (english) "NOT TESTED" else "تست‌نشده"
                        },
                        color = tint, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(node.latencyMs?.let { it.toString() + " ms" } ?: "—", color = tint, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    IconButton(onClick = { onToggleFavorite(node.tag) }, modifier = Modifier.size(30.dp)) {
                        Icon(if (node.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null, tint = if (node.tag in favorites) AtelierOrange else AtelierMuted, modifier = Modifier.size(16.dp))
                    }
                }
                if (chosen) Icon(Icons.Default.Check, null, tint = AtelierOrange, modifier = Modifier.size(17.dp))
            }
            HorizontalDivider(color = AtelierLine)
        }
    }
}

@Composable
private fun RedesignedSubscriptionScreen(
    english: Boolean,
    key: String,
    activation: ActivationResult?,
    subscriptions: List<ActivationResult>,
    selectedSubscriptionId: String?,
    onSelectSubscription: (String) -> Unit,
    onRemoveSubscription: (String) -> Unit,
    usage: SubscriptionUsage?,
    activating: Boolean,
    activationError: String?,
    onKey: (String) -> Unit,
    onActivate: () -> Unit,
    onClear: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var pendingRemoveId by remember { mutableStateOf<String?>(null) }
    val usageFraction = if (usage != null && usage.total > 0L) (usage.used.toDouble() / usage.total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierBackground),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Text(if (english) "ACCOUNT / MEMBERSHIP" else "حساب / اشتراک", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text(if (english) "Your access.\\nYour control." else "دسترسی تو؛\\nمدیریت با تو.", color = AtelierPaper, fontSize = 30.sp, lineHeight = 37.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(17.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (english) "CURRENT SERVICE" else "سرویس فعلی", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                    Text(activation?.serviceName ?: if (english) "No active service" else "سرویس فعالی وجود ندارد", color = AtelierPaper, fontSize = 17.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (activation != null) (if (english) "ACCESS VERIFIED" else "دسترسی تأیید شده") else (if (english) "AWAITING ACTIVATION" else "در انتظار فعال‌سازی"), color = if (activation != null) Color(0xFF83D7A7) else AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                Text(activation?.let { it.trafficGb + " GB" } ?: "—", color = AtelierOrange, fontSize = 21.sp, fontWeight = FontWeight.Black)
            }
            HorizontalDivider(color = AtelierLine)
            if (usage != null) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (english) "USED" else "مصرف‌شده", color = AtelierMuted, fontSize = 8.sp)
                        Text(formatBytes(usage.used), color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (english) "REMAINING" else "باقی‌مانده", color = AtelierMuted, fontSize = 8.sp)
                        Text(formatBytes(usage.remaining), color = Color(0xFF83D7A7), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (english) "TOTAL" else "کل", color = AtelierMuted, fontSize = 8.sp)
                        Text(formatBytes(usage.total), color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                LinearProgressIndicator(progress = { usageFraction }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(4.dp), color = AtelierOrange, trackColor = AtelierLine)
            } else {
                Text(if (english) "Usage details appear when supplied by your provider." else "جزئیات مصرف در صورت ارائه توسط سرویس نمایش داده می‌شود.", color = AtelierMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 12.dp))
            }
            if (activation != null) {
                TextButton(onClick = onClear, modifier = Modifier.padding(top = 5.dp)) {
                    Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFF806B), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (english) "REMOVE CURRENT SERVICE" else "حذف سرویس فعلی", color = Color(0xFFFF806B), fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (english) "SAVED SERVICES" else "سرویس‌های ذخیره‌شده", color = AtelierPaper, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Text(subscriptions.size.toString(), color = AtelierOrange, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
        if (subscriptions.isEmpty()) {
            item { Text(if (english) "No saved services yet." else "هنوز اشتراکی ذخیره نشده است.", color = AtelierMuted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 12.dp)) }
        }
        items(subscriptions.size, key = { subscriptions[it].id }) { index ->
            val sub = subscriptions[index]
            val chosen = sub.id == selectedSubscriptionId
            Row(
                Modifier.fillMaxWidth().clickable { onSelectSubscription(sub.id) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(sub.serviceName, color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sub.trafficGb + " GB  /  " + if (chosen) (if (english) "CURRENT" else "فعال") else (if (english) "TAP TO SWITCH" else "برای انتخاب لمس کن"), color = if (chosen) AtelierOrange else AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                if (chosen) Icon(Icons.Default.CheckCircle, null, tint = AtelierOrange, modifier = Modifier.size(18.dp))
                IconButton(onClick = { pendingRemoveId = sub.id }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFF806B), modifier = Modifier.size(17.dp))
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Spacer(Modifier.height(18.dp))
            Text(if (english) "ADD A NEW ACCESS KEY" else "افزودن کلید جدید", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(
                value = key,
                onValueChange = onKey,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("YEKI-XXXX-XXXX", color = AtelierMuted) },
                leadingIcon = { Icon(Icons.Default.Key, null, tint = AtelierOrange) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AtelierOrange, unfocusedBorderColor = AtelierLine,
                    focusedTextColor = AtelierPaper, unfocusedTextColor = AtelierPaper,
                    focusedContainerColor = Color(0xFF171915), unfocusedContainerColor = Color(0xFF171915),
                    cursorColor = AtelierOrange
                )
            )
            Button(
                onClick = onActivate,
                enabled = !activating,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(54.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AtelierOrange, contentColor = AtelierBackground)
            ) {
                if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = AtelierBackground, strokeWidth = 2.dp)
                else Icon(Icons.Default.Verified, null)
                Spacer(Modifier.width(8.dp))
                Text(if (activating) (if (english) "VERIFYING" else "در حال بررسی") else (if (english) "VERIFY & ADD SERVICE" else "اعتبارسنجی و افزودن سرویس"), fontWeight = FontWeight.Black, fontSize = 10.sp)
            }
            if (activationError != null) Text(activationError, color = Color(0xFFFF806B), fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
            if (activation != null) {
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = AtelierLine)
                Text(if (english) "PRIVATE SUBSCRIPTION LINK" else "لینک خصوصی اشتراک", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 15.dp))
                Text(activation.subscriptionUrl, color = AtelierMuted, fontSize = 9.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp))
                TextButton(onClick = { clipboard.setText(AnnotatedString(activation.subscriptionUrl)) }) {
                    Icon(Icons.Default.ContentCopy, null, tint = AtelierOrange, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (english) "COPY LINK" else "کپی لینک", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
    pendingRemoveId?.let { removeId ->
        AlertDialog(
            onDismissRequest = { pendingRemoveId = null },
            title = { Text(if (english) "Remove this service?" else "این سرویس حذف شود؟", color = AtelierPaper) },
            text = { Text(if (english) "Only the selected local subscription and its cached server list will be removed." else "فقط همین اشتراک ذخیره‌شده و فهرست سرورهای محلی آن حذف می‌شود.", color = AtelierMuted) },
            confirmButton = {
                TextButton(onClick = { pendingRemoveId = null; onRemoveSubscription(removeId) }) {
                    Text(if (english) "REMOVE" else "حذف", color = Color(0xFFFF806B), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingRemoveId = null }) { Text(if (english) "CANCEL" else "انصراف", color = AtelierOrange) } },
            containerColor = AtelierBackground
        )
    }
}

@Composable
private fun RedesignedSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierBackground),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Text(if (english) "PREFERENCES / SYSTEM" else "ترجیحات / سامانه", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(8.dp))
            Text(if (english) "Make it\\nyours." else "همه‌چیز،\\nبه سلیقه تو.", color = AtelierPaper, fontSize = 31.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(18.dp))
        }
        item {
            AtelierActionRow(Icons.Default.Language, if (english) "Interface language" else "زبان برنامه", if (english) "English" else "فارسی", onLanguage)
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (english) "COLOR IDENTITY" else "هویت رنگی", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text(if (english) "Choose your preferred appearance." else "فضای ظاهری موردعلاقه‌ات را انتخاب کن.", color = AtelierMuted, fontSize = 9.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "yeki" to (if (english) "Yeki" else "یکی"),
                        "midnight" to (if (english) "Night" else "شب"),
                        "forest" to (if (english) "Forest" else "جنگل"),
                        "light" to (if (english) "Light" else "روشن")
                    ).forEach { (id, label) ->
                        val chosen = selectedTheme == id
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).border(1.dp, if (chosen) AtelierOrange else AtelierLine, RoundedCornerShape(12.dp)).clickable { onTheme(id) }.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(when (id) {
                                "midnight" -> AtelierBlue
                                "forest" -> Color(0xFF83D7A7)
                                "light" -> AtelierPaper
                                else -> AtelierOrange
                            }))
                            Text(label, color = if (chosen) AtelierPaper else AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            AtelierActionRow(Icons.Default.SupportAgent, if (english) "Support" else "پشتیبانی", "@AJIBMASTM") {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/AJIBMASTM")))
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            AtelierActionRow(Icons.Default.MenuBook, if (english) "Connection guide" else "راهنمای اتصال", if (english) "Activation · routes · connection" else "فعال‌سازی · سرورها · اتصال") { showGuide = true }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (english) "APPLICATION UPDATES" else "به‌روزرسانی برنامه", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                AppUpdateCard(english)
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            AtelierActionRow(Icons.Default.Info, if (english) "About Yeki VPN" else "درباره Yeki VPN", "YEKI / ANDROID") { showAbout = true }
            Spacer(Modifier.height(18.dp))
            Text("YEKI  /  PRIVATE BY DESIGN", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text(if (english) "Connection guide" else "راهنمای اتصال", color = AtelierPaper) },
            text = { Text(if (english) "1. Get your access key from the Yeki Telegram bot.\\n2. Enter the key and verify it.\\n3. Choose Smart Route or a tested server.\\n4. Return Home and connect." else "۱. کلید را از ربات تلگرام Yeki دریافت کن.\\n۲. کلید را وارد و فعال‌سازی را تأیید کن.\\n۳. مسیر هوشمند یا یک سرور تست‌شده را انتخاب کن.\\n۴. به خانه برگرد و متصل شو.", color = AtelierMuted) },
            confirmButton = { TextButton(onClick = { showGuide = false }) { Text("باشه", color = AtelierOrange) } },
            containerColor = AtelierBackground
        )
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("YEKI VPN", color = AtelierPaper) },
            text = { Text(if (english) "Private connectivity powered by the Xray engine, with subscription management through the Yeki Telegram bot." else "اتصال خصوصی با موتور Xray و مدیریت اشتراک از طریق ربات تلگرام Yeki.", color = AtelierMuted) },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK", color = AtelierOrange) } },
            containerColor = AtelierBackground
        )
    }
}

@Composable
private fun AtelierActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AtelierOrange, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = AtelierPaper, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = AtelierMuted, fontSize = 8.sp)
        }
        Icon(Icons.Default.ArrowOutward, null, tint = AtelierMuted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun RSettingRow(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,detail:String,onClick:()->Unit){
 val t=rememberInfiniteTransition(label="setting-control");val scan by t.animateFloat(0f,1f,infiniteRepeatable(tween(2400),RepeatMode.Restart),label="setting-scan")
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF142B39),Color(0xFF101B28),Color(0xFF14251F)))).border(1.dp,RLine,RoundedCornerShape(17.dp)).clickable(onClick=onClick).padding(14.dp),verticalAlignment=Alignment.CenterVertically){
  Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF193C42)),contentAlignment=Alignment.Center){Icon(icon,null,tint=RBlue,modifier=Modifier.size(21.dp))}
  Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(title,color=RInk,fontWeight=FontWeight.Black,fontSize=11.sp);Text(detail,color=RMuted,fontSize=9.sp)}
  Box(Modifier.width(27.dp).height(3.dp).clip(CircleShape).background(RLine)){Box(Modifier.fillMaxWidth(scan).fillMaxHeight().background(RBlue))};Spacer(Modifier.width(8.dp));Icon(Icons.Default.ArrowForwardIos,null,tint=RBlue,modifier=Modifier.size(13.dp))
 }
}

@Composable
private fun RedesignedBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF080E15)).padding(horizontal = 11.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(Triple(Tab.HOME, Icons.Default.Home, txEnFirst(english, "HOME", "خانه")), Triple(Tab.SERVERS, Icons.Default.Public, txEnFirst(english, "NODES", "سرورها")), Triple(Tab.SUBSCRIPTION, Icons.Default.Key, txEnFirst(english, "ACCESS", "اشتراک")), Triple(Tab.SETTINGS, Icons.Default.Settings, txEnFirst(english, "SYSTEM", "تنظیمات"))).forEach { (destination, icon, label) ->
            val active = current == destination
            Column(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (active) Color(0xFF132B38) else Color.Transparent)
                .border(if (active) 1.dp else 0.dp, if (active) Color(0xFF28536A) else Color.Transparent, RoundedCornerShape(11.dp))
                .clickable { onSelect(destination) }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = if (active) RBlue else RMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = if (active) RBlue else RMuted, fontSize = 8.sp, fontWeight = if (active) FontWeight.Black else FontWeight.Medium, letterSpacing = .6.sp)
            }
        }
    }
}


/* YekiVPN 0.9.2 — Motion Studio home experience.
 * UI-only redesign: VPN, subscription, server selection and API flows stay intact.
 */
@Composable
private fun MotionHomeScreen(
    english: Boolean,
    server: String?,
    serverCount: Int,
    connectionStatus: String,
    onServers: () -> Unit,
    onActivate: () -> Unit,
    onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = when {
        connected -> Color(0xFF65F0B2)
        failed -> Color(0xFFFF647C)
        else -> Color(0xFF70D7FF)
    }
    val motion = rememberInfiniteTransition(label = "yeki-motion-studio")
    val orbit by motion.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000), RepeatMode.Restart),
        label = "orbit-rotation"
    )
    val pulse by motion.animateFloat(
        initialValue = .78f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "core-pulse"
    )
    val scan by motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "scan-line"
    )
    val bars = rememberInfiniteTransition(label = "telemetry-bars")
    val barA by bars.animateFloat(.25f, .92f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "bar-a")
    val barB by bars.animateFloat(.42f, .76f, infiniteRepeatable(tween(1150), RepeatMode.Reverse), label = "bar-b")
    val barC by bars.animateFloat(.18f, .88f, infiniteRepeatable(tween(970), RepeatMode.Reverse), label = "bar-c")
    val barD by bars.animateFloat(.55f, .98f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "bar-d")

    LazyColumn(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF07111B), Color(0xFF090E19), Color(0xFF080D14)))
        ),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 9.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        txEnFirst(english, "YEKI / NETWORK INTELLIGENCE", "YEKI / هوشمندی شبکه"),
                        color = Color(0xFF76DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        txEnFirst(english, "Your private command deck", "مرکز فرمان اتصال تو"),
                        color = Color(0xFFF0F7FF), fontSize = 21.sp, fontWeight = FontWeight.Black
                    )
                    Text(
                        txEnFirst(english, "Live network · encrypted routing · total control", "شبکه زنده · مسیریابی رمزنگاری‌شده · کنترل کامل"),
                        color = Color(0xFF8195A8), fontSize = 9.sp
                    )
                }
                Box(
                    Modifier.size(43.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF12334A), Color(0xFF142337))))
                        .border(1.dp, Color(0xFF28516A), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Hub, null, tint = Color(0xFF79DEFF), modifier = Modifier.size(22.dp))
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF102B40), Color(0xFF111B2C), Color(0xFF101B24))))
                    .border(1.dp, Color(0xFF28516A), RoundedCornerShape(25.dp))
                    .padding(horizontal = 13.dp, vertical = 15.dp)
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(txEnFirst(english, "CORE STATUS", "وضعیت هسته"), color = Color(0xFF82DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                when {
                                    connected -> txEnFirst(english, "TUNNEL IS LIVE", "تونل فعال است")
                                    connecting -> txEnFirst(english, "ESTABLISHING LINK", "در حال ساخت تونل")
                                    failed -> txEnFirst(english, "LINK INTERRUPTED", "ارتباط برقرار نشد")
                                    else -> txEnFirst(english, "SYSTEM STANDBY", "سیستم آماده‌به‌کار")
                                },
                                color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp
                            )
                        }
                        Surface(color = Color(0xFF07131E), shape = RoundedCornerShape(9.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF28475C))) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                                Spacer(Modifier.width(6.dp))
                                Text(if (connected) "SECURE" else if (connecting) "LINKING" else "READY", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(218.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension * .405f
                            drawCircle(Color(0xFF1A3D52), radius, center, style = Stroke(1.dp.toPx()))
                            drawCircle(Color(0xFF244B60), radius * .82f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(accent.copy(alpha = .035f), radius * .66f, center)
                            drawCircle(accent.copy(alpha = .24f), radius * .66f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(Color(0xFF6EDBFF).copy(alpha = .14f), radius * .49f, center, style = Stroke(1.dp.toPx()))
                            rotate(orbit, center) {
                                drawLine(
                                    Brush.linearGradient(listOf(Color.Transparent, Color(0xFF72DFFF), Color.Transparent)),
                                    Offset(center.x, center.y - radius),
                                    Offset(center.x, center.y + radius),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(Color(0xFF9DEAFF), 4.dp.toPx(), Offset(center.x, center.y - radius))
                                drawCircle(Color(0xFF65F0B2), 2.8.dp.toPx(), Offset(center.x + radius * .82f, center.y))
                            }
                            val scanY = center.y - radius + (radius * 2f * scan)
                            drawLine(Color(0xFF74DFFF).copy(alpha = .24f), Offset(center.x - radius * .78f, scanY), Offset(center.x + radius * .78f, scanY), 1.dp.toPx())
                            drawCircle(accent.copy(alpha = .08f), radius * .33f * pulse, center)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onConnect,
                                enabled = !connecting,
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(1.6.dp, accent.copy(alpha = .9f)),
                                modifier = Modifier.size(104.dp).shadow(18.dp, CircleShape)
                            ) {
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.radialGradient(listOf(accent.copy(alpha = .24f), Color(0xFF0A1722), Color(0xFF0A1722)))
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (connecting) CircularProgressIndicator(Modifier.size(32.dp), color = accent, strokeWidth = 2.5.dp)
                                    else Icon(
                                        if (connected) Icons.Default.PowerOff else Icons.Default.Fingerprint,
                                        null, tint = accent, modifier = Modifier.size(39.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            Text(
                                when {
                                    connected -> txEnFirst(english, "DISCONNECT", "قطع اتصال")
                                    connecting -> txEnFirst(english, "PLEASE WAIT", "لطفاً صبر کن")
                                    else -> txEnFirst(english, "TAP TO INITIATE", "برای شروع لمس کن")
                                },
                                color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("YXR / CORE  •  AES ROUTING", color = Color(0xFF7892A7), fontSize = 7.sp, letterSpacing = .7.sp)
                        Text(txEnFirst(english, "رمزنگاری فعال", "ENCRYPTION READY"), color = Color(0xFF65F0B2), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(
                    Triple(txEnFirst(english, "NODES", "سرورها"), serverCount.toString(), Color(0xFF78DFFF)),
                    Triple(txEnFirst(english, "ENGINE", "موتور"), "XRAY", Color(0xFFB5A2FF)),
                    Triple(txEnFirst(english, "PRIVACY", "امنیت"), if (connected) "ON" else "READY", Color(0xFF65F0B2))
                ).forEach { (label, value, color) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                            .background(Color(0xFF101B28)).border(1.dp, Color(0xFF20384A), RoundedCornerShape(15.dp))
                            .padding(horizontal = 11.dp, vertical = 12.dp)
                    ) {
                        Text(label, color = Color(0xFF7891A6), fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                    .background(Color(0xFF0D1824)).border(1.dp, Color(0xFF20374A), RoundedCornerShape(19.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "LIVE TELEMETRY", "داده‌نمای زنده"), color = Color(0xFF78DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                        Text(txEnFirst(english, "Network activity visualizer", "نمایشگر فعالیت شبکه"), color = Color(0xFFEAF5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(if (connected) "● LIVE" else "○ IDLE", color = if (connected) Color(0xFF65F0B2) else Color(0xFF8A9AAA), fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    listOf(barA, barB, barC, barD, barB * .8f, barA * .72f, barD * .9f, barC * .7f, barA * .9f, barB * .6f, barC * .95f, barD * .7f).forEachIndexed { index, level ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight(level.coerceIn(.08f, 1f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF71DFFF), Color(0xFF28678A).copy(alpha = .28f))))
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(txEnFirst(english, "SIGNAL", "سیگنال"), color = Color(0xFF6F879A), fontSize = 7.sp)
                    Text(txEnFirst(english, "ROUTE MONITOR", "پایش مسیر"), color = Color(0xFF6F879A), fontSize = 7.sp)
                    Text(txEnFirst(english, "REAL-TIME UI", "نمای زنده"), color = Color(0xFF6F879A), fontSize = 7.sp)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Color(0xFF111A29)).border(1.dp, Color(0xFF2A3B57), RoundedCornerShape(19.dp)).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF1C3450)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Route, null, tint = Color(0xFF85DFFF), modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "ROUTE INTELLIGENCE", "هوشمندی مسیر"), color = Color(0xFF7BDFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text(server ?: txEnFirst(english, "Smart Connect", "اتصال هوشمند"), color = Color(0xFFF0F6FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onServers) { Text(txEnFirst(english, "EXPLORE", "انتخاب"), color = Color(0xFF7BDFFF), fontSize = 8.sp, fontWeight = FontWeight.Black) }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        txEnFirst(english, "AUTO ROUTE", "مسیر هوشمند"),
                        txEnFirst(english, "31+ NODE READY", "$serverCount سرور")
                    ).forEach { item ->
                        Surface(color = Color(0xFF0A1420), shape = RoundedCornerShape(8.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263D52))) {
                            Text(item, Modifier.padding(horizontal = 9.dp, vertical = 7.dp), color = Color(0xFFA7B9C9), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Surface(
                onClick = onActivate, color = Color(0xFF10291F), shape = RoundedCornerShape(17.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2E654B))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C4734)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Key, null, tint = Color(0xFF75F0B1), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "IDENTITY & SUBSCRIPTION", "هویت و اشتراک"), color = Color(0xFF77F0B1), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text(txEnFirst(english, "Manage your private access key", "مدیریت کلید دسترسی اختصاصی"), color = Color(0xFFEAF8F0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = Color(0xFF75F0B1), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}


/* YekiVPN 0.9.3 — AETHER / bespoke editorial network interface. Original motion system, zero template reuse.
 * New visual system; all VPN, subscription and server actions remain delegated to existing callbacks.
 */
private val AetherVoid get() = if (activeTheme == "light") Color(0xFFF2F6FA) else Color(0xFF050914)
private val AetherSurface get() = if (activeTheme == "light") Color(0xFFFFFFFF) else Color(0xFF0C1726)
private val AetherPaper get() = if (activeTheme == "light") Color(0xFF15283A) else Color(0xFFF1F7FF)
private val AetherMuted get() = if (activeTheme == "light") Color(0xFF60758A) else Color(0xFF8DA5BC)
private val AetherAcid get() = if (activeTheme == "light") Color(0xFF087FA3) else if (activeTheme == "forest") Color(0xFF7BE8B7) else Color(0xFF68DFFF)
private val AetherLine get() = if (activeTheme == "light") Color(0xFFD8E4EE) else Color(0xFF203A52)
private val AetherOrange = Color(0xFFFFA86B)

@Composable
private fun YekiGlyph(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier) {
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * .20f, size.height * .18f)
            lineTo(size.width * .50f, size.height * .48f)
            lineTo(size.width * .80f, size.height * .18f)
            moveTo(size.width * .50f, size.height * .48f)
            lineTo(size.width * .50f, size.height * .84f)
        }
        drawPath(p, tint, style = Stroke(width = size.minDimension * .14f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawCircle(tint, size.minDimension * .055f, Offset(size.width * .20f, size.height * .18f))
        drawCircle(tint, size.minDimension * .055f, Offset(size.width * .80f, size.height * .18f))
    }
}

private class YekiEarthGlRenderer(context: android.content.Context) : android.opengl.GLSurfaceView.Renderer {
    @Volatile var rotationDegrees: Float = 0f
    private val appContext = context.applicationContext
    private var program = 0
    private var textureId = 0
    private var vertexBuffer: java.nio.FloatBuffer? = null
    private var indexBuffer: java.nio.ShortBuffer? = null
    private var indexCount = 0
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var cameraDistance = 4.4f
    private val startNanos = System.nanoTime()

    override fun onSurfaceCreated(gl: javax.microedition.khronos.opengles.GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        android.opengl.GLES20.glClearColor(0.004f, 0.012f, 0.026f, 1f)
        android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_DEPTH_TEST)
        android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_CULL_FACE)
        android.opengl.GLES20.glCullFace(android.opengl.GLES20.GL_BACK)
        val vertexShader = """
            attribute vec3 aPosition;
            attribute vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform float uCameraZ;
            varying vec2 vUv;
            varying float vLight;
            varying float vRim;
            varying vec3 vSpherePos;
            void main() {
              vec4 world = uModel * vec4(aPosition, 1.0);
              gl_Position = uMvp * vec4(aPosition, 1.0);
              vUv = aUv;
              vSpherePos = aPosition;
              vec3 n = normalize(mat3(uModel) * aPosition);
              vec3 lightDir = normalize(vec3(-0.58, 0.30, 0.76));
              vLight = dot(n, lightDir);
              vec3 viewDir = normalize(vec3(0.0, 0.0, uCameraZ) - world.xyz);
              vRim = pow(1.0 - max(dot(n, viewDir), 0.0), 3.2);
            }
        """.trimIndent()
        val fragmentShader = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uTime;
            varying vec2 vUv;
            varying float vLight;
            varying float vRim;
            varying vec3 vSpherePos;
            float hash31(vec3 p) {
              p = fract(p * 0.1031);
              p += dot(p, p.yzx + 33.33);
              return fract((p.x + p.y) * p.z);
            }
            float noise3(vec3 p) {
              vec3 i = floor(p);
              vec3 f = fract(p);
              f = f * f * (3.0 - 2.0 * f);
              return mix(mix(mix(hash31(i), hash31(i + vec3(1.0,0.0,0.0)), f.x),
                             mix(hash31(i + vec3(0.0,1.0,0.0)), hash31(i + vec3(1.0,1.0,0.0)), f.x), f.y),
                         mix(mix(hash31(i + vec3(0.0,0.0,1.0)), hash31(i + vec3(1.0,0.0,1.0)), f.x),
                             mix(hash31(i + vec3(0.0,1.0,1.0)), hash31(i + vec3(1.0,1.0,1.0)), f.x), f.y), f.z);
            }
            void main() {
              vec3 earth = texture2D(uTexture, vUv).rgb;
              float daylight = smoothstep(-0.24, 0.22, vLight);
              float cloudField = noise3(vSpherePos * 8.5 + vec3(uTime * 0.035, 0.0, uTime * 0.012));
              cloudField = cloudField * 0.68 + noise3(vSpherePos * 17.0 + vec3(uTime * 0.052, 1.7, 0.0)) * 0.32;
              float clouds = smoothstep(0.53, 0.69, cloudField) * smoothstep(-0.34, 0.10, vLight);
              vec3 litEarth = earth * (0.12 + 0.88 * daylight);
              vec3 twilight = vec3(0.95, 0.34, 0.12) * (1.0 - smoothstep(-0.18, 0.02, vLight)) * 0.10;
              vec3 cloudColor = vec3(0.82, 0.91, 1.0) * clouds * (0.48 + 0.52 * daylight);
              vec3 atmosphere = vec3(0.08, 0.42, 0.95) * vRim * 0.92;
              float oceanSheen = smoothstep(0.28, 0.82, earth.b - earth.r) * daylight * 0.10;
              vec3 color = litEarth + cloudColor + twilight + atmosphere + vec3(0.10,0.30,0.52) * oceanSheen;
              gl_FragColor = vec4(color, 1.0);
            }
        """.trimIndent()
        val vs = compileShader(android.opengl.GLES20.GL_VERTEX_SHADER, vertexShader)
        val fs = compileShader(android.opengl.GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        program = if (vs != 0 && fs != 0) linkProgram(vs, fs) else 0
        if (vs != 0) android.opengl.GLES20.glDeleteShader(vs)
        if (fs != 0) android.opengl.GLES20.glDeleteShader(fs)
        buildSphere()
        loadBundledEarthTexture()
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = android.opengl.GLES20.glCreateShader(type)
        android.opengl.GLES20.glShaderSource(shader, source)
        android.opengl.GLES20.glCompileShader(shader)
        val status = IntArray(1)
        android.opengl.GLES20.glGetShaderiv(shader, android.opengl.GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            android.util.Log.e("YekiEarth", android.opengl.GLES20.glGetShaderInfoLog(shader))
            android.opengl.GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun linkProgram(vs: Int, fs: Int): Int {
        val p = android.opengl.GLES20.glCreateProgram()
        android.opengl.GLES20.glAttachShader(p, vs)
        android.opengl.GLES20.glAttachShader(p, fs)
        android.opengl.GLES20.glLinkProgram(p)
        val status = IntArray(1)
        android.opengl.GLES20.glGetProgramiv(p, android.opengl.GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            android.util.Log.e("YekiEarth", android.opengl.GLES20.glGetProgramInfoLog(p))
            android.opengl.GLES20.glDeleteProgram(p)
            return 0
        }
        return p
    }

    private fun buildSphere() {
        val latitudes = 64
        val longitudes = 96
        val vertices = java.util.ArrayList<Float>()
        val indices = java.util.ArrayList<Short>()
        for (lat in 0..latitudes) {
            val theta = Math.PI * lat / latitudes
            val sinT = kotlin.math.sin(theta).toFloat()
            val cosT = kotlin.math.cos(theta).toFloat()
            for (lon in 0..longitudes) {
                val phi = 2.0 * Math.PI * lon / longitudes
                val x = -kotlin.math.cos(phi).toFloat() * sinT
                val y = cosT
                val z = kotlin.math.sin(phi).toFloat() * sinT
                vertices.add(x); vertices.add(y); vertices.add(z)
                vertices.add(lon.toFloat() / longitudes); vertices.add(1f - lat.toFloat() / latitudes)
            }
        }
        for (lat in 0 until latitudes) for (lon in 0 until longitudes) {
            val first = (lat * (longitudes + 1) + lon).toShort()
            val second = (first.toInt() + longitudes + 1).toShort()
            indices.add(first); indices.add(second); indices.add((first + 1).toShort())
            indices.add(second); indices.add((second + 1).toShort()); indices.add((first + 1).toShort())
        }
        val vb = java.nio.ByteBuffer.allocateDirect(vertices.size * 4).order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.forEach { vb.put(it) }; vb.position(0); vertexBuffer = vb
        val ib = java.nio.ByteBuffer.allocateDirect(indices.size * 2).order(java.nio.ByteOrder.nativeOrder()).asShortBuffer()
        indices.forEach { ib.put(it) }; ib.position(0); indexBuffer = ib; indexCount = indices.size
    }

    private fun loadBundledEarthTexture() {
        try {
            val options = android.graphics.BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 }
            val bitmap = appContext.assets.open("earth/blue-marble.jpg").use {
                android.graphics.BitmapFactory.decodeStream(it, null, options)
            } ?: throw IllegalStateException("Bundled Earth texture could not be decoded")
            val ids = IntArray(1)
            android.opengl.GLES20.glGenTextures(1, ids, 0)
            textureId = ids[0]
            android.opengl.GLES20.glBindTexture(android.opengl.GLES20.GL_TEXTURE_2D, textureId)
            android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_MIN_FILTER, android.opengl.GLES20.GL_LINEAR)
            android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_MAG_FILTER, android.opengl.GLES20.GL_LINEAR)
            android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_WRAP_S, android.opengl.GLES20.GL_REPEAT)
            android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_WRAP_T, android.opengl.GLES20.GL_CLAMP_TO_EDGE)
            android.opengl.GLUtils.texImage2D(android.opengl.GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            bitmap.recycle()
        } catch (e: Exception) {
            android.util.Log.e("YekiEarth", "Bundled Earth texture unavailable", e)
        }
    }

    override fun onSurfaceChanged(gl: javax.microedition.khronos.opengles.GL10?, width: Int, height: Int) {
        android.opengl.GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1)
        val fieldOfView = 58f
        android.opengl.Matrix.perspectiveM(projection, 0, fieldOfView, ratio, 0.1f, 30f)
        // Fit the complete globe to the device width instead of clipping it with an extreme close-up.
        val halfHorizontalFov = kotlin.math.atan(kotlin.math.tan(Math.toRadians((fieldOfView / 2f).toDouble())) * ratio)
        cameraDistance = (1.08 / kotlin.math.sin(halfHorizontalFov)).toFloat().coerceAtLeast(2.7f)
        android.opengl.Matrix.setLookAtM(view, 0, 0f, 0f, cameraDistance, 0f, 0f, 0f, 0f, 1f, 0f)
    }

    override fun onDrawFrame(gl: javax.microedition.khronos.opengles.GL10?) {
        android.opengl.GLES20.glClear(android.opengl.GLES20.GL_COLOR_BUFFER_BIT or android.opengl.GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0 || textureId == 0 || vertexBuffer == null || indexBuffer == null) return
        android.opengl.Matrix.setRotateM(model, 0, rotationDegrees, 0f, 1f, 0f)
        val mv = FloatArray(16)
        android.opengl.Matrix.multiplyMM(mv, 0, view, 0, model, 0)
        android.opengl.Matrix.multiplyMM(mvp, 0, projection, 0, mv, 0)
        android.opengl.GLES20.glUseProgram(program)
        val pos = android.opengl.GLES20.glGetAttribLocation(program, "aPosition")
        val uv = android.opengl.GLES20.glGetAttribLocation(program, "aUv")
        android.opengl.GLES20.glUniformMatrix4fv(android.opengl.GLES20.glGetUniformLocation(program, "uMvp"), 1, false, mvp, 0)
        android.opengl.GLES20.glUniformMatrix4fv(android.opengl.GLES20.glGetUniformLocation(program, "uModel"), 1, false, model, 0)
        android.opengl.GLES20.glUniform1f(android.opengl.GLES20.glGetUniformLocation(program, "uCameraZ"), cameraDistance)
        val elapsed = (System.nanoTime() - startNanos) / 1_000_000_000f
        android.opengl.GLES20.glUniform1f(android.opengl.GLES20.glGetUniformLocation(program, "uTime"), elapsed)
        vertexBuffer?.position(0)
        android.opengl.GLES20.glEnableVertexAttribArray(pos)
        android.opengl.GLES20.glVertexAttribPointer(pos, 3, android.opengl.GLES20.GL_FLOAT, false, 20, vertexBuffer)
        vertexBuffer?.position(3)
        android.opengl.GLES20.glEnableVertexAttribArray(uv)
        android.opengl.GLES20.glVertexAttribPointer(uv, 2, android.opengl.GLES20.GL_FLOAT, false, 20, vertexBuffer)
        android.opengl.GLES20.glActiveTexture(android.opengl.GLES20.GL_TEXTURE0)
        android.opengl.GLES20.glBindTexture(android.opengl.GLES20.GL_TEXTURE_2D, textureId)
        android.opengl.GLES20.glUniform1i(android.opengl.GLES20.glGetUniformLocation(program, "uTexture"), 0)
        indexBuffer?.position(0)
        android.opengl.GLES20.glDrawElements(android.opengl.GLES20.GL_TRIANGLES, indexCount, android.opengl.GLES20.GL_UNSIGNED_SHORT, indexBuffer)
        android.opengl.GLES20.glDisableVertexAttribArray(pos)
        android.opengl.GLES20.glDisableVertexAttribArray(uv)
    }
}

@Composable
private fun CosmicEarthGlobe(modifier: Modifier, rotation: Float) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val renderer = remember { YekiEarthGlRenderer(context) }
    renderer.rotationDegrees = rotation
    androidx.compose.ui.viewinterop.AndroidView(
        modifier = modifier,
        factory = { ctx ->
            android.opengl.GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                holder.setFormat(android.graphics.PixelFormat.OPAQUE)
                setRenderer(renderer)
                renderMode = android.opengl.GLSurfaceView.RENDERMODE_CONTINUOUSLY
                setZOrderOnTop(false)
            }
        },
        update = { renderer.rotationDegrees = rotation }
    )
}

@Composable
private fun CosmicFlagChip(flag: String, modifier: Modifier = Modifier) {
    Box(modifier.size(25.dp), contentAlignment = Alignment.Center) {
        Text(flag, fontSize = 19.sp, modifier = Modifier.shadow(5.dp, CircleShape))
    }
}

@Composable
private fun YekiStartupScreen(english: Boolean, ready: Boolean) {
    val motion = rememberInfiniteTransition(label = "atelier-startup")
    val sweep by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Restart), label = "atelier-startup-sweep")
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (ready) 1f else .78f,
        animationSpec = tween(850),
        label = "atelier-startup-progress"
    )
    Box(Modifier.fillMaxSize().background(AtelierBackground), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * sweep
            drawLine(AtelierLine, Offset(size.width * .08f, size.height * .57f), Offset(size.width * .92f, size.height * .57f), 1.dp.toPx())
            drawLine(AtelierOrange.copy(alpha = .8f), Offset(x, size.height * .57f), Offset((x + 42.dp.toPx()).coerceAtMost(size.width), size.height * .57f), 2.dp.toPx())
            drawRect(AtelierOrange.copy(alpha = .06f), Offset(0f, size.height * .18f), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            drawRect(AtelierOrange.copy(alpha = .06f), Offset(0f, size.height * .82f), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 34.dp), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("YEKI", color = AtelierPaper, fontSize = 43.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text(if (english) "PRIVATE NETWORK" else "شبکه خصوصی", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.height(22.dp))
            Text(if (english) "Preparing your\\nprivate connection." else "در حال آماده‌سازی\\nاتصال خصوصی تو.", color = AtelierPaper, fontSize = 23.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
            Text(if (english) "Checking access and synchronizing routes." else "بررسی دسترسی و همگام‌سازی مسیرها.", color = AtelierMuted, fontSize = 10.sp)
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(3.dp), color = AtelierOrange, trackColor = AtelierLine)
            Text(if (ready) (if (english) "READY" else "آماده") else (if (english) "INITIALIZING" else "در حال راه‌اندازی"), color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
        }
    }
}

@Composable
private fun AetherTopHeader(english: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(AetherVoid).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).shadow(10.dp, RoundedCornerShape(13.dp))
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(listOf(AetherAcid, AetherAcid.copy(alpha = .72f), AetherSurface)))
                .border(1.dp, Color.White.copy(alpha = .24f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) { YekiGlyph(Modifier.size(27.dp), AetherVoid) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("YEKI", color = AetherPaper, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("PRIVATE NETWORK SYSTEM", color = AetherMuted, fontSize = 7.sp, letterSpacing = 1.6.sp)
        }
    }
}

@Composable
private fun AetherBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(start=13.dp,end=13.dp,top=5.dp,bottom=9.dp).shadow(22.dp,RoundedCornerShape(26.dp)),
        color=Color(0xD90C1A2B),shape=RoundedCornerShape(26.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color.White.copy(alpha=.14f))) {
        Row(Modifier.fillMaxWidth().padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            val entries=listOf(
                Triple(Tab.HOME,Icons.Default.Bolt,txEnFirst(english,"Home","خانه")),
                Triple(Tab.SERVERS,Icons.Default.Public,txEnFirst(english,"Servers","سرورها")),
                Triple(Tab.SUBSCRIPTION,Icons.Default.Key,txEnFirst(english,"Subscription","اشتراک")),
                Triple(Tab.SETTINGS,Icons.Default.Tune,txEnFirst(english,"Settings","تنظیمات")))
            entries.forEach { (tab,icon,label) ->
                val selected=current==tab
                Surface(onClick={onSelect(tab)},modifier=Modifier.weight(1f),color=if(selected)Color(0xFF68DFFF).copy(alpha=.16f)else Color.Transparent,
                    shape=RoundedCornerShape(18.dp),border=if(selected)androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF68DFFF).copy(alpha=.5f))else null) {
                    Column(Modifier.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(icon,null,tint=if(selected)AetherAcid else AetherMuted,modifier=Modifier.size(19.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(label,color=if(selected)AetherPaper else AetherMuted,fontSize=9.sp,fontWeight=if(selected)FontWeight.Black else FontWeight.Medium)
                    }
                }
            }
        }
    }
}


@Composable
private fun CosmicConnectionCore(english:Boolean,connected:Boolean,connecting:Boolean,failed:Boolean,onConnect:()->Unit) {
    val motion=rememberInfiniteTransition(label="connection-core")
    val rotation by motion.animateFloat(0f,360f,infiniteRepeatable(tween(if(connected)9000 else 17000),RepeatMode.Restart),label="core-rotation")
    val reverse by motion.animateFloat(360f,0f,infiniteRepeatable(tween(23000),RepeatMode.Restart),label="core-reverse")
    val pulse by motion.animateFloat(.965f,1.035f,infiniteRepeatable(tween(1700),RepeatMode.Reverse),label="core-pulse")
    val accent=when{connected->Color(0xFF7AF0C2);connecting->Color(0xFFFFB36C);failed->Color(0xFFFF657A);else->AetherAcid}
    Box(Modifier.fillMaxWidth().height(330.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val c=Offset(size.width/2f,size.height/2f);val r=size.minDimension*.32f
            drawCircle(accent.copy(alpha=.055f),r*1.65f*pulse,c);drawCircle(Color(0xFF19334B),r*1.17f,c,style=Stroke(1.dp.toPx()))
            drawCircle(accent.copy(alpha=.25f),r*.98f,c,style=Stroke(1.dp.toPx()))
            rotate(rotation,c){drawArc(Brush.sweepGradient(listOf(Color.Transparent,accent,Color.Transparent)),12f,100f,false,Offset(c.x-r*1.2f,c.y-r*1.2f),androidx.compose.ui.geometry.Size(r*2.4f,r*2.4f),style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round));drawCircle(accent,4.dp.toPx(),Offset(c.x,c.y-r*1.2f))}
            rotate(reverse,c){drawArc(Brush.sweepGradient(listOf(Color.Transparent,Color(0xFF8F9DFF),Color.Transparent)),190f,80f,false,Offset(c.x-r*1.42f,c.y-r*1.42f),androidx.compose.ui.geometry.Size(r*2.84f,r*2.84f),style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round))}
            for(i in 0..5){val a=(rotation+i*60f)*Math.PI.toFloat()/180f;val rr=r*1.48f;drawCircle(if(i%2==0)accent.copy(alpha=.8f)else Color(0xFF8F9DFF),2.dp.toPx(),Offset(c.x+kotlin.math.cos(a)*rr,c.y+kotlin.math.sin(a)*rr))}
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            Text(when{connected->if(english)"SECURE TUNNEL ACTIVE"else"تونل امن برقرار است";connecting->if(english)"NEGOTIATING ENCRYPTED ROUTE"else"در حال برقراری مسیر رمزگذاری‌شده";failed->if(english)"CORE NEEDS ATTENTION"else"هسته به بررسی نیاز دارد";else->if(english)"CORE STANDBY"else"هسته آماده اتصال"},color=accent,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)
            Spacer(Modifier.height(13.dp))
            Surface(onClick=onConnect,enabled=!connecting,modifier=Modifier.size(142.dp).graphicsLayer{scaleX=pulse;scaleY=pulse}.shadow(28.dp,CircleShape),shape=CircleShape,color=Color.Transparent,border=androidx.compose.foundation.BorderStroke(1.6.dp,accent.copy(alpha=.9f))){
                Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(accent.copy(alpha=.24f),Color(0xFF132B42),Color(0xFF07111E)))),contentAlignment=Alignment.Center){
                    Box(Modifier.fillMaxSize().padding(9.dp).border(1.dp,Color.White.copy(alpha=.10f),CircleShape))
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        if(connecting)CircularProgressIndicator(Modifier.size(37.dp),color=accent,strokeWidth=2.5.dp)else Icon(if(connected)Icons.Default.PowerOff else Icons.Default.FlashOn,null,tint=accent,modifier=Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp));Text(if(connected)if(english)"DISCONNECT"else"قطع اتصال"else if(english)"CONNECT"else"اتصال",color=AetherPaper,fontSize=10.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
                    }
                }
            }
            Spacer(Modifier.height(13.dp));Text(if(connected)if(english)"YOUR TRAFFIC IS ROUTED"else"ترافیک از مسیر امن عبور می‌کند"else if(connecting)if(english)"PLEASE WAIT"else"لطفاً کمی صبر کن"else if(english)"TAP TO ACTIVATE THE CORE"else"برای فعال‌سازی هسته لمس کن",color=AetherMuted,fontSize=8.sp,letterSpacing=1.sp)
        }
    }
}

@Composable
private fun AetherHomeScreen(english:Boolean,server:String?,serverCount:Int,connectionStatus:String,onServers:()->Unit,onActivate:()->Unit,onConnect:()->Unit){
    val connected=connectionStatus=="connected";val connecting=connectionStatus=="connecting";val failed=connectionStatus=="error"
    val accent=when{connected->Color(0xFF7AF0C2);connecting->Color(0xFFFFB36C);failed->Color(0xFFFF657A);else->AetherAcid}
    LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AetherVoid,Color(0xFF0A1B2B),AetherVoid))),
        contentPadding=PaddingValues(horizontal=19.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(if(english)"YEKI / QUANTUM ACCESS"else"YEKI / دسترسی هوشمند",color=AetherAcid,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.8.sp)
                    Text(if(english)"Your private gateway."else"دروازه خصوصی تو.",color=AetherPaper,fontSize=25.sp,fontWeight=FontWeight.Black)
                    Text(if(english)"A living connection engine."else"یک هسته اتصال زنده و هوشمند.",color=AetherMuted,fontSize=10.sp)
                }
                Box(Modifier.size(45.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF122940)).border(1.dp,Color(0xFF31536B),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){YekiGlyph(Modifier.size(27.dp),AetherAcid)}
            }
        }
        item{
            Surface(Modifier.fillMaxWidth(),color=Color(0xB90C1A2B),shape=RoundedCornerShape(28.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF2A4D67)),shadowElevation=18.dp){
                Column(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){Text(if(english)"CONNECTION ENGINE"else"هسته اتصال",color=AetherMuted,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.6.sp);Text(if(english)"YEKI / CORE 01"else"YEKI / هسته ۰۱",color=AetherPaper,fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)}
                        Surface(color=accent.copy(alpha=.12f),shape=CircleShape,border=androidx.compose.foundation.BorderStroke(1.dp,accent.copy(alpha=.45f))){
                            Row(Modifier.padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).clip(CircleShape).background(accent));Spacer(Modifier.width(6.dp));Text(if(connected)if(english)"LIVE"else"فعال"else if(connecting)if(english)"LINKING"else"در حال اتصال"else if(failed)if(english)"ERROR"else"خطا"else if(english)"READY"else"آماده",color=accent,fontSize=8.sp,fontWeight=FontWeight.Black)}
                        }
                    }
                    CosmicConnectionCore(english,connected,connecting,failed,onConnect)
                    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=5.dp),horizontalArrangement=Arrangement.SpaceEvenly){
                        Column(horizontalAlignment=Alignment.CenterHorizontally){Text(if(english)"ROUTE"else"مسیر",color=AetherMuted,fontSize=8.sp);Text(if(english)"ENCRYPTED"else"رمزگذاری‌شده",color=AetherPaper,fontSize=10.sp,fontWeight=FontWeight.Bold)}
                        Box(Modifier.width(1.dp).height(30.dp).background(AetherLine))
                        Column(horizontalAlignment=Alignment.CenterHorizontally){Text(if(english)"NODES"else"سرورها",color=AetherMuted,fontSize=8.sp);Text(if(serverCount>0)serverCount.toString()else"—",color=AetherAcid,fontSize=14.sp,fontWeight=FontWeight.Black)}
                        Box(Modifier.width(1.dp).height(30.dp).background(AetherLine))
                        Column(horizontalAlignment=Alignment.CenterHorizontally){Text(if(english)"ENGINE"else"موتور",color=AetherMuted,fontSize=8.sp);Text("XRAY",color=AetherPaper,fontSize=10.sp,fontWeight=FontWeight.Black)}
                    }
                }
            }
        }
        item{
            Surface(onClick=onServers,modifier=Modifier.fillMaxWidth(),color=Color(0xA9142940),shape=RoundedCornerShape(20.dp),border=androidx.compose.foundation.BorderStroke(1.dp,AetherLine)){
                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF173650)),contentAlignment=Alignment.Center){Icon(Icons.Default.Public,null,tint=AetherAcid,modifier=Modifier.size(24.dp))}
                    Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Text(if(english)"ACTIVE ROUTE"else"مسیر انتخاب‌شده",color=AetherMuted,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.3.sp)
                        Text(server?:if(english)"Smart Connect"else"اتصال هوشمند",color=AetherPaper,fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(if(english)"Tap to inspect available destinations"else"برای مشاهده و انتخاب سرورها لمس کن",color=AetherMuted,fontSize=9.sp)
                    };Icon(Icons.Default.ArrowOutward,null,tint=AetherAcid)
                }
            }
        }
        item{
            Surface(onClick=onActivate,modifier=Modifier.fillMaxWidth(),color=Color(0x99121D31),shape=RoundedCornerShape(20.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF2A405A))){
                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF183B52)),contentAlignment=Alignment.Center){Icon(Icons.Default.Key,null,tint=AetherAcid,modifier=Modifier.size(22.dp))}
                    Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(if(english)"MEMBERSHIP ACCESS"else"دسترسی اشتراک",color=AetherPaper,fontSize=12.sp,fontWeight=FontWeight.Black);Text(if(english)"Manage keys, services and data"else"مدیریت کلید، سرویس و حجم مصرفی",color=AetherMuted,fontSize=9.sp)}
                    Icon(Icons.Default.ChevronRight,null,tint=AetherMuted)
                }
            }
        }
        item{
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                listOf((if(english)"PRIVATE BY DESIGN"else"حریم خصوصی") to (if(english)"Protected route"else"مسیر محافظت‌شده"),(if(english)"SMART ROUTING"else"مسیر هوشمند") to (if(english)"Best available node"else"انتخاب سرور مناسب")).forEach{pair->
                    Surface(Modifier.weight(1f),color=Color(0x80101E30),shape=RoundedCornerShape(16.dp),border=androidx.compose.foundation.BorderStroke(1.dp,AetherLine)){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Icon(Icons.Default.VerifiedUser,null,tint=AetherAcid,modifier=Modifier.size(17.dp));Text(pair.first,color=AetherPaper,fontSize=8.sp,fontWeight=FontWeight.Black);Text(pair.second,color=AetherMuted,fontSize=8.sp)}
                    }
                }
            }
        }
    }
}



private val AtelierBackground = Color(0xFF10110F)
private val AtelierPaper = Color(0xFFF2EFE7)
private val AtelierMuted = Color(0xFF9A9A91)
private val AtelierOrange = Color(0xFFFF6038)
private val AtelierLine = Color(0xFF343630)
private val AtelierBlue = Color(0xFF8DA8FF)

@Composable
private fun YekiAtelierWelcomeScreen(
    english: Boolean,
    key: String,
    activating: Boolean,
    activationError: String?,
    onKey: (String) -> Unit,
    onActivate: () -> Unit,
    onLanguage: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "atelier-welcome-flow")
    val drift by motion.animateFloat(
        -0.10f, 0.10f,
        infiniteRepeatable(tween(4200, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse),
        label = "atelier-flow-drift"
    )
    Box(Modifier.fillMaxSize().background(AtelierBackground)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(AtelierBackground)
            for (i in 0..7) {
                val path = Path().apply {
                    moveTo(-w * .12f, h * (.47f + i * .052f))
                    cubicTo(
                        w * (.18f + drift), h * (.33f + i * .052f),
                        w * (.56f - drift), h * (.65f + i * .045f),
                        w * 1.12f, h * (.40f + i * .052f)
                    )
                }
                val alpha = if (i == 3) .88f else .20f + (i % 3) * .06f
                drawPath(
                    path,
                    Brush.linearGradient(listOf(AtelierOrange.copy(alpha = alpha), AtelierPaper.copy(alpha = alpha * .62f), AtelierBlue.copy(alpha = alpha * .72f))),
                    style = Stroke(width = (if (i == 3) 15f else 1.15f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
            drawRect(AtelierOrange, Offset(w * .075f, h * .665f), androidx.compose.ui.geometry.Size(3.dp.toPx(), h * .115f))
            drawLine(AtelierLine.copy(alpha = .8f), Offset(w * .075f, h * .80f), Offset(w * .925f, h * .80f), 1.dp.toPx())
        }
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 25.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("YEKI", color = AtelierPaper, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("PRIVATE NETWORK", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                }
                Surface(
                    onClick = onLanguage,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(30.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AtelierLine)
                ) {
                    Text(if (english) "FA  /  EN" else "EN  /  FA", color = AtelierPaper, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp))
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text(
                    if (english) "01  /  PRIVATE ACCESS" else "۰۱  /  دسترسی خصوصی",
                    color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp
                )
                Text(
                    if (english) "Your world.\\nYour connection." else "جهانِ تو.\\nاتصالِ بی‌مرز.",
                    color = AtelierPaper, fontSize = 39.sp, lineHeight = 48.sp, fontWeight = FontWeight.Black,
                    letterSpacing = (-1.1).sp
                )
                Text(
                    if (english) "A private network, designed around you." else "شبکه‌ای خصوصی؛ دقیق، سریع و برای خودت.",
                    color = AtelierMuted, fontSize = 12.sp, lineHeight = 19.sp
                )
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text(
                    if (english) "ACTIVATE YOUR ACCESS KEY" else "کلید اختصاصی خودت را وارد کن",
                    color = AtelierPaper, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = onKey,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("YEKI-XXXX-XXXX", color = AtelierMuted) },
                    leadingIcon = { Icon(Icons.Default.Key, null, tint = AtelierOrange) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(17.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AtelierOrange,
                        unfocusedBorderColor = AtelierLine,
                        focusedTextColor = AtelierPaper,
                        unfocusedTextColor = AtelierPaper,
                        cursorColor = AtelierOrange,
                        focusedContainerColor = Color(0xFF171915),
                        unfocusedContainerColor = Color(0xFF171915)
                    )
                )
                Button(
                    onClick = onActivate,
                    enabled = !activating,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(17.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierOrange, contentColor = AtelierBackground)
                ) {
                    if (activating) CircularProgressIndicator(Modifier.size(19.dp), color = AtelierBackground, strokeWidth = 2.dp)
                    else Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (activating) (if (english) "VERIFYING KEY" else "در حال بررسی کلید") else (if (english) "ENTER YEKI" else "ورود به Yeki"),
                        fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp
                    )
                }
                if (activationError != null) {
                    Text(activationError, color = Color(0xFFFF9078), fontSize = 10.sp, lineHeight = 16.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Lock, null, tint = AtelierMuted, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (english) "YOUR KEY IS VERIFIED SECURELY" else "کلید شما به‌صورت امن اعتبارسنجی می‌شود",
                        color = AtelierMuted, fontSize = 8.sp, letterSpacing = .5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun YekiAtelierTopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(AtelierBackground).padding(horizontal = 22.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("YEKI", color = AtelierPaper, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 3.5.sp)
            Text(if (english) "PRIVATE NETWORK" else "شبکه خصوصی", color = AtelierMuted, fontSize = 7.sp, letterSpacing = 1.7.sp)
        }
        Box(Modifier.width(5.dp).height(5.dp).clip(CircleShape).background(AtelierOrange))
        Spacer(Modifier.width(8.dp))
        Text(if (english) "SECURE" else "امن", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.width(14.dp))
        Surface(onClick = onLanguage, color = Color.Transparent, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, AtelierLine)) {
            Text(if (english) "FA" else "EN", color = AtelierPaper, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun YekiAtelierBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(AtelierBackground)) {
        HorizontalDivider(color = AtelierLine, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val entries = listOf(
                Triple(Tab.HOME, Icons.Default.Home, if (english) "HOME" else "خانه"),
                Triple(Tab.SERVERS, Icons.Default.Public, if (english) "ROUTES" else "سرورها"),
                Triple(Tab.SUBSCRIPTION, Icons.Default.Key, if (english) "ACCESS" else "اشتراک"),
                Triple(Tab.SETTINGS, Icons.Default.Tune, if (english) "SETTINGS" else "تنظیمات")
            )
            entries.forEach { (tab, icon, label) ->
                val selected = current == tab
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onSelect(tab) }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.width(23.dp).height(2.dp).clip(RoundedCornerShape(2.dp)).background(if (selected) AtelierOrange else Color.Transparent))
                    Icon(icon, null, tint = if (selected) AtelierOrange else AtelierMuted, modifier = Modifier.size(18.dp))
                    Text(label, color = if (selected) AtelierPaper else AtelierMuted, fontSize = 8.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.Medium, letterSpacing = .4.sp)
                }
            }
        }
    }
}

@Composable
private fun YekiAtelierHomeScreen(
    english: Boolean,
    server: String?,
    serverCount: Int,
    connectionStatus: String,
    onServers: () -> Unit,
    onActivate: () -> Unit,
    onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = when {
        connected -> Color(0xFF83D7A7)
        connecting -> Color(0xFFFFB45C)
        failed -> Color(0xFFFF806B)
        else -> AtelierOrange
    }
    val motion = rememberInfiniteTransition(label = "atelier-home-motion")
    val pulse by motion.animateFloat(1f, 1.035f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "atelier-connect-pulse")
    val drift by motion.animateFloat(-.08f, .08f, infiniteRepeatable(tween(5000), RepeatMode.Reverse), label = "atelier-home-flow")
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierBackground),
        contentPadding = PaddingValues(start = 23.dp, end = 23.dp, top = 9.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Text(if (english) "CONTROL YOUR CONNECTION" else "کنترل اتصال، در اختیار تو", color = AtelierOrange, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
            Spacer(Modifier.height(9.dp))
            Text(if (english) "Freedom,\\non your terms." else "آزادانه؛\\nبا انتخاب تو.", color = AtelierPaper, fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black, letterSpacing = (-.8).sp)
            Spacer(Modifier.height(8.dp))
            Text(if (english) "Your private route is one tap away." else "مسیر خصوصی تو، فقط با یک لمس فاصله دارد.", color = AtelierMuted, fontSize = 11.sp)
            Spacer(Modifier.height(19.dp))
        }
        item {
            Box(Modifier.fillMaxWidth().height(276.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..8) {
                        val path = Path().apply {
                            moveTo(-w * .1f, h * (.55f + i * .047f))
                            cubicTo(w * (.22f + drift), h * (.22f + i * .047f), w * (.58f - drift), h * (.83f + i * .027f), w * 1.1f, h * (.34f + i * .047f))
                        }
                        drawPath(
                            path,
                            Brush.linearGradient(listOf(accent.copy(alpha = if (i == 4) .72f else .12f), AtelierBlue.copy(alpha = .24f), AtelierPaper.copy(alpha = .08f))),
                            style = Stroke(width = (if (i == 4) 12f else 1f).dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawLine(AtelierLine, Offset(0f, h * .93f), Offset(w, h * .93f), 1.dp.toPx())
                }
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text(
                        when {
                            connected -> if (english) "CONNECTION ACTIVE" else "اتصال برقرار است"
                            connecting -> if (english) "CONNECTING" else "در حال اتصال"
                            failed -> if (english) "CONNECTION ISSUE" else "خطا در اتصال"
                            else -> if (english) "READY WHEN YOU ARE" else "آماده‌ای؟"
                        },
                        color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp
                    )
                    Surface(
                        onClick = onConnect,
                        enabled = !connecting,
                        modifier = Modifier.size(116.dp).graphicsLayer { scaleX = pulse; scaleY = pulse },
                        shape = RoundedCornerShape(28.dp),
                        color = accent,
                        shadowElevation = 18.dp
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(if (connected) Icons.Default.PowerOff else Icons.Default.FlashOn, null, tint = AtelierBackground, modifier = Modifier.size(43.dp))
                        }
                    }
                    Text(
                        if (connected) (if (english) "DISCONNECT" else "قطع اتصال") else if (connecting) (if (english) "PLEASE WAIT" else "لطفاً صبر کن") else (if (english) "TAP TO CONNECT" else "برای اتصال لمس کن"),
                        color = AtelierPaper, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp
                    )
                }
                Text(if (english) "YEKI / CORE 01" else "YEKI / هسته ۰۱", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp, modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 2.dp))
                Text(if (english) "PRIVATE BY DESIGN" else "طراحی‌شده برای حریم خصوصی", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 2.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "AVAILABLE ROUTES" else "مسیرهای در دسترس", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(serverCount.toString(), color = AtelierPaper, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Box(Modifier.width(1.dp).height(35.dp).background(AtelierLine))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "ENGINE" else "موتور اتصال", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("XRAY", color = AtelierPaper, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
                Box(Modifier.width(1.dp).height(35.dp).background(AtelierLine))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "TUNNEL" else "تونل", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(if (connected) (if (english) "LIVE" else "فعال") else (if (english) "READY" else "آماده"), color = accent, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Surface(onClick = onServers, color = Color.Transparent, shape = RoundedCornerShape(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (english) "CURRENT ROUTE" else "مسیر انتخاب‌شده", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text(server ?: if (english) "Smart route" else "مسیر هوشمند", color = AtelierPaper, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (english) "Choose a destination" else "برای انتخاب مقصد، لمس کن", color = AtelierMuted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.ArrowOutward, null, tint = AtelierOrange, modifier = Modifier.size(20.dp))
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
        item {
            Surface(onClick = onActivate, color = Color.Transparent, shape = RoundedCornerShape(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (english) "MEMBERSHIP" else "اشتراک و دسترسی", color = AtelierOrange, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text(if (english) "Manage your Yeki access" else "مدیریت کلید و اشتراک Yeki", color = AtelierPaper, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.ArrowOutward, null, tint = AtelierMuted, modifier = Modifier.size(19.dp))
                }
            }
            HorizontalDivider(color = AtelierLine)
        }
    }
}
