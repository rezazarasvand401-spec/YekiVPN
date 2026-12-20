package com.yekivpn.app

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FlagBg: Color get() = when (activeTheme) { "light" -> Color(0xFFF3F6F8); "forest" -> Color(0xFF0B1712); "midnight" -> Color(0xFF080817); else -> Color(0xFF080D10) }
private val FlagSurface: Color get() = when (activeTheme) { "light" -> Color(0xFFFFFFFF); "forest" -> Color(0xFF102219); "midnight" -> Color(0xFF121226); else -> Color(0xFF111A1F) }
private val FlagInk: Color get() = if (activeTheme == "light") Color(0xFF17232D) else Color(0xFFF2F6F2)
private val FlagMuted: Color get() = if (activeTheme == "light") Color(0xFF657481) else Color(0xFF8C9BA0)
private val FlagLine: Color get() = when (activeTheme) { "light" -> Color(0xFFD6E0E7); "forest" -> Color(0xFF254637); else -> Color(0xFF26373D) }
private val FlagLime: Color get() = when (activeTheme) { "light" -> Color(0xFF087F9C); "forest" -> Color(0xFF78DDA5); else -> Color(0xFFC6F36A) }
private val FlagBlue: Color get() = when (activeTheme) { "light" -> Color(0xFF087F9C); "forest" -> Color(0xFF7BE8B7); else -> Color(0xFF64C9E8) }
private val FlagRed = Color(0xFFFF806B)

