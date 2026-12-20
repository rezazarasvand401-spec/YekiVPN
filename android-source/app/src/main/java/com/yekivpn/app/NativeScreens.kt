package com.yekivpn.app

import androidx.compose.animation.core.*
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

private val NBg = Color(0xFF090D0D)
private val NPanel = Color(0xFF151D1B)
private val NPanelRaised = Color(0xFF202B27)
private val NLine = Color(0xFF303D37)
private val NText = Color(0xFFF3F5EE)
private val NMuted = Color(0xFF9AA79F)
private val NAccent = Color(0xFFC8F36A)
private val NBlue = Color(0xFF68DCCB)
private val NOrange = Color(0xFFFFA477)
private val NRed = Color(0xFFFF7770)

private fun nLabel(en: Boolean, fa: String, us: String) = if (en) us else fa

@Composable
private fun NTitle(text: String, sub: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, color = NText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.5).sp)
        if (sub != null) Text(sub, color = NMuted, fontSize = 11.sp)
    }
}

@Composable
internal fun AtelierHeader(english: Boolean) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(start = 21.dp, end = 20.dp, top = 13.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).shadow(8.dp, RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(NAccent, Color(0xFF8FCA69)))), contentAlignment = Alignment.Center) {
            Text("Y", color = Color(0xFF111810), fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("YEKI", color = NText, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp)
            Text(nLabel(english, "شبکهٔ خصوصی", "PRIVATE NETWORK"), color = NMuted, fontSize = 8.sp, letterSpacing = 1.3.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(CircleShape).background(NPanel).border(1.dp, NLine, CircleShape)
            .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(NAccent))
            Text("ANDROID", color = NMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
internal fun AtelierHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val transition = rememberInfiniteTransition(label = "yeki-core")
    val rotation by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(24000), RepeatMode.Restart), label = "orbit")
    val pulse by transition.animateFloat(.985f, 1.025f, infiniteRepeatable(tween(1450), RepeatMode.Reverse), label = "core-pulse")
    val accent = if (connected) NAccent else if (connecting) NBlue else if (failed) NRed else NAccent

    LazyColumn(Modifier.fillMaxSize().background(NBg),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 15.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(nLabel(english, "کنترل اتصال", "CONNECTION CONTROL"), color = NAccent,
                        fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                    Text(nLabel(english, "اینترنت، با مسیر خودت.", "Your route. Your rules."),
                        color = NText, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
                    Text(nLabel(english, "یک لمس تا شبکهٔ خصوصی Yeki فاصله داری.", "One touch to your private Yeki network."),
                        color = NMuted, fontSize = 10.sp)
                }
                Text("01", color = NLine, fontSize = 34.sp, fontWeight = FontWeight.Black)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(238.dp).graphicsLayer {
                    scaleX = if (connected || connecting) pulse else 1f
                    scaleY = if (connected || connecting) pulse else 1f
                }.clickable(onClick = onConnect), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = center
                        drawCircle(NPanel, radius = size.minDimension * .47f)
                        drawCircle(NLine, radius = size.minDimension * .465f, style = Stroke(1.dp.toPx()))
                        drawCircle(NLine.copy(alpha = .55f), radius = size.minDimension * .385f, style = Stroke(1.dp.toPx()))
                        drawArc(Brush.sweepGradient(listOf(accent.copy(alpha = .04f), accent, NBlue, accent.copy(alpha = .04f))),
                            -90f, if (connected) 310f else 236f, false,
                            topLeft = androidx.compose.ui.geometry.Offset(size.width * .07f, size.height * .07f),
                            size = androidx.compose.ui.geometry.Size(size.width * .86f, size.height * .86f),
                            style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                        rotate(rotation, c) {
                            drawCircle(accent, 4.dp.toPx(), androidx.compose.ui.geometry.Offset(c.x, size.height * .045f))
                            drawCircle(NBlue, 2.dp.toPx(), androidx.compose.ui.geometry.Offset(c.x, size.height * .955f))
                        }
                        for (i in 0 until 36) rotate(i * 10f, c) {
                            drawLine(if (i % 3 == 0) NMuted.copy(alpha = .7f) else NLine,
                                androidx.compose.ui.geometry.Offset(c.x, size.height * .025f),
                                androidx.compose.ui.geometry.Offset(c.x, size.height * if (i % 3 == 0) .055f else .04f),
                                if (i % 3 == 0) 1.5.dp.toPx() else 1.dp.toPx())
                        }
                    }
                    Box(Modifier.size(154.dp).shadow(18.dp, CircleShape).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF303D31), Color(0xFF141C18))))
                        .border(1.dp, accent.copy(alpha = .65f), CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(118.dp).shadow(10.dp, CircleShape).clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xFFD8FF8D), NAccent, Color(0xFF91C74F))))
                            .border(1.dp, Color.White.copy(alpha = .25f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(if (connected) Icons.Default.Shield else Icons.Default.Public, null,
                                tint = Color(0xFF15200F), modifier = Modifier.size(42.dp))
                        }
                    }
                    Box(Modifier.align(Alignment.BottomCenter).offset(y = 7.dp).clip(CircleShape)
                        .background(NBg).border(1.dp, NLine, CircleShape).padding(horizontal = 13.dp, vertical = 6.dp)) {
                        Text(when {
                            connected -> nLabel(english, "محافظت فعال", "PROTECTED")
                            connecting -> nLabel(english, "در حال اتصال", "CONNECTING")
                            failed -> nLabel(english, "اتصال ناموفق", "FAILED")
                            else -> nLabel(english, "آمادهٔ اتصال", "READY TO CONNECT")
                        }, color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .7.sp)
                    }
                }
                Spacer(Modifier.height(15.dp))
                Text(when {
                    connected -> nLabel(english, "متصل هستی", "YOU ARE CONNECTED")
                    connecting -> nLabel(english, "در حال ساخت تونل امن", "BUILDING SECURE TUNNEL")
                    failed -> nLabel(english, "اتصال برقرار نشد", "CONNECTION FAILED")
                    else -> nLabel(english, "برای اتصال لمس کن", "TAP TO CONNECT")
                }, color = NText, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                Text(if (connected) nLabel(english, "ترافیک دستگاه از مسیر انتخابی عبور می‌کند.", "Device traffic is routed through your selected server.")
                    else nLabel(english, "اتصال با یک لمس شروع یا متوقف می‌شود.", "Start or stop your secure route with one touch."),
                    color = NMuted, fontSize = 10.sp)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(NPanel)
                .border(1.dp, NLine, RoundedCornerShape(19.dp)).padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(nLabel(english, "مسیر فعلی", "CURRENT ROUTE"), color = NMuted, fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(server ?: nLabel(english, "اتصال هوشمند", "Smart connect"), color = NText, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(nLabel(english, "انتخاب خودکار یا دستی سرور", "Automatic or manual server selection"),
                        color = NMuted, fontSize = 9.sp)
                }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(NPanelRaised), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Public, null, tint = NAccent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onServers) {
                    Text(nLabel(english, "تغییر", "CHANGE"), color = NAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF111714))
                .border(1.dp, NLine.copy(alpha = .7f), RoundedCornerShape(18.dp)).padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(serverCount.toString(), color = NText, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text(nLabel(english, "سرور در اشتراک", "SERVERS IN PLAN"), color = NMuted, fontSize = 8.sp, letterSpacing = .8.sp)
                }
                Box(Modifier.width(1.dp).height(32.dp).background(NLine))
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Default.VerifiedUser, null, tint = NBlue, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
                TextButton(onClick = onActivate) {
                    Text(nLabel(english, "مدیریت اشتراک", "MANAGE PLAN"), color = NBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
        Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                NTitle(nLabel(english, "مقصدها", "LOCATIONS"))
                Text(lastSync?.let { nLabel(english, "همگام‌سازی " + it, "Synced " + it) }
                    ?: nLabel(english, "سرورهای اشتراک تو", "Servers included in your plan"), color = NMuted, fontSize = 10.sp)
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(21.dp), color = NAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, nLabel(english, "تازه‌سازی", "Refresh"), tint = NAccent)
            }
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") {
            Text(nLabel(english, "برای اندازه‌گیری تأخیر تازه، ابتدا اتصال را قطع کن.", "Disconnect to measure fresh TCP latency."),
                color = NOrange, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 21.dp, vertical = 5.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nLabel(english, "انتخاب مسیر", "ROUTE SELECTION"), color = NMuted,
                fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Spacer(Modifier.weight(1f))
            Text(servers.count { it.online == true }.toString() + " / " + servers.size.toString() + " " +
                nLabel(english, "در دسترس", "REACHABLE"), color = NAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp).clip(RoundedCornerShape(17.dp))
            .background(NPanelRaised).border(1.dp, if (selected == "smart") NAccent.copy(alpha = .7f) else NLine, RoundedCornerShape(17.dp))
            .clickable { onSelect("smart") }.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF35452E)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.AutoAwesome, null, tint = NAccent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(nLabel(english, "انتخاب هوشمند", "SMART ROUTE"), color = NText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(nLabel(english, "بهترین سرورِ در دسترس", "Best reachable server"), color = NMuted, fontSize = 9.sp)
            }
            if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = NAccent)
            else RadioButton(false, onClick = { onSelect("smart") })
        }
        if (servers.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Default.Dns, null, tint = NMuted, modifier = Modifier.size(38.dp))
                    Text(nLabel(english, "فهرست سرورها خالی است", "No servers loaded"), color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "اشتراک را تازه‌سازی کن تا مقصدها دریافت شوند.", "Refresh your subscription to load locations."),
                        color = NMuted, fontSize = 10.sp)
                    Button(onClick = onRefresh, enabled = !refreshing,
                        colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) {
                        Text(nLabel(english, "دریافت سرورها", "LOAD SERVERS"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 9.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(servers, key = { it.tag }) { item ->
                    val chosen = selected == item.tag
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                        .background(if (chosen) Color(0xFF1D2A22) else NPanel)
                        .border(1.dp, if (chosen) NAccent.copy(alpha = .55f) else NLine.copy(alpha = .7f), RoundedCornerShape(15.dp))
                        .clickable { onSelect(item.tag) }.padding(start = 12.dp, end = 7.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(NPanelRaised), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Public, null, tint = if (chosen) NAccent else NBlue, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.name, color = NText, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.protocol + "  •  " + when (item.online) {
                                true -> nLabel(english, "قابل دسترسی", "REACHABLE")
                                false -> nLabel(english, "پاسخ نمی‌دهد", "UNREACHABLE")
                                null -> nLabel(english, "بررسی نشده", "NOT TESTED")
                            }, color = NMuted, fontSize = 8.sp)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.latencyMs?.let { it.toString() + " ms" } ?: "—",
                                color = when { item.online == true -> NAccent; item.online == false -> NOrange; else -> NMuted },
                                fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text("TCP", color = NMuted, fontSize = 7.sp, letterSpacing = 1.sp)
                        }
                        RadioButton(chosen, onClick = { onSelect(item.tag) })
                        IconButton(onClick = { onToggleFavorite(item.tag) }, modifier = Modifier.size(34.dp)) {
                            Icon(if (item.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null,
                                tint = if (item.tag in favorites) NOrange else NMuted, modifier = Modifier.size(17.dp))
                        }
                    }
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
    Column(Modifier.fillMaxSize().background(NBg).padding(horizontal = 20.dp, vertical = 17.dp)) {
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
        Spacer(Modifier.weight(1f))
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
