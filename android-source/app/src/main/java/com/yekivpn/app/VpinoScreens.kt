package com.yekivpn.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * YekiVPN visual implementation based on the freely shared Vpino demo UI kit.
 * The original connection, activation, server and subscription callbacks are
 * intentionally preserved; this file changes presentation only.
 * Source reference: free Vpino community demo, file 966307008375539967.
 */
private val VpPurple = Color(0xFF5426E8)
private val VpViolet = Color(0xFF8A35F2)
private val VpPink = Color(0xFFE53BDA)
private val VpInk = Color(0xFF19152D)
private val VpMuted = Color(0xFF89859B)
private val VpLine = Color(0xFFE8E4F2)
private val VpCanvas = Color(0xFFF8F7FC)
private val VpWhite = Color.White
private val VpGreen = Color(0xFF24B889)
private val VpAmber = Color(0xFFE6A53A)
private val VpRed = Color(0xFFE35D76)

private fun vpDark() = activeTheme == "dark"
private fun vpBg() = if (vpDark()) Color(0xFF100D1D) else VpCanvas
private fun vpSurface() = if (vpDark()) Color(0xFF1C1730) else VpWhite
private fun vpText() = if (vpDark()) Color(0xFFF7F4FF) else VpInk
private fun vpSubtle() = if (vpDark()) Color(0xFFAAA3BE) else VpMuted
private fun vpStroke() = if (vpDark()) Color(0xFF342B4D) else VpLine

private fun vpLabel(en: Boolean, fa: String, us: String) = if (en) us else fa
private fun vpBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    return when {
        value >= 1024.0 * 1024.0 * 1024.0 -> String.format(java.util.Locale.US, "%.1f GB", value / (1024.0 * 1024.0 * 1024.0))
        value >= 1024.0 * 1024.0 -> String.format(java.util.Locale.US, "%.0f MB", value / (1024.0 * 1024.0))
        value >= 1024.0 -> String.format(java.util.Locale.US, "%.0f KB", value / 1024.0)
        else -> "${value.toLong()} B"
    }
}

@Composable
private fun VpGradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp).shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(17.dp)),
        shape = RoundedCornerShape(17.dp),
        color = Color.Transparent
    ) {
        Box(Modifier.fillMaxSize().background(
            if (enabled) Brush.horizontalGradient(listOf(VpPurple, VpViolet, VpPink))
            else Brush.horizontalGradient(listOf(Color(0xFFB7A9D9), Color(0xFFB7A9D9))),
            RoundedCornerShape(17.dp)
        ), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                icon?.invoke()
                if (icon != null) Spacer(Modifier.width(8.dp))
                Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VpCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = vpSurface(),
        border = BorderStroke(1.dp, vpStroke()),
        shadowElevation = if (vpDark()) 0.dp else 5.dp
    ) {
        Column(Modifier.padding(15.dp), content = content)
    }
}

@Composable
private fun VpSectionTitle(title: String, subtitle: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = vpText(), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.5).sp)
            if (subtitle != null) Text(subtitle, color = vpSubtle(), fontSize = 10.sp, lineHeight = 15.sp)
        }
        trailing?.invoke()
    }
}

@Composable
private fun VpShield3D(modifier: Modifier = Modifier, dimension: Int = 104) {
    val transition = rememberInfiniteTransition(label = "vp-shield")
    val pulse by transition.animateFloat(.97f, 1.035f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "shield-pulse")
    Box(modifier.size(dimension.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(Brush.radialGradient(listOf(VpViolet.copy(alpha = .22f), Color.Transparent), c, this.size.minDimension * .49f), size.minDimension * .49f, c)
            drawCircle(VpPurple.copy(alpha = .10f), this.size.minDimension * .39f, c, style = Stroke(2.dp.toPx()))
            drawCircle(VpPink.copy(alpha = .12f), this.size.minDimension * .47f, c, style = Stroke(1.dp.toPx()))
        }
        Box(
            Modifier.size((dimension * .68f).dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                .shadow(18.dp, RoundedCornerShape(25.dp))
                .clip(RoundedCornerShape(25.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF9D5CFF), VpPurple, Color(0xFF2511A5))))
                .border(1.dp, Color.White.copy(alpha = .38f), RoundedCornerShape(25.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha = .13f), size.minDimension * .36f, Offset(this.size.width * .32f, this.size.height * .23f))
            }
            Icon(Icons.Default.Shield, null, tint = Color.White, modifier = Modifier.size((dimension * .34f).dp))
        }
    }
}

