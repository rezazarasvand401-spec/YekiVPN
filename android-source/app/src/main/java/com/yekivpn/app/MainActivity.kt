// YekiVPN 1.0.0 — Cosmic Orbit visual system and animated connection core.
// Preview-only branch; production applicationId and signing remain untouched.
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
import androidx.compose.ui.graphics.toArgb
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

// Shared palette tokens are derived from the active theme. The previous
// fixed constants left most screens in the default dark palette when a theme
// was selected, so only small chrome areas appeared to change.
private val Ink get() = RBg
private val Panel get() = RPanel
private val Panel2 get() = RPanel2
private val Violet get() = RBlue
private val VioletBright get() = RBlue
private val Cyan get() = RGreen
private val TextMain get() = RInk
private val TextMuted get() = RMuted
private val StrokeDark get() = RLine
private val Green get() = RGreen
private const val APP_ACTIVATE_URL = "https://api.yekibaraihame.ir/v1/app/activate"
// Upstream "best" bundle is ranked by repeated real proxy checks, not just port reachability.
private const val FREE_SERVER_CATALOG_VERSION = 19
private const val FREE_SERVER_REFRESH_INTERVAL_MS = 60L * 60L * 1000L
// Prefer feeds that run Xray end-to-end traffic checks before publishing nodes.
private const val FREE_SERVER_SOURCE = "https://raw.githubusercontent.com/mehrtat/vless-collector/main/vless.txt"
private const val FREE_SERVER_FALLBACK_SOURCE = "https://radarhub.top/by-protocol/vless.txt"
// Additional community feed whose published candidates are checked end-to-end with Xray.
private const val FREE_SERVER_QUALITY_SOURCE = "https://raw.githubusercontent.com/sakha1370/OpenRay/main/output/all_valid_proxies.txt"
private const val FREE_SERVER_CANDIDATE_LIMIT = 40

internal data class ServerEntry(
    val tag: String,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val outboundJson: String,
    val latencyMs: Long? = null,
    val online: Boolean? = null,
    val latencySource: String? = null
)

internal data class SubscriptionUsage(val upload: Long, val download: Long, val total: Long) {
    val used: Long get() = upload + download
    val remaining: Long get() = (total - used).coerceAtLeast(0L)
}
private data class SubscriptionPayload(val text: String, val usage: SubscriptionUsage?)

private suspend fun readSubscriptionPayload(rawUrl: String, maxBytes: Int = 4 * 1024 * 1024, resourceLabel: String = "اشتراک"): SubscriptionPayload = withContext(Dispatchers.IO) {
    val parsed = URL(rawUrl)
    require(parsed.protocol.equals("https", true)) { "لینک اشتراک امن نیست." }
    var lastIo: java.io.IOException? = null
    for (attempt in 1..5) {
        try {
            val c = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "text/plain, application/json;q=0.9, */*;q=0.8")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "YekiVPN-Android/0.5.0")
            }
            try {
                val code = c.responseCode
                require(c.url.protocol.equals("https", true)) { "تغییر مسیر ناامن رد شد." }
                if (code !in 200..299) {
                    // Never surface upstream HTML/error pages in the app UI.
                    // Keep the status code and resource category useful for diagnosis.
                    throw IllegalStateException("دریافت $resourceLabel ناموفق بود (HTTP $code)")
                }
                val bytes = c.inputStream.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > maxBytes) throw IllegalStateException("حجم فایل اشتراک بیش از حد مجاز است.")
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
                val text = String(bytes, Charsets.UTF_8).trim()
                require(text.isNotBlank()) { "اشتراک خالی است." }
                val header = (c.getHeaderField("subscription-userinfo") ?: c.getHeaderField("x-subscription-userinfo")).orEmpty()
                val values = header.split(';', ',', ' ').mapNotNull { part ->
                    val pair = part.trim().split('=', limit = 2)
                    if (pair.size == 2) pair[0].lowercase() to pair[1].trim().toLongOrNull() else null
                }.toMap()
                val total = values["total"] ?: 0L
                val usage = if (total > 0L) SubscriptionUsage(values["upload"] ?: 0L, values["download"] ?: 0L, total) else null
                return@withContext SubscriptionPayload(text, usage)
            } finally {
                c.disconnect()
            }
        } catch (e: java.io.IOException) {
            lastIo = e
            if (attempt < 5) delay(1000L * attempt)
        }
    }
    throw IllegalStateException(
        "ارتباط هنگام دریافت اشتراک قطع شد؛ پس از ۵ تلاش ناموفق بود: ${lastIo?.message ?: "خطای شبکه"}",
        lastIo
    )
}

private const val YEKI_FREE_SERVER_CATALOG_URL =
    "https://raw.githubusercontent.com/rezazarasvand401-spec/YekiVPN/main/free-servers.txt"
private const val YEKI_FREE_SERVER_CATALOG_FALLBACK_URL =
    "https://github.com/rezazarasvand401-spec/YekiVPN/raw/refs/heads/main/free-servers.txt"

private suspend fun loadFreeServerCatalog(): List<ServerEntry> {
    // The catalog is hosted separately on main so future node rotations do not
    // require another APK release. Try the canonical raw endpoint first, then
    // GitHub's raw redirect endpoint if the CDN returns an HTTP error.
    val sources = listOf(YEKI_FREE_SERVER_CATALOG_URL, YEKI_FREE_SERVER_CATALOG_FALLBACK_URL)
    var lastError: Exception? = null
    var payload: SubscriptionPayload? = null
    for (source in sources) {
        try {
            payload = readSubscriptionPayload(
                "$source?yeki_refresh=${System.currentTimeMillis()}",
                512 * 1024,
                "فهرست سرورهای رایگان"
            )
            break
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastError = e
        }
    }
    val result = payload ?: throw IllegalStateException(
        "دریافت فهرست سرورهای رایگان از هر دو آدرس ناموفق بود: ${lastError?.message ?: "خطای شبکه"}",
        lastError
    )
    val parsed = withContext(Dispatchers.IO) { parseFreeServerCatalog(result.text) }
    if (parsed.isEmpty()) throw IllegalStateException("فهرست آنلاین هیچ سرور رایگانی ندارد.")
    return parsed.map { it.copy(online = null, latencyMs = null, latencySource = null) }
}

private fun isFreeXrayProtocol(server: ServerEntry): Boolean =
    server.protocol.lowercase() in setOf("vless", "vmess", "trojan", "shadowsocks", "socks", "http", "wireguard")

// The upstream best bundle contains mixed Xray protocols and is ordered by
// repeated reachability checks. Keep only protocols supported by this app's
// current converter and tunnel path.
private fun parseVlessShareLink(line: String): ServerEntry {
    val uri = java.net.URI(line.trim())
    require(uri.scheme.equals("vless", true)) { "لینک VLESS نیست." }
    val uuid = uri.rawUserInfo?.let { java.net.URLDecoder.decode(it, "UTF-8") }.orEmpty()
    require(uuid.isNotBlank()) { "شناسه UUID در لینک VLESS خالی است." }
    val port = uri.port
    require(port in 1..65535) { "پورت لینک VLESS معتبر نیست." }

    val rawAddress = uri.host?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException("آدرس سرور در لینک VLESS معتبر نیست.")
    val params = uri.rawQuery.orEmpty().split('&')
        .filter { it.isNotBlank() }
        .associate { item ->
            val parts = item.split('=', limit = 2)
            java.net.URLDecoder.decode(parts[0], "UTF-8") to
                java.net.URLDecoder.decode(parts.getOrElse(1) { "" }, "UTF-8")
        }
    fun param(name: String) = params[name].orEmpty()
    val network = param("type").ifBlank { "tcp" }.lowercase()
    val requestedSecurity = param("security").ifBlank { "none" }.lowercase()
    val workerHost = param("host").trim()
    // These two Yeki free nodes are Cloudflare Workers WebSocket endpoints.
    // Xray rejects plaintext VLESS outbounds, so use the Workers HTTPS/WSS
    // endpoint (TLS on 443) while preserving the exact Worker Host and WS path.
    // This is real TLS to the workers.dev hostname, not a fabricated TLS flag.
    val useWorkersTls = requestedSecurity == "none" && network == "ws" &&
        workerHost.contains('.') && !workerHost.contains('/') &&
        !workerHost.contains(':') && !workerHost.any { it.isWhitespace() } &&
        workerHost.endsWith(".workers.dev", ignoreCase = true)
    val address = if (useWorkersTls) workerHost else rawAddress
    val portToConnect = if (useWorkersTls) 443 else port
    val security = if (useWorkersTls) "tls" else requestedSecurity
    val tag = uri.rawFragment?.let { java.net.URLDecoder.decode(it, "UTF-8") }
        ?.takeIf { it.isNotBlank() } ?: "YekiVPN Free"

    val user = JSONObject().put("id", uuid).put("encryption", param("encryption").ifBlank { "none" })
    param("flow").takeIf { it.isNotBlank() }?.let { user.put("flow", it) }
    val settings = JSONObject().put(
        "vnext",
        JSONArray().put(
            JSONObject().put("address", address).put("port", portToConnect)
                .put("users", JSONArray().put(user))
        )
    )
    val stream = JSONObject().put("network", network).put("security", security)
    when (network) {
        "ws" -> {
            val headers = JSONObject()
            param("host").ifBlank { param("authority") }.takeIf { it.isNotBlank() }
                ?.let { headers.put("Host", it) }
            val ws = JSONObject()
            param("path").takeIf { it.isNotBlank() }?.let { ws.put("path", it) }
            if (headers.length() > 0) ws.put("headers", headers)
            stream.put("wsSettings", ws)
        }
        "grpc" -> {
            val grpc = JSONObject()
            param("serviceName").ifBlank { param("path").trim('/') }
                .takeIf { it.isNotBlank() }?.let { grpc.put("serviceName", it) }
            param("mode").takeIf { it.isNotBlank() }?.let { grpc.put("multiMode", it.equals("multi", true)) }
            stream.put("grpcSettings", grpc)
        }
        "tcp", "httpupgrade", "xhttp" -> {
            param("headerType").takeIf { it.isNotBlank() }?.let {
                stream.put("tcpSettings", JSONObject().put("header", JSONObject().put("type", it)))
            }
            if (network != "tcp") {
                val key = if (network == "httpupgrade") "httpupgradeSettings" else "xhttpSettings"
                val transport = JSONObject()
                param("path").takeIf { it.isNotBlank() }?.let { transport.put("path", it) }
                param("host").takeIf { it.isNotBlank() }?.let { transport.put("host", it) }
                stream.put(key, transport)
            }
        }
        else -> throw IllegalArgumentException("نوع انتقال VLESS پشتیبانی نمی‌شود: $network")
    }

    when (security) {
        "none" -> Unit
        "tls" -> {
            val tls = JSONObject()
            param("sni").ifBlank { param("host") }.takeIf { it.isNotBlank() }
                ?.let { tls.put("serverName", it) }
            param("fp").takeIf { it.isNotBlank() }?.let { tls.put("fingerprint", it) }
            param("alpn").takeIf { it.isNotBlank() }?.let { tls.put("alpn", JSONArray(it.split(','))) }
            stream.put("tlsSettings", tls)
        }
        "reality" -> {
            val reality = JSONObject()
            param("sni").ifBlank { param("host") }.takeIf { it.isNotBlank() }
                ?.let { reality.put("serverName", it) }
            param("fp").ifBlank { "chrome" }.let { reality.put("fingerprint", it) }
            param("pbk").takeIf { it.isNotBlank() }?.let { reality.put("publicKey", it) }
            param("sid").takeIf { it.isNotBlank() }?.let { reality.put("shortId", it) }
            param("spx").takeIf { it.isNotBlank() }?.let { reality.put("spiderX", it) }
            stream.put("realitySettings", reality)
        }
        else -> throw IllegalArgumentException("نوع امنیت VLESS پشتیبانی نمی‌شود: $security")
    }

    val outbound = JSONObject().put("tag", tag).put("protocol", "vless")
        .put("settings", settings).put("streamSettings", stream)
    val normalized = JSONObject().put("outbounds", JSONArray().put(outbound))
    return ServerEntry(tag, tag, "VLESS", address, portToConnect, normalized.toString())
}

private fun parseFreeServerCatalog(subscriptionText: String): List<ServerEntry> {
    val clean = subscriptionText.trim().removePrefix("\uFEFF")
    val hasRawLinks = clean.lineSequence().any { line ->
        val value = line.trim()
        value.startsWith("vless://", true) || value.startsWith("vmess://", true) ||
            value.startsWith("trojan://", true) || value.startsWith("ss://", true)
    }
    val normalizedText = if (hasRawLinks) clean else runCatching {
        String(java.util.Base64.getMimeDecoder().decode(clean), Charsets.UTF_8)
            .trim().removePrefix("\uFEFF")
    }.getOrNull()?.takeIf { decoded ->
        decoded.lineSequence().any { line ->
            val value = line.trim()
            value.startsWith("vless://", true) || value.startsWith("vmess://", true) ||
                value.startsWith("trojan://", true) || value.startsWith("ss://", true)
        }
    } ?: clean
    val candidates = normalizedText.lineSequence()
        .map { it.trim().removePrefix("\uFEFF") }
        .filter { line ->
            line.startsWith("vless://", true) || line.startsWith("vmess://", true) ||
                line.startsWith("trojan://", true) || line.startsWith("ss://", true)
        }
        .take(400).toList()
    if (candidates.isEmpty()) {
        val converted = runCatching { parseServerCatalog(normalizedText) }.getOrElse {
            throw IllegalStateException("منبع رایگان لینک سازگار ندارد: ${it.message ?: "قالب ناشناخته"}")
        }
        val supported = converted.filter(::isFreeXrayProtocol)
            .filter { it.host.isNotBlank() && it.port in 1..65535 }
        if (supported.isEmpty()) throw IllegalStateException("منبع رایگان outbound سازگار ندارد.")
        return supported.distinctBy { "${it.protocol}|${it.host}|${it.port}" }.take(FREE_SERVER_CANDIDATE_LIMIT)
    }

    // VLESS links are converted locally into native Xray outbound JSON.
    // This avoids depending on LibXray's share-link converter for the free catalog.
    val parsed = mutableListOf<ServerEntry>()
    val vlessLines = candidates.filter { it.startsWith("vless://", true) }
    vlessLines.forEach { line ->
        runCatching { parseVlessShareLink(line) }.onSuccess { parsed += it }
    }

    // Keep the existing LibXray converter for the other supported share-link types.
    val otherLines = candidates.filterNot { it.startsWith("vless://", true) }
    otherLines.chunked(20).forEach { batch ->
        val batchResult = runCatching { parseServerCatalog(batch.joinToString("\n")) }
        val items = batchResult.getOrElse {
            batch.flatMap { line -> runCatching { parseServerCatalog(line) }.getOrDefault(emptyList()) }
        }
        parsed += items
    }

    val compatible = parsed
        .filter(::isFreeXrayProtocol)
        .filter { it.host.isNotBlank() && it.port in 1..65535 }
        .distinctBy { "${it.protocol}|${it.host}|${it.port}|${it.tag}" }
    if (compatible.isEmpty()) {
        throw IllegalStateException("هیچ لینک رایگانی قابل تبدیل نیست؛ لینک‌های VLESS مستقیم پردازش شدند اما دادهٔ معتبر به دست نیامد.")
    }
    return compatible.take(FREE_SERVER_CANDIDATE_LIMIT)
}

