package com.yekivpn.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NBg = Color(0xFF101A2A)
private val NPanel = Color(0xFF1B293B)
private val NPanelRaised = Color(0xFF243448)
private val NLine = Color(0xFF34465A)
private val NText = Color(0xFFF4F7FA)
private val NMuted = Color(0xFFAAB7C7)
private val NAccent = Color(0xFF62E88C)
private val NBlue = Color(0xFF77C7FF)
private val NOrange = Color(0xFFFFC46B)
private val NRed = Color(0xFFFF777D)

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

@Composable
private fun NTitle(text: String, sub: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, color = NText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.5).sp)
        if (sub != null) Text(sub, color = NMuted, fontSize = 11.sp)
    }
}

@Composable
internal fun AtelierHeader(english: Boolean) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(37.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(NAccent, Color(0xFF39B96B)))), contentAlignment = Alignment.Center) {
            Text("Y", color = Color(0xFF10251A), fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("YEKI", color = NText, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(nLabel(english, "VPN خصوصی", "PRIVATE VPN"), color = NMuted, fontSize = 8.sp, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("YEKI VPN", color = NMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}
@Composable
internal fun AtelierHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit,
    servers: List<ServerEntry> = emptyList(), onSelectServer: (String) -> Unit = {}
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = if (connected) NAccent else if (connecting) NOrange else if (failed) NRed else NAccent
    val pulse by rememberInfiniteTransition(label = "yeki-power").animateFloat(.97f, 1.035f,
        infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "power-pulse")
    LazyColumn(Modifier.fillMaxSize().background(NBg), contentPadding = PaddingValues(horizontal = 17.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(nLabel(english, "وضعیت اتصال", "CONNECTION STATUS"), color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Text(when { connected -> nLabel(english, "اتصال امن برقرار است", "You are protected"); connecting -> nLabel(english, "در حال اتصال…", "Connecting…"); failed -> nLabel(english, "اتصال ناموفق بود", "Connection failed"); else -> nLabel(english, "آمادهٔ اتصال", "Ready to connect") },
                        color = NText, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text(nLabel(english, "برای شروع، دکمهٔ روشن را لمس کن.", "Tap the power button to connect."), color = NMuted, fontSize = 10.sp)
                }
                Box(Modifier.size(104.dp).graphicsLayer { scaleX = if (connected || connecting) pulse else 1f; scaleY = if (connected || connecting) pulse else 1f }
                    .shadow(10.dp, CircleShape).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF2D4B40), NPanel, Color(0xFF162438))))
                    .border(2.dp, accent.copy(alpha = .85f), CircleShape).clickable(enabled = !connecting, onClick = onConnect),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().padding(8.dp).border(1.dp, accent.copy(alpha = .22f), CircleShape))
                    Icon(Icons.Default.PowerSettingsNew, null, tint = accent, modifier = Modifier.size(47.dp))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(if (connected) Color(0xFF163A2A) else NPanel)
                .border(1.dp, if (connected) accent.copy(alpha = .45f) else NLine, RoundedCornerShape(11.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(8.dp))
                Text(when { connected -> nLabel(english, "محافظت فعال است", "PROTECTED"); connecting -> nLabel(english, "در حال ساخت تونل امن", "SECURE TUNNEL STARTING"); failed -> nLabel(english, "برای اتصال دوباره تلاش کن", "RETRY CONNECTION"); else -> nLabel(english, "محافظت خاموش است", "PROTECTION IS OFF") },
                    color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text("YEKI • VPN", color = NMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text(nLabel(english, "موقعیت انتخاب‌شده", "CURRENT LOCATION"), color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NPanel).border(1.dp, NLine, RoundedCornerShape(12.dp))
                .clickable(onClick = onServers).padding(horizontal = 13.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Public, null, tint = NAccent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(server ?: nLabel(english, "بهترین موقعیت", "Best Location"), color = NText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(nLabel(english, "برای تغییر، فهرست موقعیت‌ها را باز کن", "Tap to browse available locations"), color = NMuted, fontSize = 9.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = NMuted)
            }
        }
        if (servers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(nLabel(english, "موقعیت‌های پیشنهادی", "AVAILABLE LOCATIONS"), color = NMuted,
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp,
                        modifier = Modifier.padding(bottom = 6.dp))
                    servers.take(4).forEach { item ->
                        Row(Modifier.fillMaxWidth().background(if (server == item.name) Color(0xFF203D32) else NPanel)
                            .clickable { onSelectServer(item.tag) }.padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(nFlag(item.name + " " + item.tag), fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.name, color = NText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.protocol, color = NMuted, fontSize = 8.sp)
                            }
                            Text(item.latencyMs?.let { it.toString() + " ms" } ?: "—",
                                color = if (item.online == true) NAccent else NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            if (server == item.name) Icon(Icons.Default.Check, null, tint = NAccent, modifier = Modifier.padding(start = 7.dp).size(15.dp))
                        }
                        HorizontalDivider(color = NLine.copy(alpha = .55f), thickness = .6.dp)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(nLabel(english, "موقعیت‌های اشتراک", "AVAILABLE LOCATIONS"), color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Spacer(Modifier.weight(1f))
                Text(serverCount.toString(), color = NAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(NPanel).clickable(onClick = onServers)
                .padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.List, null, tint = NAccent, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Text(nLabel(english, "مشاهدهٔ همهٔ سرورها", "Browse all locations"), color = NText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowForward, null, tint = NMuted, modifier = Modifier.size(17.dp))
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(NPanel).clickable(onClick = onActivate)
                .padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DataUsage, null, tint = NBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(nLabel(english, "اشتراک و حجم مصرفی", "Subscription & data usage"), color = NText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(nLabel(english, "مدیریت کلید و حساب Yeki", "Manage your Yeki access key"), color = NMuted, fontSize = 9.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = NMuted)
            }
        }
    }
}
@Composable
internal fun AtelierServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?,
    vpnStatus: String, favorites: Set<String>, onToggleFavorite: (String) -> Unit,
    onRefresh: () -> Unit, onSelect: (String) -> Unit, syncError: String? = null
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(servers, search) {
        if (search.isBlank()) servers else servers.filter { it.name.contains(search, true) || it.tag.contains(search, true) || it.protocol.contains(search, true) || it.host.contains(search, true) }
    }
    Column(Modifier.fillMaxSize().background(NBg)) {
        Row(Modifier.fillMaxWidth().padding(start = 17.dp, end = 9.dp, top = 8.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nLabel(english, "موقعیت‌ها", "Locations"), color = NText, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text(lastSync?.let { nLabel(english, "آخرین همگام‌سازی: " + it, "Last synced: " + it) } ?: nLabel(english, "مقصد اتصال خود را انتخاب کن", "Choose where to connect"), color = NMuted, fontSize = 9.sp)
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(20.dp), color = NAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, null, tint = NAccent)
            }
        }
        OutlinedTextField(value = search, onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 5.dp),
            placeholder = { Text(nLabel(english, "جست‌وجوی کشور یا سرور", "Search locations"), color = NMuted, fontSize = 11.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = NMuted) },
            trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null, tint = NMuted) } },
            singleLine = true, shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NText, unfocusedTextColor = NText, cursorColor = NAccent,
                focusedBorderColor = NAccent, unfocusedBorderColor = NLine, focusedContainerColor = NPanel, unfocusedContainerColor = NPanel))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nLabel(english, "همهٔ موقعیت‌ها", "ALL LOCATIONS"), color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Spacer(Modifier.weight(1f))
            Text(filtered.size.toString() + " / " + servers.size.toString(), color = NAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 2.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected == "smart") Color(0xFF163A2A) else NPanel)
            .border(1.dp, if (selected == "smart") NAccent.copy(alpha = .55f) else NLine, RoundedCornerShape(10.dp))
            .clickable { onSelect("smart") }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Public, null, tint = NAccent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nLabel(english, "بهترین موقعیت", "Best Location"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nLabel(english, "انتخاب خودکار سریع‌ترین سرور", "Automatically select the best server"), color = NMuted, fontSize = 9.sp)
            }
            if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = NAccent, modifier = Modifier.size(19.dp))
            else Icon(Icons.Default.ChevronRight, null, tint = NMuted)
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") Text(nLabel(english, "برای سنجش تأخیر تازه، ابتدا VPN را قطع کن.", "Disconnect VPN to measure fresh latency."),
            color = NOrange, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp))
        if (syncError != null && servers.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 6.dp).clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF3B252B)).border(1.dp, NRed.copy(alpha = .4f), RoundedCornerShape(11.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(nLabel(english, "همگام‌سازی سرورها ناموفق بود", "Server sync failed"), color = NRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(syncError, color = NText, fontSize = 9.sp)
                TextButton(onClick = onRefresh, enabled = !refreshing) { Text(nLabel(english, "تلاش دوباره", "Try again"), color = NAccent) }
            }
        }
        if (servers.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (refreshing) CircularProgressIndicator(color = NAccent, strokeWidth = 2.dp) else Icon(Icons.Default.Public, null, tint = NMuted, modifier = Modifier.size(34.dp))
                    Text(if (refreshing) nLabel(english, "در حال دریافت فهرست سرورها…", "Loading server locations…") else nLabel(english, "هنوز سروری دریافت نشده", "No server locations yet"),
                        color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (!refreshing) Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) {
                        Text(nLabel(english, "همگام‌سازی سرورها", "Sync locations"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(nLabel(english, "نتیجه‌ای پیدا نشد", "No matching locations"), color = NMuted, fontSize = 11.sp) }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 15.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                items(filtered, key = { it.tag }) { item ->
                    val chosen = selected == item.tag
                    Row(Modifier.fillMaxWidth().background(if (chosen) Color(0xFF203D32) else NPanel).clickable { onSelect(item.tag) }
                        .padding(horizontal = 11.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(nFlag(item.name + " " + item.tag), fontSize = 21.sp)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.name, color = NText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.protocol, color = NMuted, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.latencyMs?.let { it.toString() + " ms" } ?: "—", color = when (item.online) { true -> NAccent; false -> NRed; null -> NMuted }, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(when (item.online) { true -> nLabel(english, "آنلاین", "ONLINE"); false -> nLabel(english, "آفلاین", "OFFLINE"); null -> nLabel(english, "نامشخص", "UNKNOWN") }, color = NMuted, fontSize = 7.sp)
                        }
                        IconButton(onClick = { onToggleFavorite(item.tag) }, modifier = Modifier.size(33.dp)) {
                            Icon(if (item.tag in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                                tint = if (item.tag in favorites) NAccent else NMuted, modifier = Modifier.size(16.dp))
                        }
                        if (chosen) Icon(Icons.Default.Check, null, tint = NAccent, modifier = Modifier.size(16.dp))
                    }
                    HorizontalDivider(color = NLine.copy(alpha = .55f), thickness = .6.dp)
                }
            }
        }
    }
}
@Composable
internal fun AtelierSubscriptionScreen(
    english: Boolean, key: String, activation: ActivationResult?, subscriptions: List<ActivationResult>,
    selectedSubscriptionId: String?, onSelectSubscription: (String) -> Unit, onRemoveSubscription: (String) -> Unit,
    usage: SubscriptionUsage?, activating: Boolean, activationError: String?, onKey: (String) -> Unit,
    onActivate: () -> Unit, onClear: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().background(NBg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { NTitle(nLabel(english, "دسترسی Yeki", "YOUR YEKI ACCESS"),
            nLabel(english, "کلید فعال‌سازی و وضعیت اشتراک", "Activation key and subscription status")) }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(NPanel)
                .border(1.dp, NLine, RoundedCornerShape(20.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, null, tint = NAccent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(nLabel(english, "فعال‌سازی دستگاه", "ACTIVATE THIS DEVICE"),
                        color = NText, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                }
                OutlinedTextField(value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = NMuted) },
                    label = { Text(nLabel(english, "کلید اختصاصی", "Your app key")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NText, unfocusedTextColor = NText,
                        focusedBorderColor = NAccent, unfocusedBorderColor = NLine,
                        focusedLabelColor = NAccent, unfocusedLabelColor = NMuted, cursorColor = NAccent))
                if (activationError != null) Text(activationError, color = NRed, fontSize = 10.sp)
                Button(onClick = onActivate, enabled = !activating && key.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(49.dp), shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = Color(0xFF111810))) {
                    if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = NBg, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Default.Lock, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nLabel(english, "بررسی و فعال‌سازی", "VERIFY & ACTIVATE"), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nLabel(english, "اشتراک‌های ذخیره‌شده", "SAVED SUBSCRIPTIONS"),
                    color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text(subscriptions.size.toString(), color = NAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (subscriptions.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NPanel).padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(nLabel(english, "هنوز اشتراکی به این دستگاه اضافه نشده.", "No subscription has been added to this device."),
                        color = NMuted, fontSize = 11.sp)
                }
            }
        } else {
            items(subscriptions, key = { it.id }) { item ->
                val chosen = selectedSubscriptionId == item.id
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                    .background(if (chosen) Color(0xFF1C2920) else NPanel)
                    .border(1.dp, if (chosen) NAccent.copy(alpha = .5f) else NLine, RoundedCornerShape(17.dp))
                    .clickable { if (!chosen) onSelectSubscription(item.id) }.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, null, tint = if (chosen) NAccent else NBlue)
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.serviceName, color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(item.trafficGb + " GB", color = NMuted, fontSize = 9.sp)
                        }
                        if (chosen) Icon(Icons.Default.CheckCircle, null, tint = NAccent)
                        IconButton(onClick = { onRemoveSubscription(item.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.DeleteOutline, null, tint = NMuted, modifier = Modifier.size(17.dp))
                        }
                    }
                    if (chosen && usage != null) {
                        val fraction = (usage.used.toFloat() / usage.total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = NAccent, trackColor = NLine)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(String.format("%.1f GB", usage.remaining / 1073741824.0) + " " +
                                nLabel(english, "باقی‌مانده", "remaining"), color = NAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text(String.format("%.0f%%", fraction * 100f) + " " + nLabel(english, "مصرف‌شده", "used"),
                                color = NMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        if (activation != null) {
            item {
                TextButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
                    Text(nLabel(english, "حذف اشتراک انتخاب‌شده از این دستگاه", "REMOVE SELECTED SUBSCRIPTION"), color = NRed, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
internal fun AtelierSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(NBg).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 17.dp)) {
        NTitle(nLabel(english, "شخصی‌سازی", "PREFERENCES"),
            nLabel(english, "تنظیمات تجربهٔ YekiVPN", "Make YekiVPN feel like yours"))
        Spacer(Modifier.height(19.dp))
        Text(nLabel(english, "برنامه", "APPLICATION"), color = NMuted, fontSize = 9.sp,
            fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NPanel)
            .border(1.dp, NLine, RoundedCornerShape(16.dp)).clickable(onClick = onLanguage).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Language, null, tint = NBlue)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "زبان", "Language"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(if (english) "English" else "فارسی", color = NMuted, fontSize = 9.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = NMuted)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NPanel)
            .border(1.dp, NLine, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Palette, null, tint = NAccent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "حالت روشن", "Light appearance"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nLabel(english, "تغییر ظاهر برنامه", "Change app appearance"), color = NMuted, fontSize = 9.sp)
            }
            Switch(checked = selectedTheme == "light", onCheckedChange = { onTheme(if (it) "light" else "yeki") })
        }
        Spacer(Modifier.height(20.dp))
        Text(nLabel(english, "پشتیبانی", "SUPPORT"), color = NMuted, fontSize = 9.sp,
            fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(NPanel)
            .border(1.dp, NLine, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SupportAgent, null, tint = NBlue)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "پشتیبانی Yeki", "Yeki support"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("@AJIBMASTM", color = NMuted, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        AppUpdateCard(english)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("YEKI", color = NAccent, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.width(6.dp))
            Text("VPN  •  ANDROID", color = NMuted, fontSize = 8.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
internal fun AtelierBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = NBg, contentColor = NText, tonalElevation = 0.dp) {
        val entries = listOf(
            Triple(Tab.HOME, Icons.Default.Home, nLabel(english, "خانه", "Home")),
            Triple(Tab.SERVERS, Icons.Default.Dns, nLabel(english, "سرورها", "Servers")),
            Triple(Tab.SUBSCRIPTION, Icons.Default.VpnKey, nLabel(english, "اشتراک", "Plan")),
            Triple(Tab.SETTINGS, Icons.Default.Settings, nLabel(english, "تنظیمات", "Settings"))
        )
        entries.forEach { (tab, icon, label) ->
            NavigationBarItem(selected = current == tab, onClick = { onSelect(tab) },
                icon = { Icon(icon, null) }, label = { Text(label, fontSize = 9.sp, fontWeight = if (current == tab) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = NAccent, selectedTextColor = NAccent,
                    indicatorColor = Color(0xFF263326), unselectedIconColor = NMuted, unselectedTextColor = NMuted))
        }
    }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    val transition = rememberInfiniteTransition(label = "yeki-startup")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(3200), RepeatMode.Restart), label = "startup-orbit")
    val pulse by transition.animateFloat(.96f, 1.04f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "startup-pulse")
    Box(Modifier.fillMaxSize().background(NBg), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * .5f
            val y = size.height * .42f
            for (i in 0..5) drawCircle(NLine.copy(alpha = .22f - i * .025f),
                size.minDimension * (.12f + i * .065f), androidx.compose.ui.geometry.Offset(x, y), style = Stroke(1.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(126.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(NPanel, style = Stroke(1.dp.toPx()))
                    drawArc(NAccent, -90f, 270f, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                    rotate(angle) { drawCircle(NBlue, 4.dp.toPx(), androidx.compose.ui.geometry.Offset(center.x, size.height * .035f)) }
                }
                Box(Modifier.size(78.dp).shadow(15.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(NAccent, Color(0xFF8CC65D)))),
                    contentAlignment = Alignment.Center) {
                    Text("Y", color = Color(0xFF111810), fontSize = 49.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("YEKI VPN", color = NText, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.height(7.dp))
            Text(nLabel(english, "شبکهٔ خصوصی تو در حال آماده‌سازی است", "YOUR PRIVATE NETWORK IS GETTING READY"),
                color = NMuted, fontSize = 9.sp, letterSpacing = .5.sp)
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(Modifier.width(145.dp).height(3.dp).clip(CircleShape), color = NAccent, trackColor = NLine)
        }
    }
}
