package com.yekivpn.app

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

private val NBg = Color(0xFF0B1118)
private val NSurface = Color(0xFF141E28)
private val NLine = Color(0xFF293744)
private val NText = Color(0xFFF4F7FA)
private val NMuted = Color(0xFF91A0AD)
private val NAccent = Color(0xFF67E0B8)
private val NBlue = Color(0xFF75BFFF)
private val NOrange = Color(0xFFFFB86B)

private fun nLabel(en: Boolean, fa: String, us: String) = if (en) us else fa

@Composable
private fun NTitle(text: String, sub: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, color = NText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = NMuted, fontSize = 12.sp)
    }
}

@Composable
internal fun AtelierHeader(english: Boolean) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(NAccent),
            contentAlignment = Alignment.Center) {
            Text("Y", color = NBg, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("YekiVPN", color = NText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(nLabel(english, "اتصال خصوصی", "PRIVATE NETWORK"), color = NMuted, fontSize = 9.sp)
        }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Default.Shield, null, tint = NAccent, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun AtelierHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val transition = rememberInfiniteTransition(label = "connect-control")
    val rotation by transition.animateFloat(0f, 360f,
        infiniteRepeatable(tween(18000), RepeatMode.Restart), label = "connect-ring")
    val pulse by transition.animateFloat(.97f, 1.03f,
        infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "connect-pulse")

    LazyColumn(Modifier.fillMaxSize().background(NBg),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(19.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(nLabel(english, "شبکهٔ خصوصی تو", "YOUR PRIVATE NETWORK"),
                    color = NAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text(nLabel(english, "همیشه متصل بمان.", "Stay connected."),
                    color = NText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(236.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(NLine, style = Stroke(1.dp.toPx()))
                        drawCircle(NLine.copy(alpha = .45f), radius = size.minDimension * .39f,
                            style = Stroke(1.dp.toPx()))
                    }
                    Canvas(Modifier.size(218.dp)) {
                        rotate(rotation) {
                            drawArc(Brush.sweepGradient(listOf(Color.Transparent, NAccent, NBlue, Color.Transparent)),
                                -75f, 105f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    Box(Modifier.size(158.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF233B43), Color(0xFF14212A))))
                        .border(1.dp, if (connected) NAccent else NLine, CircleShape)
                        .clickable(onClick = onConnect), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(when {
                                connected -> Icons.Default.Check
                                connecting -> Icons.Default.Sync
                                else -> Icons.Default.PowerSettingsNew
                            }, null, tint = if (connected) NAccent else NText, modifier = Modifier.size(34.dp))
                            Text(when {
                                connected -> nLabel(english, "متصل", "CONNECTED")
                                connecting -> nLabel(english, "در حال اتصال", "CONNECTING")
                                else -> nLabel(english, "اتصال", "CONNECT")
                            }, color = NText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(when {
                    connected -> nLabel(english, "اتصال امن برقرار است", "YOUR CONNECTION IS PROTECTED")
                    connecting -> nLabel(english, "در حال ساخت تونل امن", "ESTABLISHING SECURE TUNNEL")
                    connectionStatus == "error" -> nLabel(english, "اتصال برقرار نشد", "CONNECTION FAILED")
                    else -> nLabel(english, "برای اتصال، دکمه را لمس کن", "TAP TO CONNECT")
                }, color = NMuted, fontSize = 10.sp)
            }
        }
        item {
            HorizontalDivider(color = NLine)
            ListItem(
                headlineContent = { Text(nLabel(english, "سرور انتخاب‌شده", "SELECTED SERVER"), color = NMuted, fontSize = 11.sp) },
                supportingContent = { Text(server ?: nLabel(english, "اتصال هوشمند", "Smart connect"),
                    color = NText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Icon(Icons.Default.Public, null, tint = NBlue) },
                trailingContent = { TextButton(onClick = onServers) { Text(nLabel(english, "تغییر", "CHANGE"), color = NAccent) } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
            HorizontalDivider(color = NLine)
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$serverCount", color = NText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "سرور در اشتراک", "SERVERS IN PLAN"), color = NMuted, fontSize = 10.sp)
                }
                TextButton(onClick = onActivate) {
                    Icon(Icons.Default.VpnKey, null, tint = NAccent)
                    Spacer(Modifier.width(6.dp))
                    Text(nLabel(english, "اشتراک من", "MY SUBSCRIPTION"), color = NAccent)
                }
            }
        }
    }
}

@Composable
internal fun AtelierServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?,
    vpnStatus: String, favorites: Set<String>, onToggleFavorite: (String) -> Unit,
    onRefresh: () -> Unit, onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().background(NBg)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                NTitle(nLabel(english, "سرورها", "Servers"))
                Text(lastSync?.let { nLabel(english, "آخرین همگام‌سازی $it", "Last synced $it") }
                    ?: nLabel(english, "فهرست سرورها", "Your server list"), color = NMuted, fontSize = 10.sp)
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(21.dp), color = NAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, nLabel(english, "تازه‌سازی", "Refresh"), tint = NAccent)
            }
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") {
            Text(nLabel(english, "برای تست پینگ تازه، اتصال را قطع کن.", "Disconnect to measure fresh latency."),
                color = NOrange, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp))
        }
        ListItem(
            modifier = Modifier.clickable { onSelect("smart") },
            headlineContent = { Text(nLabel(english, "اتصال هوشمند", "Smart connect"), color = NText, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(nLabel(english, "انتخاب خودکار بهترین سرور", "Automatically choose the best server"), color = NMuted, fontSize = 11.sp) },
            leadingContent = { Icon(Icons.Default.AutoAwesome, null, tint = NAccent) },
            trailingContent = { RadioButton(selected == "smart", onClick = { onSelect("smart") }) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
        HorizontalDivider(color = NLine)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nLabel(english, "همهٔ موقعیت‌ها", "ALL LOCATIONS"), color = NMuted,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            Spacer(Modifier.weight(1f))
            Text("${servers.size}", color = NAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (servers.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Dns, null, tint = NMuted, modifier = Modifier.size(36.dp))
                    Text(nLabel(english, "هنوز سروری دریافت نشده", "No servers yet"), color = NText, fontWeight = FontWeight.SemiBold)
                    Text(nLabel(english, "برای دریافت فهرست، تازه‌سازی را بزن.", "Tap refresh to load your servers."),
                        color = NMuted, fontSize = 11.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(servers, key = { it.tag }) { item ->
                    val chosen = selected == item.tag
                    ListItem(
                        modifier = Modifier.clickable { onSelect(item.tag) },
                        headlineContent = { Text(item.name, color = NText, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(item.protocol, color = NMuted, fontSize = 10.sp) },
                        leadingContent = { Icon(Icons.Default.Public, null, tint = if (chosen) NAccent else NBlue) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(item.latencyMs?.let { "$it ms" } ?: if (item.online == false) "—" else "…",
                                        color = when { item.online == false -> NOrange; (item.latencyMs ?: 9999) < 180 -> NAccent; else -> NBlue },
                                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(when (item.online) {
                                        true -> nLabel(english, "آنلاین", "ONLINE")
                                        false -> nLabel(english, "آفلاین", "OFFLINE")
                                        null -> nLabel(english, "نامشخص", "UNKNOWN")
                                    }, color = NMuted, fontSize = 9.sp)
                                }
                                RadioButton(chosen, onClick = { onSelect(item.tag) })
                                IconButton(onClick = { onToggleFavorite(item.tag) }) {
                                    Icon(if (item.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder,
                                        null, tint = if (item.tag in favorites) NOrange else NMuted)
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = NLine.copy(alpha = .55f), modifier = Modifier.padding(start = 54.dp))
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 15.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { NTitle(nLabel(english, "اشتراک", "Subscription"),
            nLabel(english, "کلید Yeki خود را مدیریت کن", "Manage your Yeki access key")) }
        item {
            OutlinedTextField(
                value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = NMuted) },
                label = { Text(nLabel(english, "کلید فعال‌سازی", "Activation key")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NText, unfocusedTextColor = NText,
                    focusedBorderColor = NAccent, unfocusedBorderColor = NLine,
                    focusedLabelColor = NAccent, unfocusedLabelColor = NMuted, cursorColor = NAccent
                )
            )
            if (activationError != null) {
                Spacer(Modifier.height(7.dp))
                Text(activationError, color = Color(0xFFFF8B83), fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = onActivate, enabled = !activating && key.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) {
                if (activating) CircularProgressIndicator(Modifier.size(19.dp), color = NBg, strokeWidth = 2.dp)
                else {
                    Icon(Icons.Default.VpnKey, null)
                    Spacer(Modifier.width(8.dp))
                    Text(nLabel(english, "بررسی و فعال‌سازی", "VERIFY & ACTIVATE"), fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            HorizontalDivider(color = NLine)
            Text(nLabel(english, "اشتراک‌های ذخیره‌شده", "SAVED SUBSCRIPTIONS"),
                color = NMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
        }
        if (subscriptions.isEmpty()) {
            item { Text(nLabel(english, "هنوز اشتراکی اضافه نشده.", "No subscription added yet."),
                color = NMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 14.dp)) }
        } else {
            items(subscriptions, key = { it.id }) { item ->
                val chosen = selectedSubscriptionId == item.id
                ListItem(
                    modifier = Modifier.clickable { if (!chosen) onSelectSubscription(item.id) },
                    headlineContent = { Text(item.serviceName, color = NText, fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("$${item.trafficGb} GB", color = NMuted, fontSize = 10.sp)
                            if (chosen && usage != null) {
                                val fraction = (usage.used.toFloat() / usage.total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(5.dp),
                                    color = NAccent, trackColor = NLine)
                                Text("${String.format("%.1f", usage.remaining / 1073741824.0)} GB " +
                                    nLabel(english, "باقی‌مانده", "remaining"), color = NAccent, fontSize = 10.sp)
                            }
                        }
                    },
                    leadingContent = { Icon(Icons.Default.VerifiedUser, null, tint = if (chosen) NAccent else NBlue) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (chosen) Icon(Icons.Default.CheckCircle, null, tint = NAccent)
                            else TextButton(onClick = { onSelectSubscription(item.id) }) {
                                Text(nLabel(english, "انتخاب", "SELECT"), color = NAccent)
                            }
                            IconButton(onClick = { onRemoveSubscription(item.id) }) {
                                Icon(Icons.Default.DeleteOutline, null, tint = NMuted)
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                HorizontalDivider(color = NLine.copy(alpha = .55f))
            }
        }
        if (activation != null) {
            item {
                TextButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
                    Text(nLabel(english, "حذف اشتراک انتخاب‌شده از این دستگاه", "REMOVE SELECTED SUBSCRIPTION"),
                        color = Color(0xFFFF8B83))
                }
            }
        }
    }
}

@Composable
internal fun AtelierSettingsScreen(
    english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().background(NBg).padding(horizontal = 20.dp, vertical = 16.dp)) {
        NTitle(nLabel(english, "تنظیمات", "Settings"),
            nLabel(english, "تنظیمات برنامه و حساب", "App and account preferences"))
        Spacer(Modifier.height(16.dp))
        ListItem(
            modifier = Modifier.clickable(onClick = onLanguage),
            headlineContent = { Text(nLabel(english, "زبان برنامه", "App language"), color = NText) },
            supportingContent = { Text(if (english) "English" else "فارسی", color = NMuted, fontSize = 11.sp) },
            leadingContent = { Icon(Icons.Default.Language, null, tint = NBlue) },
            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = NMuted) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
        HorizontalDivider(color = NLine)
        ListItem(
            headlineContent = { Text(nLabel(english, "پوستهٔ روشن", "Light appearance"), color = NText) },
            supportingContent = { Text(nLabel(english, "تغییر حالت نمایش برنامه", "Change app appearance"), color = NMuted, fontSize = 11.sp) },
            leadingContent = { Icon(Icons.Default.Palette, null, tint = NAccent) },
            trailingContent = { Switch(checked = selectedTheme == "light",
                onCheckedChange = { onTheme(if (it) "light" else "yeki") }) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
        HorizontalDivider(color = NLine)
        ListItem(
            headlineContent = { Text(nLabel(english, "پشتیبانی", "Support"), color = NText) },
            supportingContent = { Text("@AJIBMASTM", color = NMuted, fontSize = 11.sp) },
            leadingContent = { Icon(Icons.Default.SupportAgent, null, tint = NBlue) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
        Spacer(Modifier.weight(1f))
        Text("YekiVPN  •  Android", color = NMuted, fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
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
                icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NAccent, selectedTextColor = NAccent,
                    indicatorColor = Color(0xFF1D3935),
                    unselectedIconColor = NMuted, unselectedTextColor = NMuted))
        }
    }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    val transition = rememberInfiniteTransition(label = "native-startup")
    val angle by transition.animateFloat(0f, 360f,
        infiniteRepeatable(tween(2600), RepeatMode.Restart), label = "startup-ring")
    Box(Modifier.fillMaxSize().background(NBg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(94.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(NLine, style = Stroke(2.dp.toPx()))
                    drawArc(NAccent, -90f, 115f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Canvas(Modifier.size(94.dp)) {
                    rotate(angle) {
                        drawCircle(NBlue, 3.dp.toPx(),
                            androidx.compose.ui.geometry.Offset(center.x, size.minDimension * .05f))
                    }
                }
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(19.dp)).background(NAccent),
                    contentAlignment = Alignment.Center) {
                    Text("Y", color = NBg, fontSize = 36.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(21.dp))
            Text("YekiVPN", color = NText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(nLabel(english, "در حال آماده‌سازی", "GETTING THINGS READY"), color = NMuted, fontSize = 10.sp)
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(Modifier.width(132.dp).height(3.dp).clip(CircleShape),
                color = NAccent, trackColor = NLine)
        }
    }
}