@Composable
private fun VpConnectionOrb(connected: Boolean, connecting: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "vp-orb")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(15000, easing = LinearEasing)), label = "orb-angle")
    val pulse by transition.animateFloat(.97f, 1.035f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "orb-pulse")
    val accent = if (connected) VpGreen else if (connecting) VpAmber else VpPurple
    Box(Modifier.fillMaxWidth().height(236.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(226.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * .43f
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .18f), Color.Transparent), center, size.minDimension * .49f), size.minDimension * .49f, center)
            listOf(.66f, .82f, 1f).forEachIndexed { i, f ->
                drawCircle(Color(0xFF9B83E8).copy(alpha = .12f + i * .035f), radius * f, center, style = Stroke((1f + i * .45f).dp.toPx()))
            }
            rotate(angle) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, VpPurple, VpPink, Color.Transparent)), 205f, 128f, false,
                    Offset(center.x - radius, center.y - radius), androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.size(142.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                .shadow(22.dp, CircleShape),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(5.dp, Color.White.copy(alpha = .88f))
        ) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFFB78BFF), VpPurple, Color(0xFF3511B9)))), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Default.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    Text(if (connected) "STOP" else if (connecting) "WAIT" else "START", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                }
            }
        }
    }
}

@Composable
internal fun VpinoHeader(english: Boolean, status: String) {
    val secure = status == "connected"
    Row(
        Modifier.fillMaxWidth().background(vpBg()).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(37.dp).shadow(8.dp, RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(VpPurple, VpPink))), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Shield, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("YekiVPN", color = vpText(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text("PRIVATE CONNECTION", color = vpSubtle(), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        }
        Spacer(Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(20.dp), color = if (secure) Color(0xFFE6F8F2) else if (vpDark()) Color(0xFF2B2149) else Color(0xFFF0EAFE)) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = if (secure) VpGreen else VpPurple, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (secure) vpLabel(english, "امن", "SECURE") else vpLabel(english, "Yeki VPN", "YEKI VPN"), color = if (secure) VpGreen else VpPurple, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
internal fun VpinoBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    val items = listOf(
        Triple(Tab.HOME, Icons.Default.Home, vpLabel(english, "خانه", "HOME")),
        Triple(Tab.SERVERS, Icons.Default.Public, vpLabel(english, "سرورها", "SERVERS")),
        Triple(Tab.FREE, Icons.Default.Wifi, vpLabel(english, "رایگان", "FREE")),
        Triple(Tab.SUBSCRIPTION, Icons.Default.Key, vpLabel(english, "اشتراک", "ACCESS")),
        Triple(Tab.SETTINGS, Icons.Default.Person, vpLabel(english, "حساب", "PROFILE"))
    )
    Surface(color = vpSurface(), shadowElevation = 12.dp, border = BorderStroke(1.dp, vpStroke())) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 5.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { (tab, icon, label) ->
                val selected = tab == current
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                        .background(if (selected) Brush.verticalGradient(listOf(Color(0xFFF0E9FF), Color(0xFFE8DFFF))) else Brush.verticalGradient(listOf(vpSurface(), vpSurface())))
                        .clickable { onSelect(tab) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(icon, null, tint = if (selected) VpPurple else vpSubtle(), modifier = Modifier.size(19.dp))
                    Text(label, color = if (selected) VpPurple else vpSubtle(), fontSize = 7.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun VpinoHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    freeServerCount: Int, readyServerCount: Int, hasSubscription: Boolean,
    usage: SubscriptionUsage?, onServers: () -> Unit, onFree: () -> Unit,
    onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting" || connectionStatus == "disconnecting"
    val status = if (connected) VpGreen else if (connecting) VpAmber else VpPurple
    LazyColumn(Modifier.fillMaxSize().background(vpBg()), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(vpLabel(english, "سلام، خوش اومدی", "WELCOME TO YEKI"), color = VpPurple, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                Text(vpLabel(english, "اتصال امن، فقط با یک لمس", "Your private internet starts here"), color = vpText(), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                VpShield3D(dimension = 86)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(vpLabel(english, "حریم خصوصی در اولویت", "PRIVACY FIRST"), color = vpText(), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(vpLabel(english, "ترافیکت از مسیر امن عبور می‌کند.", "Your traffic travels through a secure tunnel."), color = vpSubtle(), fontSize = 9.sp, lineHeight = 14.sp)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                VpConnectionOrb(connected, connecting, onConnect)
                Text(
                    if (connected) vpLabel(english, "متصل هستی", "CONNECTED") else if (connecting) vpLabel(english, "در حال اتصال", "CONNECTING") else vpLabel(english, "آماده اتصال", "DISCONNECTED"),
                    color = status, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp
                )
                Text(vpLabel(english, "برای شروع، دکمه وسط را لمس کن", "Tap the power button to connect"), color = vpSubtle(), fontSize = 9.sp)
            }
        }
        item {
            Surface(
                onClick = onServers,
                modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent
            ) {
                Row(Modifier.background(Brush.horizontalGradient(listOf(VpPurple, VpViolet, VpPink))).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🌐", fontSize = 27.sp)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(vpLabel(english, "موقعیت انتخاب‌شده", "SELECTED LOCATION"), color = Color.White.copy(alpha = .78f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(server ?: vpLabel(english, "انتخاب هوشمند", "Smart location"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(
                    Triple(serverCount.toString(), vpLabel(english, "سرور اشتراکی", "PREMIUM"), VpPurple),
                    Triple(freeServerCount.toString(), vpLabel(english, "سرور رایگان", "FREE"), VpPink),
                    Triple(readyServerCount.toString(), vpLabel(english, "پاسخ‌گو", "ONLINE"), VpGreen)
                ).forEach { metric ->
                    VpCard(Modifier.weight(1f)) {
                        Text(metric.first, color = metric.third, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text(metric.second, color = vpSubtle(), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (hasSubscription && usage != null) item {
            VpCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(vpLabel(english, "مصرف اشتراک", "DATA USAGE"), color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    Text(vpBytes(usage.remaining) + " " + vpLabel(english, "باقی‌مانده", "LEFT"), color = VpPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                val fraction = if (usage.total > 0L) (usage.used.toDouble() / usage.total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = VpPurple, trackColor = vpStroke())
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                VpGradientButton(vpLabel(english, "سرورهای رایگان", "FREE SERVERS"), Modifier.weight(1f), icon = { Icon(Icons.Default.Wifi, null, tint = Color.White, modifier = Modifier.size(17.dp)) }, onClick = onFree)
                OutlinedButton(onClick = onActivate, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, VpPurple)) {
                    Icon(Icons.Default.Key, null, tint = VpPurple, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(vpLabel(english, "فعال‌سازی کلید", "ACTIVATE KEY"), color = VpPurple, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun VpServerRow(english: Boolean, server: ServerEntry, selected: Boolean, favorite: Boolean, showFavorite: Boolean, onSelect: () -> Unit, onFavorite: () -> Unit) {
    val statusColor = when (server.online) { true -> VpGreen; false -> VpRed; null -> VpAmber }
    val flag = when {
        server.name.contains("tur", true) || server.name.contains("ترکیه") -> "🇹🇷"
        server.name.contains("usa", true) || server.name.contains("united", true) -> "🇺🇸"
        server.name.contains("germ", true) || server.name.contains("آلمان") -> "🇩🇪"
        server.name.contains("fran", true) || server.name.contains("فرانسه") -> "🇫🇷"
        server.name.contains("nether", true) || server.name.contains("هلند") -> "🇳🇱"
        server.name.contains("uk", true) || server.name.contains("brit", true) -> "🇬🇧"
        else -> "🌐"
    }
    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color(0xFFF0E9FF) else vpSurface(),
        border = BorderStroke(1.dp, if (selected) VpPurple.copy(alpha = .55f) else vpStroke()),
        shadowElevation = if (selected && !vpDark()) 4.dp else 0.dp
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Color.White else if (vpDark()) Color(0xFF2B2149) else Color(0xFFF5F1FD)), contentAlignment = Alignment.Center) {
                Text(flag, fontSize = 22.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(server.name, color = if (selected) VpPurple else vpText(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(server.protocol.uppercase() + "  ·  " + server.host, color = vpSubtle(), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(server.latencyMs?.let { "$it ms" } ?: if (server.online == false) "OFFLINE" else "—", color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                if (showFavorite) IconButton(onClick = onFavorite, modifier = Modifier.size(25.dp)) {
                    Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (favorite) VpPink else vpSubtle(), modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
internal fun VpinoServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?, vpnStatus: String,
    favorites: Set<String>, onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit, onSelect: (String) -> Unit, syncError: String? = null
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val filtered = remember(servers, search, filter, favorites) {
        servers.filter { (search.isBlank() || it.name.contains(search, true) || it.host.contains(search, true) || it.protocol.contains(search, true)) &&
            (filter != "ready" || it.online == true) && (filter != "favorites" || it.tag in favorites) }
    }
    Column(Modifier.fillMaxSize().background(vpBg()).padding(horizontal = 17.dp)) {
        VpSectionTitle(vpLabel(english, "انتخاب موقعیت", "Choose a location"), vpLabel(english, "بهترین مسیر را انتخاب کن یا انتخاب هوشمند را بسپار به Yeki.", "Pick a route or let Yeki choose the best one."),
            trailing = { IconButton(onClick = onRefresh, enabled = !refreshing) { if (refreshing) CircularProgressIndicator(Modifier.size(18.dp), color = VpPurple, strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null, tint = VpPurple) } })
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(vpLabel(english, "جست‌وجوی کشور یا سرور", "Search country or server"), fontSize = 10.sp, color = vpSubtle()) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = VpPurple) }, trailingIcon = { if (search.isNotBlank()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null) } },
            shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = vpText(), unfocusedTextColor = vpText(), focusedBorderColor = VpPurple, unfocusedBorderColor = vpStroke(), cursorColor = VpPurple, focusedContainerColor = vpSurface(), unfocusedContainerColor = vpSurface()))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("all" to vpLabel(english, "همه", "ALL"), "ready" to vpLabel(english, "پاسخ‌گو", "ONLINE"), "favorites" to vpLabel(english, "نشان‌شده", "SAVED")).forEach { (id, label) ->
                val active = filter == id
                Surface(onClick = { filter = id }, shape = RoundedCornerShape(12.dp), color = if (active) VpPurple else vpSurface(), border = BorderStroke(1.dp, if (active) VpPurple else vpStroke())) {
                    Text(label, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = if (active) Color.White else vpSubtle(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}/${servers.size}", color = vpSubtle(), fontSize = 8.sp)
        }
        Spacer(Modifier.height(8.dp))
        Surface(onClick = { onSelect("smart") }, shape = RoundedCornerShape(16.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.background(Brush.horizontalGradient(listOf(VpPurple, VpViolet))).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = Color.White)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(vpLabel(english, "انتخاب هوشمند", "SMART LOCATION"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    Text(vpLabel(english, "بهترین مسیر قابل‌استفاده", "Best available route"), color = Color.White.copy(alpha = .8f), fontSize = 8.sp)
                }
                if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = Color.White)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (vpnStatus == "connected") vpLabel(english, "تونل فعال است", "VPN ACTIVE") else vpLabel(english, "آماده انتخاب", "READY"), color = if (vpnStatus == "connected") VpGreen else vpSubtle(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(lastSync?.let { vpLabel(english, "آخرین همگام‌سازی $it", "Updated $it") } ?: vpLabel(english, "همگام‌سازی نشده", "NOT SYNCED"), color = vpSubtle(), fontSize = 7.sp)
        }
        if (syncError != null) Text(syncError, color = VpRed, fontSize = 9.sp)
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(if (servers.isEmpty()) vpLabel(english, "هنوز سروری دریافت نشده؛ تازه‌سازی را بزن.", "No servers loaded. Tap refresh.") else vpLabel(english, "نتیجه‌ای پیدا نشد.", "No matching servers."), color = vpSubtle(), fontSize = 10.sp)
            }
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(filtered, key = { it.tag }) { s -> VpServerRow(english, s, s.tag == selected, s.tag in favorites, true, { onSelect(s.tag) }, { onToggleFavorite(s.tag) }) }
        }
    }
}

@Composable
internal fun VpinoFreeScreen(
    english: Boolean, servers: List<ServerEntry>, selected: String, refreshing: Boolean, syncError: String?, smartScanning: Boolean,
    onRefresh: () -> Unit, onSmartConnect: () -> Unit, onSelect: (String) -> Unit, onConnect: () -> Unit, connected: Boolean
) {
    val verified = servers.count { it.online == true && it.latencySource == "TUNNEL" }
    val tcp = servers.count { it.online == true && it.latencySource != "TUNNEL" }
    val failed = servers.count { it.online == false }
    val waiting = (servers.size - verified - tcp - failed).coerceAtLeast(0)
    Column(Modifier.fillMaxSize().background(vpBg()).padding(horizontal = 17.dp)) {
        VpSectionTitle(vpLabel(english, "اتصال رایگان", "Free access"), vpLabel(english, "مسیرهای عمومی را بررسی و بهترین مسیر را امتحان کن.", "Explore public routes and test the best candidate."),
            trailing = { IconButton(onClick = onRefresh, enabled = !refreshing && !smartScanning) { if (refreshing) CircularProgressIndicator(Modifier.size(18.dp), color = VpPurple, strokeWidth = 2.dp) else Icon(Icons.Default.Refresh, null, tint = VpPurple) } })
        Spacer(Modifier.height(10.dp))
        VpCard {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(verified to vpLabel(english, "تونل تأیید", "VERIFIED"), tcp to vpLabel(english, "پاسخ TCP", "TCP"), (failed + waiting) to vpLabel(english, "در انتظار", "PENDING")).forEachIndexed { index, item ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.first.toString(), color = listOf(VpGreen, VpPurple, VpAmber)[index], fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text(item.second, color = vpSubtle(), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(vpLabel(english, "پاسخ TCP به‌تنهایی سلامت تونل را ثابت نمی‌کند.", "A TCP response alone does not verify a working VPN tunnel."), color = vpSubtle(), fontSize = 8.sp)
        }
        Spacer(Modifier.height(10.dp))
        VpGradientButton(vpLabel(english, "اتصال هوشمند رایگان", "SMART FREE CONNECT"), Modifier.fillMaxWidth(), enabled = !smartScanning && !connected && servers.isNotEmpty(),
            icon = { if (smartScanning) CircularProgressIndicator(Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(17.dp)) }, onClick = onSmartConnect)
        TextButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) {
            Icon(if (connected) Icons.Default.PowerSettingsNew else Icons.Default.Link, null, tint = if (connected) VpRed else VpPurple)
            Spacer(Modifier.width(7.dp))
            Text(if (connected) vpLabel(english, "قطع اتصال رایگان", "DISCONNECT FREE VPN") else vpLabel(english, "اتصال به سرور انتخاب‌شده", "CONNECT SELECTED SERVER"), color = if (connected) VpRed else VpPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        if (syncError != null) Text(syncError, color = VpRed, fontSize = 9.sp)
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(vpLabel(english, "سرورهای عمومی", "PUBLIC LOCATIONS"), color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            Text("${servers.size} " + vpLabel(english, "موقعیت", "ROUTES"), color = vpSubtle(), fontSize = 8.sp)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(servers.take(20), key = { it.tag }) { s -> VpServerRow(english, s, s.tag == selected, false, false, { onSelect(s.tag) }, {}) }
        }
    }
}

@Composable
internal fun VpinoAccessScreen(
    english: Boolean, key: String, activation: ActivationResult?, subscriptions: List<ActivationResult>, selectedSubscriptionId: String?,
    onSelectSubscription: (String) -> Unit, onRemoveSubscription: (String) -> Unit, usage: SubscriptionUsage?, activating: Boolean,
    activationError: String?, onKey: (String) -> Unit, onActivate: () -> Unit, onClear: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var confirmClear by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().background(vpBg()), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VpShield3D(dimension = 112)
                Text(vpLabel(english, "به YekiVPN خوش اومدی", "WELCOME TO YEKIVPN"), color = VpPurple, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                Text(vpLabel(english, "ورود با کلید دسترسی", "SIGN IN WITH ACCESS KEY"), color = vpText(), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                Text(vpLabel(english, "کلید خریداری‌شده از ربات را وارد کن تا سرویس فعال شود.", "Enter the access key from the Yeki bot to activate your service."), color = vpSubtle(), fontSize = 9.sp, textAlign = TextAlign.Center, lineHeight = 14.sp)
            }
        }
        item {
            VpCard {
                Text(vpLabel(english, "کلید اختصاصی YEKI", "YOUR YEKI ACCESS KEY"), color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(9.dp))
                OutlinedTextField(
                    value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = vpSubtle(), fontSize = 10.sp) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(15.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = vpText(), unfocusedTextColor = vpText(), focusedBorderColor = VpPurple, unfocusedBorderColor = vpStroke(), cursorColor = VpPurple, focusedContainerColor = vpBg(), unfocusedContainerColor = vpBg())
                )
                if (activationError != null) Text(activationError, color = VpRed, fontSize = 9.sp, modifier = Modifier.padding(top = 7.dp))
                Spacer(Modifier.height(10.dp))
                VpGradientButton(vpLabel(english, "فعال‌سازی و ورود", "ACTIVATE & SIGN IN"), Modifier.fillMaxWidth(), enabled = !activating && key.isNotBlank(),
                    icon = { if (activating) CircularProgressIndicator(Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp) else Icon(Icons.Default.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp)) }, onClick = onActivate)
                TextButton(onClick = { confirmClear = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(vpLabel(english, "حذف اشتراک فعال", "REMOVE ACTIVE SUBSCRIPTION"), color = vpSubtle(), fontSize = 8.sp)
                }
            }
        }
        if (activation != null) item {
            VpCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(vpLabel(english, "اشتراک فعال", "ACTIVE MEMBERSHIP"), color = VpPurple, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                        Text(activation.serviceName, color = vpText(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(activation.trafficGb + " GB", color = VpPurple, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (usage != null) {
                    Spacer(Modifier.height(10.dp))
                    val fraction = if (usage.total > 0L) (usage.used.toDouble() / usage.total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = VpPurple, trackColor = vpStroke())
                    Spacer(Modifier.height(5.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(vpLabel(english, "مصرف ", "USED ") + vpBytes(usage.used), color = vpSubtle(), fontSize = 8.sp)
                        Text(vpLabel(english, "باقی‌مانده ", "LEFT ") + vpBytes(usage.remaining), color = VpGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(vpLabel(english, "سرویس‌های ذخیره‌شده", "SAVED SERVICES"), color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text(subscriptions.size.toString(), color = VpPurple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (subscriptions.isEmpty()) item {
            Text(vpLabel(english, "هنوز سرویسی اضافه نشده؛ کلید خریداری‌شده را بالا وارد کن.", "No services yet. Add your purchased access key above."), color = vpSubtle(), fontSize = 9.sp)
        }
        items(subscriptions, key = { it.id }) { sub ->
            val active = sub.id == selectedSubscriptionId
            Surface(shape = RoundedCornerShape(17.dp), color = vpSurface(), border = BorderStroke(1.dp, if (active) VpPurple else vpStroke())) {
                Row(Modifier.fillMaxWidth().clickable { onSelectSubscription(sub.id) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, null, tint = if (active) VpPurple else vpSubtle())
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sub.serviceName, color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(sub.trafficGb + " GB", color = vpSubtle(), fontSize = 8.sp)
                    }
                    Text(if (active) vpLabel(english, "فعال", "ACTIVE") else vpLabel(english, "انتخاب", "SELECT"), color = VpPurple, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { onRemoveSubscription(sub.id) }, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.DeleteOutline, null, tint = VpRed, modifier = Modifier.size(16.dp)) }
                }
            }
        }
        if (activation != null) item {
            VpCard {
                Text(vpLabel(english, "لینک خصوصی اشتراک", "PRIVATE SUBSCRIPTION LINK"), color = vpText(), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(5.dp))
                Text(activation.subscriptionUrl, color = VpPurple, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = { clipboard.setText(AnnotatedString(activation.subscriptionUrl)) }) {
                    Icon(Icons.Default.ContentCopy, null, tint = VpPurple, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(vpLabel(english, "کپی لینک", "COPY LINK"), color = VpPurple, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (confirmClear) item {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text(vpLabel(english, "حذف اشتراک", "Remove subscription"), color = vpText()) },
                text = { Text(vpLabel(english, "اشتراک انتخاب‌شده از این دستگاه حذف می‌شود؛ کلید در ربات باطل نمی‌شود.", "The selected subscription is removed from this device; the key is not revoked in the bot."), color = vpSubtle()) },
                confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text(vpLabel(english, "حذف", "REMOVE"), color = VpRed) } },
                dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(vpLabel(english, "انصراف", "CANCEL"), color = VpPurple) } },
                containerColor = vpSurface()
            )
        }
    }
}

@Composable
internal fun VpinoSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    var showThemes by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Box(Modifier.fillMaxSize().background(vpBg())) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
            VpSectionTitle(vpLabel(english, "حساب و تنظیمات", "Profile & settings"), vpLabel(english, "مدیریت تجربه و امنیت YekiVPN", "Manage your YekiVPN experience and security"))
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                VpShield3D(dimension = 76)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("YekiVPN", color = vpText(), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(vpLabel(english, "اتصال خصوصی و امن", "PRIVATE & SECURE CONNECTION"), color = vpSubtle(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
            VpCard {
                VpSettingRow(Icons.Default.Language, vpLabel(english, "زبان برنامه", "App language"), if (english) "English" else "فارسی", onLanguage)
                HorizontalDivider(color = vpStroke(), modifier = Modifier.padding(vertical = 5.dp))
                VpSettingRow(Icons.Default.Palette, vpLabel(english, "پوسته برنامه", "App theme"), selectedTheme.uppercase(), { showThemes = !showThemes })
                if (showThemes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 10.dp)) {
                        listOf("light", "dark", "yeki").forEach { theme ->
                            val label = when (theme) { "light" -> vpLabel(english, "روشن", "LIGHT"); "dark" -> vpLabel(english, "تاریک", "DARK"); else -> vpLabel(english, "پیش‌فرض", "DEFAULT") }
                            Surface(onClick = { onTheme(theme); showThemes = false }, shape = RoundedCornerShape(12.dp), color = if (selectedTheme == theme) VpPurple else vpBg(), border = BorderStroke(1.dp, if (selectedTheme == theme) VpPurple else vpStroke())) {
                                Text(label, Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = if (selectedTheme == theme) Color.White else vpText(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
            VpCard {
                VpSettingRow(Icons.Default.HelpOutline, vpLabel(english, "راهنمای اتصال", "Connection guide"), vpLabel(english, "فعال‌سازی و انتخاب سرور", "Activation & server selection"), { showGuide = true })
                HorizontalDivider(color = vpStroke(), modifier = Modifier.padding(vertical = 5.dp))
                VpSettingRow(Icons.Default.Info, vpLabel(english, "درباره YekiVPN", "About YekiVPN"), "Version 0.9.6", { showAbout = true })
            }
            Spacer(Modifier.height(11.dp))
            Text(vpLabel(english, "پشتیبانی", "SUPPORT"), color = VpPurple, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            VpCard {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { uriHandler.openUri("https://t.me/AJIBMASTM") }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HelpOutline, null, tint = VpPurple, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("@AJIBMASTM", color = vpText(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(vpLabel(english, "پشتیبانی تلگرام", "Telegram support"), color = vpSubtle(), fontSize = 8.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = vpSubtle())
                }
            }
        }
        if (showGuide) AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text(vpLabel(english, "راهنمای شروع", "Getting started"), color = vpText()) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(vpLabel(english, "۱. برای استفاده از سرورهای اشتراکی، کلید خریداری‌شده را در بخش اشتراک وارد و فعال کن.", "1. To use premium servers, enter and activate your purchased key in the Access tab."), color = vpSubtle(), fontSize = 12.sp)
                Text(vpLabel(english, "۲. برای سرورهای رایگان، بخش رایگان را باز کن و اتصال هوشمند را بزن.", "2. For free routes, open Free and tap Smart Connect."), color = vpSubtle(), fontSize = 12.sp)
                Text(vpLabel(english, "۳. برای قطع اتصال، دکمه وسط صفحه خانه را لمس کن.", "3. To disconnect, tap the power button on Home."), color = vpSubtle(), fontSize = 12.sp)
            } },
            confirmButton = { TextButton(onClick = { showGuide = false }) { Text(vpLabel(english, "متوجه شدم", "GOT IT"), color = VpPurple) } },
            containerColor = vpSurface()
        )
        if (showAbout) AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("YekiVPN", color = vpText()) },
            text = { Text(vpLabel(english, "نسخه آزمایشی 0.9.6 — طراحی جدید بر پایه Vpino UI Kit.", "Preview build 0.9.6 — refreshed interface based on the Vpino UI kit."), color = vpSubtle()) },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK", color = VpPurple) } },
            containerColor = vpSurface()
        )
    }
}
@Composable
private fun VpSettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (vpDark()) Color(0xFF2B2149) else Color(0xFFF0EAFE)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = VpPurple, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = vpText(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = vpSubtle(), fontSize = 8.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = vpSubtle(), modifier = Modifier.size(17.dp))
    }
}

@Composable
internal fun VpinoStartupScreen(english: Boolean, ready: Boolean) {
    val transition = rememberInfiniteTransition(label = "vp-startup")
    val pulse by transition.animateFloat(.96f, 1.04f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "logo-pulse")
    Box(Modifier.fillMaxSize().background(vpBg()), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VpShield3D(Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }, 128)
            Text("YekiVPN", color = vpText(), fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.7).sp)
            Text(vpLabel(english, "اتصال امن، بدون مرز", "SECURE CONNECTION  /  NO LIMITS"), color = vpSubtle(), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(modifier = Modifier.width(92.dp).height(3.dp).clip(CircleShape), color = VpPurple, trackColor = vpStroke())
        }
    }
}