private fun parseServerCatalog(subscriptionText: String): List<ServerEntry> {
    val clean = subscriptionText.trim().removePrefix("\uFEFF")
    require(clean.isNotBlank()) { "متن اشتراک خالی است." }

    fun invokeConverter(text: String): JSONObject {
        val request = JSONObject().put("apiVersion", 3)
            .put("method", "convertShareLinksToXrayJson")
            .put("payload", JSONObject().put("text", text))
        val response = JSONObject(LibXray.invoke(request.toString()))
        if (!response.optBoolean("success", false)) {
            throw IllegalStateException(response.optString("error").ifBlank { "موتور نتوانست لینک‌های اشتراک را تبدیل کند." })
        }
        return response.optJSONObject("data") ?: throw IllegalStateException("پاسخ موتور فاقد دادهٔ سرورهاست.")
    }

    // Use the same LibXray conversion path as YekiVpnService for every
    // subscription format, including JSON and base64-wrapped payloads.
    val data = try {
        invokeConverter(clean)
    } catch (first: Exception) {
        val decoded = runCatching {
            String(java.util.Base64.getMimeDecoder().decode(clean), Charsets.UTF_8)
                .trim().removePrefix("\uFEFF")
        }.getOrNull()
        if (decoded.isNullOrBlank() || decoded == clean) {
            throw IllegalStateException(
                "تبدیل فهرست سرورها ناموفق بود: " + (first.message ?: "خطای موتور"),
                first
            )
        }
        try {
            invokeConverter(decoded)
        } catch (second: Exception) {
            throw IllegalStateException(
                "خواندن فهرست سرورها ناموفق بود؛ قالب اشتراک قابل تبدیل نیست: " +
                    (second.message ?: first.message ?: "خطای موتور"),
                second
            )
        }
    }

    val outbounds = data.optJSONArray("outbounds")
        ?: throw IllegalStateException("پاسخ اشتراک فهرست outbounds ندارد؛ کلیدهای دریافتی: " +
            data.keys().asSequence().take(8).joinToString())
    val result = mutableListOf<ServerEntry>()
    for (i in 0 until outbounds.length()) {
        val ob = outbounds.optJSONObject(i) ?: continue
        val protocol = ob.optString("protocol").ifBlank { "VPN" }
        if (protocol.lowercase() in setOf("freedom", "blackhole", "dns")) continue
        val tag = ob.optString("tag").ifBlank {
            ob.optString("remarks").ifBlank { ob.optString("name").ifBlank { "yeki-node-$i" } }
        }
        val settings = ob.optJSONObject("settings") ?: JSONObject()
        val vnext = settings.optJSONArray("vnext")?.optJSONObject(0)
        val server = settings.optJSONArray("servers")?.optJSONObject(0)
        val host = sequenceOf(
            vnext?.optString("address"), server?.optString("address"),
            settings.optString("address"), settings.optString("server"),
            ob.optString("address"), ob.optString("server"), ob.optString("host")
        ).filterNotNull().firstOrNull { it.isNotBlank() }.orEmpty()
        val port = sequenceOf(
            vnext?.optInt("port") ?: 0, server?.optInt("port") ?: 0,
            settings.optInt("port"), ob.optInt("port")
        ).firstOrNull { it in 1..65535 } ?: 0
        // Keep the generated fallback tag inside the actual outbound JSON.
        // Otherwise the UI-selected tag and the Xray outbound can diverge.
        ob.put("tag", tag)
        val normalized = JSONObject().put("outbounds", JSONArray().put(JSONObject(ob.toString())))
        result += ServerEntry(tag, tag, protocol.uppercase(), host, port, normalized.toString())
    }
    val unique = result.distinctBy { it.tag }
    if (unique.isEmpty()) throw IllegalStateException("اشتراک دریافت شد اما هیچ سرور قابل استفاده‌ای در آن پیدا نشد.")
    return unique
}

private suspend fun pingServerCatalog(
    servers: List<ServerEntry>,
    onProgress: suspend (List<ServerEntry>) -> Unit = {}
): List<ServerEntry> = withContext(Dispatchers.IO) {
    val output = servers.toMutableList()
    // Three independent TCP handshakes reduce lucky one-off readings. This remains
    // a port RTT only; tunnel latency is measured separately after VPN connection.
    for (start in servers.indices step 4) {
        val batch = servers.drop(start).take(4)
        val measured = coroutineScope {
            batch.map { item ->
                async(Dispatchers.IO) {
                    if (item.host.isBlank() || item.port !in 1..65535) {
                        item.copy(latencyMs = null, online = false)
                    } else {
                        val samples = mutableListOf<Long>()
                        repeat(3) { attempt ->
                            try {
                                val started = System.nanoTime()
                                java.net.Socket().use { socket ->
                                    socket.tcpNoDelay = true
                                    socket.connect(java.net.InetSocketAddress(item.host, item.port), 1800)
                                }
                                val elapsed = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                                samples += elapsed
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // A failed probe is excluded; it is not converted to a fake latency.
                            }
                            if (attempt < 2) delay(120L)
                        }
                        if (samples.isNotEmpty()) {
                            val sorted = samples.sorted()
                            val median = if (sorted.size % 2 == 0) {
                                (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2L
                            } else sorted[sorted.size / 2]
                            item.copy(latencyMs = median.coerceAtLeast(1L), online = true, latencySource = "TCP")
                        } else {
                            item.copy(latencyMs = null, online = false)
                        }
                    }
                }
            }.awaitAll()
        }
        measured.forEachIndexed { index, item -> output[start + index] = item }
        withContext(Dispatchers.Main) { onProgress(output.toList()) }
    }
    output
}
private fun bestServer(servers: List<ServerEntry>): ServerEntry? =
    servers.filter { it.online == true }.minByOrNull { it.latencyMs ?: Long.MAX_VALUE }

// Free feeds are already ranked upstream by source quality. Do not reorder
// them by a fast TCP handshake: CDN edges can answer quickly while a proxy
// behind them carries no usable traffic.
private fun bestFreeServer(servers: List<ServerEntry>): ServerEntry? =
    servers.firstOrNull { it.online == true }
        ?: servers.firstOrNull { isFreeXrayProtocol(it) && it.host.isNotBlank() && it.port in 1..65535 }

// Run only after a free-node tunnel is up. VpnService routes this ordinary
// app request through the active TUN, so this verifies usable internet access,
// not merely that the remote TCP port accepts connections.
// Measures request/response time through the active VpnService TUN.
// The smart-connect path uses the same repeated median probe for free and paid tunnel validation.
private suspend fun measureTunnelLatencyMs(): Long? = withContext(Dispatchers.IO) {
    // Verify the selected Xray outbound by sending repeated HTTPS requests through
    // the active TUN. TCP port-open checks are never treated as a working VPN.
    // Three rounds across independent 204 endpoints reduce lucky one-off results
    // and captive-portal false positives; use the median, never the fastest sample.
    val endpoints = listOf(
        "https://cp.cloudflare.com/generate_204",
        "https://www.gstatic.com/generate_204",
        "https://connectivitycheck.gstatic.com/generate_204"
    )
    val samples = mutableListOf<Long>()
    repeat(3) {
        val round = coroutineScope {
            endpoints.map { endpoint ->
                async(Dispatchers.IO) {
                    var connection: HttpURLConnection? = null
                    try {
                        withTimeoutOrNull(2300L) {
                            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 1800
                                readTimeout = 1800
                                instanceFollowRedirects = false
                                useCaches = false
                                requestMethod = "GET"
                                setRequestProperty("Cache-Control", "no-cache")
                                setRequestProperty("User-Agent", "YekiVPN-Android/1.0")
                            }
                            val started = System.nanoTime()
                            val code = connection!!.responseCode
                            val elapsed = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                            if (code == 204) elapsed else null
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    } finally {
                        connection?.disconnect()
                    }
                }
            }.awaitAll()
        }
        samples += round.filterNotNull()
        if (samples.size >= 2 && samples.size >= (it + 1) * 2) delay(120L)
    }
    // At least two independent successful HTTPS checks are required. A single
    // lucky response or a captive portal redirect cannot mark a node healthy.
    if (samples.size < 2) return@withContext null
    val sorted = samples.sorted()
    if (sorted.size % 2 == 0) {
        (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2L
    } else sorted[sorted.size / 2]
}

private fun encodeServerCache(items: List<ServerEntry>): String {
    val array = JSONArray()
    items.forEach { item -> array.put(JSONObject().put("tag", item.tag).put("name", item.name)
        .put("protocol", item.protocol).put("host", item.host).put("port", item.port)
        .put("outboundJson", item.outboundJson).put("latencyMs", item.latencyMs ?: JSONObject.NULL)
        .put("online", item.online ?: JSONObject.NULL).put("latencySource", item.latencySource ?: JSONObject.NULL)) }
    return array.toString()
}

private fun decodeServerCache(raw: String?): List<ServerEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val a = JSONArray(raw); (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val tag = o.optString("tag")
            val rawOutbound = o.optString("outboundJson")
            val normalizedOutbound = runCatching {
                val wrapper = JSONObject(rawOutbound)
                val array = wrapper.optJSONArray("outbounds")
                if (array != null) {
                    for (index in 0 until array.length()) {
                        array.optJSONObject(index)?.let { outbound ->
                            if (outbound.optString("tag").isBlank()) outbound.put("tag", tag.ifBlank { "yeki-node-$index" })
                        }
                    }
                }
                wrapper.toString()
            }.getOrDefault(rawOutbound)
            ServerEntry(tag, o.optString("name"), o.optString("protocol"),
                o.optString("host"), o.optInt("port"), normalizedOutbound,
                if (o.isNull("latencyMs")) null else o.optLong("latencyMs"),
                if (o.isNull("online")) null else o.optBoolean("online"),
                if (o.isNull("latencySource")) null else o.optString("latencySource"))
        }
    } catch (_: Exception) { emptyList() }
}

internal data class ActivationResult(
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
        window.statusBarColor = android.graphics.Color.rgb(10, 14, 12)
        window.navigationBarColor = android.graphics.Color.rgb(10, 14, 12)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
        setContent { YekiApp() }
    }
}

internal enum class Tab { HOME, FREE, SERVERS, SUBSCRIPTION, SETTINGS }

