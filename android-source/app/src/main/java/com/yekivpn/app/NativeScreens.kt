package com.yekivpn.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Yeki Signal: an expressive, native Android interface rather than a web dashboard.
private val NBg = Color(0xFF0B0E12)
private val NPanel = Color(0xFF171C22)
private val NPanel2 = Color(0xFF222A32)
private val NLine = Color(0xFF303943)
private val NText = Color(0xFFF3F5F2)
private val NMuted = Color(0xFF89939D)
private val NAccent = Color(0xFFC7F36B)
private val NBlue = Color(0xFF7BC8FF)
private val NOrange = Color(0xFFFF9D68)
private val NRed = Color(0xFFFF6E72)

private fun nLabel(en: Boolean, fa: String, us: String) = if (en) us else fa
private fun nFlag(value: String): String {
    val n = value.lowercase(java.util.Locale.ROOT)
    return when {
        "turkey" in n || "turkiye" in n || "ترکیه" in n -> "🇹🇷"
        "usa" in n || "united states" in n || "america" in n || "آمریکا" in n -> "🇺🇸"
        "germany" in n || "آلمان" in n -> "🇩🇪"
        "netherlands" in n || "هلند" in n -> "🇳🇱"
        "france" in n || "فرانسه" in n -> "🇫🇷"
        "uk" in n || "britain" in n || "انگلیس" in n -> "🇬🇧"
        "canada" in n || "کانادا" in n -> "🇨🇦"
        "poland" in n || "لهستان" in n -> "🇵🇱"
        "sweden" in n || "سوئد" in n -> "🇸🇪"
        "finland" in n || "فنلاند" in n -> "🇫🇮"
        "uae" in n || "emirates" in n || "امارات" in n -> "🇦🇪"
        "japan" in n || "ژاپن" in n -> "🇯🇵"
        "singapore" in n || "سنگاپور" in n -> "🇸🇬"
        else -> "🌐"
    }
}

@Composable private fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
}
@Composable private fun ScreenTitle(title: String, detail: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = NText, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.1).sp)
        if (detail != null) Text(detail, color = NMuted, fontSize = 11.sp)
    }
}

@Composable
internal fun AtelierHeader(english: Boolean) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(start = 21.dp, end = 18.dp, top = 12.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(NAccent), contentAlignment = Alignment.Center) {
            Text("Y", color = NBg, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
        }
        Spacer(Modifier.width(10.dp))
        Column { Text("YEKI", color = NText, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
            Text("PRIVATE NETWORK", color = NMuted, fontSize = 7.sp, letterSpacing = 1.5.sp) }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(34.dp).clip(CircleShape).background(NPanel), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Shield, null, tint = NAccent, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun SignalCore(connected: Boolean, connecting: Boolean, failed: Boolean, onClick: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "signal-orbit")
    val breathe by infinite.animateFloat(.97f, 1.025f, infiniteRepeatable(tween(1350), RepeatMode.Reverse), label = "breathe")
    val tint = when { connected -> NAccent; connecting -> NOrange; failed -> NRed; else -> NAccent }
    Box(Modifier.size(246.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f); val r = size.minDimension * .43f
            drawCircle(NLine.copy(alpha = .72f), r, c, style = Stroke(1.dp.toPx()))
            drawCircle(NLine.copy(alpha = .45f), r * .77f, c, style = Stroke(1.dp.toPx()))
            drawCircle(NAccent.copy(alpha = .10f), r * .58f, c)
            drawArc(tint.copy(alpha = .92f), -90f, 105f, false, Offset(c.x-r, c.y-r),
                androidx.compose.ui.geometry.Size(r*2, r*2), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawArc(NBlue.copy(alpha = .7f), 105f, 42f, false, Offset(c.x-r*.77f, c.y-r*.77f),
                androidx.compose.ui.geometry.Size(r*1.54f, r*1.54f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(tint, 3.dp.toPx(), Offset(c.x, c.y-r))
            drawCircle(NBlue, 2.dp.toPx(), Offset(c.x+r*.77f, c.y))
        }
        Box(Modifier.size(154.dp).graphicsLayer { scaleX = breathe; scaleY = breathe }
            .shadow(24.dp, CircleShape).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF35452B), Color(0xFF1C2720), NPanel)))
            .border(1.dp, tint.copy(alpha = .75f), CircleShape)
            .clickable(enabled = !connecting, onClick = onClick), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().padding(10.dp).border(1.dp, Color.White.copy(alpha = .08f), CircleShape))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Default.PowerSettingsNew, null, tint = tint, modifier = Modifier.size(45.dp))
                Text(when { connected -> "ON"; connecting -> "WAIT"; failed -> "RETRY"; else -> "START" },
                    color = tint, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
        }
    }
}

