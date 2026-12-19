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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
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

private suspend fun readSubscriptionText(rawUrl: String): String = withContext(Dispatchers.IO) {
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
        String(bytes, Charsets.UTF_8).trim().also { require(it.isNotBlank()) { "اشتراک خالی است." } }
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

private suspend fun pingServerCatalog(servers: List<ServerEntry>): List<ServerEntry> = withContext(Dispatchers.IO) {
    val output = servers.toMutableList()
    // libXray pingBatch accepts at most five outbounds per request.
    for (start in servers.indices step 5) {
        val batch = servers.drop(start).take(5)
        val configs = JSONArray()
        batch.forEach { item -> configs.put(JSONObject().put("xrayJson", item.outboundJson).put("outboundTag", item.tag)) }
        val req = JSONObject().put("apiVersion", 3).put("method", "pingBatch")
            .put("payload", JSONObject().put("configs", configs).put("timeout", 5).put("url", "https://cp.cloudflare.com/"))
        val response = JSONObject(LibXray.invoke(req.toString()))
        val results = response.optJSONObject("data")?.optJSONArray("results")
        for (i in batch.indices) {
            val r = results?.optJSONObject(i)
            val delay = r?.optLong("delay", 10000L) ?: 10000L
            val ok = r?.optBoolean("success", false) == true && delay in 1..9999
            val index = start + i
            output[index] = output[index].copy(latencyMs = if (ok) delay else null, online = if (ok) true else null)
        }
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
    val serviceName: String,
    val trafficGb: String,
    val subscriptionUrl: String
)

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
        window.statusBarColor = android.graphics.Color.rgb(9, 12, 11)
        window.navigationBarColor = android.graphics.Color.rgb(11, 16, 32)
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
    var english by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var key by remember { mutableStateOf("") }
    var selectedServer by remember { mutableStateOf("smart") }
    var favoriteServers by remember { mutableStateOf(prefs.getStringSet("favorite_servers", emptySet())?.toSet() ?: emptySet()) }
    var servers by remember { mutableStateOf(decodeServerCache(prefs.getString("server_catalog", null))) }
    var refreshingServers by remember { mutableStateOf(false) }
    var lastServerSync by remember { mutableStateOf(prefs.getString("last_server_sync", null)) }
    var message by remember { mutableStateOf<String?>(null) }
    var appUpdateAvailable by remember { mutableStateOf(false) }
    var activation by remember { mutableStateOf(
        prefs.getString("subscription_url", null)?.let { url ->
            ActivationResult(prefs.getString("service_name", "Yeki VPN") ?: "Yeki VPN", prefs.getString("traffic_gb", "—") ?: "—", url)
        }
    ) }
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
    val currentVpnStatus by rememberUpdatedState(vpnState.status)
    val currentSelectedServer by rememberUpdatedState(selectedServer)
    LaunchedEffect(activation?.subscriptionUrl) {
        val url = activation?.subscriptionUrl ?: return@LaunchedEffect
        // Refresh on activation/app entry and periodically while the app is in use.
        while (true) {
            refreshingServers = true
            try {
                val parsed = withContext(Dispatchers.IO) { parseServerCatalog(readSubscriptionText(url)) }
                val measured = if (currentVpnStatus != "connected" && currentVpnStatus != "connecting") {
                    pingServerCatalog(parsed)
                } else {
                    parsed.map { fresh -> servers.firstOrNull { it.tag == fresh.tag }?.let {
                        fresh.copy(latencyMs = it.latencyMs, online = it.online)
                    } ?: fresh }
                }
                servers = measured
                prefs.edit().putString("server_catalog", encodeServerCache(measured)).apply()
                if (currentSelectedServer != "smart" && parsed.none { it.tag == currentSelectedServer }) selectedServer = "smart"
                lastServerSync = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                prefs.edit().putString("last_server_sync", lastServerSync).apply()
            } catch (e: Exception) {
                if (servers.isEmpty()) message = "همگام‌سازی سرورها ناموفق بود: ${e.message ?: "خطای نامشخص"}"
            } finally { refreshingServers = false }
            delay(15 * 60 * 1000L)
        }
    }
    LaunchedEffect(vpnState.status, vpnState.message) {
        if (vpnState.status == "error" && !vpnState.message.isNullOrBlank()) message = vpnState.message
    }
    val rtl = !english
    CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = lightColorScheme(
            background = Ink, surface = Panel, primary = Violet, onPrimary = Color.White,
            onBackground = TextMain, onSurface = TextMain, secondary = Cyan
        )) {
            Box(Modifier.fillMaxSize().background(Ink)) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    RedesignedTopHeader(english, onLanguage = { english = !english })
                    AnimatedContent(targetState = tab, modifier = Modifier.weight(1f), label = "main-tab") { target ->
                        when (target) {
                            Tab.HOME -> RedesignedHomeScreen(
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
                                            val parsed = withContext(Dispatchers.IO) { parseServerCatalog(readSubscriptionText(url)) }
                                            val measured = if (vpnState.status != "connected" && vpnState.status != "connecting") {
                                                pingServerCatalog(parsed)
                                            } else {
                                                parsed.map { fresh -> servers.firstOrNull { it.tag == fresh.tag }?.let {
                                                    fresh.copy(latencyMs = it.latencyMs, online = it.online)
                                                } ?: fresh }
                                            }
                                            servers = measured
                                            prefs.edit().putString("server_catalog", encodeServerCache(measured)).apply()
                                            if (selectedServer != "smart" && parsed.none { it.tag == selectedServer }) selectedServer = "smart"
                                            lastServerSync = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                                            prefs.edit().putString("last_server_sync", lastServerSync).apply()
                                            message = "فهرست اشتراک به‌روز شد؛ ${parsed.size} سرور دریافت شد."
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
                                activating = activating,
                                activationError = activationError,
                                onKey = { key = it; activation = null; activationError = null
                                    prefs.edit().remove("subscription_url").remove("service_name").remove("traffic_gb").apply()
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
                                                activation = activated
                                                prefs.edit().putString("subscription_url", activated.subscriptionUrl)
                                                    .putString("service_name", activated.serviceName)
                                                    .putString("traffic_gb", activated.trafficGb).apply()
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
                            Tab.SETTINGS -> RedesignedSettingsScreen(english, onLanguage = { english = !english })
                        }
                    }
                    RedesignedBottomNavigation(tab, english) { tab = it }
                }
                message?.let { msg ->
                    Surface(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth(), color = Color(0xFF151D30), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark), shadowElevation = 14.dp) {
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

private fun tx(en: Boolean, fa: String, us: String) = if (en) us else fa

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

private val RBg = Color(0xFFF3F5F9)
private val RInk = Color(0xFF111827)
private val RMuted = Color(0xFF697386)
private val RBlue = Color(0xFF315BEA)
private val RLine = Color(0xFFE1E6EF)
private val RGreen = Color(0xFF15966B)

@Composable
private fun RedesignedTopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(RBg).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = RInk, shape = RoundedCornerShape(13.dp)) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Text("Y", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black) }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("YEKI VPN", color = RInk, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Text(tx(english, "PRIVATE CONNECTION", "اتصال خصوصی، ساده و سریع"), color = RMuted, fontSize = 9.sp)
        }
        Surface(onClick = onLanguage, color = Color.White, shape = RoundedCornerShape(11.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
            Text(if (english) "FA" else "EN", Modifier.padding(horizontal = 13.dp, vertical = 9.dp), color = RInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RedesignedHomeScreen(english: Boolean, server: String?, serverCount: Int, connectionStatus: String, onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    LazyColumn(Modifier.fillMaxSize().background(RBg), contentPadding = PaddingValues(horizontal = 19.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tx(english, "YOUR NETWORK", "شبکهٔ اختصاصی تو"), color = RBlue, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp)
                    Text(tx(english, "Stay connected.", "همیشه متصل بمان."), color = RInk, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
                Surface(color = Color(0xFFE7EDFF), shape = CircleShape) { Icon(Icons.Default.Shield, null, tint = RBlue, modifier = Modifier.padding(12.dp).size(22.dp)) }
            }
        }
        item {
            Surface(color = RInk, shape = RoundedCornerShape(27.dp), shadowElevation = 4.dp) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (connected) Color(0xFF55D6A0) else if (failed) Color(0xFFFF8278) else Color(0xFFFFC46B)))
                        Spacer(Modifier.width(8.dp))
                        Text(if (connected) tx(english, "PROTECTED", "اتصال امن فعال") else if (connecting) tx(english, "CONNECTING", "در حال اتصال") else if (failed) tx(english, "CONNECTION ERROR", "خطا در اتصال") else tx(english, "READY TO CONNECT", "آمادهٔ اتصال"),
                            color = Color.White.copy(alpha = .85f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f)); Text("YEKI / CORE", color = Color(0xFF9BA7BC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(23.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (connected) tx(english, "You are protected", "اتصال برقرار است") else if (connecting) tx(english, "Creating tunnel…", "در حال ساخت تونل…") else if (failed) tx(english, "Could not connect", "اتصال برقرار نشد") else tx(english, "Your privacy, one tap away", "حریم خصوصی تو، فقط با یک لمس"),
                                color = Color.White, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.height(7.dp))
                            Text(if (connected) tx(english, "Tap to disconnect", "برای قطع اتصال لمس کن") else tx(english, "Secure your connection with Yeki", "با یکی، اتصال امن را تجربه کن"), color = Color(0xFFAFB9CA), fontSize = 10.sp)
                        }
                        Surface(onClick = onConnect, enabled = !connecting, shape = CircleShape, color = if (connected) RGreen else RBlue, shadowElevation = 7.dp) {
                            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                                if (connecting) CircularProgressIndicator(Modifier.size(27.dp), color = Color.White, strokeWidth = 2.dp)
                                else Icon(if (connected) Icons.Default.PowerOff else Icons.Default.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(21.dp)); HorizontalDivider(color = Color(0xFF303B50)); Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tx(english, "ENCRYPTED ROUTE", "مسیر رمزنگاری‌شده"), color = Color(0xFFAFB9CA), fontSize = 9.sp)
                        Text("XRAY ENGINE", color = Color(0xFFAFB9CA), fontSize = 9.sp)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tx(english, "CONNECTION ROUTE", "مسیر اتصال"), color = RMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(tx(english, "Choose your destination", "مقصدت را انتخاب کن"), color = RInk, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }
                TextButton(onClick = onServers) { Text(tx(english, "All servers", "همه سرورها"), color = RBlue, fontWeight = FontWeight.Bold) }
            }
            Surface(onClick = onServers, color = Color.White, shape = RoundedCornerShape(19.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFEAF0FF), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Public, null, tint = RBlue, modifier = Modifier.padding(11.dp).size(23.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server ?: tx(english, "Smart Connect", "اتصال هوشمند"), color = RInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(tx(english, "$serverCount servers in your plan", "$serverCount سرور در اشتراک تو"), color = RMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = RMuted)
                }
            }
        }
        item {
            Surface(onClick = onActivate, color = Color.White, shape = RoundedCornerShape(19.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFEAF0FF), shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Key, null, tint = RBlue, modifier = Modifier.padding(11.dp).size(21.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tx(english, "Subscription & activation", "اشتراک و فعال‌سازی"), color = RInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(tx(english, "Manage your Yeki key", "مدیریت کلید و وضعیت اشتراک"), color = RMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = RBlue)
                }
            }
        }
    }
}

@Composable
private fun RedesignedServersScreen(english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?, vpnStatus: String,
    favorites: Set<String>, onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit, onSelect: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val visible = remember(servers, query, filter, favorites) {
        servers.filter { item ->
            (query.isBlank() || item.name.contains(query, true) || item.host.contains(query, true) || item.protocol.contains(query, true)) &&
            (filter == "all" || (filter == "online" && item.online == true) || (filter == "favorites" && item.tag in favorites))
        }.sortedWith(compareBy<ServerEntry> { if (it.online == true) 0 else if (it.online == null) 1 else 2 }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
    }
    LazyColumn(Modifier.fillMaxSize().background(RBg), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item {
            Column(Modifier.padding(bottom = 5.dp)) {
                Text(tx(english, "NETWORK", "شبکه"), color = RBlue, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
                Text(tx(english, "Choose a server", "انتخاب سرور"), color = RInk, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text(tx(english, "Live server status from your subscription.", "وضعیت سرورها از اشتراک فعال تو دریافت می‌شود."), color = RMuted, fontSize = 11.sp)
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(19.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tx(english, "SUBSCRIPTION SYNC", "همگام‌سازی اشتراک"), color = RInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(lastSync?.let { tx(english, "Last sync · $it", "آخرین همگام‌سازی · $it") } ?: tx(english, "Not synced yet", "هنوز همگام نشده"), color = RMuted, fontSize = 10.sp)
                        }
                        Button(onClick = onRefresh, enabled = !refreshing, shape = RoundedCornerShape(11.dp), colors = ButtonDefaults.buttonColors(containerColor = RBlue)) {
                            if (refreshing) CircularProgressIndicator(Modifier.size(15.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp)); Text(tx(english, "Sync", "همگام‌سازی"), fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(if (english) servers.size.toString() + " servers in subscription" else servers.size.toString() + " سرور در اشتراک", color = RBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (vpnStatus == "connected" || vpnStatus == "connecting") Text(tx(english, "Disconnect VPN to measure latency.", "برای سنجش پینگ، VPN را قطع کن."), color = RMuted, fontSize = 10.sp)
                }
            }
        }
        item {
            Surface(onClick = { onSelect("smart") }, color = if (selected == "smart") Color(0xFFE8EDFF) else Color.White, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (selected == "smart") RBlue else RLine)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = RBlue, shape = RoundedCornerShape(10.dp)) { Icon(Icons.Default.Bolt, null, tint = Color.White, modifier = Modifier.padding(9.dp).size(20.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tx(english, "Smart Connect", "اتصال هوشمند"), color = RInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(tx(english, "Choose the fastest healthy server", "انتخاب سریع‌ترین سرور سالم"), color = RMuted, fontSize = 10.sp)
                    }
                    if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = RBlue)
                }
            }
        }
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(tx(english, "Search servers…", "جست‌وجوی سرور…"), fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = RMuted) }, shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RBlue, unfocusedBorderColor = RLine, focusedTextColor = RInk, unfocusedTextColor = RInk, focusedContainerColor = Color.White, unfocusedContainerColor = Color.White))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to tx(english, "All", "همه"), "online" to tx(english, "Online", "آنلاین"), "favorites" to tx(english, "Saved", "نشان‌شده")).forEach { (id, label) ->
                    FilterChip(selected = filter == id, onClick = { filter = id }, label = { Text(label, fontSize = 10.sp) })
                }
            }
        }
        if (visible.isEmpty()) item { Text(tx(english, "No servers found", "سروری پیدا نشد"), color = RMuted, modifier = Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center) }
        items(visible.size) { index ->
            val item = visible[index]
            val ping = item.latencyMs?.let { it.toString() + " ms" } ?: if (item.online == false) tx(english, "Offline", "آفلاین") else tx(english, "Checking", "در انتظار پینگ")
            Surface(onClick = { onSelect(item.tag) }, color = if (selected == item.tag) Color(0xFFE8EDFF) else Color.White, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (selected == item.tag) RBlue else RLine)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFF0F2F7), shape = RoundedCornerShape(10.dp)) { Icon(Icons.Default.Dns, null, tint = RInk, modifier = Modifier.padding(9.dp).size(19.dp)) }
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = RInk, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.protocol + " · " + item.host + ":" + item.port, color = RMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(ping, color = if (item.online == true) RGreen else RMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleFavorite(item.tag) }, modifier = Modifier.size(29.dp)) {
                                Icon(if (item.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null, tint = if (item.tag in favorites) Color(0xFFE4A32B) else RMuted, modifier = Modifier.size(16.dp))
                            }
                            if (selected == item.tag) Icon(Icons.Default.CheckCircle, null, tint = RBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RedesignedSubscriptionScreen(english: Boolean, key: String, activation: ActivationResult?, activating: Boolean, activationError: String?, onKey: (String) -> Unit, onActivate: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    LazyColumn(Modifier.fillMaxSize().background(RBg), contentPadding = PaddingValues(19.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Text(tx(english, "ACCOUNT", "حساب کاربری"), color = RBlue, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
            Text(tx(english, "Your subscription", "اشتراک تو"), color = RInk, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text(tx(english, "Activation and service details in one place.", "فعال‌سازی و اطلاعات سرویس در یک صفحه."), color = RMuted, fontSize = 11.sp)
        }
        item {
            Surface(color = RInk, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tx(english, "SERVICE STATUS", "وضعیت سرویس"), color = Color(0xFFB9C4D8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Surface(color = if (activation != null) Color(0xFF15513F) else Color(0xFF3C4659), shape = CircleShape) {
                            Text(if (activation != null) tx(english, "ACTIVE", "فعال") else tx(english, "INACTIVE", "غیرفعال"), Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(activation?.serviceName ?: tx(english, "No active subscription", "اشتراکی فعال نشده"), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(14.dp)); HorizontalDivider(color = Color(0xFF303B50)); Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text(tx(english, "TOTAL DATA", "حجم کل"), color = Color(0xFFAFB9CA), fontSize = 9.sp); Text(activation?.let { it.trafficGb + " GB" } ?: "—", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        Column { Text(tx(english, "SERVICE", "سرویس"), color = Color(0xFFAFB9CA), fontSize = 9.sp); Text(if (activation != null) tx(english, "Active", "فعال") else "—", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                Column(Modifier.padding(15.dp)) {
                    Text(tx(english, "ACTIVATION KEY", "کلید فعال‌سازی"), color = RInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(tx(english, "Enter the key received from the Telegram bot.", "کلیدی را که از ربات تلگرام گرفتی وارد کن."), color = RMuted, fontSize = 10.sp)
                    Spacer(Modifier.height(11.dp))
                    OutlinedTextField(value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("YEKI-XXXX-XXXX") }, leadingIcon = { Icon(Icons.Default.Key, null) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters), shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RBlue, unfocusedBorderColor = RLine, focusedTextColor = RInk, unfocusedTextColor = RInk, focusedContainerColor = RBg, unfocusedContainerColor = RBg))
                    Spacer(Modifier.height(9.dp))
                    Button(onClick = onActivate, enabled = !activating, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = RBlue)) {
                        if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.Verified, null)
                        Spacer(Modifier.width(7.dp)); Text(if (activating) tx(english, "Verifying…", "در حال بررسی…") else tx(english, "Verify & activate", "بررسی و فعال‌سازی"), fontWeight = FontWeight.Bold)
                    }
                    if (activationError != null) { Spacer(Modifier.height(8.dp)); Text(activationError, color = Color(0xFFCE3F4D), fontSize = 11.sp) }
                }
            }
        }
        if (activation != null) item {
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
                Column(Modifier.padding(15.dp)) {
                    Text(tx(english, "SUBSCRIPTION LINK", "لینک اشتراک"), color = RInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(7.dp)); Text(activation.subscriptionUrl, color = RBlue, fontSize = 10.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { clipboard.setText(AnnotatedString(activation.subscriptionUrl)) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text(tx(english, "Copy link", "کپی لینک"))
                    }
                }
            }
        }
    }
}

@Composable
private fun RedesignedSettingsScreen(english: Boolean, onLanguage: () -> Unit) {
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().background(RBg), contentPadding = PaddingValues(19.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(tx(english, "PREFERENCES", "شخصی‌سازی"), color = RBlue, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
            Text(tx(english, "Settings", "تنظیمات"), color = RInk, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text(tx(english, "Support, help and app information.", "راهنما، پشتیبانی و اطلاعات برنامه."), color = RMuted, fontSize = 11.sp)
        }
        item { RSettingRow(Icons.Default.Language, tx(english, "Language", "زبان برنامه"), if (english) "English" else "فارسی", onLanguage) }
        item { RSettingRow(Icons.Default.SupportAgent, tx(english, "Support", "پشتیبانی"), "@AJIBMASTM") { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/AJIBMASTM"))) } }
        item { RSettingRow(Icons.Default.HelpOutline, tx(english, "Connection guide", "راهنمای اتصال"), tx(english, "Activation and setup", "فعال‌سازی و اتصال")) { showGuide = true } }
        item { AppUpdateCard(english) }
        item { RSettingRow(Icons.Default.Info, tx(english, "About Yeki VPN", "درباره Yeki VPN"), "Version 0.8.0") { showAbout = true } }
    }
    if (showGuide) AlertDialog(onDismissRequest = { showGuide = false }, title = { Text(tx(english, "Quick guide", "راهنمای استفاده")) },
        text = { Text(tx(english, "1. Enter your key under Subscription.\n2. Verify and activate it.\n3. Choose Smart Connect or a server.\n4. Return Home and connect.",
            "۱. کلید را در بخش اشتراک وارد کن.\n۲. آن را بررسی و فعال کن.\n۳. Smart Connect یا یک سرور را انتخاب کن.\n۴. به خانه برگرد و متصل شو.")) },
        confirmButton = { TextButton(onClick = { showGuide = false }) { Text("OK") } })
    if (showAbout) AlertDialog(onDismissRequest = { showAbout = false }, title = { Text("YEKI VPN") },
        text = { Text(tx(english, "Private connectivity powered by Xray.", "اتصال خصوصی با موتور Xray و مدیریت اشتراک از طریق ربات تلگرام.")) },
        confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK") } })
}

@Composable
private fun RSettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, RLine)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = RBlue); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(title, color = RInk, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text(detail, color = RMuted, fontSize = 10.sp) }
            Icon(Icons.Default.ChevronRight, null, tint = RMuted)
        }
    }
}

@Composable
private fun RedesignedBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth().background(RBg).padding(horizontal = 12.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf(Triple(Tab.HOME, Icons.Default.Home, tx(english, "Home", "خانه")),
            Triple(Tab.SERVERS, Icons.Default.Public, tx(english, "Servers", "سرورها")),
            Triple(Tab.SUBSCRIPTION, Icons.Default.CreditCard, tx(english, "Plan", "اشتراک")),
            Triple(Tab.SETTINGS, Icons.Default.Settings, tx(english, "Settings", "تنظیمات"))).forEach { (destination, icon, label) ->
            val active = current == destination
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (active) RInk else Color.Transparent)
                .clickable { onSelect(destination) }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = if (active) Color.White else RMuted, modifier = Modifier.size(19.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = if (active) Color.White else RMuted, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}