@Composable
private fun YekiApp() {
    val context = LocalContext.current
    androidx.compose.runtime.SideEffect {
        (context as? Activity)?.window?.let { window ->
            val bar = RBg.toArgb()
            window.statusBarColor = bar
            window.navigationBarColor = bar
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (activeTheme == "light") {
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else 0
        }
    }
    val vpnState by YekiVpnRuntime.state.collectAsState()
    val prefs = remember { context.getSharedPreferences("yeki_vpn_state", android.content.Context.MODE_PRIVATE) }
    var english by remember { mutableStateOf(prefs.getBoolean("app_language_english", false)) }
    activeTheme = prefs.getString("app_theme", "yeki") ?: "yeki"
    var selectedTheme by remember { mutableStateOf(activeTheme) }
    var subscriptionUsage by remember { mutableStateOf<SubscriptionUsage?>(null) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var key by remember { mutableStateOf("") }
    var selectedServer by remember { mutableStateOf("smart") }
    var connectionMode by remember { mutableStateOf(prefs.getString("connection_mode", "paid") ?: "paid") }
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
    var freeServers by remember { mutableStateOf(decodeServerCache(prefs.getString("free_server_catalog", null)).filter(::isFreeXrayProtocol)) }
    var selectedFreeServer by remember { mutableStateOf(prefs.getString("selected_free_server", null) ?: "") }
    var refreshingFreeServers by remember { mutableStateOf(false) }
    var freeServerError by remember { mutableStateOf<String?>(null) }
    var pendingFreeValidation by remember { mutableStateOf<String?>(null) }
    var freeValidationConnectingSeen by remember { mutableStateOf(false) }
    var autoFreeScanActive by remember { mutableStateOf(false) }
    var smartFreeScanActive by remember { mutableStateOf(false) }
    var smartFreeBestTag by remember { mutableStateOf<String?>(null) }
    var smartFreeBestLatencyMs by remember { mutableStateOf<Long?>(null) }
    var autoFreeScanQueue by remember { mutableStateOf<List<String>>(emptyList()) }
    var autoFreeScanIndex by remember { mutableStateOf(0) }
    var pendingPaidValidation by remember { mutableStateOf<String?>(null) }
    var paidValidationConnectingSeen by remember { mutableStateOf(false) }
    var paidSmartScanActive by remember { mutableStateOf(false) }
    var paidSmartScanQueue by remember { mutableStateOf<List<String>>(emptyList()) }
    var paidSmartScanIndex by remember { mutableStateOf(0) }
    var pendingStartUrl by remember { mutableStateOf<String?>(null) }
    var pendingStartTag by remember { mutableStateOf<String?>(null) }
    var pendingStartOutboundJson by remember { mutableStateOf<String?>(null) }
    var refreshingServers by remember { mutableStateOf(false) }
    var serverSyncError by remember { mutableStateOf<String?>(null) }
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
            val subscriptionUrl = if (!pendingStartOutboundJson.isNullOrBlank()) null else pendingStartUrl ?: activation?.subscriptionUrl
            val outboundTag = pendingStartTag ?: if (selectedServer == "smart") bestServer(servers)?.tag else selectedServer
            val outboundJson = pendingStartOutboundJson
            pendingStartUrl = null
            pendingStartTag = null
            pendingStartOutboundJson = null
            if (!subscriptionUrl.isNullOrBlank() || !outboundJson.isNullOrBlank()) {
                if (!outboundJson.isNullOrBlank()) YekiVpnRuntime.update("connecting")
                val serviceIntent = Intent(context, YekiVpnService::class.java)
                    .setAction(YekiVpnService.ACTION_START)
                    .putExtra(YekiVpnService.EXTRA_SUBSCRIPTION_URL, subscriptionUrl)
                    .putExtra(YekiVpnService.EXTRA_OUTBOUND_TAG, outboundTag)
                    .putExtra(YekiVpnService.EXTRA_OUTBOUND_JSON, outboundJson)
                try {
                    ContextCompat.startForegroundService(context, serviceIntent)
                } catch (e: Exception) {
                    pendingFreeValidation = null
                    pendingPaidValidation = null
                    paidSmartScanActive = false
                    paidSmartScanQueue = emptyList()
                    paidValidationConnectingSeen = false
                    autoFreeScanActive = false
                    autoFreeScanQueue = emptyList()
                    freeServerError = "راه‌اندازی سرویس VPN ناموفق بود: ${e.message ?: "خطای اندروید"}"
                    YekiVpnRuntime.update("error", freeServerError)
                    message = freeServerError
                }
            }
        } else {
            pendingStartUrl = null
            pendingStartTag = null
            pendingStartOutboundJson = null
            pendingFreeValidation = null
            pendingPaidValidation = null
            paidValidationConnectingSeen = false
            paidSmartScanActive = false
            paidSmartScanQueue = emptyList()
            paidSmartScanIndex = 0
            freeValidationConnectingSeen = false
            autoFreeScanActive = false
            smartFreeScanActive = false
            smartFreeBestTag = null
            smartFreeBestLatencyMs = null
            autoFreeScanQueue = emptyList()
            YekiVpnRuntime.update("disconnected")
        }
    }
    var activationError by remember { mutableStateOf<String?>(null) }
    var activating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun startFreeCandidate(candidate: ServerEntry) {
        selectedFreeServer = candidate.tag
        prefs.edit().putString("selected_free_server", candidate.tag).apply()
        pendingFreeValidation = candidate.tag
        freeValidationConnectingSeen = false
        YekiVpnRuntime.update("connecting")
        val serviceIntent = Intent(context, YekiVpnService::class.java)
            .setAction(YekiVpnService.ACTION_START)
            .putExtra(YekiVpnService.EXTRA_OUTBOUND_TAG, candidate.tag)
            .putExtra(YekiVpnService.EXTRA_OUTBOUND_JSON, candidate.outboundJson)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            pendingFreeValidation = null
            autoFreeScanActive = false
            smartFreeScanActive = false
            autoFreeScanQueue = emptyList()
            freeServerError = "اندروید اجازهٔ شروع تونل را نداد: ${e.message ?: "خطای سرویس"}"
            YekiVpnRuntime.update("error", freeServerError)
            message = freeServerError
        }
    }
    fun startFreeConnection(smart: Boolean) {
        if (vpnState.status == "connected" || vpnState.status == "connecting" || vpnState.status == "disconnecting") { freeServerError = "برای شروع اتصال رایگان، ابتدا اتصال فعلی را قطع کن."; return }
        val valid = freeServers.filter { isFreeXrayProtocol(it) && it.host.isNotBlank() && it.port in 1..65535 }.distinctBy { it.tag }
        val ordered = valid.sortedWith(compareBy<ServerEntry> { when { it.online == true && it.latencySource == "TUNNEL" -> 0; it.online == true -> 1; it.online == null -> 2; else -> 3 } }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
        val candidates = if (smart) ordered.take(10) else (listOfNotNull(valid.firstOrNull { it.tag == selectedFreeServer }) + ordered.filter { it.tag != selectedFreeServer }).take(FREE_SERVER_CANDIDATE_LIMIT)
        val first = candidates.firstOrNull()
        if (first == null) { freeServerError = "هیچ کانفیگ رایگان معتبری پیدا نشد؛ فهرست را تازه‌سازی کن."; return }
        autoFreeScanQueue = candidates.map { it.tag }; autoFreeScanIndex = 0; autoFreeScanActive = true; smartFreeScanActive = smart
        smartFreeBestTag = null; smartFreeBestLatencyMs = null; selectedFreeServer = first.tag; connectionMode = "free"
        prefs.edit().putString("selected_free_server", first.tag).putString("connection_mode", "free").apply()
        freeServerError = if (smart) "اتصال هوشمند: تا ۱۰ کانفیگ رایگان با عبور واقعی ترافیک بررسی می‌شوند…" else "سرور انتخابی در حال اتصال است؛ در صورت شکست مسیر بعدی آزمایش می‌شود…"
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) { YekiVpnRuntime.update("connecting"); pendingFreeValidation = first.tag; pendingStartUrl = null; pendingStartTag = first.tag; pendingStartOutboundJson = first.outboundJson; vpnPermissionLauncher.launch(prepareIntent) }
        else startFreeCandidate(first)
    }
    fun startPaidCandidate(candidate: ServerEntry) {
        val url = activation?.subscriptionUrl
        if (url.isNullOrBlank()) {
            pendingPaidValidation = null
            paidSmartScanActive = false
            paidSmartScanQueue = emptyList()
            message = "ابتدا اشتراک فعال را انتخاب کن."
            return
        }
        pendingPaidValidation = candidate.tag
        paidValidationConnectingSeen = false
        YekiVpnRuntime.update("connecting")
        val serviceIntent = Intent(context, YekiVpnService::class.java)
            .setAction(YekiVpnService.ACTION_START)
            .putExtra(YekiVpnService.EXTRA_SUBSCRIPTION_URL, url)
            .putExtra(YekiVpnService.EXTRA_OUTBOUND_TAG, candidate.tag)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            pendingPaidValidation = null
            paidValidationConnectingSeen = false
            paidSmartScanActive = false
            paidSmartScanQueue = emptyList()
            val detail = "شروع موتور VPN ناموفق بود: ${e.message ?: "خطای اندروید"}"
            serverSyncError = detail
            message = detail
            YekiVpnRuntime.update("error", detail)
        }
    }
    fun rejectPaidCandidate(tag: String) {
        val currentIndex = paidSmartScanQueue.indexOf(tag).takeIf { it >= 0 } ?: paidSmartScanIndex
        val nextIndex = currentIndex + 1
        pendingPaidValidation = null
        paidValidationConnectingSeen = false
        if (paidSmartScanActive && nextIndex in paidSmartScanQueue.indices) {
            paidSmartScanIndex = nextIndex
            val nextTag = paidSmartScanQueue[nextIndex]
            message = "این مسیر ترافیک واقعی عبور نداد؛ در حال آزمایش سرور بعدی…"
            scope.launch {
                context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                withTimeoutOrNull(3500L) {
                    while (vpnState.status != "disconnected") delay(100)
                }
                delay(180)
                val next = servers.firstOrNull {
                    it.tag == nextTag && it.host.isNotBlank() && it.port in 1..65535 &&
                        it.protocol.lowercase() !in setOf("freedom", "blackhole", "dns")
                }
                if (next != null && paidSmartScanActive) {
                    startPaidCandidate(next)
                } else {
                    paidSmartScanActive = false
                    paidSmartScanQueue = emptyList()
                    paidSmartScanIndex = 0
                    message = "مسیرهای قابل‌آزمایش تمام شدند؛ هیچ تونل سالمی تأیید نشد."
                    context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                }
            }
        } else {
            val wasSmartScan = paidSmartScanActive
            paidSmartScanActive = false
            paidSmartScanQueue = emptyList()
            paidSmartScanIndex = 0
            message = if (wasSmartScan) "هیچ‌یک از مسیرهای اشتراک تونل سالم نساختند." else "تونل بالا آمد، اما عبور ترافیک اینترنت تأیید نشد."
            context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
        }
    }
    fun rejectFreeCandidate(tag: String) {
        val updated = freeServers.map { server ->
            if (server.tag == tag) server.copy(online = false, latencyMs = null, latencySource = null) else server
        }
        freeServers = updated
        prefs.edit().putString("free_server_catalog", encodeServerCache(updated)).apply()
        if (autoFreeScanActive) {
            val nextIndex = autoFreeScanQueue.indexOf(tag) + 1
            if (nextIndex in autoFreeScanQueue.indices) {
                autoFreeScanIndex = nextIndex
                scope.launch {
                    context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                    withTimeoutOrNull(2500L) {
                        while (vpnState.status != "disconnected" && vpnState.status != "error") delay(100)
                    }
                    delay(120)
                    val next = updated.firstOrNull {
                        it.tag == autoFreeScanQueue[autoFreeScanIndex] && isFreeXrayProtocol(it) &&
                            it.host.isNotBlank() && it.port in 1..65535
                    }
                    if (next != null) startFreeCandidate(next) else {
                        autoFreeScanActive = false
                        smartFreeScanActive = false
                        pendingFreeValidation = null
                        freeServerError = "هیچ‌کدام از سرورها از اینترنت فعلی گوشی تونل سالم نساختند."
                        message = freeServerError
                    }
                }
            } else {
                autoFreeScanActive = false
                smartFreeScanActive = false
                pendingFreeValidation = null
                freeServerError = "همهٔ سرورهای آزمایش‌شده ناموفق بودند؛ بعداً دوباره جست‌وجو کن."
                message = freeServerError
                context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
            }
        } else {
            pendingFreeValidation = null
            freeServerError = "تونل بالا آمد اما ترافیک اینترنت عبور نکرد؛ سرور از فهرست سالم‌ها حذف شد."
            message = freeServerError
            context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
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
        // Keep only a brief transition; never add a multi-second artificial startup wait.
        delay(850)
        startupMinimumElapsed = true
        if (startupInitializationFinished) startupReady = true
    }
    LaunchedEffect(activation?.id) {
        if (activation == null) completeStartupInitialization()
    }
    LaunchedEffect(freeServers) {
        if (freeServers.isNotEmpty() && freeServers.none { it.tag == selectedFreeServer }) {
            selectedFreeServer = bestFreeServer(freeServers)?.tag ?: freeServers.first().tag
            prefs.edit().putString("selected_free_server", selectedFreeServer).apply()
        }
    }
    LaunchedEffect(vpnState.status, vpnState.message, pendingFreeValidation) {
        val tag = pendingFreeValidation
        if (tag == null) {
            freeValidationConnectingSeen = false
            return@LaunchedEffect
        }
        // Do not leave the free-server scanner stuck when the engine fails before
        // Compose observes the transient "connecting" state.
        if (vpnState.status == "connecting") {
            freeValidationConnectingSeen = true
            return@LaunchedEffect
        }
        if (vpnState.status == "connected") {
            freeValidationConnectingSeen = false
            val measuredLatency = withTimeoutOrNull(9000L) { measureTunnelLatencyMs() }
            if (pendingFreeValidation != tag) return@LaunchedEffect
            if (measuredLatency != null) {
                val updated = freeServers.map { server ->
                    if (server.tag == tag) server.copy(online = true, latencyMs = measuredLatency, latencySource = "TUNNEL") else server
                }
                freeServers = updated
                prefs.edit().putString("free_server_catalog", encodeServerCache(updated)).apply()
                pendingFreeValidation = null
                if (smartFreeScanActive) {
                    // Smart is a fast-connect mode, not a benchmark. Keep the first
                    // candidate that carries real traffic; only fail over when it fails.
                    // Never tear down a working tunnel just to compare another node.
                    smartFreeScanActive = false
                    autoFreeScanActive = false
                    autoFreeScanQueue = emptyList()
                    autoFreeScanIndex = 0
                    smartFreeBestTag = tag
                    smartFreeBestLatencyMs = measuredLatency
                    freeServerError = "اتصال هوشمند برقرار شد؛ پینگ تونل: ${measuredLatency} ms."
                    message = freeServerError
                } else {
                    autoFreeScanActive = false
                    autoFreeScanQueue = emptyList()
                    freeServerError = null
                    message = "اتصال واقعی تأیید شد؛ پینگ داخل تونل: ${measuredLatency} ms."
                }
            } else {
                rejectFreeCandidate(tag)
            }
        } else if (vpnState.status == "error" ||
            (vpnState.status == "disconnected" && freeValidationConnectingSeen)) {
            // Ignore the initial disconnected state while the service is starting.
            if (!vpnState.message.isNullOrBlank()) freeServerError = vpnState.message
            rejectFreeCandidate(tag)
        }
    }
    LaunchedEffect(pendingFreeValidation) {
        val tag = pendingFreeValidation ?: return@LaunchedEffect
        // Smart scan must fail over quickly; manual connection keeps its longer grace period.
        delay(25000L)
        if (pendingFreeValidation == tag && vpnState.status != "connected") {
            freeServerError = vpnState.message ?: "زمان اتصال این سرور تمام شد؛ سرور بعدی آزمایش می‌شود."
            rejectFreeCandidate(tag)
        }
    }
    LaunchedEffect(vpnState.status, vpnState.message, pendingPaidValidation) {
        val tag = pendingPaidValidation ?: return@LaunchedEffect
        if (vpnState.status == "connecting") {
            paidValidationConnectingSeen = true
            return@LaunchedEffect
        }
        if (vpnState.status == "connected") {
            val measuredLatency = withTimeoutOrNull(9000L) { measureTunnelLatencyMs() }
            if (pendingPaidValidation != tag) return@LaunchedEffect
            if (measuredLatency != null) {
                val updated = servers.map { server ->
                    if (server.tag == tag) server.copy(online = true, latencyMs = measuredLatency, latencySource = "TUNNEL") else server
                }
                servers = updated
                activation?.let { selected ->
                    prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(updated)).apply()
                }
                pendingPaidValidation = null
                paidValidationConnectingSeen = false
                paidSmartScanActive = false
                paidSmartScanQueue = emptyList()
                paidSmartScanIndex = 0
                val routeName = updated.firstOrNull { it.tag == tag }?.name ?: tag
                message = "اتصال تأیید شد: $routeName · پینگ واقعی تونل: ${measuredLatency} ms"
            } else {
                message = "تونل ساخته شد اما پاسخ اینترنت از داخل VPN دریافت نشد؛ مسیر بعدی آزمایش می‌شود."
                rejectPaidCandidate(tag)
            }
        } else if ((vpnState.status == "error" || vpnState.status == "disconnected") &&
            paidValidationConnectingSeen) {
            if (!vpnState.message.isNullOrBlank()) message = vpnState.message
            rejectPaidCandidate(tag)
        }
    }
    LaunchedEffect(pendingPaidValidation) {
        val tag = pendingPaidValidation ?: return@LaunchedEffect
        delay(28000L)
        if (pendingPaidValidation == tag && vpnState.status != "connected") {
            message = "زمان اتصال این سرور تمام شد؛ مسیر بعدی آزمایش می‌شود."
            rejectPaidCandidate(tag)
        }
    }
    LaunchedEffect(Unit) {
        val freeCatalogNeedsMigration = prefs.getInt("free_server_catalog_version", 0) != FREE_SERVER_CATALOG_VERSION
        if (freeCatalogNeedsMigration) {
            freeServers = emptyList()
            selectedFreeServer = ""
            prefs.edit().remove("free_server_catalog").remove("selected_free_server").apply()
        }
        while (true) {
            val lastSync = prefs.getLong("free_server_sync_at", 0L)
            val due = prefs.getInt("free_server_catalog_version", 0) != FREE_SERVER_CATALOG_VERSION ||
                freeServers.isEmpty() || System.currentTimeMillis() - lastSync >= FREE_SERVER_REFRESH_INTERVAL_MS
            if (due && !refreshingFreeServers) {
                refreshingFreeServers = true
                try {
                    val catalog = loadFreeServerCatalog()
                    if (catalog.isEmpty()) throw IllegalStateException("منبع هیچ مسیر رایگان قابل‌آزمایشی منتشر نکرد.")
                    val measured = if (vpnState.status != "connected" && vpnState.status != "connecting") pingServerCatalog(catalog) { progress ->
                        freeServers = progress
                        prefs.edit().putString("free_server_catalog", encodeServerCache(progress)).apply()
                    } else catalog
                    freeServers = measured
                    if (selectedFreeServer.isBlank() || measured.none { it.tag == selectedFreeServer }) selectedFreeServer = bestFreeServer(measured)?.tag ?: measured.first().tag
                    prefs.edit().putString("free_server_catalog", encodeServerCache(measured))
                        .putString("selected_free_server", selectedFreeServer)
                        .putLong("free_server_sync_at", System.currentTimeMillis())
                        .putInt("free_server_catalog_version", FREE_SERVER_CATALOG_VERSION).apply()
                    freeServerError = null
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { freeServerError = e.message?.take(180) ?: "دریافت سرورهای رایگان ناموفق بود." }
                finally { refreshingFreeServers = false }
            }
            delay(FREE_SERVER_REFRESH_INTERVAL_MS)
        }
    }
    val currentVpnStatus by rememberUpdatedState(vpnState.status)
    val currentSelectedServer by rememberUpdatedState(selectedServer)
    LaunchedEffect(activation?.id, activation?.subscriptionUrl) {
        val selected = activation ?: return@LaunchedEffect
        val url = selected.subscriptionUrl
        serverSyncError = null
        // Sync on activation/app entry. Retry failures quickly instead of sleeping for 15 minutes.
        var consecutiveFailures = 0
        while (true) {
            refreshingServers = true
            try {
                val payload = withContext(Dispatchers.IO) { readSubscriptionPayload(url) }
                subscriptionUsage = payload.usage
                val parsed = try { withContext(Dispatchers.IO) { parseServerCatalog(payload.text) } } catch (e: CancellationException) { throw e } catch (e: Exception) { throw IllegalStateException("خواندن کانفیگ سرورها ناموفق بود: ${e.message ?: "خطای هسته"}", e) }
                // Keep the last measured RTT while the VPN is active, because a fresh
                // direct TCP scan cannot run through the active TUN without changing its route.
                val canMeasureNow = currentVpnStatus != "connected" && currentVpnStatus != "connecting"
                val initial = if (canMeasureNow) parsed else parsed.map { fresh ->
                    val previous = servers.firstOrNull { it.tag == fresh.tag }
                    fresh.copy(
                        latencyMs = previous?.latencyMs,
                        online = previous?.online,
                        latencySource = previous?.latencySource
                    )
                }
                // Show the refreshed server list immediately; latency results stream in batch by batch.
                servers = initial
                prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(initial)).apply()
                if (!startupReady) completeStartupInitialization()
                val measured = if (canMeasureNow) {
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
                serverSyncError = null
                consecutiveFailures = 0
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                consecutiveFailures += 1
                serverSyncError = e.message?.take(220) ?: "خطای نامشخص هنگام همگام‌سازی"
                if (servers.isEmpty()) message = "همگام‌سازی سرورها ناموفق بود: ${serverSyncError}"
                if (!startupReady) completeStartupInitialization()
            } finally { refreshingServers = false }
            delay(if (consecutiveFailures > 0) (5000L * consecutiveFailures).coerceAtMost(60000L) else 15 * 60 * 1000L)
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
            background = RBg, surface = RPanel, primary = RBlue, onPrimary = yekiThemeColor(0xFF061018),
            onBackground = RInk, onSurface = RInk, secondary = RGreen, tertiary = RAmber
        )) {
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FontFamily(Font(R.font.vazirmatn)))) {
            Box(Modifier.fillMaxSize().background(RBg)) {
                if (!startupReady) {
                    VpinoStartupScreen(english, startupReady)
                } else {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    VpinoHeader(english,vpnState.status)
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = { (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 14 }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 18 }) },
                        label = "main-tab"
                    ) { target ->
                        when (target) {
                            Tab.HOME -> VpinoHomeScreen(
                                english,
                                if (connectionMode == "free") freeServers.firstOrNull { it.tag == selectedFreeServer }?.name ?: tx(english, "شبکه رایگان · هوشمند", "Free network · Smart") else if (selectedServer == "smart") tx(english, "اشتراک · هوشمند", "Membership · Smart") else servers.firstOrNull { it.tag == selectedServer }?.name ?: tx(english, "انتخاب سرور", "Select a server"),
                                if (connectionMode == "free") freeServers.size else servers.size, vpnState.status,
                                freeServerCount = freeServers.size,
                                readyServerCount = if (connectionMode == "free") freeServers.count { it.online == true } else servers.count { it.online == true },
                                hasSubscription = activation != null,
                                usage = subscriptionUsage,
                                onServers = { connectionMode = "paid"; prefs.edit().putString("connection_mode", "paid").apply(); tab = Tab.SERVERS },
                                onFree = { connectionMode = "free"; prefs.edit().putString("connection_mode", "free").apply(); tab = Tab.FREE },
                                onActivate = { tab = Tab.SUBSCRIPTION },
                                onConnect = {
                                    if (vpnState.status == "connected" || vpnState.status == "connecting" || vpnState.status == "disconnecting") {
                                        pendingFreeValidation = null
                                         autoFreeScanActive = false
                                         smartFreeScanActive = false
                                         autoFreeScanQueue = emptyList()
                                         pendingPaidValidation = null
                                        paidValidationConnectingSeen = false
                                        paidSmartScanActive = false
                                        paidSmartScanQueue = emptyList()
                                        paidSmartScanIndex = 0
                                        context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                    } else if (connectionMode == "free") {
                                         startFreeConnection(smart = false)
                                     } else if (activation == null) {
                                        tab = Tab.SUBSCRIPTION
                                    } else {
                                        val validRoutes = servers.filter {
                                            it.host.isNotBlank() && it.port in 1..65535 &&
                                                it.protocol.lowercase() !in setOf("freedom", "blackhole", "dns")
                                        }
                                        val candidates = validRoutes
                                            .sortedWith(compareBy<ServerEntry> {
                                                when (it.online) { true -> 0; null -> 1; false -> 2 }
                                            }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
                                            .take(12)
                                        val chosen = if (selectedServer == "smart") candidates.firstOrNull()
                                            else servers.firstOrNull { it.tag == selectedServer }
                                        if (chosen == null) {
                                            message = "فهرست اشتراک هنوز سرور قابل‌استفاده‌ای ندارد؛ ابتدا سرورها را به‌روزرسانی کن."
                                            tab = Tab.SERVERS
                                        } else {
                                            if (selectedServer == "smart") {
                                                paidSmartScanQueue = candidates.map { it.tag }
                                                paidSmartScanIndex = 0
                                                paidSmartScanActive = true
                                                message = "اتصال هوشمند: ابتدا بهترین پینگ و سپس عبور واقعی ترافیک بررسی می‌شود."
                                            } else {
                                                paidSmartScanQueue = emptyList()
                                                paidSmartScanIndex = 0
                                                paidSmartScanActive = false
                                            }
                                            pendingPaidValidation = chosen.tag
                                            paidValidationConnectingSeen = false
                                            val prepareIntent = VpnService.prepare(context)
                                            if (prepareIntent != null) {
                                                pendingStartUrl = activation.subscriptionUrl
                                                pendingStartTag = chosen.tag
                                                pendingStartOutboundJson = null
                                                vpnPermissionLauncher.launch(prepareIntent)
                                            } else {
                                                startPaidCandidate(chosen)
                                            }
                                        }
                                    }
                                },
                            )
                            Tab.FREE -> VpinoFreeScreen(
                                 english = english,
                                 servers = freeServers,
                                 selected = selectedFreeServer,
                                 refreshing = refreshingFreeServers,
                                 syncError = freeServerError,
                                 onRefresh = {
                                     connectionMode = "free"
                                     prefs.edit().putString("connection_mode", "free").apply()
                                     if (!refreshingFreeServers) scope.launch {
                                         refreshingFreeServers = true
                                         freeServerError = null
                                         try {
                                             val catalog = loadFreeServerCatalog()
                                             if (catalog.isEmpty()) throw IllegalStateException("منبع هیچ مسیر رایگان قابل‌آزمایشی منتشر نکرد.")
                                             val untested = catalog.map { it.copy(online = null, latencyMs = null, latencySource = null) }
                                             freeServers = untested
                                             if (untested.none { it.tag == selectedFreeServer }) selectedFreeServer = bestFreeServer(untested)?.tag ?: untested.first().tag
                                             prefs.edit().putString("free_server_catalog", encodeServerCache(untested)).putString("selected_free_server", selectedFreeServer).putLong("free_server_sync_at", System.currentTimeMillis()).putInt("free_server_catalog_version", FREE_SERVER_CATALOG_VERSION).apply()
                                             val tunnelActive = vpnState.status == "connected" || vpnState.status == "connecting" || vpnState.status == "disconnecting"
                                             val measured = if (tunnelActive) untested else pingServerCatalog(untested) { progress ->
                                                 freeServers = progress
                                                 prefs.edit().putString("free_server_catalog", encodeServerCache(progress)).apply()
                                             }
                                             freeServers = measured
                                             prefs.edit().putString("free_server_catalog", encodeServerCache(measured)).apply()
                                             val reachable = measured.count { it.online == true }
                                             freeServerError = null
                                             message = if (tunnelActive) {
                                                 "فهرست ${measured.size} سرور تازه شد؛ سنجش پورت برای جلوگیری از عبور آزمایش از تونل فعال انجام نشد."
                                             } else {
                                                 "آزمایش تمام شد: ${measured.size} سرور دریافت شد؛ ${reachable} پورت پاسخ TCP داد. سلامت تونل فقط هنگام اتصال واقعی تأیید می‌شود."
                                             }
                                         } catch (e: CancellationException) { throw e }
                                         catch (e: Exception) { freeServerError = e.message?.take(180) ?: "دریافت سرورهای رایگان ناموفق بود." }
                                         finally { refreshingFreeServers = false }
                                     }
                                 },
                                 smartScanning = smartFreeScanActive,
                                 onSmartConnect = { connectionMode = "free"; prefs.edit().putString("connection_mode", "free").apply(); if (!refreshingFreeServers && !smartFreeScanActive) startFreeConnection(smart = true) },
                                 onSelect = { tag -> connectionMode = "free"; selectedFreeServer = tag; prefs.edit().putString("connection_mode", "free").putString("selected_free_server", tag).apply() },
                                 onConnect = {
                                     connectionMode = "free"
                                     prefs.edit().putString("connection_mode", "free").apply()
                                     if (vpnState.status == "connected" || vpnState.status == "connecting" || vpnState.status == "disconnecting") {
                                         autoFreeScanActive = false; smartFreeScanActive = false; autoFreeScanQueue = emptyList()
                                         pendingFreeValidation = null; freeValidationConnectingSeen = false
                                         context.startService(Intent(context, YekiVpnService::class.java).setAction(YekiVpnService.ACTION_STOP))
                                     } else if (!refreshingFreeServers && !smartFreeScanActive) startFreeConnection(smart = false)
                                 },
                                 connected = vpnState.status == "connected" || vpnState.status == "connecting" || vpnState.status == "disconnecting"
                             )
                             Tab.SERVERS -> VpinoServersScreen(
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
                                            val parsed = try { withContext(Dispatchers.IO) { parseServerCatalog(payload.text) } } catch (e: Exception) { throw IllegalStateException("خواندن کانفیگ سرورها ناموفق بود: ${e.message ?: "خطای هسته"}", e) }
                                            subscriptionUsage = payload.usage
                                            // Retain the last measured values while the active VPN owns the device route.
                                            // A new direct TCP scan is run as soon as the tunnel is disconnected.
                                            val canMeasurePing = vpnState.status != "connected" && vpnState.status != "connecting"
                                            val initial = if (canMeasurePing) parsed else parsed.map { fresh ->
                                                val previous = servers.firstOrNull { it.tag == fresh.tag }
                                                fresh.copy(
                                                    latencyMs = previous?.latencyMs,
                                                    online = previous?.online,
                                                    latencySource = previous?.latencySource
                                                )
                                            }
                                            // Fetching and parsing the subscription is the refresh operation.
                                            // A failed latency probe must not turn a successful refresh into a failure.
                                            servers = initial
                                            prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(initial)).apply()
                                            var pingWarning: String? = null
                                            val measured = if (canMeasurePing) {
                                                try {
                                                    pingServerCatalog(initial) { progress ->
                                                        servers = progress
                                                        prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(progress)).apply()
                                                    }
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (pingError: Exception) {
                                                    pingWarning = pingError.message
                                                    initial
                                                }
                                            } else initial
                                            servers = measured
                                            prefs.edit().putString("server_catalog_${selected.id}", encodeServerCache(measured)).apply()
                                            if (selectedServer != "smart" && parsed.none { it.tag == selectedServer }) selectedServer = "smart"
                                            lastServerSync = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                                            prefs.edit().putString("last_server_sync_${selected.id}", lastServerSync).apply()
                                            serverSyncError = null
                                            val reachable = measured.count { it.online == true }
                                            message = when {
                                                !canMeasurePing -> "فهرست سرورها با موفقیت دریافت شد؛ ${parsed.size} سرور. برای سنجش تازه، VPN را قطع کن."
                                                pingWarning != null -> "فهرست دریافت شد؛ سنجش اتصال کامل نشد: ${pingWarning.take(100)}"
                                                reachable == 0 -> "فهرست دریافت شد، اما هیچ‌کدام از ${parsed.size} پورت سرورها پاسخ TCP ندادند."
                                                else -> "${parsed.size} سرور دریافت شد؛ ${reachable} سرور از نظر TCP در دسترس است."
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            val detail = e.message?.take(220)?.ifBlank { null } ?: "خطای نامشخص"
                                            serverSyncError = detail
                                            message = "دریافت فهرست سرورها ناموفق بود: $detail"
                                        } finally { refreshingServers = false }
                                    }
                                },
                                onSelect = {
                                    selectedServer = it
                                    prefs.edit().putString("selected_server_${activation?.id ?: "default"}", it).apply()
                                },
                                syncError = serverSyncError
                            )
                            Tab.SUBSCRIPTION -> VpinoAccessScreen(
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
                                                serverSyncError = null
                                                tab = Tab.SERVERS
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
                            Tab.SETTINGS -> VpinoSettingsScreen(english, selectedTheme, onLanguage = {
                english = !english
                prefs.edit().putBoolean("app_language_english", english).apply()
            }, onTheme = { theme ->
                selectedTheme = theme
                activeTheme = theme
                prefs.edit().putString("app_theme", theme).apply()
            })
                        }
                    }
                    VpinoBottomNavigation(tab, english) { next ->
                        if (next == Tab.FREE) { connectionMode = "free"; prefs.edit().putString("connection_mode", "free").apply() }
                        else if (next == Tab.SERVERS) { connectionMode = "paid"; prefs.edit().putString("connection_mode", "paid").apply() }
                        tab = next
                    }
                }
                }
                message?.let { msg ->
                    Surface(Modifier.align(Alignment.TopCenter).padding(start = 16.dp, end = 16.dp, top = 78.dp).fillMaxWidth(), color = yekiThemeColor(0xFF151D30), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StrokeDark), shadowElevation = 14.dp) {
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
        Box(Modifier.size(43.dp).shadow(9.dp, RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFFB7F36B), yekiThemeColor(0xFF69DDBD)))), contentAlignment = Alignment.Center) {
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
            Surface(onClick = onActivate, color = yekiThemeColor(0xFF1B251D), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF526442))) {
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
    val accent = if (connected) Green else if (connectionStatus == "error") yekiThemeColor(0xFFE45B75) else Cyan
    Surface(
        color = Panel,
        shape = RoundedCornerShape(26.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF2C3B59)),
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
                        Brush.linearGradient(listOf(if (connected) Green else Violet, if (connected) yekiThemeColor(0xFF5B9C4D) else Cyan))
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
            Surface(onClick = { onSelect(server.tag) }, color = if (selected == server.tag) yekiThemeColor(0xFF1D2940) else Panel,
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
                            tint = if (server.tag in favorites) yekiThemeColor(0xFFFFC857) else TextMuted)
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
    Surface(onClick = onClick, color = if (chosen) yekiThemeColor(0xFF1D2940) else Panel, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (chosen) Violet else StrokeDark)) {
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
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFF1D2940), yekiThemeColor(0xFF1B251D), Panel2))).border(1.dp, yekiThemeColor(0xFF344563), RoundedCornerShape(23.dp)).padding(19.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.WorkspacePremium, null, tint = VioletBright); Spacer(Modifier.width(8.dp)); Text(tx(english, "وضعیت اشتراک", "SUBSCRIPTION STATUS"), color = VioletBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp) }
                    Spacer(Modifier.height(17.dp)); Text(if (activation != null) tx(english, "اشتراک فعال است", "SUBSCRIPTION ACTIVE") else tx(english, "هنوز فعال نشده", "NOT ACTIVATED"), color = if (activation != null) Green else TextMain, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(5.dp)); Text(if (activation != null) activation.serviceName else tx(english, "پس از تأیید کلید، جزئیات پلن و اعتبار اینجا نمایش داده می‌شود.", "After key verification, your plan and remaining validity will appear here."), color = TextMuted, fontSize = 10.sp, lineHeight = 16.sp)
                    Spacer(Modifier.height(18.dp)); HorizontalDivider(color = yekiThemeColor(0xFF344563)); Spacer(Modifier.height(13.dp))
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
            if (activationError != null) { Spacer(Modifier.height(9.dp)); Text(activationError, color = yekiThemeColor(0xFFD94F4F), fontSize = 11.sp, lineHeight = 16.sp) }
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
            .border(1.dp, yekiThemeColor(0xFFF0E0D3), RoundedCornerShape(25.dp))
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
            .background(if (selected) yekiThemeColor(0xFFFFE9D8) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (selected) Violet else TextMuted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected) Violet else TextMuted, fontSize = 9.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
    }
}

