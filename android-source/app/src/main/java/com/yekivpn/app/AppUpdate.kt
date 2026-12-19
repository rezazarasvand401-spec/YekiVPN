package com.yekivpn.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val YEKI_RELEASE_API = "https://api.github.com/repos/rezazarasvand401-spec/YekiVPN/releases/latest"

internal data class YekiRelease(
    val version: String,
    val notes: String,
    val apkUrl: String
)

internal suspend fun fetchLatestYekiRelease(): YekiRelease? = withContext(Dispatchers.IO) {
    val connection = (URL(YEKI_RELEASE_API).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000
        readTimeout = 18000
        requestMethod = "GET"
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "YekiVPN-Android")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
    }
    try {
        if (connection.responseCode !in 200..299) return@withContext null
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val assets = json.optJSONArray("assets") ?: return@withContext null
        var apkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
        val tag = json.optString("tag_name").removePrefix("v").trim()
        val url = apkUrl?.takeIf { it.startsWith("https://") } ?: return@withContext null
        if (tag.isBlank()) return@withContext null
        YekiRelease(tag, json.optString("body").take(1200), url)
    } finally {
        connection.disconnect()
    }
}

internal fun compareYekiVersions(remote: String, local: String): Int {
    fun parts(value: String) = value.split(Regex("[^0-9]+")).filter { it.isNotBlank() }.map { it.toIntOrNull() ?: 0 }
    val a = parts(remote)
    val b = parts(local)
    for (i in 0 until maxOf(a.size, b.size)) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }
        if (left != right) return left.compareTo(right)
    }
    return 0
}