@Composable
internal fun FlagshipStartupScreen(english: Boolean, ready: Boolean) {
    val motion = rememberInfiniteTransition(label = "flagship-boot")
    val rotation by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(4200), RepeatMode.Restart), label = "boot-orbit")
    val scan by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(2100), RepeatMode.Restart), label = "boot-scan")
    val progress by animateFloatAsState(if (ready) 1f else .82f, tween(700), label = "boot-progress")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A20), FlagBg, Color(0xFF05090C))))) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            var x = 0f
            while (x < size.width) { drawLine(FlagLine.copy(alpha = .19f), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(FlagLine.copy(alpha = .15f), Offset(0f, y), Offset(size.width, y), 1f); y += step }
            val scanY = size.height * (.18f + scan * .64f)
            drawLine(FlagLime.copy(alpha = .18f), Offset(0f, scanY), Offset(size.width, scanY), 1.2.dp.toPx())
            drawCircle(FlagBlue.copy(alpha = .05f), size.minDimension * .43f, Offset(size.width * .5f, size.height * .39f))
        }
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("YEKI", color = FlagInk, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))
                Text("NETWORK / 01", color = FlagMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(224.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val radius = size.minDimension * .43f
                        drawCircle(FlagLine.copy(alpha = .8f), radius, style = Stroke(1.dp.toPx()))
                        drawCircle(FlagLine.copy(alpha = .55f), radius * .78f, style = Stroke(1.dp.toPx()))
                        drawCircle(FlagLine.copy(alpha = .32f), radius * .53f, style = Stroke(1.dp.toPx()))
                        drawArc(FlagLime, rotation, 78f, false, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(FlagBlue.copy(alpha = .9f), rotation - 145f, 38f, false, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                        val a = Math.toRadians(rotation.toDouble())
                        val b = Math.toRadians((rotation + 150f).toDouble())
                        drawCircle(FlagLime, 5.dp.toPx(), Offset(size.width / 2 + kotlin.math.cos(a).toFloat() * radius, size.height / 2 + kotlin.math.sin(a).toFloat() * radius))
                        drawCircle(FlagBlue, 3.5.dp.toPx(), Offset(size.width / 2 + kotlin.math.cos(b).toFloat() * radius * .78f, size.height / 2 + kotlin.math.sin(b).toFloat() * radius * .78f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("YK", color = FlagInk, fontSize = 58.sp, fontWeight = FontWeight.Black, letterSpacing = (-4).sp)
                        Text("SECURE CORE", color = FlagLime, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                    }
                }
                Text(if (english) "A better route is taking shape." else "مسیر اختصاصی تو در حال آماده‌سازی است.", color = FlagInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(if (english) "VERIFYING ACCESS  •  SYNCING ROUTES  •  STARTING CORE" else "بررسی دسترسی  •  همگام‌سازی مسیرها  •  راه‌اندازی هسته", color = FlagMuted, fontSize = 8.sp, letterSpacing = .7.sp, textAlign = TextAlign.Center)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ready) "SYSTEM READY" else "SYSTEM INITIALIZATION", color = FlagLime, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${(progress * 100).toInt()}%", color = FlagInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), color = FlagLime, trackColor = FlagLine)
                Text("YEKI VPN  /  PRIVATE NETWORK", color = FlagMuted, fontSize = 7.sp, letterSpacing = 1.8.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun FlagshipActivationScreen(
    english: Boolean, key: String, activating: Boolean, activationError: String?,
    onKey: (String) -> Unit, onActivate: () -> Unit, onLanguage: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(FlagBg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawCircle(FlagBlue.copy(alpha = .055f), w * .56f, Offset(w * .9f, h * .12f))
            drawCircle(FlagLime.copy(alpha = .035f), w * .46f, Offset(w * .04f, h * .83f))
            for (i in 0..8) { val y = h * (.12f + i * .095f); drawLine(FlagLine.copy(alpha = .22f), Offset(0f, y), Offset(w, y), 1f) }
        }
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("YEKI", color = FlagInk, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("PRIVATE NETWORK", color = FlagMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Spacer(Modifier.weight(1f))
                Surface(onClick = onLanguage, color = FlagSurface, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, FlagLine)) {
                    Text(if (english) "FA  /  EN" else "EN  /  FA", color = FlagInk, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(FlagLime))
                Text(if (english) "PRIVATE ACCESS / 01" else "دسترسی اختصاصی / ۰۱", color = FlagLime, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (english) "Your network.\nYour rules." else "شبکهٔ تو.\nقانونِ تو.", color = FlagInk, fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp)
                Text(if (english) "One key unlocks your private route." else "با کلید اختصاصی، مسیر امن خودت را فعال کن.", color = FlagMuted, fontSize = 12.sp, lineHeight = 19.sp)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(), color = FlagSurface, shape = RoundedCornerShape(26.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, FlagLine), shadowElevation = 12.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color(0xFF263B32), shape = RoundedCornerShape(13.dp)) {
                            Icon(Icons.Default.Key, null, tint = FlagLime, modifier = Modifier.padding(11.dp).size(20.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (english) "ACCESS KEY" else "کلید دسترسی", color = FlagInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(if (english) "Enter the key from your Yeki bot order" else "کلید خریداری‌شده از ربات Yeki را وارد کن", color = FlagMuted, fontSize = 9.sp)
                        }
                        Icon(Icons.Default.Security, null, tint = FlagLime, modifier = Modifier.size(19.dp))
                    }
                    OutlinedTextField(
                        value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("YEKI-XXXX-XXXX", color = FlagMuted) },
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = FlagBlue) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FlagLime, unfocusedBorderColor = FlagLine,
                            focusedTextColor = FlagInk, unfocusedTextColor = FlagInk, cursorColor = FlagLime,
                            focusedContainerColor = Color(0xFF0B1216), unfocusedContainerColor = Color(0xFF0B1216)
                        )
                    )
                    Button(
                        onClick = onActivate, enabled = !activating, modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FlagLime, contentColor = FlagBg, disabledContainerColor = FlagLine)
                    ) {
                        if (activating) CircularProgressIndicator(Modifier.size(19.dp), color = FlagBg, strokeWidth = 2.dp)
                        else {
                            Text(if (english) "ACTIVATE MY NETWORK" else "فعال‌سازی شبکهٔ من", fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = .4.sp)
                            Spacer(Modifier.width(9.dp))
                            Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (activationError != null) Text(activationError, color = FlagRed, fontSize = 10.sp, lineHeight = 15.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CheckCircle, null, tint = FlagLime, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (english) "KEY VALIDATION IS ENCRYPTED IN TRANSIT" else "اعتبارسنجی کلید از طریق ارتباط امن انجام می‌شود", color = FlagMuted, fontSize = 8.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("YK / ACCESS CONTROL", color = FlagMuted, fontSize = 8.sp, letterSpacing = 1.3.sp)
                Text(if (english) "NEED A KEY? OPEN THE YEKI BOT" else "برای دریافت کلید، ربات Yeki را باز کن", color = FlagBlue, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun FlagshipTopHeader(english: Boolean, onLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(FlagBg).padding(horizontal = 21.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("YEKI", color = FlagInk, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 3.4.sp)
            Text("NETWORK CONTROL", color = FlagMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        }
        Spacer(Modifier.weight(1f))
        Surface(onClick = onLanguage, color = FlagSurface, shape = RoundedCornerShape(30.dp), border = androidx.compose.foundation.BorderStroke(1.dp, FlagLine)) {
            Text(if (english) "FA" else "EN", color = FlagInk, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}

@Composable
internal fun FlagshipHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = when { connected -> FlagLime; connecting -> Color(0xFFFFC56E); failed -> FlagRed; else -> FlagBlue }
    val motion = rememberInfiniteTransition(label = "flagship-dashboard")
    val pulse by motion.animateFloat(.98f, 1.035f, infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "connect-pulse")
    val sweep by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(7000), RepeatMode.Restart), label = "connect-ring")
    LazyColumn(Modifier.fillMaxSize().background(FlagBg), contentPadding = PaddingValues(start = 21.dp, end = 21.dp, top = 7.dp, bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (english) "NETWORK OVERVIEW" else "نمای کلی شبکه", color = FlagLime, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                    Text(if (english) "Good to have you back." else "خوش برگشتی.", color = FlagInk, fontSize = 25.sp, fontWeight = FontWeight.Black)
                }
                Surface(color = if (connected) Color(0xFF1E3428) else FlagSurface, shape = RoundedCornerShape(30.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (connected) FlagLime.copy(alpha = .5f) else FlagLine)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                        Text(when { connected -> if (english) "ONLINE" else "متصل"; connecting -> if (english) "LINKING" else "در حال اتصال"; failed -> if (english) "ISSUE" else "خطا"; else -> if (english) "READY" else "آماده" }, color = FlagInk, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        item {
            Box(Modifier.fillMaxWidth().height(270.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.minDimension * .39f
                    drawCircle(FlagLine.copy(alpha = .8f), radius, center, style = Stroke(1.dp.toPx()))
                    drawCircle(FlagLine.copy(alpha = .55f), radius * .78f, center, style = Stroke(1.dp.toPx()))
                    drawCircle(accent.copy(alpha = .10f), radius * .58f, center)
                    drawArc(accent.copy(alpha = .9f), sweep, 72f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(FlagBlue.copy(alpha = .45f), sweep - 160f, 35f, false, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                    drawLine(FlagLine.copy(alpha = .45f), Offset(center.x - radius * 1.22f, center.y), Offset(center.x + radius * 1.22f, center.y), 1.dp.toPx())
                    drawLine(FlagLine.copy(alpha = .45f), Offset(center.x, center.y - radius * 1.22f), Offset(center.x, center.y + radius * 1.22f), 1.dp.toPx())
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(when { connected -> if (english) "TUNNEL ESTABLISHED" else "تونل برقرار است"; connecting -> if (english) "ESTABLISHING TUNNEL" else "در حال برقراری تونل"; failed -> if (english) "CONNECTION INTERRUPTED" else "اتصال برقرار نشد"; else -> if (english) "READY TO CONNECT" else "آمادهٔ اتصال" }, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                    Surface(
                        onClick = onConnect, enabled = !connecting,
                        modifier = Modifier.size(126.dp).graphicsLayer { scaleX = if (connecting) 1f else pulse; scaleY = if (connecting) 1f else pulse },
                        shape = CircleShape, color = accent, shadowElevation = 18.dp
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Wifi, null, tint = FlagBg, modifier = Modifier.size(31.dp))
                                Text(if (connected) (if (english) "STOP" else "قطع") else if (connecting) "..." else (if (english) "CONNECT" else "اتصال"), color = FlagBg, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .6.sp)
                            }
                        }
                    }
                    Text(if (english) "ONE TAP. YOUR PRIVATE ROUTE." else "یک لمس تا مسیر خصوصی تو", color = FlagMuted, fontSize = 8.sp, letterSpacing = .7.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        item {
            Surface(onClick = onServers, modifier = Modifier.fillMaxWidth(), color = FlagSurface, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, FlagLine)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFF1B3039), shape = RoundedCornerShape(13.dp)) {
                        Icon(Icons.Default.Public, null, tint = FlagBlue, modifier = Modifier.padding(11.dp).size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (english) "ACTIVE ROUTE" else "مسیر انتخاب‌شده", color = FlagMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        Text(server ?: if (english) "Smart route" else "مسیر هوشمند", color = FlagInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(serverCount.toString(), color = FlagLime, fontSize = 19.sp, fontWeight = FontWeight.Black)
                        Text(if (english) "ROUTES" else "سرور", color = FlagMuted, fontSize = 7.sp, letterSpacing = 1.sp)
                    }
                }
            }
            Spacer(Modifier.height(13.dp))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FlagMetricCard(Modifier.weight(1f), Icons.Default.Speed, if (english) "ENGINE" else "موتور", "XRAY", FlagBlue)
                FlagMetricCard(Modifier.weight(1f), Icons.Default.Security, if (english) "SECURITY" else "امنیت", if (english) "ENCRYPTED" else "رمزنگاری‌شده", FlagLime)
            }
            Spacer(Modifier.height(13.dp))
        }
        item {
            Surface(onClick = onActivate, modifier = Modifier.fillMaxWidth(), color = Color(0xFF17231F), shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF344A3B))) {
                Row(Modifier.padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Key, null, tint = FlagLime, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (english) "ACCESS & MEMBERSHIP" else "کلید و اشتراک", color = FlagInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(if (english) "Manage your Yeki access" else "مدیریت دسترسی اختصاصی Yeki", color = FlagMuted, fontSize = 8.sp)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = FlagLime, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FlagMetricCard(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, tint: Color) {
    Surface(modifier = modifier, color = FlagSurface, shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, FlagLine)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
                Text(label, color = FlagMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
            }
            Text(value, color = FlagInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun FlagshipBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    Surface(color = FlagBg, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = FlagLine, thickness = 1.dp)
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                val entries = listOf(
                    Triple(Tab.HOME, Icons.Default.Home, if (english) "HOME" else "خانه"),
                    Triple(Tab.SERVERS, Icons.Default.Public, if (english) "ROUTES" else "سرورها"),
                    Triple(Tab.SUBSCRIPTION, Icons.Default.Key, if (english) "ACCESS" else "اشتراک"),
                    Triple(Tab.SETTINGS, Icons.Default.Tune, if (english) "SETTINGS" else "تنظیمات")
                )
                entries.forEach { (tab, icon, label) ->
                    val selected = current == tab
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).clickable { onSelect(tab) }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.width(22.dp).height(2.dp).clip(CircleShape).background(if (selected) FlagLime else Color.Transparent))
                        Icon(icon, null, tint = if (selected) FlagLime else FlagMuted, modifier = Modifier.size(18.dp))
                        Text(label, color = if (selected) FlagInk else FlagMuted, fontSize = 7.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, letterSpacing = .3.sp)
                    }
                }
            }
        }
    }
}