internal var activeTheme by mutableStateOf("yeki")
private val RBg get() = when (activeTheme) { "light" -> yekiThemeColor(0xFFF3F2FA); "forest" -> yekiThemeColor(0xFF0B1712); "midnight" -> yekiThemeColor(0xFF090A17); else -> yekiThemeColor(0xFF090A17) }
private val RInk get() = if (activeTheme == "light") yekiThemeColor(0xFF19172B) else yekiThemeColor(0xFFF4F3FF)
private val RMuted get() = if (activeTheme == "light") yekiThemeColor(0xFF6D6B86) else yekiThemeColor(0xFF969BB8)
private val RBlue get() = when (activeTheme) { "light" -> yekiThemeColor(0xFF6354D9); "forest" -> yekiThemeColor(0xFF66D9C0); "midnight" -> yekiThemeColor(0xFF9B8CFF); else -> yekiThemeColor(0xFF9B8CFF) }
private val RLine get() = if (activeTheme == "light") yekiThemeColor(0xFFE0DDF1) else yekiThemeColor(0xFF2D3158)
private val RGreen get() = if (activeTheme == "light") yekiThemeColor(0xFF16845B) else yekiThemeColor(0xFF42E8D5)
private val RPanel get() = if (activeTheme == "light") yekiThemeColor(0xFFFFFFFF) else yekiThemeColor(0xFF14162B)
private val RPanel2 get() = if (activeTheme == "light") yekiThemeColor(0xFFEAE8F5) else if (activeTheme == "forest") yekiThemeColor(0xFF193426) else if (activeTheme == "midnight") yekiThemeColor(0xFF171A36) else yekiThemeColor(0xFF171A36)
private val RAmber get() = if (activeTheme == "light") yekiThemeColor(0xFF9B5B00) else yekiThemeColor(0xFFFFC46B)

@Composable
private fun NeonLabel(text: String, color: Color = RBlue) {
    Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
}