@Composable
internal fun AtelierHomeScreen(english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit,
    servers: List<ServerEntry> = emptyList(), onSelectServer: (String) -> Unit = {}) {
    val connected = connectionStatus == "connected"; val connecting = connectionStatus == "connecting"; val failed = connectionStatus == "error"
    val status = when { connected -> nLabel(english, "اتصال امن برقرار است", "Secure connection active")
        connecting -> nLabel(english, "در حال ساخت تونل امن", "Building secure tunnel")
        failed -> nLabel(english, "اتصال قطع شد", "Connection interrupted")
        else -> nLabel(english, "آماده‌ای؟", "Ready when you are") }
    LazyColumn(Modifier.fillMaxSize().background(NBg), contentPadding = PaddingValues(start = 21.dp, end = 21.dp, top = 12.dp, bottom = 20.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Eyebrow(nLabel(english, "اتصال خصوصی / ۰۱", "PRIVATE LINK / 01"))
                    Spacer(Modifier.height(8.dp))
                    Text(status, color = NText, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-.8).sp)
                }
                Box(Modifier.padding(top = 2.dp).clip(CircleShape).background(if (connected) NAccent.copy(.13f) else NPanel).padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (connected) NAccent else NMuted))
                        Spacer(Modifier.width(5.dp))
                        Text(if (connected) "LIVE" else "STANDBY", color = if (connected) NAccent else NMuted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                }
            }
        }
        item { Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) { SignalCore(connected, connecting, failed, onConnect) } }
        item { Box(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 17.dp), contentAlignment = Alignment.Center) {
            Text(nLabel(english, "برای اتصال، مرکز سیگنال را لمس کن", "Touch the signal to connect"), color = NMuted, fontSize = 10.sp)
        } }
        item {
            Box(Modifier.fillMaxWidth().height(1.dp).background(NLine))
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Eyebrow(nLabel(english, "مقصد فعلی", "YOUR DESTINATION"))
                    Text(server ?: nLabel(english, "انتخاب خودکار", "Auto select"), color = NText, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.clip(RoundedCornerShape(50)).background(NAccent).clickable(onClick = onServers).padding(horizontal = 15.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(nLabel(english, "تغییر", "CHANGE"), color = NBg, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Icon(Icons.Default.ArrowOutward, null, tint = NBg, modifier = Modifier.padding(start = 5.dp).size(13.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(NLine))
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Eyebrow(nLabel(english, "نقاط دسترسی", "ACCESS POINTS"))
                Spacer(Modifier.weight(1f))
                Text("$serverCount " + nLabel(english, "مقصد", "NODES"), color = NAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (servers.isEmpty()) item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NPanel).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Public, null, tint = NAccent); Spacer(Modifier.width(10.dp))
                Text(nLabel(english, "فهرست مقصدها هنوز آماده نیست.", "Your locations are not ready yet."), color = NMuted, fontSize = 10.sp)
            }
        } else items(servers.take(3), key = { "home-" + it.tag }) { item ->
            Row(Modifier.fillMaxWidth().clickable { onSelectServer(item.tag) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(nFlag(item.name + " " + item.tag), fontSize = 23.sp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.name, color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(item.protocol, color = NMuted, fontSize = 8.sp, letterSpacing = 1.sp)
                }
                Text(item.latencyMs?.let { "$it ms" } ?: "—", color = if (item.online == true) NAccent else NMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (server == item.name) Icon(Icons.Default.Check, null, tint = NAccent, modifier = Modifier.padding(start = 8.dp).size(16.dp))
            }
            HorizontalDivider(color = NLine, thickness = .7.dp)
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 15.dp).clickable(onClick = onActivate), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Key, null, tint = NBlue, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(9.dp))
                Text(nLabel(english, "مدیریت اشتراک و کلید", "Manage subscription & key"), color = NText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = NMuted)
            }
        }
    }
}