@Composable
internal fun AppUpdateCard(english: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember {
        if (Build.VERSION.SDK_INT >= 33) context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0)).versionName ?: "0.8.0"
        else @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.8.0"
    }
    var release by remember { mutableStateOf<YekiRelease?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf(if (english) "Checking for updates…" else "در حال بررسی نسخه جدید…") }
    var error by remember { mutableStateOf<String?>(null) }

    fun checkForUpdate() {
        if (checking) return
        checking = true
        error = null
        scope.launch {
            try {
                val found = fetchLatestYekiRelease()
                release = found
                message = when {
                    found == null -> if (english) "No published update is available." else "فعلاً نسخه جدیدی منتشر نشده است."
                    compareYekiVersions(found.version, currentVersion) > 0 -> if (english) "A new version is ready." else "نسخه جدید آماده نصب است."
                    else -> if (english) "You are using the latest version." else "از آخرین نسخه استفاده می‌کنی."
                }
            } catch (e: Exception) {
                error = e.message ?: if (english) "Update check failed." else "بررسی به‌روزرسانی ناموفق بود."
            } finally {
                checking = false
            }
        }
    }

    fun installDownloadedApk() {
        val apk = downloadedApk ?: return
        if (!apk.exists() || apk.length() == 0L) {
            error = if (english) "Downloaded file is missing. Download again." else "فایل دانلودشده پیدا نشد؛ دوباره دانلود کن."
            downloadedApk = null
            return
        }
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            context.startActivity(settings)
            message = if (english) "Allow YekiVPN to install this update, then return and tap Install." else "اجازه نصب برای YekiVPN را فعال کن، برگرد و دوباره نصب را بزن."
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            error = e.message ?: if (english) "Could not open Android installer." else "باز کردن نصب‌کننده اندروید ممکن نشد."
        }
    }

    LaunchedEffect(Unit) { checkForUpdate() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF172019),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF526442))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0xFF293A22), shape = RoundedCornerShape(13.dp)) {
                    androidx.compose.foundation.layout.Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(Icons.Default.SystemUpdate, null, tint = Color(0xFFD5FF91), modifier = Modifier.size(23.dp))
                    }
                }
                Spacer(Modifier.size(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (english) "YEKI UPDATE CENTER" else "مرکز به‌روزرسانی YEKI", color = Color(0xFFD5FF91), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                    Text(if (english) "Installed version $currentVersion" else "نسخه نصب‌شده $currentVersion", color = Color(0xFFF3F5EF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                if (checking) CircularProgressIndicator(Modifier.size(19.dp), color = Color(0xFFD5FF91), strokeWidth = 2.dp)
                else TextButton(onClick = { checkForUpdate() }) {
                    androidx.compose.material3.Icon(Icons.Default.Refresh, null, tint = Color(0xFFD5FF91), modifier = Modifier.size(17.dp))
                    Text(if (english) "Check" else "بررسی", color = Color(0xFFD5FF91), fontSize = 11.sp)
                }
            }
            Text(message, color = Color(0xFFD5DED4), fontSize = 12.sp)
            if (release != null && compareYekiVersions(release!!.version, currentVersion) > 0) {
                Text(if (english) "Version ${release!!.version} is available" else "نسخه ${release!!.version} منتشر شده", color = Color(0xFFD5FF91), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (release!!.notes.isNotBlank()) Text(release!!.notes, color = Color(0xFFA3ADA5), fontSize = 10.sp, lineHeight = 15.sp, maxLines = 5)
                if (downloading) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = Color(0xFFB7F36B), trackColor = Color(0xFF354333))
                    Text("${(progress * 100).toInt()}%", color = Color(0xFFD5FF91), fontSize = 11.sp)
                } else if (downloadedApk != null) {
                    Button(onClick = { installDownloadedApk() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB7F36B)), shape = RoundedCornerShape(14.dp)) {
                        androidx.compose.material3.Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF10160D))
                        Spacer(Modifier.size(7.dp))
                        Text(if (english) "Install update" else "نصب به‌روزرسانی", color = Color(0xFF10160D), fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            val url = release?.apkUrl ?: return@Button
                            downloading = true
                            progress = 0f
                            error = null
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                                            connectTimeout = 15000
                                            readTimeout = 30000
                                            instanceFollowRedirects = true
                                            setRequestProperty("User-Agent", "YekiVPN-Android")
                                        }
                                        try {
                                            require(connection.url.protocol == "https") { "Insecure download blocked" }
                                            require(connection.responseCode in 200..299) { "Download failed (HTTP ${connection.responseCode})" }
                                            val total = connection.contentLengthLong
                                            require(total in 1..150_000_000L) { "Invalid APK size" }
                                            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                                            val target = File(dir, "YekiVPN-${release!!.version}.apk")
                                            val temp = File(dir, "update.part")
                                            connection.inputStream.use { input ->
                                                temp.outputStream().use { output ->
                                                    val buffer = ByteArray(32 * 1024)
                                                    var count = 0L
                                                    while (true) {
                                                        val read = input.read(buffer)
                                                        if (read < 0) break
                                                        count += read
                                                        require(count <= 150_000_000L) { "APK too large" }
                                                        output.write(buffer, 0, read)
                                                        withContext(Dispatchers.Main) { progress = (count.toFloat() / total).coerceIn(0f, 1f) }
                                                    }
                                                }
                                            }
                                            require(temp.length() > 1_000_000L) { "Downloaded APK is incomplete" }
                                            if (target.exists()) target.delete()
                                            check(temp.renameTo(target)) { "Could not finalize APK" }
                                            target
                                        } finally { connection.disconnect() }
                                    }
                                    downloadedApk = file
                                    message = if (english) "Download complete. Ready to install." else "دانلود کامل شد؛ آماده نصب است."
                                } catch (e: Exception) {
                                    error = e.message ?: if (english) "Download failed." else "دانلود ناموفق بود."
                                } finally { downloading = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB7F36B)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        androidx.compose.material3.Icon(Icons.Default.Download, null, tint = Color(0xFF10160D))
                        Spacer(Modifier.size(7.dp))
                        Text(if (english) "Download update" else "دانلود و به‌روزرسانی", color = Color(0xFF10160D), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Default.Security, null, tint = Color(0xFF8FA18E), modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (english) "Updates are downloaded over HTTPS. Android will ask you to confirm installation." else "دریافت نسخه از ارتباط امن انجام می‌شود؛ تأیید نهایی نصب با خود اندروید است.", color = Color(0xFF9BA99D), fontSize = 9.sp, lineHeight = 13.sp)
            }
            if (error != null) Text(error!!, color = Color(0xFFFF9C87), fontSize = 10.sp)
        }
    }
}