@Composable
private fun RedesignedTopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(RBg).padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(RBlue, RGreen))), contentAlignment = Alignment.Center) {
            Text("Y", color = yekiThemeColor(0xFF061018), fontSize = 24.sp, fontWeight = FontWeight.Black)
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
    val signal = if (connected) RGreen else if (failed) yekiThemeColor(0xFFFF6E78) else RBlue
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
                    drawCircle(yekiThemeColor(0xFF102536), r, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(yekiThemeColor(0xFF173344), r * .79f, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(signal.copy(alpha = .09f), r * .66f, c)
                    drawCircle(signal.copy(alpha = .30f), r * .66f, c, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(signal.copy(alpha = .55f), r * .94f, c, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(RBlue, 3.dp.toPx(), Offset(c.x, c.y - r))
                    drawCircle(RGreen, 2.5.dp.toPx(), Offset(c.x + r * .72f, c.y + r * .65f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = onConnect, enabled = !connecting, shape = CircleShape, color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(2.dp, signal), modifier = Modifier.size(112.dp)) {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(signal.copy(alpha = .25f), yekiThemeColor(0xFF0C1822)))), contentAlignment = Alignment.Center) {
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
            Surface(onClick = onActivate, color = yekiThemeColor(0xFF101E27), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF244352))) {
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
        .background(Brush.linearGradient(listOf(yekiThemeColor(0xFF102638),yekiThemeColor(0xFF0B1723),yekiThemeColor(0xFF14291F))))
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
 english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,vpnStatus:String,favorites:Set<String>,
 onToggleFavorite:(String)->Unit,onRefresh:()->Unit,onSelect:(String)->Unit
) {
 var query by remember{mutableStateOf("")};var filter by remember{mutableStateOf("all")}
 val online=servers.count{it.online==true};val offline=servers.count{it.online==false};val pending=servers.size-online-offline
 val fastest=servers.filter{it.online==true&&it.latencyMs!=null}.minByOrNull{it.latencyMs!!}
 val visible=remember(servers,query,filter,favorites){servers.filter{(query.isBlank()||it.name.contains(query,true)||it.host.contains(query,true)||it.protocol.contains(query,true))&&(filter=="all"||(filter=="online"&&it.online==true)||(filter=="favorites"&&it.tag in favorites))}.sortedWith(compareBy<ServerEntry>{if(it.online==true)0 else if(it.online==null)1 else 2}.thenBy{it.latencyMs?:Long.MAX_VALUE})}
 LazyColumn(Modifier.fillMaxSize().background(RBg),contentPadding=PaddingValues(17.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
  item { CosmicPanel(accent=RBlue){
   Row(verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
     NeonLabel(if(english)"YEKI / GLOBAL NETWORK" else "YEKI / شبکه جهانی")
     Text(txEnFirst(english,"Explore your routes","جهان سرورها"),color=RInk,fontSize=23.sp,fontWeight=FontWeight.Black)
     Text(txEnFirst(english,"Live diagnostics · intelligent routing","پایش زنده · مسیریابی هوشمند"),color=RMuted,fontSize=9.sp)
    }
    val radar=rememberInfiniteTransition(label="radar");val spin by radar.animateFloat(0f,360f,infiniteRepeatable(tween(4000),RepeatMode.Restart),label="spin")
    Box(Modifier.size(72.dp),contentAlignment=Alignment.Center){Canvas(Modifier.fillMaxSize()){val c=Offset(size.width/2,size.height/2);val r=size.minDimension*.42f;drawCircle(RBlue.copy(alpha=.2f),r,c,style=Stroke(1.dp.toPx()));rotate(spin,c){drawLine(Brush.verticalGradient(listOf(RBlue,Color.Transparent)),c,Offset(c.x,c.y-r),2.dp.toPx())}};Icon(Icons.Default.Public,null,tint=RBlue,modifier=Modifier.size(25.dp))}
   }
  }}
  item { CosmicPanel(accent=RGreen){
   Row(verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){NeonLabel(if(english)"NETWORK TELEMETRY" else "پایش شبکه",RGreen);Text("${servers.size} "+txEnFirst(english,"available routes","مسیر قابل بررسی"),color=RInk,fontSize=14.sp,fontWeight=FontWeight.Black)}
    Surface(onClick=onRefresh,enabled=!refreshing,color=yekiThemeColor(0xFF173E37),shape=RoundedCornerShape(13.dp),border=androidx.compose.foundation.BorderStroke(1.dp,RGreen.copy(alpha=.5f))){
     Row(Modifier.padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){if(refreshing)CircularProgressIndicator(Modifier.size(15.dp),color=RGreen,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=RGreen);Spacer(Modifier.width(6.dp));Text(if(refreshing)txEnFirst(english,"SCANNING","در حال اسکن")else txEnFirst(english,"SCAN NOW","اسکن سرورها"),color=RGreen,fontSize=9.sp,fontWeight=FontWeight.Black)}
    }
   }
   Spacer(Modifier.height(13.dp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
    listOf(Triple(online.toString(),txEnFirst(english,"ONLINE","پاسخ‌گو"),RGreen),Triple(pending.toString(),txEnFirst(english,"PENDING","در انتظار"),RAmber),Triple(offline.toString(),txEnFirst(english,"OFFLINE","بی‌پاسخ"),yekiThemeColor(0xFFFF7884))).forEach{(v,l,c)->Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(yekiThemeColor(0xFF07141D)).border(1.dp,c.copy(alpha=.2f),RoundedCornerShape(14.dp)).padding(10.dp)){Text(v,color=c,fontSize=20.sp,fontWeight=FontWeight.Black);Text(l,color=RMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)}}
   }
   Row(Modifier.padding(top=12.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Speed,null,tint=RGreen);Spacer(Modifier.width(7.dp));Column(Modifier.weight(1f)){Text(txEnFirst(english,"FASTEST NODE","سریع‌ترین سرور"),color=RMuted,fontSize=8.sp);Text(fastest?.name?:txEnFirst(english,"Awaiting test","در انتظار تست"),color=RInk,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)};Text(fastest?.latencyMs?.let{"$it ms"}?:"—",color=RGreen,fontSize=13.sp,fontWeight=FontWeight.Black)}
   Text(lastSync?.let{txEnFirst(english,"Last scan · $it","آخرین بررسی · $it")}?:txEnFirst(english,"Catalog is isolated per subscription","فهرست هر اشتراک مستقل است"),color=RMuted,fontSize=8.sp,modifier=Modifier.padding(top=8.dp))
  }
  if(vpnStatus=="connected"||vpnStatus=="connecting")Text(txEnFirst(english,"Disconnect VPN before a fresh latency scan.","برای تست پینگ تازه، VPN را قطع کن."),color=RAmber,fontSize=9.sp)
  }
  item{
   val chosen=selected=="smart";val t=rememberInfiniteTransition(label="smart-choice");val p by t.animateFloat(.97f,1.035f,infiniteRepeatable(tween(1100),RepeatMode.Reverse),label="smart-pulse")
   Row(Modifier.fillMaxWidth().graphicsLayer{scaleX=if(chosen)p else 1f;scaleY=if(chosen)p else 1f}.clip(RoundedCornerShape(18.dp)).background(if(chosen)Brush.linearGradient(listOf(yekiThemeColor(0xFF174638),yekiThemeColor(0xFF102B31)))else Brush.linearGradient(listOf(RPanel2,RPanel))).border(1.dp,if(chosen)RGreen else RLine,RoundedCornerShape(18.dp)).clickable{onSelect("smart")}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
    Icon(Icons.Default.AutoAwesome,null,tint=RGreen,modifier=Modifier.size(27.dp));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(txEnFirst(english,"SMART ROUTE","مسیر هوشمند"),color=RInk,fontSize=12.sp,fontWeight=FontWeight.Black);Text(txEnFirst(english,"Automatically prefers the fastest tested node","انتخاب سریع‌ترین سرور تست‌شده"),color=RMuted,fontSize=9.sp)};if(chosen)Icon(Icons.Default.CheckCircle,null,tint=RGreen)
   }
  }
  item{Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text(txEnFirst(english,"Search route, host or protocol…","جست‌وجوی سرور، آدرس یا پروتکل…"),color=RMuted,fontSize=11.sp)},leadingIcon={Icon(Icons.Default.Search,null,tint=RBlue)},trailingIcon={if(query.isNotBlank())IconButton(onClick={query=""}){Icon(Icons.Default.Close,null,tint=RMuted)}},shape=RoundedCornerShape(16.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=RBlue,unfocusedBorderColor=RLine,focusedTextColor=RInk,unfocusedTextColor=RInk,focusedContainerColor=RPanel2,unfocusedContainerColor=RPanel2,cursorColor=RGreen))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("all" to txEnFirst(english,"ALL","همه"),"online" to txEnFirst(english,"ONLINE","پاسخ‌گو"),"favorites" to txEnFirst(english,"SAVED","نشان‌شده")).forEach{(id,label)->val active=filter==id;Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if(active)yekiThemeColor(0xFF173A43)else RPanel2).border(1.dp,if(active)RBlue else RLine,RoundedCornerShape(13.dp)).clickable{filter=id}.padding(11.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(label,color=if(active)RBlue else RMuted,fontSize=9.sp,fontWeight=FontWeight.Black)} }}
  }}
  if(visible.isEmpty())item{CosmicPanel(accent=RAmber){Icon(Icons.Default.SearchOff,null,tint=RAmber);Text(txEnFirst(english,"No matching routes","مسیر مطابق پیدا نشد"),color=RInk,fontWeight=FontWeight.Bold);Text(txEnFirst(english,"Try another search or filter.","عبارت جست‌وجو یا فیلتر را تغییر بده."),color=RMuted,fontSize=9.sp)}}
  items(visible.size,key={visible[it].tag}){i->
   val node=visible[i];val chosen=selected==node.tag;val tint=if(node.online==true)RGreen else if(node.online==false)yekiThemeColor(0xFFFF7884)else RAmber
   val pulse=rememberInfiniteTransition(label="node-${node.tag}");val scale by pulse.animateFloat(.985f,1.015f,infiniteRepeatable(tween(1450),RepeatMode.Reverse),label="node-scale")
   Row(Modifier.fillMaxWidth().graphicsLayer{scaleX=if(chosen)scale else 1f;scaleY=if(chosen)scale else 1f}.clip(RoundedCornerShape(17.dp)).background(if(chosen)Brush.linearGradient(listOf(yekiThemeColor(0xFF173C43),yekiThemeColor(0xFF102532)))else Brush.linearGradient(listOf(RPanel2,RPanel))).border(1.dp,if(chosen)RBlue else RLine,RoundedCornerShape(17.dp)).clickable{onSelect(node.tag)}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(41.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF142D3B)),contentAlignment=Alignment.Center){Icon(Icons.Default.Dns,null,tint=RBlue)}
    Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(node.name,color=RInk,fontSize=11.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis);Text(node.protocol.uppercase()+" · "+node.host+":"+node.port,color=RMuted,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}
    Column(horizontalAlignment=Alignment.End){Text(node.latencyMs?.let{"$it ms"}?:if(node.online==false)txEnFirst(english,"OFFLINE","بی‌پاسخ")else txEnFirst(english,"UNTested","تست‌نشده"),color=tint,fontSize=9.sp,fontWeight=FontWeight.Black);Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick={onToggleFavorite(node.tag)},modifier=Modifier.size(27.dp)){Icon(if(node.tag in favorites)Icons.Default.Star else Icons.Default.StarBorder,null,tint=if(node.tag in favorites)RAmber else RMuted,modifier=Modifier.size(15.dp))};if(chosen)Icon(Icons.Default.CheckCircle,null,tint=RBlue,modifier=Modifier.size(15.dp))}}
   }
  }
 }
}

@Composable
private fun RedesignedSubscriptionScreen(
 english:Boolean,key:String,activation:ActivationResult?,subscriptions:List<ActivationResult>,selectedSubscriptionId:String?,
 onSelectSubscription:(String)->Unit,onRemoveSubscription:(String)->Unit,usage:SubscriptionUsage?,
 activating:Boolean,activationError:String?,onKey:(String)->Unit,onActivate:()->Unit,onClear:()->Unit
){
 val clipboard=LocalClipboardManager.current;var pendingRemoveId by remember{mutableStateOf<String?>(null)}
 val motion=rememberInfiniteTransition(label="identity-reactor");val spin by motion.animateFloat(0f,360f,infiniteRepeatable(tween(9000),RepeatMode.Restart),label="identity-spin");val pulse by motion.animateFloat(.94f,1.06f,infiniteRepeatable(tween(1350),RepeatMode.Reverse),label="identity-pulse")
 LazyColumn(Modifier.fillMaxSize().background(RBg),contentPadding=PaddingValues(17.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
  item{Column(verticalArrangement=Arrangement.spacedBy(5.dp)){NeonLabel(if(english)"YEKI / IDENTITY VAULT" else "YEKI / خزانه دسترسی");Text(txEnFirst(english,"Your private identity","هویت و اشتراک تو"),color=RInk,fontSize=25.sp,fontWeight=FontWeight.Black);Text(txEnFirst(english,"Manage every key and service independently.","کلیدها و سرویس‌هایت را مستقل مدیریت کن."),color=RMuted,fontSize=10.sp)}}
  item{Box(Modifier.fillMaxWidth().height(156.dp).clip(RoundedCornerShape(23.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFF102C40),yekiThemeColor(0xFF111A2C),yekiThemeColor(0xFF19372D)))).border(1.dp,RBlue.copy(alpha=.4f),RoundedCornerShape(23.dp)),contentAlignment=Alignment.Center){
   Canvas(Modifier.fillMaxSize()){val c=Offset(size.width/2,size.height/2);val r=size.minDimension*.42f;drawCircle(RBlue.copy(alpha=.15f),r,c,style=Stroke(1.dp.toPx()));drawCircle(RGreen.copy(alpha=.1f),r*.7f,c,style=Stroke(1.dp.toPx()));rotate(spin,c){drawArc(Brush.sweepGradient(listOf(Color.Transparent,RBlue,Color.Transparent)),0f,100f,false,Offset(c.x-r,c.y-r),androidx.compose.ui.geometry.Size(r*2,r*2),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))}}
   Column(horizontalAlignment=Alignment.CenterHorizontally){Box(Modifier.size(53.dp).graphicsLayer{scaleX=pulse;scaleY=pulse}.clip(CircleShape).background(yekiThemeColor(0xFF174238)),contentAlignment=Alignment.Center){Icon(Icons.Default.Fingerprint,null,tint=RGreen,modifier=Modifier.size(33.dp))};Spacer(Modifier.height(8.dp));Text("YEKI / SECURE IDENTITY",color=RBlue,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.6.sp);Text(if(activation!=null)txEnFirst(english,"ACCESS VERIFIED","دسترسی تأیید شد")else txEnFirst(english,"AWAITING ACTIVATION","در انتظار فعال‌سازی"),color=if(activation!=null)RGreen else RAmber,fontSize=10.sp,fontWeight=FontWeight.Black)}
  }}
  item{CosmicPanel(accent=RGreen){
   Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){NeonLabel(if(english)"ACTIVE IDENTITY" else "اشتراک انتخاب‌شده",RGreen);Text(activation?.serviceName?:txEnFirst(english,"No active service","اشتراکی انتخاب نشده"),color=RInk,fontSize=17.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)};CosmicPulseDot(if(activation!=null)RGreen else RAmber)}
   Spacer(Modifier.height(12.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(yekiThemeColor(0xFF07141D)).padding(11.dp)){NeonLabel(if(english)"PLAN SIZE" else "حجم پلن",RMuted);Text(activation?.let{it.trafficGb+" GB"}?:"—",color=RInk,fontSize=18.sp,fontWeight=FontWeight.Black)}
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(yekiThemeColor(0xFF07141D)).padding(11.dp)){NeonLabel(if(english)"SAVED PLANS" else "اشتراک‌ها",RMuted);Text(subscriptions.size.toString(),color=RBlue,fontSize=18.sp,fontWeight=FontWeight.Black)}
   }
   if(usage!=null){Spacer(Modifier.height(12.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text(txEnFirst(english,"USED","مصرف‌شده"),color=RMuted,fontSize=8.sp);Text(formatBytes(usage.used),color=RInk,fontSize=12.sp,fontWeight=FontWeight.Bold)};Column(horizontalAlignment=Alignment.CenterHorizontally){Text(txEnFirst(english,"LEFT","باقی‌مانده"),color=RMuted,fontSize=8.sp);Text(formatBytes(usage.remaining),color=RGreen,fontSize=11.sp,fontWeight=FontWeight.Bold)};Column(horizontalAlignment=Alignment.End){Text(txEnFirst(english,"TOTAL","کل"),color=RMuted,fontSize=8.sp);Text(formatBytes(usage.total),color=RBlue,fontSize=11.sp,fontWeight=FontWeight.Bold)}};LinearProgressIndicator(progress={(usage.used.toDouble()/usage.total.toDouble()).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),color=RGreen,trackColor=RPanel2)}
   else Text(txEnFirst(english,"Usage details appear when the provider supplies them.","جزئیات مصرف در صورت ارائه توسط سرور نمایش داده می‌شود."),color=RMuted,fontSize=9.sp)
  }}
  item{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){NeonLabel(if(english)"YOUR SERVICES" else "سرویس‌های من");Text(txEnFirst(english,"Independent service profiles","پروفایل‌های مستقل اشتراک"),color=RInk,fontSize=15.sp,fontWeight=FontWeight.Black)};Text(subscriptions.size.toString()+" "+txEnFirst(english,"SAVED","ذخیره‌شده"),color=RBlue,fontSize=9.sp,fontWeight=FontWeight.Black)}}
  if(subscriptions.isEmpty())item{CosmicPanel(accent=RAmber){Icon(Icons.Default.KeyOff,null,tint=RAmber);Text(txEnFirst(english,"Your vault is waiting","خزانه اشتراک خالی است"),color=RInk,fontWeight=FontWeight.Black);Text(txEnFirst(english,"Activate a key from your Yeki Telegram bot.","کلید دریافتی از ربات تلگرام را فعال کن."),color=RMuted,fontSize=9.sp)}}
  items(subscriptions.size,key={subscriptions[it].id}){i->val sub=subscriptions[i];val chosen=sub.id==selectedSubscriptionId;val t=rememberInfiniteTransition(label="saved-service");val scale by t.animateFloat(.985f,1.015f,infiniteRepeatable(tween(1500),RepeatMode.Reverse),label="saved-scale")
   Row(Modifier.fillMaxWidth().graphicsLayer{scaleX=if(chosen)scale else 1f;scaleY=if(chosen)scale else 1f}.clip(RoundedCornerShape(18.dp)).background(if(chosen)Brush.linearGradient(listOf(yekiThemeColor(0xFF174638),yekiThemeColor(0xFF102B32)))else Brush.linearGradient(listOf(RPanel2,RPanel))).border(1.dp,if(chosen)RGreen else RLine,RoundedCornerShape(18.dp)).clickable{onSelectSubscription(sub.id)}.padding(start=13.dp, top=12.dp, end=5.dp, bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
    Icon(Icons.Default.Security,null,tint=if(chosen)RGreen else RBlue,modifier=Modifier.size(25.dp));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(sub.serviceName,color=RInk,fontSize=12.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis);Text(sub.trafficGb+" GB · "+if(chosen)txEnFirst(english,"ACTIVE PROFILE","پروفایل فعال")else txEnFirst(english,"TAP TO SWITCH","برای تغییر لمس کن"),color=if(chosen)RGreen else RMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)}
    if(chosen)Icon(Icons.Default.CheckCircle,null,tint=RGreen);IconButton(onClick={pendingRemoveId=sub.id}){Icon(Icons.Default.DeleteOutline,null,tint=yekiThemeColor(0xFFFF7884))}
   }
  }
  item{CosmicPanel(accent=RBlue){
   Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(yekiThemeColor(0xFF17394A)),contentAlignment=Alignment.Center){Icon(Icons.Default.VpnKey,null,tint=RBlue,modifier=Modifier.size(24.dp))};Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){NeonLabel(if(english)"KEY AUTHENTICATION CORE" else "هسته اعتبارسنجی کلید",RBlue);Text(txEnFirst(english,"Add a new access identity","افزودن کلید دسترسی جدید"),color=RInk,fontSize=13.sp,fontWeight=FontWeight.Black)}}
   Spacer(Modifier.height(12.dp))
   OutlinedTextField(key,onKey,Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("YEKI-XXXX-XXXX",color=RMuted)},leadingIcon={Icon(Icons.Default.Key,null,tint=RBlue)},keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(15.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=RBlue,unfocusedBorderColor=RLine,focusedTextColor=RInk,unfocusedTextColor=RInk,focusedContainerColor=yekiThemeColor(0xFF07141D),unfocusedContainerColor=yekiThemeColor(0xFF07141D),cursorColor=RGreen))
   Spacer(Modifier.height(10.dp))
   Surface(onClick=onActivate,enabled=!activating,modifier=Modifier.fillMaxWidth().height(51.dp),shape=RoundedCornerShape(15.dp),color=Color.Transparent){Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(yekiThemeColor(0xFFB7F36B),yekiThemeColor(0xFF65E2C2),yekiThemeColor(0xFF55C9F0)))),contentAlignment=Alignment.Center){Row(verticalAlignment=Alignment.CenterVertically){if(activating)CircularProgressIndicator(Modifier.size(18.dp),color=yekiThemeColor(0xFF07110D),strokeWidth=2.dp)else Icon(Icons.Default.Verified,null,tint=yekiThemeColor(0xFF07110D));Spacer(Modifier.width(8.dp));Text(if(activating)txEnFirst(english,"VERIFYING IDENTITY","در حال اعتبارسنجی")else txEnFirst(english,"VERIFY & ADD SERVICE","اعتبارسنجی و افزودن سرویس"),color=yekiThemeColor(0xFF07110D),fontSize=10.sp,fontWeight=FontWeight.Black)}}}
   if(activationError!=null)Text(activationError,color=yekiThemeColor(0xFFFF7884),fontSize=10.sp,modifier=Modifier.padding(top=8.dp))
  }}
  if(activation!=null)item{CosmicPanel(accent=RGreen){NeonLabel(if(english)"PRIVATE SUBSCRIPTION LINK" else "لینک خصوصی اشتراک",RGreen);Text(activation.subscriptionUrl,color=RBlue,fontSize=9.sp,maxLines=3,overflow=TextOverflow.Ellipsis);Surface(onClick={clipboard.setText(AnnotatedString(activation.subscriptionUrl))},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp),color=yekiThemeColor(0xFF163C35),border=androidx.compose.foundation.BorderStroke(1.dp,RGreen.copy(alpha=.5f))){Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){Icon(Icons.Default.ContentCopy,null,tint=RGreen);Spacer(Modifier.width(8.dp));Text(txEnFirst(english,"COPY SECURE LINK","کپی لینک امن"),color=RGreen,fontSize=9.sp,fontWeight=FontWeight.Black)}}}}
 }
 pendingRemoveId?.let{id->AlertDialog(onDismissRequest={pendingRemoveId=null},title={Text(txEnFirst(english,"Remove this subscription?","این اشتراک حذف شود؟"),color=RInk)},text={Text(txEnFirst(english,"Only this saved subscription and its local server cache will be removed. Other subscriptions and the server-side service remain unchanged.","فقط همین اشتراک و اطلاعات سرور ذخیره‌شده‌اش از گوشی پاک می‌شود؛ بقیه اشتراک‌ها و سرویس سمت سرور باقی می‌مانند."),color=RMuted)},confirmButton={TextButton(onClick={pendingRemoveId=null;onRemoveSubscription(id)}){Text(txEnFirst(english,"REMOVE","حذف"),color=yekiThemeColor(0xFFFF7884),fontWeight=FontWeight.Bold)}},dismissButton={TextButton(onClick={pendingRemoveId=null}){Text(txEnFirst(english,"CANCEL","انصراف"),color=RBlue)}},containerColor=RPanel)}
}