@Composable
internal fun AtelierServersScreen(english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?,
    vpnStatus: String, favorites: Set<String>, onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit,
    onSelect: (String) -> Unit, syncError: String? = null) {
    var search by remember { mutableStateOf("") }; var onlyFavorites by remember { mutableStateOf(false) }
    val filtered = remember(servers, search, favorites, onlyFavorites) {
        servers.filter { item -> (search.isBlank() || item.name.contains(search, true) || item.tag.contains(search, true) ||
            item.protocol.contains(search, true) || item.host.contains(search, true)) && (!onlyFavorites || item.tag in favorites) }
    }
    Column(Modifier.fillMaxSize().background(NBg)) {
        Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 14.dp, top = 15.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Eyebrow(nLabel(english, "شبکهٔ جهانی / ۰۲", "GLOBAL NETWORK / 02"))
                ScreenTitle(nLabel(english, "مقصدها", "Locations"), lastSync?.let { nLabel(english, "همگام‌سازی $it", "Synced $it") } ?: nLabel(english, "یک مسیر انتخاب کن", "Choose your route"))
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(19.dp), color = NAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, null, tint = NAccent)
            }
        }
        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 3.dp),
            placeholder = { Text(nLabel(english, "جست‌وجوی کشور یا سرور", "Find a country or server"), color = NMuted, fontSize = 11.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = NMuted) },
            trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null, tint = NMuted) } },
            singleLine = true, shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NText, unfocusedTextColor = NText, cursorColor = NAccent,
                focusedBorderColor = NAccent, unfocusedBorderColor = NLine, focusedContainerColor = NPanel, unfocusedContainerColor = NPanel))
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${filtered.size} " + nLabel(english, "از ${servers.size} مقصد", "OF ${servers.size} LOCATIONS"), color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onlyFavorites = !onlyFavorites }, contentPadding = PaddingValues(horizontal = 5.dp)) {
                Icon(if (onlyFavorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = NAccent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp)); Text(nLabel(english, "علاقه‌مندی‌ها", "FAVORITES"), color = if (onlyFavorites) NAccent else NMuted, fontSize = 8.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(13.dp))
            .background(if (selected == "smart") Color(0xFF26351C) else NPanel)
            .border(1.dp, if (selected == "smart") NAccent.copy(.6f) else NLine, RoundedCornerShape(13.dp))
            .clickable { onSelect("smart") }.padding(horizontal = 13.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.dp).clip(RoundedCornerShape(11.dp)).background(NAccent), contentAlignment = Alignment.Center) { Icon(Icons.Default.Bolt, null, tint = NBg) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "مسیر هوشمند", "Smart route"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nLabel(english, "سریع‌ترین مقصد در دسترس", "Fastest available destination"), color = NMuted, fontSize = 9.sp)
            }
            if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = NAccent) else Icon(Icons.Default.ChevronRight, null, tint = NMuted)
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") Text(nLabel(english, "برای سنجش تأخیر تازه، ابتدا VPN را قطع کن.", "Disconnect VPN to measure fresh latency."),
            color = NOrange, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
        if (syncError != null) Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(13.dp)).background(Color(0xFF321E22)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(nLabel(english, "همگام‌سازی کامل نشد", "Sync could not finish"), color = NRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(syncError, color = NText, fontSize = 9.sp)
            TextButton(onClick = onRefresh, enabled = !refreshing) { Text(nLabel(english, "تلاش دوباره", "Try again"), color = NAccent) }
        }
        if (servers.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (refreshing) CircularProgressIndicator(color = NAccent, strokeWidth = 2.dp) else Icon(Icons.Default.SatelliteAlt, null, tint = NMuted, modifier = Modifier.size(38.dp))
                Text(if (refreshing) nLabel(english, "در حال دریافت مقصدها…", "Finding your locations…") else nLabel(english, "هنوز مقصدی دریافت نشده", "No locations have arrived"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (!refreshing) Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) { Text(nLabel(english, "همگام‌سازی", "Sync now"), fontWeight = FontWeight.Bold) }
            }
        } else if (filtered.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(nLabel(english, "نتیجه‌ای پیدا نشد", "No matching locations"), color = NMuted, fontSize = 11.sp)
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 18.dp)) {
            items(filtered, key = { it.tag }) { item ->
                val chosen = selected == item.tag
                Row(Modifier.fillMaxWidth().clickable { onSelect(item.tag) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(45.dp).clip(RoundedCornerShape(14.dp)).background(NPanel2), contentAlignment = Alignment.Center) { Text(nFlag(item.name + " " + item.tag), fontSize = 23.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.name, color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.protocol.uppercase(), color = NMuted, fontSize = 8.sp, letterSpacing = 1.2.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.latencyMs?.let { "$it ms" } ?: "—", color = when (item.online) { true -> NAccent; false -> NRed; null -> NMuted }, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(when (item.online) { true -> "ONLINE"; false -> "OFFLINE"; null -> "UNKNOWN" }, color = NMuted, fontSize = 7.sp, letterSpacing = .8.sp)
                    }
                    IconButton(onClick = { onToggleFavorite(item.tag) }, modifier = Modifier.size(36.dp)) {
                        Icon(if (item.tag in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (item.tag in favorites) NAccent else NMuted, modifier = Modifier.size(16.dp))
                    }
                    if (chosen) Icon(Icons.Default.CheckCircle, null, tint = NAccent, modifier = Modifier.size(17.dp))
                }
                HorizontalDivider(color = NLine.copy(alpha = .75f), thickness = .7.dp)
            }
        }
    }
}

