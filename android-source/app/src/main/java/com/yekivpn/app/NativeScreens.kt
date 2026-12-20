package com.yekivpn.app

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NBg = Color(0xFF080D12)
private val NSurface = Color(0xFF111A22)
private val NSurface2 = Color(0xFF18242E)
private val NLine = Color(0xFF263642)
private val NText = Color(0xFFF3F7FA)
private val NMuted = Color(0xFF91A2AE)
private val NAccent = Color(0xFF4DE0B2)
private val NBlue = Color(0xFF63B8FF)
private val NOrange = Color(0xFFFFB45C)
private fun nLabel(en: Boolean, fa: String, us: String) = if (en) us else fa

@Composable
private fun NTitle(text: String, sub: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text, color = NText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.5).sp)
        if (sub != null) Text(sub, color = NMuted, fontSize = 12.sp)
    }
}
@Composable
private fun NSection(text: String) {
    Text(text, color = NMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
}
@Composable
private fun NCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(NSurface).border(1.dp, NLine.copy(alpha = .8f), RoundedCornerShape(22.dp))
        .padding(16.dp), content = content)
}

@Composable
internal fun AtelierHeader(english: Boolean) {
    Row(Modifier.fillMaxWidth().background(NBg).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(NAccent, NBlue))), contentAlignment = Alignment.Center) {
            Text("Y", color = NBg, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text("YEKI VPN", color = NText, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
            Text(nLabel(english, "اتصال خصوصی و امن", "PRIVATE CONNECTION"), color = NMuted, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(9.dp).clip(CircleShape).background(NAccent))
        Spacer(Modifier.width(7.dp))
        Text("SECURE", color = NMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AtelierHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val pulse = rememberInfiniteTransition(label = "native-pulse")
    val rotation by pulse.animateFloat(0f, 360f, infiniteRepeatable(tween(16000), RepeatMode.Restart), label = "ring")
    LazyColumn(Modifier.fillMaxSize().background(NBg),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "سلام، خوش اومدی", "WELCOME BACK"), color = NAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "آماده‌ای وصل شی؟", "Ready to connect?"), color = NText, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                Icon(Icons.Default.Shield, null, tint = NAccent, modifier = Modifier.size(27.dp))
            }
        }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF142D35), Color(0xFF10202B), Color(0xFF111A22))))
                .border(1.dp, Color(0xFF31505A), RoundedCornerShape(28.dp)).padding(vertical = 22.dp),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(222.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize().rotate(rotation)) {
                            drawCircle(NLine, style = Stroke(1.dp.toPx()))
                            drawArc(Brush.sweepGradient(listOf(Color.Transparent, NAccent, NBlue, Color.Transparent)),
                                -75f, 110f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                            for (i in 0 until 36) {
                                val angle = Math.toRadians(i * 10.0)
                                val radius = size.minDimension * .47f
                                val x = center.x + kotlin.math.cos(angle).toFloat() * radius
                                val y = center.y + kotlin.math.sin(angle).toFloat() * radius
                                drawCircle(if (i % 3 == 0) NAccent else NMuted.copy(alpha = .3f),
                                    if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx(), androidx.compose.ui.geometry.Offset(x,y))
                            }
                        }
                        Box(Modifier.size(164.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF263F4B), Color(0xFF101A22))))
                            .border(1.dp, NAccent.copy(alpha = .6f), CircleShape)
                            .clickable(onClick = onConnect), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (connected) Icons.Default.Check else Icons.Default.PowerSettingsNew, null,
                                    tint = if (connected) NAccent else NText, modifier = Modifier.size(38.dp))
                                Text(when {
                                    connected -> nLabel(english, "متصل", "CONNECTED")
                                    connecting -> nLabel(english, "در حال اتصال", "CONNECTING")
                                    connectionStatus == "error" -> nLabel(english, "تلاش دوباره", "RETRY")
                                    else -> nLabel(english, "اتصال", "CONNECT")
                                }, color = NText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(when {
                        connected -> nLabel(english, "اتصال امن برقرار است", "YOUR CONNECTION IS PROTECTED")
                        connecting -> nLabel(english, "در حال برقراری تونل امن", "ESTABLISHING SECURE TUNNEL")
                        else -> nLabel(english, "برای شروع، دکمه را لمس کن", "TAP THE BUTTON TO GET STARTED")
                    }, color = NMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        item {
            NCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(NSurface2), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Public, null, tint = NBlue)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        NSection(nLabel(english, "سرور انتخاب‌شده", "SELECTED SERVER"))
                        Text(server ?: nLabel(english, "اتصال هوشمند", "Smart connect"), color = NText,
                            fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = onServers) { Text(nLabel(english, "تغییر", "CHANGE"), color = NAccent) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                NCard(Modifier.weight(1f)) {
                    Icon(Icons.Default.Dns, null, tint = NBlue, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(serverCount.toString(), color = NText, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                    Text(nLabel(english, "سرور در دسترس", "AVAILABLE SERVERS"), color = NMuted, fontSize = 10.sp)
                }
                NCard(Modifier.weight(1f)) {
                    Icon(Icons.Default.Lock, null, tint = NAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(nLabel(english, "فعال", "ACTIVE"), color = NText, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text(nLabel(english, "حفاظت اتصال", "CONNECTION PRIVACY"), color = NMuted, fontSize = 10.sp)
                }
            }
        }
        item {
            OutlinedButton(onClick = onActivate, modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(17.dp), border = androidx.compose.foundation.BorderStroke(1.dp, NLine)) {
                Icon(Icons.Default.VpnKey, null, tint = NAccent)
                Spacer(Modifier.width(9.dp))
                Text(nLabel(english, "مدیریت اشتراک و کلید فعال‌سازی", "MANAGE SUBSCRIPTION & KEY"), color = NText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun AtelierServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?,
    vpnStatus: String, favorites: Set<String>, onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit, onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().background(NBg).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                NTitle(nLabel(english, "انتخاب سرور", "Choose server"), nLabel(english, "نزدیک‌ترین مسیر را انتخاب کن", "Pick the route that works best"))
            }
            IconButton(onClick = onRefresh, enabled = !refreshing) {
                if (refreshing) CircularProgressIndicator(Modifier.size(22.dp), color = NAccent, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, null, tint = NAccent)
            }
        }
        Spacer(Modifier.height(14.dp))
        NCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = NAccent, modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "انتخاب هوشمند", "Smart selection"), color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "بهترین سرور بر اساس پینگ", "Best available latency"), color = NMuted, fontSize = 11.sp)
                }
                RadioButton(selected == "smart", onClick = { onSelect("smart") }, colors = RadioButtonDefaults.colors(selectedColor = NAccent))
            }
        }
        Spacer(Modifier.height(13.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NSection(nLabel(english, "همه سرورها", "ALL SERVERS"))
            Spacer(Modifier.weight(1f))
            Text("${servers.size}  •  ${nLabel(english, "سرور", "NODES")}", color = NMuted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (servers.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Dns, null, tint = NMuted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(nLabel(english, "هنوز سروری دریافت نشده", "No servers loaded yet"), color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "اشتراک را فعال و فهرست را تازه‌سازی کن", "Activate a subscription and refresh"), color = NMuted, fontSize = 11.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(servers, key = { it.tag }) { item ->
                    val chosen = selected == item.tag
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(if (chosen) Color(0xFF15352F) else NSurface)
                        .border(1.dp, if (chosen) NAccent.copy(alpha = .65f) else NLine, RoundedCornerShape(18.dp))
                        .clickable { onSelect(item.tag) }.padding(horizontal = 13.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(NSurface2), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Public, null, tint = if (chosen) NAccent else NBlue)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.name, color = NText, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.protocol, color = NMuted, fontSize = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(item.latencyMs?.let { "${it} ms" } ?: if (item.online == false) "—" else "…",
                                color = when { item.online == false -> NOrange; (item.latencyMs ?: 9999) < 180 -> NAccent; else -> NBlue },
                                fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(when (item.online) { true -> nLabel(english, "آنلاین", "ONLINE"); false -> nLabel(english, "آفلاین", "OFFLINE"); null -> nLabel(english, "نامشخص", "UNKNOWN") }, color = NMuted, fontSize = 9.sp)
                        }
                        IconButton(onClick = { onToggleFavorite(item.tag) }) {
                            Icon(if (item.tag in favorites) Icons.Default.Star else Icons.Default.StarBorder, null,
                                tint = if (item.tag in favorites) NOrange else NMuted)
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
    LazyColumn(Modifier.fillMaxSize().background(NBg), contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { NTitle(nLabel(english, "اشتراک من", "My subscription"), nLabel(english, "کلید خریداری‌شده را وارد و فعال کن", "Activate your purchased Yeki key")) }
        item {
            NCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, null, tint = NAccent, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(nLabel(english, "فعال‌سازی با کلید Yeki", "Activate with Yeki key"), color = NText, fontWeight = FontWeight.Bold)
                        Text(nLabel(english, "کلید را از ربات تلگرام دریافت کن", "Get your key from the Telegram bot"), color = NMuted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(15.dp))
                OutlinedTextField(value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = NMuted) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NText, unfocusedTextColor = NText, focusedBorderColor = NAccent,
                        unfocusedBorderColor = NLine, cursorColor = NAccent))
                if (activationError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(activationError, color = Color(0xFFFF8C83), fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onActivate, enabled = !activating && key.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(51.dp), shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NAccent, contentColor = NBg)) {
                    if (activating) CircularProgressIndicator(Modifier.size(20.dp), color = NBg, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Default.LockOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text(nLabel(english, "فعال‌سازی اشتراک", "ACTIVATE SUBSCRIPTION"), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        item {
            NSection(nLabel(english, "اشتراک‌های ذخیره‌شده", "SAVED SUBSCRIPTIONS"))
        }
        if (subscriptions.isEmpty()) {
            item {
                NCard {
                    Text(nLabel(english, "هنوز اشتراکی اضافه نکردی", "No subscription added yet"), color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "بعد از فعال‌سازی، اطلاعات اشتراک اینجا نمایش داده می‌شود.", "Your subscription details will appear here after activation."), color = NMuted, fontSize = 11.sp)
                }
            }
        } else {
            items(subscriptions, key = { it.id }) { item ->
                val isSelected = selectedSubscriptionId == item.id
                NCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, null, tint = if (isSelected) NAccent else NBlue)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.serviceName, color = NText, fontWeight = FontWeight.Bold)
                            Text("${item.trafficGb} GB", color = NMuted, fontSize = 11.sp)
                        }
                        if (!isSelected) TextButton(onClick = { onSelectSubscription(item.id) }) { Text(nLabel(english, "انتخاب", "SELECT"), color = NAccent) }
                        IconButton(onClick = { onRemoveSubscription(item.id) }) { Icon(Icons.Default.DeleteOutline, null, tint = NMuted) }
                    }
                    if (isSelected && usage != null) {
                        Spacer(Modifier.height(12.dp))
                        val fraction = (usage.used.toFloat() / usage.total.coerceAtLeast(1L)).coerceIn(0f,1f)
                        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                            color = NAccent, trackColor = NSurface2)
                        Spacer(Modifier.height(7.dp))
                        Text("${String.format("%.1f", usage.remaining / 1073741824.0)} GB  ${nLabel(english, "باقی‌مانده", "remaining")}",
                            color = NAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (activation != null) {
            item {
                OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, NLine)) {
                    Text(nLabel(english, "پاک کردن کلید واردشده", "CLEAR KEY"), color = NMuted)
                }
            }
        }
    }
}

@Composable
internal fun AtelierSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(NBg).padding(18.dp)) {
        NTitle(nLabel(english, "تنظیمات", "Settings"), nLabel(english, "شخصی‌سازی تجربه YekiVPN", "Customize your YekiVPN experience"))
        Spacer(Modifier.height(18.dp))
        NCard {
            NSection(nLabel(english, "عمومی", "GENERAL"))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clickable(onClick = onLanguage).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Language, null, tint = NBlue)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "زبان برنامه", "App language"), color = NText, fontWeight = FontWeight.Bold)
                    Text(if (english) "English" else "فارسی", color = NMuted, fontSize = 11.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = NMuted)
            }
            Divider(color = NLine)
            Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, null, tint = NAccent)
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "ظاهر برنامه", "Appearance"), color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "پوستهٔ تیره", "Dark theme"), color = NMuted, fontSize = 11.sp)
                }
                Switch(checked = selectedTheme == "light", onCheckedChange = { onTheme(if (it) "light" else "yeki") },
                    colors = SwitchDefaults.colors(checkedThumbColor = NBg, checkedTrackColor = NAccent))
            }
        }
        Spacer(Modifier.height(13.dp))
        NCard {
            NSection(nLabel(english, "درباره برنامه", "ABOUT"))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(NSurface2), contentAlignment = Alignment.Center) {
                    Text("Y", color = NAccent, fontWeight = FontWeight.Black, fontSize = 23.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("YekiVPN", color = NText, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "نسخهٔ اندروید", "Android application"), color = NMuted, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("0.9.6", color = NMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun AtelierBottomNavigation(current: Tab, english: Boolean, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = Color(0xFF0D151C), contentColor = NText,
        tonalElevation = 0.dp, modifier = Modifier.border(width = 1.dp, color = NLine.copy(alpha = .7f))) {
        val entries = listOf(
            Triple(Tab.HOME, Icons.Default.Home, nLabel(english, "خانه", "Home")),
            Triple(Tab.SERVERS, Icons.Default.Dns, nLabel(english, "سرورها", "Servers")),
            Triple(Tab.SUBSCRIPTION, Icons.Default.CreditCard, nLabel(english, "اشتراک", "Plan")),
            Triple(Tab.SETTINGS, Icons.Default.Settings, nLabel(english, "تنظیمات", "Settings"))
        )
        entries.forEach { (tab, icon, label) ->
            NavigationBarItem(selected = current == tab, onClick = { onSelect(tab) }, icon = { Icon(icon, null) },
                label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = NAccent, selectedTextColor = NAccent,
                    indicatorColor = Color(0xFF1A3934), unselectedIconColor = NMuted, unselectedTextColor = NMuted))
        }
    }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    val transition = rememberInfiniteTransition(label = "startup")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(2400), RepeatMode.Restart), label = "startup-ring")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF10242B), NBg, NBg))),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(118.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().rotate(angle)) {
                    drawCircle(NLine, style = Stroke(2.dp.toPx()))
                    drawArc(NAccent, -80f, 100f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(NBlue, 4.dp.toPx(), androidx.compose.ui.geometry.Offset(center.x, center.y-size.minDimension*.48f))
                }
                Box(Modifier.size(82.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(NAccent,NBlue))),
                    contentAlignment = Alignment.Center) {
                    Text("Y", color = NBg, fontSize = 48.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("YEKI VPN", color = NText, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.height(7.dp))
            Text(nLabel(english, "در حال آماده‌سازی اتصال امن", "PREPARING YOUR SECURE CONNECTION"), color = NMuted, fontSize = 10.sp, letterSpacing = .8.sp)
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(modifier = Modifier.width(150.dp).height(3.dp).clip(CircleShape),
                color = NAccent, trackColor = NLine)
        }
    }
}
