package com.yekivpn.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent

/*
 * YekiVPN — Atelier Control Deck
 * A new editorial / tactile instrument design system.
 * This file contains presentation only; VPN, activation, subscription and updater
 * behavior remains owned by MainActivity, YekiVpnService and AppUpdate.
 */

private val AtelierPaper = Color(0xFFF1EEE7)
private val AtelierWhite = Color(0xFFFAF8F2)
private val AtelierInk = Color(0xFF171B1D)
private val AtelierCarbon = Color(0xFF242A2C)
private val AtelierSteel = Color(0xFF596164)
private val AtelierMuted = Color(0xFF858982)
private val AtelierLine = Color(0xFFD5D0C6)
private val AtelierOrange = Color(0xFFF15B38)
private val AtelierLime = Color(0xFFB7CF79)
private val AtelierBlue = Color(0xFF426B91)
private val AtelierRed = Color(0xFFC64F45)

private fun atelierText(english: Boolean, fa: String, en: String) = if (english) en else fa

@Composable
private fun AtelierEyebrow(text: String, color: Color = AtelierMuted) {
    Text(text.uppercase(), color = color, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
}

@Composable
private fun AtelierPageHeading(kicker: String, title: String, subtitle: String, english: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        AtelierEyebrow(kicker, AtelierOrange)
        Text(title, color = AtelierInk, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black, letterSpacing = (-.8).sp)
        Text(subtitle, color = AtelierMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun AtelierRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(AtelierLine))
}

@Composable
internal fun LegacyAtelierHeader(english: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(AtelierPaper).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).shadow(7.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))
                .background(AtelierOrange),
            contentAlignment = Alignment.Center
        ) {
            Text("Y", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("YEKI", color = AtelierInk, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 2.8.sp)
            Text(atelierText(english, "شبکه خصوصی تو", "PRIVATE NETWORK"), color = AtelierMuted, fontSize = 7.sp, letterSpacing = 1.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.width(5.dp).height(25.dp).background(AtelierOrange))
        Spacer(Modifier.width(8.dp))
        Text("01 / VPN", color = AtelierSteel, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun AtelierPowerDial(
    english: Boolean,
    connected: Boolean,
    connecting: Boolean,
    failed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "atelier-dial")
    val rotation by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(if (connected) 5200 else 14500, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart),
        label = "dial-rotation"
    )
    val breathe by transition.animateFloat(.985f, 1.018f, infiniteRepeatable(tween(1900), RepeatMode.Reverse), label = "dial-breathe")
    val tilt by animateFloatAsState(if (connected) 5f else 0f, tween(650, easing = FastOutSlowInEasing), label = "dial-tilt")
    val statusColor = when {
        connected -> AtelierLime
        connecting -> Color(0xFFFFB45C)
        failed -> AtelierRed
        else -> AtelierOrange
    }
    Box(
        modifier.size(184.dp).graphicsLayer {
            rotationX = 12f + tilt
            rotationY = -9f
            scaleX = breathe
            scaleY = breathe
            cameraDistance = 18f * density
        }.shadow(22.dp, CircleShape, clip = false).clip(CircleShape)
            .background(AtelierCarbon).border(1.dp, Color.White.copy(alpha = .14f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * .47f
            drawCircle(Color(0xFF343C3F), r, c)
            drawCircle(Color(0xFF151A1C), r * .88f, c)
            drawCircle(Color(0xFF41494B), r * .79f, c, style = Stroke(1.5.dp.toPx()))
            rotate(rotation, c) {
                for (i in 0 until 48) {
                    val a = Math.toRadians(i * 7.5)
                    val inner = r * if (i % 4 == 0) .79f else .83f
                    val outer = r * .90f
                    val p1 = Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner)
                    val p2 = Offset(c.x + kotlin.math.cos(a).toFloat() * outer, c.y + kotlin.math.sin(a).toFloat() * outer)
                    drawLine(if (i % 4 == 0) statusColor.copy(alpha = .95f) else Color.White.copy(alpha = .24f), p1, p2, if (i % 4 == 0) 2.dp.toPx() else 1.dp.toPx(), StrokeCap.Round)
                }
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, statusColor, Color.White.copy(alpha = .7f), Color.Transparent)), -80f, 88f, false,
                    Offset(c.x-r*.94f,c.y-r*.94f), androidx.compose.ui.geometry.Size(r*1.88f,r*1.88f),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            drawCircle(Color(0xFF0F1416), r * .68f, c)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF515A5C), Color(0xFF30383A), Color(0xFF202729)), c, r * .68f), r * .62f, c)
            drawCircle(Color.White.copy(alpha = .13f), r * .57f, c, style = Stroke(1.dp.toPx()))
            // Machined center indicator and inset.
            drawLine(statusColor, Offset(c.x, c.y-r*.42f), Offset(c.x, c.y-r*.16f), 3.dp.toPx(), StrokeCap.Round)
            drawCircle(statusColor, r*.055f, Offset(c.x, c.y-r*.43f))
            drawCircle(Color.Black.copy(alpha=.28f), r*.06f, Offset(c.x+2.dp.toPx(),c.y+3.dp.toPx()))
            drawCircle(Color(0xFF171D1F), r*.055f, c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(if (connected) Icons.Default.Check else Icons.Default.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(25.dp))
            Text(
                when {
                    connected -> atelierText(english, "متصل", "CONNECTED")
                    connecting -> atelierText(english, "در حال اتصال", "CONNECTING")
                    failed -> atelierText(english, "تلاش دوباره", "RETRY")
                    else -> atelierText(english, "اتصال", "CONNECT")
                },
                color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
internal fun LegacyAtelierHomeScreen(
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
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierPaper),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            AnimatedVisibility(visible, enter = fadeIn(tween(450)) + slideInVertically(tween(500)) { it / 5 }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        AtelierEyebrow(atelierText(english, "YEKI / CONTROL DECK", "YEKI / CONTROL DECK"), AtelierOrange)
                        Text(atelierText(english, "شبکه در اختیار تو.", "Your network.\nYour control."), color = AtelierInk, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-.8).sp)
                        Text(atelierText(english, "یک لمس تا اتصال امن.", "One deliberate move to a private route."), color = AtelierMuted, fontSize = 10.sp)
                    }
                    Text("01", color = AtelierLine, fontSize = 56.sp, fontWeight = FontWeight.Black, letterSpacing = (-4).sp)
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(AtelierInk)
                    .border(1.dp, Color.Black.copy(alpha = .16f), RoundedCornerShape(5.dp)).padding(16.dp)
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * .77f, 0f); lineTo(w, 0f); lineTo(w, h); lineTo(w * .91f, h); close()
                    }
                    drawPath(path, Color(0xFF2C3436))
                    drawLine(AtelierOrange.copy(alpha = .85f), Offset(w*.76f,0f), Offset(w*.76f,h), 1.dp.toPx())
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AtelierEyebrow(atelierText(english, "CONNECTION / ENGINE 01", "CONNECTION / ENGINE 01"), AtelierLime)
                            Text(
                                when {
                                    connected -> atelierText(english, "مسیر امن فعال است", "Secure route is live")
                                    connecting -> atelierText(english, "در حال ساخت مسیر", "Building your route")
                                    failed -> atelierText(english, "اتصال برقرار نشد", "Connection needs attention")
                                    else -> atelierText(english, "آمادهٔ حرکت", "Ready when you are")
                                },
                                color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, lineHeight = 21.sp
                            )
                            Text(
                                when {
                                    connected -> atelierText(english, "ترافیک از مسیر انتخاب‌شده عبور می‌کند", "Traffic is flowing through your selected route")
                                    connecting -> atelierText(english, "لطفاً تا تکمیل اتصال صبر کن", "Please wait while the tunnel is established")
                                    else -> atelierText(english, "هستهٔ اتصال را لمس کن", "Engage the control to connect")
                                },
                                color = Color(0xFFB7BFBB), fontSize = 9.sp, lineHeight = 13.sp
                            )
                        }
                        AtelierPowerDial(english, connected, connecting, failed, onConnect, Modifier.size(154.dp))
                    }
                    AtelierRule(Modifier.padding(vertical = 1.dp).background(Color(0xFF3B4445)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AtelierEyebrow(atelierText(english, "ROUTE", "ROUTE"), Color(0xFF9EA7A2))
                            Text(server ?: atelierText(english, "اتصال هوشمند", "Smart Connect"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AtelierEyebrow(atelierText(english, "AVAILABLE NODES", "AVAILABLE NODES"), Color(0xFF9EA7A2))
                            Text(serverCount.toString().padStart(2, '0'), color = AtelierLime, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(13.dp)) {
                    AtelierEyebrow(atelierText(english, "PRIVACY", "PRIVACY"))
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = AtelierOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(atelierText(english, "رمزگذاری‌شده", "Encrypted"), color = AtelierInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(13.dp)) {
                    AtelierEyebrow(atelierText(english, "SMART ROUTING", "SMART ROUTING"))
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, null, tint = AtelierBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(atelierText(english, "بهترین مسیر", "Best route"), color = AtelierInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierOrange)
                    .clickable(onClick = onServers).padding(horizontal = 15.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AtelierEyebrow(atelierText(english, "DESTINATION SELECTOR", "DESTINATION SELECTOR"), Color.White.copy(alpha = .75f))
                    Text(atelierText(english, "انتخاب سرور", "Choose your destination"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text(atelierText(english, "بررسی پینگ و مسیرهای موجود", "Inspect latency and available routes"), color = Color.White.copy(alpha = .82f), fontSize = 9.sp)
                }
                Icon(Icons.Default.ArrowOutward, null, tint = Color.White, modifier = Modifier.size(23.dp))
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite)
                    .clickable(onClick = onActivate).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(39.dp).background(AtelierInk), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Key, null, tint = AtelierLime, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AtelierEyebrow(atelierText(english, "MEMBERSHIP", "MEMBERSHIP"))
                    Text(atelierText(english, "مدیریت اشتراک و کلید", "Manage access and subscriptions"), color = AtelierInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Default.ChevronRight, null, tint = AtelierOrange)
            }
        }
    }
}

@Composable
private fun AtelierStat(value: String, label: String, tint: Color = AtelierOrange, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, color = tint, fontSize = 22.sp, fontWeight = FontWeight.Black)
        AtelierEyebrow(label)
    }
}

@Composable
internal fun LegacyAtelierServersScreen(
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
        Modifier.fillMaxSize().background(AtelierPaper),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            AtelierPageHeading(
                "02 / ROUTE DIRECTORY",
                atelierText(english, "جهانِ مسیرها", "Route directory"),
                atelierText(english, "وضعیت واقعی سرورها و انتخاب دقیق مسیر اتصال.", "Live node health and precise route selection."),
                english
            )
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierInk).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        AtelierEyebrow(atelierText(english, "NETWORK TELEMETRY", "NETWORK TELEMETRY"), AtelierLime)
                        Text(atelierText(english, "پایش شبکه", "Network health"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(3.dp)).background(AtelierOrange)
                            .clickable(enabled = !refreshing, onClick = onRefresh).padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (refreshing) CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(atelierText(english, "اسکن", "SCAN"), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().background(Color(0xFF343B3D)), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    AtelierStat(online.toString().padStart(2, '0'), atelierText(english, "پاسخ‌گو", "ONLINE"), AtelierLime, Modifier.weight(1f))
                    AtelierStat(pending.toString().padStart(2, '0'), atelierText(english, "در انتظار", "PENDING"), Color(0xFFFFB45C), Modifier.weight(1f))
                    AtelierStat(offline.toString().padStart(2, '0'), atelierText(english, "بی‌پاسخ", "OFFLINE"), Color(0xFFFF8175), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(atelierText(english, "سریع‌ترین مسیر", "FASTEST ROUTE"), color = Color(0xFFAEB6B0), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(fastest?.let { "${it.name}  ·  ${it.latencyMs} ms" } ?: "—", color = AtelierLime, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (lastSync != null) Text(atelierText(english, "آخرین بررسی · $lastSync", "Last scan · $lastSync"), color = Color(0xFF87918A), fontSize = 8.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (selected == "smart") AtelierOrange else AtelierWhite)
                    .clickable { onSelect("smart") }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(38.dp).background(if (selected == "smart") Color.White.copy(alpha = .16f) else AtelierInk), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AutoAwesome, null, tint = if (selected == "smart") Color.White else AtelierLime)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AtelierEyebrow(atelierText(english, "AUTOMATIC ROUTING", "AUTOMATIC ROUTING"), if (selected == "smart") Color.White.copy(alpha = .72f) else AtelierOrange)
                    Text(atelierText(english, "مسیر هوشمند", "Smart Connect"), color = if (selected == "smart") Color.White else AtelierInk, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text(atelierText(english, "انتخاب سریع‌ترین سرور تست‌شده", "Automatically choose the fastest tested node"), color = if (selected == "smart") Color.White.copy(alpha = .82f) else AtelierMuted, fontSize = 9.sp)
                }
                if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = Color.White)
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(atelierText(english, "جست‌وجوی نام، آدرس یا پروتکل…", "Search name, host or protocol…"), fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = AtelierOrange) },
                trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, null) } },
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AtelierOrange, unfocusedBorderColor = AtelierLine,
                    focusedTextColor = AtelierInk, unfocusedTextColor = AtelierInk,
                    focusedContainerColor = AtelierWhite, unfocusedContainerColor = AtelierWhite,
                    cursorColor = AtelierOrange
                )
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to atelierText(english, "همه", "ALL"), "online" to atelierText(english, "پاسخ‌گو", "ONLINE"), "favorites" to atelierText(english, "نشان‌شده", "SAVED")).forEach { (id, label) ->
                    val active = filter == id
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(if (active) AtelierInk else AtelierWhite)
                            .border(1.dp, if (active) AtelierInk else AtelierLine, RoundedCornerShape(3.dp))
                            .clickable { filter = id }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(label, color = if (active) Color.White else AtelierMuted, fontSize = 9.sp, fontWeight = FontWeight.Black) }
                }
            }
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") {
            item { Text(atelierText(english, "برای تست پینگ تازه، ابتدا VPN را قطع کن.", "Disconnect VPN before a fresh latency scan."), color = AtelierRed, fontSize = 9.sp) }
        }
        if (visible.isEmpty()) item {
            Text(atelierText(english, "مسیری مطابق جست‌وجو پیدا نشد.", "No routes match this search."), color = AtelierMuted, fontSize = 11.sp, modifier = Modifier.padding(18.dp))
        }
        items(visible, key = { it.tag }) { node ->
            val chosen = selected == node.tag
            val tint = when (node.online) { true -> Color(0xFF5B8D55); false -> AtelierRed; null -> Color(0xFFB08B4F) }
            val anim = rememberInfiniteTransition(label = "route-${node.tag}")
            val pulse by anim.animateFloat(.985f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "route-pulse")
            Row(
                Modifier.fillMaxWidth().graphicsLayer { scaleX = if (chosen) pulse else 1f; scaleY = if (chosen) pulse else 1f }
                    .clip(RoundedCornerShape(3.dp)).background(if (chosen) Color(0xFFE7E0D3) else AtelierWhite)
                    .border(1.dp, if (chosen) AtelierOrange else AtelierLine, RoundedCornerShape(3.dp))
                    .clickable { onSelect(node.tag) }.padding(start = 12.dp, end = 7.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(4.dp).height(42.dp).background(if (chosen) AtelierOrange else AtelierLine))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(node.name, color = AtelierInk, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${node.protocol.uppercase()}  /  ${node.host}:${node.port}", color = AtelierMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(node.latencyMs?.let { "$it ms" } ?: if (node.online == false) atelierText(english, "قطع", "OFFLINE") else atelierText(english, "نامشخص", "PENDING"), color = tint, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFavorite(node.tag) }, modifier = Modifier.size(28.dp)) {
                            Icon(if (node.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null, tint = if (node.tag in favorites) AtelierOrange else AtelierMuted, modifier = Modifier.size(16.dp))
                        }
                        if (chosen) Icon(Icons.Default.CheckCircle, null, tint = AtelierOrange, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun LegacyAtelierSubscriptionScreen(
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
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierPaper),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            AtelierPageHeading(
                "03 / ACCESS PASSES",
                atelierText(english, "هویت و دسترسی", "Access & identity"),
                atelierText(english, "کلیدهای اختصاصی و سرویس‌های فعال را مدیریت کن.", "Manage your activation keys and saved services."),
                english
            )
        }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierInk).padding(16.dp)) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..8) {
                        val x = w * (.62f + i * .04f)
                        drawLine(Color.White.copy(alpha = .05f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                    }
                    drawRect(AtelierOrange, Offset.Zero, androidx.compose.ui.geometry.Size(5.dp.toPx(), h))
                    val qrX = w - 80.dp.toPx()
                    val qrY = 22.dp.toPx()
                    for (row in 0..6) for (col in 0..6) {
                        if ((row * 3 + col * 5 + row * col) % 4 != 0) {
                            drawRect(Color.White.copy(alpha = .68f), Offset(qrX + col * 7.dp.toPx(), qrY + row * 7.dp.toPx()), androidx.compose.ui.geometry.Size(4.dp.toPx(), 4.dp.toPx()))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    AtelierEyebrow(atelierText(english, "YEKI / PRIVATE ACCESS PASS", "YEKI / PRIVATE ACCESS PASS"), AtelierLime)
                    Text(activation?.serviceName ?: atelierText(english, "هنوز اشتراکی فعال نیست", "No active service yet"), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (activation != null) atelierText(english, "ACCESS VERIFIED", "دسترسی تأیید شده") else atelierText(english, "AWAITING ACTIVATION", "در انتظار فعال‌سازی"), color = if (activation != null) AtelierLime else Color(0xFFFFB45C), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    AtelierRule(Modifier.padding(vertical = 4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AtelierEyebrow(atelierText(english, "PLAN SIZE", "PLAN SIZE"), Color(0xFF9EA7A2))
                            Text(activation?.let { it.trafficGb + " GB" } ?: "—", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AtelierEyebrow(atelierText(english, "SAVED SERVICES", "SAVED SERVICES"), Color(0xFF9EA7A2))
                            Text(subscriptions.size.toString().padStart(2, '0'), color = AtelierLime, fontSize = 21.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        if (usage != null) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        AtelierEyebrow(atelierText(english, "DATA BALANCE", "DATA BALANCE"), AtelierOrange)
                        Text("${atelierBytes(usage.remaining)} / ${atelierBytes(usage.total)}", color = AtelierInk, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                    val ratio = if (usage.total > 0L) (usage.used.toDouble() / usage.total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = AtelierOrange, trackColor = AtelierLine)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(atelierText(english, "مصرف‌شده: ${atelierBytes(usage.used)}", "Used: ${atelierBytes(usage.used)}"), color = AtelierMuted, fontSize = 9.sp)
                        Text(atelierText(english, "باقی‌مانده: ${atelierBytes(usage.remaining)}", "Left: ${atelierBytes(usage.remaining)}"), color = AtelierInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AtelierEyebrow(atelierText(english, "SAVED PROFILES", "SAVED PROFILES"), AtelierOrange)
                    Text(atelierText(english, "سرویس‌های من", "Your services"), color = AtelierInk, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
                Text(subscriptions.size.toString().padStart(2, '0'), color = AtelierMuted, fontSize = 23.sp, fontWeight = FontWeight.Black)
            }
        }
        if (subscriptions.isEmpty()) {
            item {
                Text(atelierText(english, "هنوز کلیدی اضافه نشده؛ کلید خریداری‌شده از ربات Yeki را وارد کن.", "No key added yet. Enter the key purchased from the Yeki bot."), color = AtelierMuted, fontSize = 10.sp, modifier = Modifier.fillMaxWidth().background(AtelierWhite).padding(14.dp))
            }
        }
        items(subscriptions, key = { it.id }) { sub ->
            val active = sub.id == selectedSubscriptionId
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (active) Color(0xFFE6E0D3) else AtelierWhite)
                    .border(1.dp, if (active) AtelierOrange else AtelierLine, RoundedCornerShape(4.dp))
                    .clickable { onSelectSubscription(sub.id) }.padding(start = 13.dp, end = 5.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(35.dp).background(if (active) AtelierOrange else AtelierInk), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Security, null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(sub.serviceName, color = AtelierInk, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${sub.trafficGb} GB  ·  ${if (active) atelierText(english, "فعال", "ACTIVE") else atelierText(english, "برای انتخاب لمس کن", "TAP TO SELECT")}", color = if (active) AtelierOrange else AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                if (active) Icon(Icons.Default.CheckCircle, null, tint = AtelierOrange, modifier = Modifier.size(17.dp))
                IconButton(onClick = { pendingRemoveId = sub.id }) { Icon(Icons.Default.DeleteOutline, null, tint = AtelierRed) }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        AtelierEyebrow(atelierText(english, "KEY AUTHENTICATION", "KEY AUTHENTICATION"), AtelierOrange)
                        Text(atelierText(english, "افزودن کلید جدید", "Add a new access key"), color = AtelierInk, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    Icon(Icons.Default.VpnKey, null, tint = AtelierOrange, modifier = Modifier.size(23.dp))
                }
                OutlinedTextField(
                    value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("YEKI-XXXX-XXXX", fontSize = 11.sp, color = AtelierMuted) },
                    leadingIcon = { Icon(Icons.Default.Key, null, tint = AtelierOrange) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AtelierOrange, unfocusedBorderColor = AtelierLine,
                        focusedTextColor = AtelierInk, unfocusedTextColor = AtelierInk,
                        focusedContainerColor = AtelierPaper, unfocusedContainerColor = AtelierPaper,
                        cursorColor = AtelierOrange
                    )
                )
                Box(
                    Modifier.fillMaxWidth().height(51.dp).clip(RoundedCornerShape(4.dp))
                        .background(if (activating) AtelierSteel else AtelierOrange)
                        .clickable(enabled = !activating, onClick = onActivate),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else Icon(Icons.Default.Verified, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(atelierText(english, "اعتبارسنجی و فعال‌سازی", "VERIFY & ACTIVATE"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                    }
                }
                if (activationError != null) Text(activationError, color = AtelierRed, fontSize = 10.sp)
                if (activation != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onClear) { Text(atelierText(english, "حذف اشتراک فعال", "REMOVE ACTIVE"), color = AtelierRed, fontSize = 9.sp) }
                        TextButton(onClick = { clipboard.setText(AnnotatedString(activation.subscriptionUrl)) }) {
                            Icon(Icons.Default.ContentCopy, null, tint = AtelierBlue, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(atelierText(english, "کپی لینک خصوصی", "COPY PRIVATE LINK"), color = AtelierBlue, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
    pendingRemoveId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingRemoveId = null },
            title = { Text(atelierText(english, "حذف این سرویس؟", "Remove this service?"), color = AtelierInk) },
            text = { Text(atelierText(english, "فقط پروفایل ذخیره‌شده و کش محلی همین سرویس حذف می‌شود.", "Only this saved profile and its local cache will be removed."), color = AtelierMuted) },
            confirmButton = { TextButton(onClick = { pendingRemoveId = null; onRemoveSubscription(id) }) { Text(atelierText(english, "حذف", "REMOVE"), color = AtelierRed, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { pendingRemoveId = null }) { Text(atelierText(english, "انصراف", "CANCEL"), color = AtelierBlue) } },
            containerColor = AtelierWhite
        )
    }
}

private fun atelierBytes(value: Long): String {
    if (value <= 0L) return "0 MB"
    val gb = value / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) String.format(java.util.Locale.US, "%.2f GB", gb)
    else String.format(java.util.Locale.US, "%.0f MB", value / (1024.0 * 1024.0))
}

@Composable
internal fun LegacyAtelierSettingsScreen(
    english: Boolean,
    selectedTheme: String,
    onLanguage: () -> Unit,
    onTheme: (String) -> Unit
) {
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize().background(AtelierPaper),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            AtelierPageHeading(
                "04 / SYSTEM PREFERENCES",
                atelierText(english, "کنترل و تنظیمات", "System preferences"),
                atelierText(english, "رفتار و ظاهر YekiVPN را مطابق سلیقه‌ات تنظیم کن.", "Tune the behavior and appearance of YekiVPN."),
                english
            )
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierInk).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(47.dp).background(AtelierOrange), contentAlignment = Alignment.Center) {
                    Text("Y", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("YEKI VPN", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                    Text(atelierText(english, "شبکه خصوصی · موتور Xray", "PRIVATE NETWORK · XRAY ENGINE"), color = Color(0xFFB6BEBA), fontSize = 8.sp, letterSpacing = .7.sp)
                    Text("ANDROID  /  0.9.6", color = AtelierLime, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
                Icon(Icons.Default.VerifiedUser, null, tint = AtelierLime, modifier = Modifier.size(22.dp))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AtelierEyebrow(atelierText(english, "INTERFACE", "INTERFACE"), AtelierOrange)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(atelierText(english, "زبان برنامه", "Interface language"), color = AtelierInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(if (english) "English" else "فارسی", color = AtelierMuted, fontSize = 9.sp)
                    }
                    Box(Modifier.clip(RoundedCornerShape(3.dp)).background(AtelierInk).clickable(onClick = onLanguage).padding(horizontal = 15.dp, vertical = 10.dp)) {
                        Text(atelierText(english, "تغییر به فارسی", "SWITCH TO ENGLISH"), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
                AtelierRule()
                Text(atelierText(english, "فضای ظاهری", "Appearance"), color = AtelierInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("yeki" to atelierText(english, "اصلی", "Original"), "midnight" to atelierText(english, "شب", "Midnight"), "forest" to atelierText(english, "جنگل", "Forest"), "light" to atelierText(english, "روشن", "Light")).forEach { (id, label) ->
                        val active = selectedTheme == id
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(if (active) AtelierOrange else AtelierPaper)
                                .border(1.dp, if (active) AtelierOrange else AtelierLine, RoundedCornerShape(3.dp))
                                .clickable { onTheme(id) }.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(Modifier.size(15.dp).clip(CircleShape).background(when (id) { "midnight" -> Color(0xFF22282B); "forest" -> Color(0xFF637E58); "light" -> Color(0xFFF4F0E7); else -> AtelierOrange }).border(1.dp, if (id == "light") AtelierLine else Color.Transparent, CircleShape))
                            Text(label, color = if (active) Color.White else AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(14.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                AtelierEyebrow(atelierText(english, "HELP & SUPPORT", "HELP & SUPPORT"), AtelierOrange)
                AtelierSettingRow(Icons.Default.SupportAgent, atelierText(english, "پشتیبانی", "Support channel"), "@AJIBMASTM") {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/AJIBMASTM")))
                }
                AtelierRule()
                AtelierSettingRow(Icons.Default.MenuBook, atelierText(english, "راهنمای اتصال", "Connection guide"), atelierText(english, "کلید · سرورها · اتصال هوشمند", "Keys · nodes · Smart Connect")) { showGuide = true }
                AtelierRule()
                AtelierSettingRow(Icons.Default.Info, atelierText(english, "درباره YekiVPN", "About YekiVPN"), "YEKI / PRIVATE BY DESIGN") { showAbout = true }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(AtelierWhite).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                AtelierEyebrow(atelierText(english, "APPLICATION UPDATES", "APPLICATION UPDATES"), AtelierOrange)
                Text(atelierText(english, "به‌روزرسانی برنامه", "Application updates"), color = AtelierInk, fontSize = 15.sp, fontWeight = FontWeight.Black)
                // Keep the existing update checker, downloader and Android installer unchanged.
                AppUpdateCard(english)
            }
        }
        item {
            Text("YEKI  /  BUILT FOR YOUR CONNECTION", color = AtelierMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.Center)
        }
    }
    if (showGuide) AlertDialog(
        onDismissRequest = { showGuide = false },
        title = { Text(atelierText(english, "راهنمای اتصال", "Connection guide"), color = AtelierInk) },
        text = { Text(atelierText(english, "۱. کلید را در بخش اشتراک وارد کن.\n۲. سرویس موردنظرت را انتخاب کن.\n۳. در بخش سرورها، اتصال هوشمند یا یک سرور را انتخاب کن.\n۴. به خانه برگرد و اتصال را بزن.\n\nبرای تست پینگ تازه، VPN را موقتاً قطع کن.", "1. Add your key in Subscription.\n2. Select the service you want to use.\n3. Choose Smart Connect or a node in Servers.\n4. Return Home and connect.\n\nDisconnect VPN before a fresh latency scan."), color = AtelierMuted) },
        confirmButton = { TextButton(onClick = { showGuide = false }) { Text("OK", color = AtelierOrange) } },
        containerColor = AtelierWhite
    )
    if (showAbout) AlertDialog(
        onDismissRequest = { showAbout = false },
        title = { Text("YEKI VPN", color = AtelierInk) },
        text = { Text(atelierText(english, "YekiVPN اتصال خصوصی را با موتور Xray فراهم می‌کند و مدیریت اشتراک‌ها از طریق ربات تلگرام انجام می‌شود.", "YekiVPN provides private connectivity powered by the Xray engine, with subscription management through the Yeki Telegram bot."), color = AtelierMuted) },
        confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK", color = AtelierOrange) } },
        containerColor = AtelierWhite
    )
}

@Composable
private fun AtelierSettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AtelierOrange, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = AtelierInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = AtelierMuted, fontSize = 8.sp)
        }
        Icon(Icons.Default.ArrowForward, null, tint = AtelierMuted, modifier = Modifier.size(15.dp))
    }
}

@Composable
internal fun LegacyAtelierBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(AtelierInk).padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf(
            Triple(Tab.HOME, Icons.Default.Home, atelierText(english, "خانه", "HOME")),
            Triple(Tab.SERVERS, Icons.Default.Public, atelierText(english, "سرورها", "ROUTES")),
            Triple(Tab.SUBSCRIPTION, Icons.Default.Key, atelierText(english, "اشتراک", "ACCESS")),
            Triple(Tab.SETTINGS, Icons.Default.Settings, atelierText(english, "تنظیمات", "SYSTEM"))
        ).forEach { (destination, icon, label) ->
            val active = current == destination
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(if (active) Color(0xFF343C3E) else Color.Transparent)
                    .clickable { onSelect(destination) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.width(22.dp).height(3.dp).background(if (active) AtelierOrange else Color.Transparent))
                Icon(icon, null, tint = if (active) Color.White else Color(0xFF8C9691), modifier = Modifier.size(18.dp))
                Text(label, color = if (active) Color.White else Color(0xFF8C9691), fontSize = 8.sp, fontWeight = if (active) FontWeight.Black else FontWeight.Medium, letterSpacing = .4.sp)
            }
        }
    }
}

@Composable
internal fun LegacyAtelierStartupScreen(english: Boolean, ready: Boolean) {
    val motion = rememberInfiniteTransition(label = "atelier-boot")
    val spin by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart), label = "boot-spin")
    val pulse by motion.animateFloat(.96f, 1.035f, infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "boot-pulse")
    val shimmer by motion.animateFloat(.1f, .9f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "boot-shimmer")
    val progress by animateFloatAsState(if (ready) 1f else .82f, tween(650, easing = FastOutSlowInEasing), label = "boot-progress")
    Box(Modifier.fillMaxSize().background(AtelierInk)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // A restrained architectural grid, not a starfield or orbital scene.
            for (i in 0..8) {
                val y = h * (i / 8f)
                drawLine(Color.White.copy(alpha = .035f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
            }
            drawRect(AtelierOrange.copy(alpha = .08f), Offset(w*.72f, 0f), androidx.compose.ui.geometry.Size(w*.28f,h))
            val c = Offset(w*.5f,h*.43f)
            val s = size.minDimension*.19f
            rotate(spin, c) {
                drawLine(AtelierOrange.copy(alpha=.9f), Offset(c.x-s*1.35f,c.y), Offset(c.x+s*1.35f,c.y), 2.dp.toPx())
                drawLine(AtelierLime.copy(alpha=.7f), Offset(c.x,c.y-s*1.35f), Offset(c.x,c.y+s*1.35f), 2.dp.toPx())
                drawCircle(Color.White.copy(alpha=.08f), s*1.28f, c, style=Stroke(1.dp.toPx()))
            }
            drawCircle(AtelierOrange.copy(alpha=.10f), s*1.08f*pulse, c)
            // Layered extruded Y mark.
            val path = Path().apply {
                moveTo(c.x-s*.72f,c.y-s*.60f); lineTo(c.x-s*.34f,c.y-s*.60f)
                lineTo(c.x,c.y-s*.13f); lineTo(c.x+s*.34f,c.y-s*.60f)
                lineTo(c.x+s*.72f,c.y-s*.60f); lineTo(c.x+s*.20f,c.y+s*.08f)
                lineTo(c.x+s*.20f,c.y+s*.68f); lineTo(c.x-s*.20f,c.y+s*.68f)
                lineTo(c.x-s*.20f,c.y+s*.08f); close()
            }
            for (layer in 7 downTo 1) {
                val off = layer * 1.7.dp.toPx()
                drawPath(path, Color(0xFF0C1011).copy(alpha=.85f), style=Stroke(width=12.dp.toPx(), cap=StrokeCap.Square, join=StrokeJoin.Bevel))
                drawPath(path, Color(0xFF30383A).copy(alpha=.8f), style=Stroke(width=9.dp.toPx(), cap=StrokeCap.Square, join=StrokeJoin.Bevel))
            }
            drawPath(path, Brush.linearGradient(listOf(Color.White, AtelierOrange, Color(0xFFFF9A69)), Offset(c.x-s,c.y-s), Offset(c.x+s,c.y+s)),
                style=Stroke(width=12.dp.toPx(), cap=StrokeCap.Square, join=StrokeJoin.Bevel))
            drawCircle(Color.White.copy(alpha=.7f*shimmer), 3.dp.toPx(), Offset(c.x+s*.75f,c.y-s*.52f))
        }
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 25.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("YEKI", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 3.8.sp)
                Spacer(Modifier.weight(1f))
                Text("EST. / 01", color = AtelierLime, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AtelierEyebrow(atelierText(english, "PRIVATE NETWORK / ENGINEERING", "PRIVATE NETWORK / ENGINEERING"), AtelierLime)
                Text(atelierText(english, "اتصال، با امضای تو.", "Connection.\nBy design."), color = Color.White, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-.5).sp)
                Text(atelierText(english, "راه‌اندازی امن و آماده‌سازی مسیرهای خصوصی", "Preparing your private routes and secure engine"), color = Color(0xFFAEB7B2), fontSize = 10.sp)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(atelierText(english, "راه‌اندازی هسته", "INITIALIZING ENGINE"), color = Color(0xFF9BA6A0), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(if (ready) "100%" else "82%", color = AtelierLime, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
                Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF3A4243))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Brush.horizontalGradient(listOf(AtelierOrange, Color(0xFFFFA06E), AtelierLime))))
                }
                Text(if (ready) atelierText(english, "آماده", "READY") else atelierText(english, "در حال بررسی سرویس و شبکه…", "VERIFYING SERVICE & NETWORK…"), color = Color(0xFFB7C0BB), fontSize = 9.sp)
            }
        }
    }
}