@Composable
internal fun AtelierSubscriptionScreen(english: Boolean, key: String, activation: ActivationResult?, subscriptions: List<ActivationResult>,
    selectedSubscriptionId: String?, onSelectSubscription: (String) -> Unit, onRemoveSubscription: (String) -> Unit,
    usage: SubscriptionUsage?, activating: Boolean, activationError: String?, onKey: (String) -> Unit, onActivate: () -> Unit, onClear: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().background(NBg), contentPadding = PaddingValues(start = 21.dp, end = 21.dp, top = 16.dp, bottom = 25.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Eyebrow(nLabel(english, "حساب کاربری / ۰۳", "YOUR ACCOUNT / 03"))
            ScreenTitle(nLabel(english, "دسترسی تو", "Your access"), nLabel(english, "کلیدت را وارد کن یا اشتراک را مدیریت کن.", "Activate a key or manage your subscription.")) }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(NPanel).border(1.dp, NLine, RoundedCornerShape(19.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(NAccent), contentAlignment = Alignment.Center) { Icon(Icons.Default.Key, null, tint = NBg, modifier = Modifier.size(18.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text(nLabel(english, "فعال‌سازی دستگاه", "ACTIVATE DEVICE"), color = NText, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                        Text(nLabel(english, "کلید اختصاصی Yeki", "Your personal Yeki key"), color = NMuted, fontSize = 9.sp) }
                }
                OutlinedTextField(value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = NMuted, fontSize = 11.sp) },
                    label = { Text(nLabel(english, "کلید فعال‌سازی", "Activation key")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters), shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NText, unfocusedTextColor = NText, focusedBorderColor = NAccent,
                        unfocusedBorderColor = NLine, focusedLabelColor = NAccent, unfocusedLabelColor = NMuted, cursorColor = NAccent))
                if (activationError != null) Text(activationError, color = NRed, fontSize = 10.sp)
                Button(onClick = onActivate, enabled = !activating && key.isNotBlank(), modifier = Modifier.fillMaxWidth().height(49.dp),
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) {
                    if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = NBg, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.LockOpen, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(8.dp)); Text(nLabel(english, "فعال‌سازی امن", "ACTIVATE SECURELY"), fontWeight = FontWeight.Black) }
                }
            }
        }
        item { Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(nLabel(english, "اشتراک‌های ذخیره‌شده", "SAVED SUBSCRIPTIONS")); Spacer(Modifier.weight(1f))
            Text(subscriptions.size.toString().padStart(2, '0'), color = NAccent, fontSize = 12.sp, fontWeight = FontWeight.Black)
        } }
        if (subscriptions.isEmpty()) item { Text(nLabel(english, "هنوز اشتراکی به این دستگاه اضافه نشده.", "No subscription has been added to this device."), color = NMuted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp)) }
        else items(subscriptions, key = { it.id }) { item ->
            val chosen = selectedSubscriptionId == item.id
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (chosen) Color(0xFF222D1C) else NPanel)
                .border(1.dp, if (chosen) NAccent.copy(.55f) else NLine, RoundedCornerShape(15.dp))
                .clickable { if (!chosen) onSelectSubscription(item.id) }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, null, tint = if (chosen) NAccent else NBlue); Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.serviceName, color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(item.trafficGb + " GB", color = NMuted, fontSize = 9.sp)
                    }
                    if (chosen) Icon(Icons.Default.CheckCircle, null, tint = NAccent)
                    IconButton(onClick = { onRemoveSubscription(item.id) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.DeleteOutline, null, tint = NMuted, modifier = Modifier.size(17.dp)) }
                }
                if (chosen && usage != null) {
                    val fraction = (usage.used.toFloat() / usage.total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = NAccent, trackColor = NLine)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(String.format("%.1f GB", usage.remaining / 1073741824.0) + " " + nLabel(english, "باقی‌مانده", "remaining"), color = NAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f)); Text(String.format("%.0f%%", fraction * 100f) + " " + nLabel(english, "مصرف‌شده", "used"), color = NMuted, fontSize = 9.sp)
                    }
                }
            }
        }
        if (activation != null) item { TextButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text(nLabel(english, "حذف اشتراک انتخاب‌شده از این دستگاه", "REMOVE SELECTED SUBSCRIPTION"), color = NRed, fontSize = 9.sp) } }
    }
}