@Composable
private fun RedesignedSettingsScreen(english:Boolean,selectedTheme:String,onLanguage:()->Unit,onTheme:(String)->Unit){
    val context=LocalContext.current
    var showGuide by remember{mutableStateOf(false)}
    var showAbout by remember{mutableStateOf(false)}
    val bg=Color(0xFF202D43); val ink=Color(0xFFF8FAFF); val muted=Color(0xFFB0BDD0)
    val line=Color(0xFF485B75); val accent=Color(0xFF536BFA); val surface=Color(0xFF2B3A52)
    LazyColumn(Modifier.fillMaxSize().background(bg),contentPadding=PaddingValues(horizontal=18.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(0.dp)){
        item{
            Column(Modifier.padding(top=10.dp,bottom=15.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text("YEKI  /  PREFERENCES",color=accent,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
                Text(txEnFirst(english,"Settings","تنظیمات"),color=ink,fontSize=23.sp,fontWeight=FontWeight.ExtraBold)
                Text(txEnFirst(english,"App controls and connection experience","کنترل‌های برنامه و تجربهٔ اتصال"),color=muted,fontSize=9.sp)
            }
        }
        item{
            Row(Modifier.fillMaxWidth().clickable(onClick=onLanguage).padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
                Icon(Icons.Default.Language,null,tint=accent,modifier=Modifier.size(20.dp));Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(txEnFirst(english,"App language","زبان برنامه"),color=ink,fontSize=11.sp,fontWeight=FontWeight.Bold)
                    Text(if(english)"English" else "فارسی",color=muted,fontSize=9.sp)
                }
                Text(txEnFirst(english,"CHANGE","تغییر"),color=accent,fontSize=8.sp,fontWeight=FontWeight.Black)
                Icon(Icons.Default.ChevronRight,null,tint=muted)
            }
            HorizontalDivider(color=line)
        }
        item{
            Column(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text(txEnFirst(english,"APPEARANCE","ظاهر برنامه"),color=accent,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)
                Text(txEnFirst(english,"Choose your appearance","پوستهٔ دلخواهت را انتخاب کن"),color=ink,fontSize=11.sp,fontWeight=FontWeight.Bold)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    listOf("yeki" to txEnFirst(english,"Yeki","یِکی"),"midnight" to txEnFirst(english,"Midnight","نیمه‌شب"),"forest" to txEnFirst(english,"Forest","جنگل"),"light" to txEnFirst(english,"Light","روشن")).forEach{(id,label)->
                        val chosen=selectedTheme==id
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if(chosen)Color(0xFF26351E)else surface).border(1.dp,if(chosen)accent else line,RoundedCornerShape(9.dp)).clickable{onTheme(id)}.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Box(Modifier.size(18.dp).clip(CircleShape).background(when(id){"light"->Color(0xFFE9EFE8);"midnight"->Color(0xFF8F9DA8);"forest"->Color(0xFF66D9C0);else->accent}))
                            Text(label,color=if(chosen)accent else muted,fontSize=8.sp,fontWeight=FontWeight.Bold,maxLines=1)
                        }
                    }
                }
            }
            HorizontalDivider(color=line)
        }
        item{
            Column(Modifier.fillMaxWidth().padding(vertical=5.dp)){
                Text(txEnFirst(english,"HELP & SUPPORT","راهنما و پشتیبانی"),color=accent,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp,modifier=Modifier.padding(top=12.dp,bottom=4.dp))
                RSettingRow(Icons.Default.SupportAgent,txEnFirst(english,"Yeki support","پشتیبانی Yeki"),"@AJIBMASTM"){context.startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://t.me/AJIBMASTM")))}
                HorizontalDivider(color=line)
                RSettingRow(Icons.Default.MenuBook,txEnFirst(english,"Connection guide","راهنمای اتصال"),txEnFirst(english,"Activation · locations · connect","فعال‌سازی · انتخاب سرور · اتصال")){showGuide=true}
            }
        }
        item{
            Column(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(txEnFirst(english,"APP UPDATES","به‌روزرسانی برنامه"),color=accent,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)
                Text(txEnFirst(english,"Keep YekiVPN up to date.","همیشه از نسخهٔ رسمی و امن استفاده کن."),color=muted,fontSize=9.sp)
                AppUpdateCard(english)
            }
            HorizontalDivider(color=line)
        }
        item{
            RSettingRow(Icons.Default.Info,txEnFirst(english,"About YekiVPN","دربارهٔ YekiVPN"),"YEKI VPN  ·  ANDROID"){showAbout=true}
            Text("YEKI  /  PRIVATE BY DESIGN",color=muted,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp,modifier=Modifier.fillMaxWidth().padding(vertical=14.dp),textAlign=TextAlign.Center)
        }
    }
    if(showGuide)AlertDialog(onDismissRequest={showGuide=false},title={Text(txEnFirst(english,"Connection guide","راهنمای اتصال"),color=ink)},text={Text(txEnFirst(english,"1. Activate your key in Account.\n2. Choose a location or Smart Route.\n3. Return Home and connect.\n4. Disconnect VPN before a fresh latency scan.","۱. در بخش حساب، کلید خود را فعال کن.\n۲. از بخش سرورها یک موقعیت یا انتخاب هوشمند را برگزین.\n۳. به خانه برگرد و اتصال را روشن کن.\n۴. برای سنجش پینگ تازه، ابتدا VPN را قطع کن."),color=muted)},confirmButton={TextButton(onClick={showGuide=false}){Text("OK",color=accent)}},containerColor=surface)
    if(showAbout)AlertDialog(onDismissRequest={showAbout=false},title={Text("YEKI VPN",color=ink)},text={Text(txEnFirst(english,"Private connectivity powered by Xray, with subscription management through the Yeki Telegram bot.","اتصال خصوصی با موتور Xray و مدیریت اشتراک از طریق ربات تلگرام یِکی."),color=muted)},confirmButton={TextButton(onClick={showAbout=false}){Text("OK",color=accent)}},containerColor=surface)
}

@Composable
private fun RSettingRow(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,detail:String,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
        Icon(icon,null,tint=Color(0xFF55D2FF),modifier=Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Text(title,color=Color(0xFFF8FAFF),fontWeight=FontWeight.Bold,fontSize=10.sp)
            Text(detail,color=Color(0xFFB0BDD0),fontSize=8.sp)
        }
        Icon(Icons.Default.ChevronRight,null,tint=Color(0xFF718077),modifier=Modifier.size(15.dp))
    }
}

