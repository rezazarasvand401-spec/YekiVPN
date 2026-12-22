package com.yekivpn.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import libXray.DialerController
import libXray.LibXray
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class YekiVpnUiState(
    val status: String = "disconnected",
    val message: String? = null
)

internal object YekiVpnRuntime {
    private val mutableState = MutableStateFlow(YekiVpnUiState())
    val state = mutableState.asStateFlow()
    fun update(status: String, message: String? = null) {
        mutableState.value = YekiVpnUiState(status, message)
    }
}

class YekiVpnService : VpnService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: android.os.ParcelFileDescriptor? = null
    private val stopping = AtomicBoolean(false)
    private var dialerController: DialerController? = null
    private var connectJob: Job? = null
    private val lifecycleMutex = Mutex()

    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                YekiVpnRuntime.update("disconnecting")
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        stopping.set(true)
                        connectJob?.cancelAndJoin()
                        connectJob = null
                        withContext(Dispatchers.IO) {
                            stopEngineQuietly()
                            try { vpnInterface?.close() } catch (_: Exception) {}
                            vpnInterface = null
                            dialerController = null
                        }
                        YekiVpnRuntime.update("disconnected")
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val subscriptionUrl = intent.getStringExtra(EXTRA_SUBSCRIPTION_URL)
                val selectedOutboundTag = intent.getStringExtra(EXTRA_OUTBOUND_TAG)
                val selectedOutboundJson = intent.getStringExtra(EXTRA_OUTBOUND_JSON)
                if (subscriptionUrl.isNullOrBlank() && selectedOutboundJson.isNullOrBlank()) {
                    YekiVpnRuntime.update("error", "لینک اشتراک در دسترس نیست.")
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                // A new candidate must replace the previous tunnel. Silently ignoring
                // ACTION_START here made free-server scanning retry the same dead node.
                try {
                    startAsForeground()
                } catch (e: Exception) {
                    YekiVpnRuntime.update("error", e.message?.take(180) ?: "شروع سرویس VPN توسط اندروید رد شد.")
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                // Publish CONNECTING synchronously so the UI cannot mistake the previous
                // DISCONNECTED state for failure before this service coroutine gets scheduled.
                YekiVpnRuntime.update("connecting")
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        stopping.set(true)
                        connectJob?.cancelAndJoin()
                        connectJob = null
                        withContext(Dispatchers.IO) {
                            stopEngineQuietly()
                            try { vpnInterface?.close() } catch (_: Exception) {}
                            vpnInterface = null
                            dialerController = null
                        }
                        stopping.set(false)
                        connectJob = serviceScope.launch {
                            startTunnel(subscriptionUrl, selectedOutboundTag, selectedOutboundJson)
                        }
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        createNotificationChannel()
        val notification = buildNotification("در حال اتصال به Yeki VPN")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Yeki VPN", NotificationManager.IMPORTANCE_LOW).apply {
                description = "وضعیت اتصال امن Yeki VPN"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = packageManager.getLaunchIntentForPackage(packageName)
        val contentPending = openIntent?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val stopIntent = Intent(this, YekiVpnService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("Yeki VPN")
            .setContentText(text)
            .setContentIntent(contentPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "قطع اتصال", stopPending)
            .build()
    }

    private suspend fun startTunnel(subscriptionUrl: String?, selectedOutboundTag: String?, selectedOutboundJson: String? = null) {
        try {
            val parsed = if (!selectedOutboundJson.isNullOrBlank()) {
                val singleOutbound = JSONObject(selectedOutboundJson)
                val outboundArray = singleOutbound.optJSONArray("outbounds")
                    ?: throw IllegalStateException("کانفیگ سرور رایگان ساختار outbounds ندارد.")
                if (outboundArray.length() == 0) throw IllegalStateException("کانفیگ سرور رایگان خالی است.")
                JSONObject().put("outbounds", outboundArray)
            } else {
                val url = subscriptionUrl ?: throw IllegalStateException("لینک اشتراک در دسترس نیست.")
                val subscriptionText = fetchSubscription(url)
                if (stopping.get()) throw CancellationException("VPN start cancelled")
                convertSubscription(subscriptionText)
            }
            val outbounds = parsed.optJSONArray("outbounds")
                ?: throw IllegalStateException("هیچ سرور معتبری در اشتراک پیدا نشد.")
            if (outbounds.length() == 0) throw IllegalStateException("اشتراک فاقد سرور قابل استفاده است.")

            val config = buildXrayConfig(outbounds, selectedOutboundTag)
            if (stopping.get()) throw CancellationException("VPN start cancelled")
            val tun = Builder()
                .setSession("Yeki VPN")
                .setMtu(1500)
                .addAddress("10.66.0.1", 30)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .addAddress("fdfe:dcba:9876::1", 126)
                .addRoute("::", 0)
                .addDnsServer("2606:4700:4700::1111")
                .establish() ?: throw IllegalStateException("ساخت رابط VPN توسط اندروید ناموفق بود.")

            vpnInterface = tun
            val controller = object : DialerController {
                override fun protectFd(fd: Long): Boolean = protect(fd.toInt())
            }
            dialerController = controller
            LibXray.registerDialerController(controller)
            LibXray.setDNS(controller, "1.1.1.1:53")

            config.getJSONObject("env").put("xray.tun.fd", tun.fd.toString())
            if (stopping.get()) throw CancellationException("VPN start cancelled")
            val response = invoke("runXray", JSONObject().put("xrayJson", config.toString()))
            if (!response.optBoolean("success", false)) {
                throw IllegalStateException(safeEngineError(response.optString("error")))
            }
            val stateResponse = invoke("getXrayState", JSONObject())
            if (!stateResponse.optBoolean("success", false) || stateResponse.optJSONObject("data")?.optBoolean("running", false) != true) {
                throw IllegalStateException("موتور VPN اجرا نشد.")
            }
            YekiVpnRuntime.update("connected")
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, buildNotification("اتصال امن Yeki VPN برقرار است"))
        } catch (t: Throwable) {
            stopEngineQuietly()
            try { vpnInterface?.close() } catch (_: Exception) {}
            vpnInterface = null
            if (stopping.get() || t is CancellationException) {
                // The lifecycle coordinator owns foreground/service teardown.
                // Do not stop the service here: a replacement candidate may be queued.
                YekiVpnRuntime.update("disconnected")
            } else {
                YekiVpnRuntime.update("error", t.message?.take(180) ?: "اتصال برقرار نشد. دوباره تلاش کن.")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private suspend fun fetchSubscription(rawUrl: String): String = withContext(Dispatchers.IO) {
        val parsedUrl = URL(rawUrl)
        require(parsedUrl.protocol.equals("https", true)) { "لینک اشتراک امن نیست." }
        val connection = (parsedUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 25000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "text/plain, application/json;q=0.9, */*;q=0.8")
            setRequestProperty("User-Agent", "YekiVPN-Android/0.5.0")
        }
        try {
            val code = connection.responseCode
            if (!connection.url.protocol.equals("https", true)) throw IllegalStateException("تغییر مسیر ناامن برای لینک اشتراک رد شد.")
            if (code !in 200..299) throw IllegalStateException("دریافت اشتراک ناموفق بود (HTTP $code).")
            val stream = connection.inputStream
            val bytes = stream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_SUBSCRIPTION_BYTES) throw IllegalStateException("حجم فایل اشتراک بیش از حد مجاز است.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            String(bytes, Charsets.UTF_8).trim().also {
                if (it.isBlank()) throw IllegalStateException("محتوای اشتراک خالی است.")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun convertSubscription(text: String): JSONObject {
        val response = invoke("convertShareLinksToXrayJson", JSONObject().put("text", text))
        if (!response.optBoolean("success", false)) {
            throw IllegalStateException("کانفیگ اشتراک قابل خواندن نیست؛ از ربات لینک اشتراک را تازه‌سازی کن.")
        }
        return response.optJSONObject("data") ?: throw IllegalStateException("پاسخ موتور برای اشتراک نامعتبر است.")
    }

    private fun buildXrayConfig(sourceOutbounds: JSONArray, requestedTag: String?): JSONObject {
        val outbounds = JSONArray()
        val tags = mutableSetOf<String>()
        var firstProxyTag: String? = null
        for (i in 0 until sourceOutbounds.length()) {
            val outbound = sourceOutbounds.optJSONObject(i) ?: continue
            val tag = outbound.optString("tag").ifBlank { "yeki-node-$i" }
            outbound.put("tag", tag)
            outbounds.put(outbound)
            tags.add(tag)
            if (firstProxyTag == null && outbound.optString("protocol") !in setOf("freedom", "blackhole", "dns")) {
                firstProxyTag = tag
            }
        }
        val proxyTag = requestedTag?.takeIf { it in tags }
            ?: firstProxyTag ?: throw IllegalStateException("در اشتراک هیچ سرور پروکسی معتبری وجود ندارد.")
        if ("direct" !in tags) outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom").put("settings", JSONObject()))
        if ("block" !in tags) outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole").put("settings", JSONObject()))

        val tunInbound = JSONObject()
            .put("tag", "yeki-tun-in")
            .put("protocol", "tun")
            .put("settings", JSONObject()
                .put("name", "yekivpn")
                .put("mtu", 1500)
                .put("gateway", JSONArray().put("10.66.0.1/30").put("fdfe:dcba:9876::1/126")))

        return JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put("dns", JSONObject().put("servers", JSONArray().put("1.1.1.1").put("8.8.8.8")))
            .put("inbounds", JSONArray().put(tunInbound))
            .put("outbounds", outbounds)
            .put("routing", JSONObject()
                .put("domainStrategy", "AsIs")
                .put("rules", JSONArray().put(JSONObject()
                    .put("type", "field")
                    .put("inboundTag", JSONArray().put("yeki-tun-in"))
                    .put("outboundTag", proxyTag))))
            .put("env", JSONObject())
    }

    private fun invoke(method: String, payload: JSONObject): JSONObject {
        val request = JSONObject()
            .put("apiVersion", 3)
            .put("method", method)
            .put("payload", payload)
        val raw = LibXray.invoke(request.toString())
        return JSONObject(raw)
    }

    private fun safeEngineError(raw: String): String {
        val cleaned = raw.replace(Regex("(?i)(password|id|uuid|token|secret)\\s*[:=]\\s*[^,}\\s]+"), "$1=[hidden]")
        return cleaned.take(180).ifBlank { "راه‌اندازی موتور VPN ناموفق بود." }
    }

    private fun stopEngineQuietly() {
        try { invoke("stopXray", JSONObject()) } catch (_: Exception) {}
        try { LibXray.resetDNS() } catch (_: Exception) {}
    }

    private suspend fun stopTunnel() {
        lifecycleMutex.withLock {
            stopping.set(true)
            connectJob?.cancelAndJoin()
            withContext(Dispatchers.IO) {
                stopEngineQuietly()
                try { vpnInterface?.close() } catch (_: Exception) {}
                vpnInterface = null
                dialerController = null
                connectJob = null
            }
            YekiVpnRuntime.update("disconnected")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onRevoke() {
        serviceScope.launch { stopTunnel() }
        super.onRevoke()
    }

    override fun onDestroy() {
        if (vpnInterface != null) {
            stopEngineQuietly()
            try { vpnInterface?.close() } catch (_: Exception) {}
            vpnInterface = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.yekivpn.app.action.START_VPN"
        const val ACTION_STOP = "com.yekivpn.app.action.STOP_VPN"
        const val EXTRA_SUBSCRIPTION_URL = "subscription_url"
        const val EXTRA_OUTBOUND_TAG = "outbound_tag"
        const val EXTRA_OUTBOUND_JSON = "outbound_json"
        private const val CHANNEL_ID = "yeki_vpn_connection"
        private const val NOTIFICATION_ID = 7319
        private const val MAX_SUBSCRIPTION_BYTES = 2 * 1024 * 1024
    }
}