@Composable
internal fun AtelierSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(NBg).verticalScroll(rememberScrollState()).padding(horizontal = 21.dp, vertical = 17.dp)) {
        Eyebrow(nLabel(english, "کنترل برنامه / ۰۴", "APP CONTROL / 04"))
        ScreenTitle(nLabel(english, "تنظیمات", "Settings"), nLabel(english, "تجربهٔ Yeki را مطابق سلیقه‌ات تنظیم کن.", "Tune your Yeki experience."))
        Spacer(Modifier.height(25.dp)); Eyebrow(nLabel(english, "ترجیحات", "PREFERENCES")); Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(NPanel).clickable(onClick = onLanguage).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Language, null, tint = NBlue); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "زبان برنامه", "App language"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(if (english) "English" else "فارسی", color = NMuted, fontSize = 9.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = NMuted)
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(NPanel).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LightMode, null, tint = NAccent); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "حالت روشن", "Light appearance"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nLabel(english, "تغییر ظاهر برنامه", "Change app appearance"), color = NMuted, fontSize = 9.sp)
            }
            Switch(checked = selectedTheme == "light", onCheckedChange = { onTheme(if (it) "light" else "yeki") })
        }
        Spacer(Modifier.height(25.dp)); Eyebrow(nLabel(english, "پشتیبانی", "SUPPORT")); Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(NPanel).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SupportAgent, null, tint = NBlue); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "پشتیبانی Yeki", "Yeki support"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("@AJIBMASTM", color = NMuted, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(23.dp)); AppUpdateCard(english); Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("YEKI", color = NAccent, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.width(6.dp)); Text("SIGNAL / ANDROID", color = NMuted, fontSize = 8.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
internal fun AtelierBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(start = 13.dp, end = 13.dp, top = 7.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        val entries = listOf(Triple(Tab.HOME, Icons.Default.Radar, nLabel(english, "خانه", "Home")),
            Triple(Tab.SERVERS, Icons.Default.Explore, nLabel(english, "مقصدها", "Explore")),
            Triple(Tab.SUBSCRIPTION, Icons.Default.Key, nLabel(english, "دسترسی", "Access")),
            Triple(Tab.SETTINGS, Icons.Default.Tune, nLabel(english, "تنظیمات", "Settings")))
        entries.forEach { (tab, icon, label) ->
            val active = current == tab
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (active) NAccent else Color.Transparent)
                .clickable { onSelect(tab) }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, null, tint = if (active) NBg else NMuted, modifier = Modifier.size(19.dp))
                Text(label, color = if (active) NBg else NMuted, fontSize = 8.sp, fontWeight = if (active) FontWeight.Black else FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    Box(Modifier.fillMaxSize().background(NBg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Box(Modifier.size(102.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(NLine, style = Stroke(1.dp.toPx()))
                    drawArc(NAccent, -90f, 250f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Box(Modifier.size(66.dp).clip(RoundedCornerShape(20.dp)).background(NAccent), contentAlignment = Alignment.Center) {
                    Text("Y", color = NBg, fontSize = 45.sp, fontWeight = FontWeight.Black)
                }
            }
            Text("YEKI", color = NText, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            Text(nLabel(english, "شبکهٔ خصوصی تو", "YOUR PRIVATE NETWORK"), color = NMuted, fontSize = 9.sp, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.width(45.dp).height(2.dp).clip(CircleShape).background(NPanel2)) {
                Box(Modifier.fillMaxWidth(if (ready) 1f else .65f).fillMaxHeight().background(NAccent))
            }
        }
    }
}