@Composable
private fun RedesignedBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth().background(yekiThemeColor(0xFF080E15)).padding(horizontal = 11.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(Triple(Tab.HOME, Icons.Default.Home, txEnFirst(english, "HOME", "خانه")), Triple(Tab.SERVERS, Icons.Default.Public, txEnFirst(english, "NODES", "سرورها")), Triple(Tab.SUBSCRIPTION, Icons.Default.Key, txEnFirst(english, "ACCESS", "اشتراک")), Triple(Tab.SETTINGS, Icons.Default.Settings, txEnFirst(english, "SYSTEM", "تنظیمات"))).forEach { (destination, icon, label) ->
            val active = current == destination
            Column(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (active) yekiThemeColor(0xFF132B38) else Color.Transparent)
                .border(if (active) 1.dp else 0.dp, if (active) yekiThemeColor(0xFF28536A) else Color.Transparent, RoundedCornerShape(11.dp))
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
        connected -> yekiThemeColor(0xFF65F0B2)
        failed -> yekiThemeColor(0xFFFF647C)
        else -> yekiThemeColor(0xFF70D7FF)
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
            Brush.verticalGradient(listOf(yekiThemeColor(0xFF07111B), yekiThemeColor(0xFF090E19), yekiThemeColor(0xFF080D14)))
        ),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 9.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        txEnFirst(english, "YEKI / NETWORK INTELLIGENCE", "YEKI / هوشمندی شبکه"),
                        color = yekiThemeColor(0xFF76DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        txEnFirst(english, "Your private command deck", "مرکز فرمان اتصال تو"),
                        color = yekiThemeColor(0xFFF0F7FF), fontSize = 21.sp, fontWeight = FontWeight.Black
                    )
                    Text(
                        txEnFirst(english, "Live network · encrypted routing · total control", "شبکه زنده · مسیریابی رمزنگاری‌شده · کنترل کامل"),
                        color = yekiThemeColor(0xFF8195A8), fontSize = 9.sp
                    )
                }
                Box(
                    Modifier.size(43.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(yekiThemeColor(0xFF12334A), yekiThemeColor(0xFF142337))))
                        .border(1.dp, yekiThemeColor(0xFF28516A), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Public, null, tint = yekiThemeColor(0xFF79DEFF), modifier = Modifier.size(22.dp))
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
                    .background(Brush.linearGradient(listOf(yekiThemeColor(0xFF102B40), yekiThemeColor(0xFF111B2C), yekiThemeColor(0xFF101B24))))
                    .border(1.dp, yekiThemeColor(0xFF28516A), RoundedCornerShape(25.dp))
                    .padding(horizontal = 13.dp, vertical = 15.dp)
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(txEnFirst(english, "CORE STATUS", "وضعیت هسته"), color = yekiThemeColor(0xFF82DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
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
                        Surface(color = yekiThemeColor(0xFF07131E), shape = RoundedCornerShape(9.dp), border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF28475C))) {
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
                            drawCircle(yekiThemeColor(0xFF1A3D52), radius, center, style = Stroke(1.dp.toPx()))
                            drawCircle(yekiThemeColor(0xFF244B60), radius * .82f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(accent.copy(alpha = .035f), radius * .66f, center)
                            drawCircle(accent.copy(alpha = .24f), radius * .66f, center, style = Stroke(1.dp.toPx()))
                            drawCircle(yekiThemeColor(0xFF6EDBFF).copy(alpha = .14f), radius * .49f, center, style = Stroke(1.dp.toPx()))
                            rotate(orbit, center) {
                                drawLine(
                                    Brush.linearGradient(listOf(Color.Transparent, yekiThemeColor(0xFF72DFFF), Color.Transparent)),
                                    Offset(center.x, center.y - radius),
                                    Offset(center.x, center.y + radius),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(yekiThemeColor(0xFF9DEAFF), 4.dp.toPx(), Offset(center.x, center.y - radius))
                                drawCircle(yekiThemeColor(0xFF65F0B2), 2.8.dp.toPx(), Offset(center.x + radius * .82f, center.y))
                            }
                            val scanY = center.y - radius + (radius * 2f * scan)
                            drawLine(yekiThemeColor(0xFF74DFFF).copy(alpha = .24f), Offset(center.x - radius * .78f, scanY), Offset(center.x + radius * .78f, scanY), 1.dp.toPx())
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
                                        Brush.radialGradient(listOf(accent.copy(alpha = .24f), yekiThemeColor(0xFF0A1722), yekiThemeColor(0xFF0A1722)))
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
                        Text("YXR / CORE  •  AES ROUTING", color = yekiThemeColor(0xFF7892A7), fontSize = 7.sp, letterSpacing = .7.sp)
                        Text(txEnFirst(english, "رمزنگاری فعال", "ENCRYPTION READY"), color = yekiThemeColor(0xFF65F0B2), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(
                    Triple(txEnFirst(english, "NODES", "سرورها"), serverCount.toString(), yekiThemeColor(0xFF78DFFF)),
                    Triple(txEnFirst(english, "ENGINE", "موتور"), "XRAY", yekiThemeColor(0xFFB5A2FF)),
                    Triple(txEnFirst(english, "PRIVACY", "امنیت"), if (connected) "ON" else "READY", yekiThemeColor(0xFF65F0B2))
                ).forEach { (label, value, color) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                            .background(yekiThemeColor(0xFF101B28)).border(1.dp, yekiThemeColor(0xFF20384A), RoundedCornerShape(15.dp))
                            .padding(horizontal = 11.dp, vertical = 12.dp)
                    ) {
                        Text(label, color = yekiThemeColor(0xFF7891A6), fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                    .background(yekiThemeColor(0xFF0D1824)).border(1.dp, yekiThemeColor(0xFF20374A), RoundedCornerShape(19.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "LIVE TELEMETRY", "داده‌نمای زنده"), color = yekiThemeColor(0xFF78DFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                        Text(txEnFirst(english, "Network activity visualizer", "نمایشگر فعالیت شبکه"), color = yekiThemeColor(0xFFEAF5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(if (connected) "● LIVE" else "○ IDLE", color = if (connected) yekiThemeColor(0xFF65F0B2) else yekiThemeColor(0xFF8A9AAA), fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    listOf(barA, barB, barC, barD, barB * .8f, barA * .72f, barD * .9f, barC * .7f, barA * .9f, barB * .6f, barC * .95f, barD * .7f).forEachIndexed { index, level ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight(level.coerceIn(.08f, 1f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(Brush.verticalGradient(listOf(yekiThemeColor(0xFF71DFFF), yekiThemeColor(0xFF28678A).copy(alpha = .28f))))
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(txEnFirst(english, "SIGNAL", "سیگنال"), color = yekiThemeColor(0xFF6F879A), fontSize = 7.sp)
                    Text(txEnFirst(english, "ROUTE MONITOR", "پایش مسیر"), color = yekiThemeColor(0xFF6F879A), fontSize = 7.sp)
                    Text(txEnFirst(english, "REAL-TIME UI", "نمای زنده"), color = yekiThemeColor(0xFF6F879A), fontSize = 7.sp)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(yekiThemeColor(0xFF111A29)).border(1.dp, yekiThemeColor(0xFF2A3B57), RoundedCornerShape(19.dp)).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(yekiThemeColor(0xFF1C3450)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Route, null, tint = yekiThemeColor(0xFF85DFFF), modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "ROUTE INTELLIGENCE", "هوشمندی مسیر"), color = yekiThemeColor(0xFF7BDFFF), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text(server ?: txEnFirst(english, "Smart Connect", "اتصال هوشمند"), color = yekiThemeColor(0xFFF0F6FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onServers) { Text(txEnFirst(english, "EXPLORE", "انتخاب"), color = yekiThemeColor(0xFF7BDFFF), fontSize = 8.sp, fontWeight = FontWeight.Black) }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        txEnFirst(english, "AUTO ROUTE", "مسیر هوشمند"),
                        txEnFirst(english, "31+ NODE READY", "$serverCount سرور")
                    ).forEach { item ->
                        Surface(color = yekiThemeColor(0xFF0A1420), shape = RoundedCornerShape(8.dp), border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF263D52))) {
                            Text(item, Modifier.padding(horizontal = 9.dp, vertical = 7.dp), color = yekiThemeColor(0xFFA7B9C9), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Surface(
                onClick = onActivate, color = yekiThemeColor(0xFF10291F), shape = RoundedCornerShape(17.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF2E654B))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(yekiThemeColor(0xFF1C4734)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Key, null, tint = yekiThemeColor(0xFF75F0B1), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(txEnFirst(english, "IDENTITY & SUBSCRIPTION", "هویت و اشتراک"), color = yekiThemeColor(0xFF77F0B1), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text(txEnFirst(english, "Manage your private access key", "مدیریت کلید دسترسی اختصاصی"), color = yekiThemeColor(0xFFEAF8F0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = yekiThemeColor(0xFF75F0B1), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}


/* YekiVPN 0.9.3 — AETHER / bespoke editorial network interface. Original motion system, zero template reuse.
 * New visual system; all VPN, subscription and server actions remain delegated to existing callbacks.
 */
private val AetherVoid get() = if (activeTheme == "light") yekiThemeColor(0xFFF5F7F2) else yekiThemeColor(0xFF080C0B)
private val AetherSurface get() = if (activeTheme == "light") yekiThemeColor(0xFFFFFFFF) else yekiThemeColor(0xFF141A17)
private val AetherPaper get() = if (activeTheme == "light") yekiThemeColor(0xFF182019) else yekiThemeColor(0xFFF3F5EF)
private val AetherMuted get() = if (activeTheme == "light") yekiThemeColor(0xFF647066) else yekiThemeColor(0xFFA3ADA5)
private val AetherAcid get() = if (activeTheme == "light") yekiThemeColor(0xFF527F22) else yekiThemeColor(0xFFB7F36B)
private val AetherLine get() = if (activeTheme == "light") yekiThemeColor(0xFFDCE4D8) else yekiThemeColor(0xFF2B3830)
private val AetherOrange = yekiThemeColor(0xFFFFA86B)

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
    val motion = rememberInfiniteTransition(label = "yeki-energy-engine")
    val orbitA by motion.animateFloat(0f, 360f, infiniteRepeatable(
        tween(11800, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart
    ), label = "energy-orbit-a")
    val orbitB by motion.animateFloat(360f, 0f, infiniteRepeatable(
        tween(17400, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart
    ), label = "energy-orbit-b")
    val pulse by motion.animateFloat(.94f, 1.055f, infiniteRepeatable(tween(1850), RepeatMode.Reverse), label = "core-breath")
    val sweep by motion.animateFloat(-.7f, 1.7f, infiniteRepeatable(tween(2600), RepeatMode.Restart), label = "energy-sweep")
    val shimmer by motion.animateFloat(.18f, .92f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "boot-shimmer")
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(ready) {
        if (ready) phase = 5 else {
            phase = 0
            delay(1100); phase = 1
            delay(1250); phase = 2
            delay(1300); phase = 3
            delay(1350); phase = 4
        }
    }
    val steps = if (english) listOf(
        "IGNITING THE PRIVATE CORE", "VERIFYING YOUR ACCESS", "BUILDING SECURE ROUTES",
        "SYNCHRONIZING THE NETWORK", "FINAL SECURITY CHECK", "SYSTEM READY"
    ) else listOf(
        "روشن‌سازی هستهٔ اختصاصی", "بررسی مجوز دسترسی", "ساخت مسیرهای امن",
        "هماهنگ‌سازی شبکه", "بررسی نهایی امنیت", "سامانه آماده است"
    )
    val progressTarget = if (ready) 1f else (0.10f + phase * .205f).coerceIn(.10f, .94f)
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "energy-boot-progress"
    )
    val cyan = yekiThemeColor(0xFF55E6FF)
    val blue = yekiThemeColor(0xFF5977FF)
    val violet = yekiThemeColor(0xFF9B70FF)
    val acid = yekiThemeColor(0xFFC6FF72)
    val bg = yekiThemeColor(0xFF050611)
    Box(Modifier.fillMaxSize().background(bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c = Offset(w * .5f, h * .445f)
            val unit = size.minDimension
            val r = unit * .205f
            // Deep ambient light and a restrained technical grid.
            drawRect(Brush.radialGradient(listOf(yekiThemeColor(0xFF142A50).copy(alpha = .62f), yekiThemeColor(0xFF0A1024).copy(alpha = .24f), Color.Transparent), c, unit * .72f))
            for (i in 0..8) {
                val y = h * (.12f + i * .085f)
                drawLine(yekiThemeColor(0xFF6D8DCA).copy(alpha = .035f), Offset(0f,y), Offset(w,y), 1.dp.toPx())
            }
            for (i in 0..6) {
                val x = w * (i / 6f)
                drawLine(yekiThemeColor(0xFF6D8DCA).copy(alpha = .025f), Offset(x,h*.08f), Offset(x,h*.88f), 1.dp.toPx())
            }
            // Fine particles drift around the core on independent paths.
            for (i in 0 until 34) {
                val t = (orbitA * .006f + i * .618f)
                val rr = r * (1.72f + (i % 5) * .22f)
                val px = c.x + kotlin.math.cos(t) * rr * (1.1f + (i % 3) * .08f)
                val py = c.y + kotlin.math.sin(t * .83f + i) * rr * 1.34f
                val alpha = (.16f + shimmer * .30f + (i % 4) * .07f).coerceAtMost(.72f)
                drawCircle(if(i%4==0) acid.copy(alpha=alpha) else cyan.copy(alpha=alpha), (if(i%6==0)2.0f else 1.0f).dp.toPx(), Offset(px,py))
            }
            // Outer orbital tracks.
            rotate(orbitA, c) {
                drawOval(yekiThemeColor(0xFF5C9BCE).copy(alpha=.25f), Offset(c.x-r*2.15f,c.y-r*1.10f), androidx.compose.ui.geometry.Size(r*4.3f,r*2.2f), style=Stroke(1.dp.toPx()))
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, cyan.copy(alpha=.08f), cyan, violet, Color.Transparent)), 205f, 76f, false,
                    Offset(c.x-r*2.15f,c.y-r*1.10f), androidx.compose.ui.geometry.Size(r*4.3f,r*2.2f), style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round))
                drawCircle(acid, 3.2.dp.toPx(), Offset(c.x+r*2.15f,c.y))
            }
            rotate(orbitB, c) {
                drawOval(yekiThemeColor(0xFF8A78FF).copy(alpha=.19f), Offset(c.x-r*1.78f,c.y-r*1.55f), androidx.compose.ui.geometry.Size(r*3.56f,r*3.1f), style=Stroke(1.dp.toPx()))
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, violet, cyan.copy(alpha=.10f), Color.Transparent)), 24f, 58f, false,
                    Offset(c.x-r*1.78f,c.y-r*1.55f), androidx.compose.ui.geometry.Size(r*3.56f,r*3.1f), style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                drawCircle(cyan, 2.5.dp.toPx(), Offset(c.x-r*1.78f,c.y))
            }
            // Mechanical segmented rings and calibration ticks.
            rotate(-orbitA*.48f, c) {
                drawCircle(yekiThemeColor(0xFF9CCBFF).copy(alpha=.13f), r*1.36f, c, style=Stroke(1.dp.toPx(), pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),7.dp.toPx()))))
                drawCircle(yekiThemeColor(0xFF8CAEFF).copy(alpha=.16f), r*1.17f, c, style=Stroke(1.dp.toPx()))
                for (i in 0 until 48) {
                    val a = i * (Math.PI / 24.0)
                    val inner = r * if(i%4==0) 1.27f else 1.31f
                    val outer = r * 1.39f
                    val p1 = Offset(c.x+kotlin.math.cos(a).toFloat()*inner,c.y+kotlin.math.sin(a).toFloat()*inner)
                    val p2 = Offset(c.x+kotlin.math.cos(a).toFloat()*outer,c.y+kotlin.math.sin(a).toFloat()*outer)
                    drawLine(if(i%4==0) cyan.copy(alpha=.7f) else yekiThemeColor(0xFF829BC4).copy(alpha=.24f),p1,p2,if(i%4==0)1.5.dp.toPx() else .7.dp.toPx(),StrokeCap.Round)
                }
            }
            // Core shell: layered light, glass-like inner disc and a rotating energy aperture.
            drawCircle(Brush.radialGradient(listOf(yekiThemeColor(0xFF244C79).copy(alpha=.72f), yekiThemeColor(0xFF111B39).copy(alpha=.76f), yekiThemeColor(0xFF080D1C).copy(alpha=.94f), Color.Transparent),c,r*1.16f),r*1.16f*pulse,c)
            drawCircle(Brush.radialGradient(listOf(yekiThemeColor(0xFF5BEAFF).copy(alpha=.18f),yekiThemeColor(0xFF826BFF).copy(alpha=.10f),Color.Transparent),c,r*.92f),r*.92f,c)
            drawCircle(yekiThemeColor(0xFF8BDFFF).copy(alpha=.36f),r*.91f,c,style=Stroke(1.3.dp.toPx()))
            rotate(orbitA*1.25f,c) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent,cyan,Color.White,blue,Color.Transparent)),18f,118f,false,
                    Offset(c.x-r*.82f,c.y-r*.82f),androidx.compose.ui.geometry.Size(r*1.64f,r*1.64f),style=Stroke(4.dp.toPx(),cap=StrokeCap.Round))
            }
            rotate(-orbitB*1.1f,c) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent,violet,acid,Color.Transparent)),198f,76f,false,
                    Offset(c.x-r*.72f,c.y-r*.72f),androidx.compose.ui.geometry.Size(r*1.44f,r*1.44f),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            }
            drawCircle(yekiThemeColor(0xFF071323),r*.58f,c)
            drawCircle(Brush.radialGradient(listOf(yekiThemeColor(0xFF214A69),yekiThemeColor(0xFF101A32),yekiThemeColor(0xFF080D1B)),c,r*.60f),r*.58f,c)
            // Yeki's own mark is integrated into the energy core.
            val mark = androidx.compose.ui.graphics.Path().apply {
                moveTo(c.x-r*.28f,c.y-r*.22f); lineTo(c.x,c.y+r*.04f); lineTo(c.x+r*.28f,c.y-r*.22f)
                moveTo(c.x,c.y+r*.04f); lineTo(c.x,c.y+r*.34f)
            }
            drawPath(mark, Brush.linearGradient(listOf(Color.White,cyan,acid),Offset(c.x-r*.3f,c.y-r*.2f),Offset(c.x+r*.3f,c.y+r*.35f)),style=Stroke(width=r*.075f,cap=StrokeCap.Round,join=androidx.compose.ui.graphics.StrokeJoin.Round))
            drawCircle(acid,r*.025f,Offset(c.x-r*.28f,c.y-r*.22f))
            drawCircle(acid,r*.025f,Offset(c.x+r*.28f,c.y-r*.22f))
            // A scanning beam travels through the aperture.
            val scanY = c.y + (sweep * r * 1.1f)
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent,cyan.copy(alpha=.10f),cyan.copy(alpha=.65f),Color.White.copy(alpha=.25f),Color.Transparent),startX=c.x-r*.62f,endX=c.x+r*.62f),Offset(c.x-r*.62f,scanY),Offset(c.x+r*.62f,scanY),1.2.dp.toPx())
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colorStops=arrayOf(
            0f to yekiThemeColor(0xA9050713), .18f to Color.Transparent, .58f to Color.Transparent,
            .78f to yekiThemeColor(0x3D050611), 1f to yekiThemeColor(0xF5050611)
        ))))
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=25.dp,vertical=18.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).shadow(18.dp,RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(cyan,blue,violet))),contentAlignment=Alignment.Center) {
                    YekiGlyph(Modifier.size(29.dp),yekiThemeColor(0xFF06101B))
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text("YEKI VPN",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Black,letterSpacing=3.1.sp)
                    Text(if(english)"PRIVATE NETWORK / ENGINE 01" else "شبکه خصوصی هوشمند",color=yekiThemeColor(0xFFA8C5E7),fontSize=8.sp,letterSpacing=1.35.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("Y / 01",color=cyan.copy(alpha=.9f),fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)
            }
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text(if(english)"YOUR PRIVATE WORLD. RE-ENGINEERED." else "اتصال خصوصی؛ با قدرتی متفاوت.",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Black,letterSpacing=.15.sp,maxLines=1,softWrap=false)
                Text(if(english)"Precision-built security. Seamless by design." else "امنیت دقیق، تجربه‌ای روان و یکپارچه.",color=yekiThemeColor(0xFF9FB5D2),fontSize=11.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text(if(english)"INITIALIZING PRIVATE ENGINE" else "راه‌اندازی هسته اختصاصی",color=yekiThemeColor(0xFFA8C5E7),fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=.8.sp)
                    Text(if(ready)"100%" else "%02d%%".format((progress*100).toInt()),color=acid,fontSize=12.sp,fontWeight=FontWeight.Black)
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(yekiThemeColor(0xFF1B2940))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(blue,cyan,violet,acid))))
                    if(!ready) Box(Modifier.fillMaxWidth(progress).fillMaxHeight().graphicsLayer{alpha=shimmer}.clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(alpha=.62f),Color.Transparent))))
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text(steps[phase.coerceIn(0,5)],color=yekiThemeColor(0xFFD4E3F8),fontSize=9.sp,fontWeight=FontWeight.SemiBold)
                    Text(if(ready)(if(english)"ONLINE" else "آماده") else (if(english)"SECURE BOOT" else "راه‌اندازی امن"),color=acid,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
                }
            }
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
    Surface(Modifier.fillMaxWidth().padding(start=13.dp,end=13.dp,top=5.dp,bottom=9.dp).shadow(18.dp,RoundedCornerShape(24.dp)),
        color=AetherSurface,shape=RoundedCornerShape(24.dp),border=androidx.compose.foundation.BorderStroke(1.dp,AetherLine)) {
        Row(Modifier.fillMaxWidth().padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
            val entries=listOf(
                Triple(Tab.HOME,Icons.Default.Bolt,txEnFirst(english,"Home","خانه")),
                Triple(Tab.SERVERS,Icons.Default.Public,txEnFirst(english,"Servers","سرورها")),
                Triple(Tab.SUBSCRIPTION,Icons.Default.Key,txEnFirst(english,"Subscription","اشتراک")),
                Triple(Tab.SETTINGS,Icons.Default.Tune,txEnFirst(english,"Settings","تنظیمات")))
            entries.forEach { (tab,icon,label) ->
                val selected=current==tab
                Surface(onClick={onSelect(tab)},modifier=Modifier.weight(1f),color=if(selected)AetherAcid.copy(alpha=.13f)else Color.Transparent,
                    shape=RoundedCornerShape(18.dp),border=if(selected)androidx.compose.foundation.BorderStroke(1.dp,AetherAcid.copy(alpha=.45f))else null) {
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
private fun CosmicConnectionCore(
    english: Boolean,
    connected: Boolean,
    connecting: Boolean,
    failed: Boolean,
    onConnect: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "connection-core")
    val rotation by motion.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(if (connected) 9000 else 15000, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart),
        label = "core-orbit"
    )
    val pulse by motion.animateFloat(.975f, 1.025f,
        infiniteRepeatable(tween(1900, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse),
        label = "core-breathe")
    val accent = when {
        connected -> yekiThemeColor(0xFF70F2C4)
        connecting -> yekiThemeColor(0xFFFFB36C)
        failed -> yekiThemeColor(0xFFFF657A)
        else -> yekiThemeColor(0xFFB84CFF)
    }
    val status = when {
        connected -> if (english) "SECURE CONNECTION ACTIVE" else "اتصال امن برقرار است"
        connecting -> if (english) "BUILDING ENCRYPTED TUNNEL" else "در حال ساخت تونل رمزگذاری‌شده"
        failed -> if (english) "CONNECTION NEEDS ATTENTION" else "اتصال نیاز به بررسی دارد"
        else -> if (english) "TAP THE COMPANION TO CONNECT" else "برای اتصال، ربات را لمس کن"
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(238.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * .34f
                drawCircle(accent.copy(alpha = .08f), radius * 1.65f * pulse, center)
                drawCircle(yekiThemeColor(0xFF7136A0).copy(alpha = .55f), radius * 1.22f, center, style = Stroke(1.dp.toPx()))
                drawCircle(yekiThemeColor(0xFF3B9EBB).copy(alpha = .36f), radius * 1.05f, center, style = Stroke(1.dp.toPx()))
                rotate(rotation, center) {
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, accent, yekiThemeColor(0xFF8FEAFF), Color.Transparent)),
                        -35f, 105f, false,
                        Offset(center.x - radius * 1.22f, center.y - radius * 1.22f),
                        androidx.compose.ui.geometry.Size(radius * 2.44f, radius * 2.44f),
                        style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(accent, 3.5.dp.toPx(), Offset(center.x, center.y - radius * 1.22f))
                }
                for (index in 0..7) {
                    val angle = (rotation + index * 45f) * Math.PI.toFloat() / 180f
                    val orbit = radius * 1.38f
                    drawCircle(
                        if (index % 2 == 0) accent.copy(alpha = .8f) else yekiThemeColor(0xFF8FEAFF).copy(alpha = .65f),
                        if (index % 2 == 0) 2.6.dp.toPx() else 1.8.dp.toPx(),
                        Offset(center.x + kotlin.math.cos(angle) * orbit, center.y + kotlin.math.sin(angle) * orbit)
                    )
                }
            }
            Box(
                Modifier.size(232.dp, 244.dp)
                    .graphicsLayer { scaleX = pulse; scaleY = pulse; rotationY = -3f; cameraDistance = 30f * density }
                    .clickable(enabled = !connecting, onClick = onConnect),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .22f), Color.Transparent), c, size.minDimension * .49f), size.minDimension * .49f, c)
                    drawCircle(accent.copy(alpha = .23f), size.minDimension * .39f, c, style = Stroke(1.dp.toPx()))
                    drawArc(Brush.sweepGradient(listOf(Color.Transparent, accent, yekiThemeColor(0xFF8FEAFF), Color.Transparent)), -55f, 115f, false,
                        Offset(c.x - size.minDimension * .43f, c.y - size.minDimension * .43f),
                        androidx.compose.ui.geometry.Size(size.minDimension * .86f, size.minDimension * .86f),
                        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                YekiRobotMascot(Modifier.size(208.dp, 230.dp))
            }
        }
        Text(status, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp, textAlign = TextAlign.Center)
        Text(
            when {
                connected -> if (english) "Tap the companion to disconnect" else "برای قطع اتصال، ربات را لمس کن"
                connecting -> if (english) "Please wait while the tunnel is prepared" else "تا آماده‌شدن تونل کمی صبر کن"
                failed -> if (english) "Tap to try again" else "برای تلاش دوباره ربات را لمس کن"
                else -> if (english) "Your connection, brought to life" else "اتصال تو با یک لمس زنده می‌شود"
            },
            color = AetherMuted, fontSize = 8.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun YekiRobotMascot(modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "yeki-mascot-motion")
    val bob by motion.animateFloat(-5f, 5f,
        infiniteRepeatable(tween(1900, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse),
        label = "robot-bob")
    val pulse by motion.animateFloat(.72f, 1f,
        infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "robot-glow")
    Box(modifier.graphicsLayer { translationY = bob; rotationY = -5f; cameraDistance = 22f * density }) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width * .50f, size.height * .52f)
            drawCircle(Brush.radialGradient(listOf(yekiThemeColor(0xFF9E3BFF).copy(alpha = .24f * pulse), Color.Transparent), c, size.minDimension * .52f),
                size.minDimension * .52f, c)
            drawArc(yekiThemeColor(0xFFB64DFF).copy(alpha = .35f), 205f, 130f, false,
                Offset(size.width * .08f, size.height * .13f),
                androidx.compose.ui.geometry.Size(size.width * .84f, size.height * .72f),
                style = Stroke(1.5.dp.toPx()))
            drawCircle(yekiThemeColor(0xFF5DE7FF).copy(alpha = .8f), 2.2.dp.toPx(), Offset(size.width * .13f, size.height * .36f))
            drawCircle(yekiThemeColor(0xFFD58BFF).copy(alpha = .9f), 2.dp.toPx(), Offset(size.width * .87f, size.height * .58f))
        }
        // Rear antenna and shoulder silhouette.
        Box(Modifier.align(Alignment.TopCenter).padding(top = 5.dp).width(7.dp).height(25.dp)
            .shadow(7.dp, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(listOf(yekiThemeColor(0xFFEBB5FF), yekiThemeColor(0xFF7B25D9)))))
        Box(Modifier.align(Alignment.TopCenter).padding(top = 0.dp).size(13.dp)
            .shadow(9.dp, CircleShape).background(yekiThemeColor(0xFF70E9FF), CircleShape))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).width(124.dp).height(83.dp)
            .shadow(18.dp, RoundedCornerShape(topStart = 35.dp, topEnd = 35.dp, bottomStart = 25.dp, bottomEnd = 25.dp))
            .clip(RoundedCornerShape(topStart = 35.dp, topEnd = 35.dp, bottomStart = 25.dp, bottomEnd = 25.dp))
            .background(Brush.linearGradient(listOf(yekiThemeColor(0xFFB45BFF), yekiThemeColor(0xFF5C20A8), yekiThemeColor(0xFF261044))))
            .border(1.dp, yekiThemeColor(0xFFE0A6FF).copy(alpha = .7f), RoundedCornerShape(35.dp))) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).width(58.dp).height(9.dp)
                .clip(CircleShape).background(yekiThemeColor(0xFF160A29)))
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).width(46.dp).height(4.dp)
                .clip(CircleShape).background(yekiThemeColor(0xFF7DEBFF).copy(alpha = .9f)))
        }
        // Arms, built as separate dimensional pieces.
        Box(Modifier.align(Alignment.BottomStart).padding(start = 5.dp, bottom = 34.dp).width(24.dp).height(57.dp)
            .graphicsLayer { rotationZ = 18f }.shadow(9.dp, RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(yekiThemeColor(0xFFD08AFF), yekiThemeColor(0xFF57208E)))))
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 34.dp).width(24.dp).height(57.dp)
            .graphicsLayer { rotationZ = -18f }.shadow(9.dp, RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(yekiThemeColor(0xFFD08AFF), yekiThemeColor(0xFF57208E)))))
        // Head shell and side audio/ear modules.
        Box(Modifier.align(Alignment.TopCenter).padding(top = 25.dp).width(126.dp).height(112.dp)
            .shadow(22.dp, RoundedCornerShape(38.dp)).clip(RoundedCornerShape(38.dp))
            .background(Brush.linearGradient(listOf(yekiThemeColor(0xFFE5B8FF), yekiThemeColor(0xFF9A48E8), yekiThemeColor(0xFF4C188F))))
            .border(1.dp, yekiThemeColor(0xFFF0CFFF), RoundedCornerShape(38.dp))) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).width(78.dp).height(5.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = .35f)))
            Box(Modifier.align(Alignment.Center).padding(horizontal = 12.dp).fillMaxWidth().height(64.dp)
                .shadow(7.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(yekiThemeColor(0xFF180C2A), yekiThemeColor(0xFF080611), yekiThemeColor(0xFF2B1047))))
                .border(1.dp, yekiThemeColor(0xFFB86BFF), RoundedCornerShape(24.dp))) {
                Row(Modifier.fillMaxSize().padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly) {
                    Box(Modifier.size(14.dp).shadow(8.dp, CircleShape).background(yekiThemeColor(0xFF72E9FF), CircleShape))
                    Box(Modifier.width(13.dp).height(3.dp).clip(CircleShape).background(yekiThemeColor(0xFF9B69C7)))
                    Box(Modifier.size(14.dp).shadow(8.dp, CircleShape).background(yekiThemeColor(0xFF72E9FF), CircleShape))
                }
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp).width(20.dp).height(3.dp)
                    .clip(CircleShape).background(yekiThemeColor(0xFFE8A9FF)))
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(start = 9.dp, top = 61.dp).size(21.dp, 35.dp)
            .shadow(8.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(yekiThemeColor(0xFFDAA0FF), yekiThemeColor(0xFF6C28B1)))))
        Box(Modifier.align(Alignment.TopEnd).padding(end = 9.dp, top = 61.dp).size(21.dp, 35.dp)
            .shadow(8.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(yekiThemeColor(0xFFDAA0FF), yekiThemeColor(0xFF6C28B1)))))
    }
}

@Composable
private fun AetherHomeScreen(
    english: Boolean,
    server: String?,
    serverCount: Int,
    connectionStatus: String,
    freeServerCount: Int,
    readyServerCount: Int,
    hasSubscription: Boolean,
    onServers: () -> Unit,
    onFree: () -> Unit,
    onActivate: () -> Unit,
    onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = when {
        connected -> yekiThemeColor(0xFF75E9C0)
        connecting -> yekiThemeColor(0xFFFFB76E)
        failed -> yekiThemeColor(0xFFFF647C)
        else -> AetherAcid
    }
    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AetherVoid, yekiThemeColor(0xFF101813), AetherVoid))),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("YEKI  /  PRIVATE NETWORK", color = AetherAcid, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                    Text(if (english) "Your world. Your connection." else "دنیای تو؛ اتصال تو.", color = AetherPaper, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black)
                    Text(if (english) "A smarter way to stay connected." else "راهی هوشمندتر برای همیشه متصل ماندن.", color = AetherMuted, fontSize = 10.sp)
                }
                Box(
                    Modifier.size(43.dp).clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(listOf(AetherAcid, yekiThemeColor(0xFF63DCC4), AetherSurface)))
                        .border(1.dp, Color.White.copy(alpha = .22f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) { YekiGlyph(Modifier.size(31.dp), AetherVoid) }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(yekiThemeColor(0xFF17251F), AetherSurface, yekiThemeColor(0xFF0B1213))))
                    .border(1.dp, AetherLine.copy(alpha = .9f), RoundedCornerShape(26.dp))
                    .padding(horizontal = 13.dp, vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (english) "CONNECTION CORE" else "هستهٔ اتصال", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                        Text("YEKI / CORE 01", color = AetherPaper, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    Surface(color = accent.copy(alpha = .12f), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = .42f))) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (connected) if (english) "PROTECTED" else "محافظت فعال"
                                else if (connecting) if (english) "CONNECTING" else "در حال اتصال"
                                else if (failed) if (english) "RETRY" else "تلاش دوباره"
                                else if (english) "READY" else "آماده",
                                color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                // Preserve the existing animated connection core and its VPN action.
                CosmicConnectionCore(english, connected, connecting, failed, onConnect)
            }
        }
        item {
            Surface(
                onClick = onServers,
                modifier = Modifier.fillMaxWidth(),
                color = AetherSurface,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AetherLine)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF24372B)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Public, null, tint = AetherAcid, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (english) "SELECTED ROUTE" else "مسیر انتخابی تو", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text(server ?: if (english) "Smart connection" else "اتصال هوشمند", color = AetherPaper, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (english) "$serverCount subscription routes · Change" else "$serverCount مسیر اشتراک · تغییر مسیر", color = AetherMuted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.ArrowOutward, null, tint = AetherAcid)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = AetherSurface,
                    shape = RoundedCornerShape(17.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AetherLine)
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(serverCount.toString(), color = AetherPaper, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "PLAN ROUTES" else "سرور اشتراک", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    color = AetherSurface,
                    shape = RoundedCornerShape(17.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AetherLine)
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(readyServerCount.toString(), color = AetherAcid, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "TCP RESPONSES" else "پاسخ TCP", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    color = AetherSurface,
                    shape = RoundedCornerShape(17.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AetherLine)
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (hasSubscription) if (english) "ON" else "فعال" else if (english) "OFF" else "ندارد", color = if (hasSubscription) AetherAcid else AetherMuted, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "MEMBERSHIP" else "اشتراک", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Surface(
                onClick = onFree,
                modifier = Modifier.fillMaxWidth(),
                color = yekiThemeColor(0xFF102321),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF28665A))
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF1C3A34)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Wifi, null, tint = yekiThemeColor(0xFF73E9D0), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (english) "FREE NETWORK" else "شبکهٔ رایگان", color = AetherPaper, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "$freeServerCount public routes · test before connecting" else "$freeServerCount مسیر عمومی · قبل از اتصال آزمایش می‌شوند", color = AetherMuted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = yekiThemeColor(0xFF73E9D0))
                }
            }
        }
        item {
            Surface(
                onClick = onActivate,
                modifier = Modifier.fillMaxWidth(),
                color = yekiThemeColor(0xFF1B251D),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, yekiThemeColor(0xFF526442))
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(AetherAcid.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Key, null, tint = AetherAcid, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (english) "YEKI MEMBERSHIP" else "اشتراک اختصاصی یِکی", color = AetherPaper, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "Activate key · Manage your plan" else "فعال‌سازی کلید و مدیریت سرویس", color = AetherMuted, fontSize = 9.sp)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = AetherAcid)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(7.dp))
                Text(
                    if (connected) if (english) "ENCRYPTED TUNNEL ACTIVE" else "تونل رمزگذاری‌شده فعاله"
                    else if (connecting) if (english) "PREPARING SECURE ROUTE" else "در حال آماده‌سازی مسیر امن"
                    else if (failed) if (english) "CONNECTION NEEDS ATTENTION" else "اتصال نیاز به بررسی دارد"
                    else if (english) "READY WHEN YOU ARE" else "هر وقت آماده‌ای، وصل شو",
                    color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp
                )
                Spacer(Modifier.weight(1f))
                Text("YEKI  •  2026", color = AetherMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

