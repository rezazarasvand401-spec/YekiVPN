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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// YEKI / TRANSMISSION — a complete editorial visual language, not a dashboard.
private val P = Color(0xFF080C0B)
private val I = Color(0xFFF3F5EF)
private val M = Color(0xFFA3ADA5)
private val L = Color(0xFF2B3830)
private val B = Color(0xFFB7F36B)
private val A = Color(0xFF69DDBD)
private val W = Color(0xFF141A17)
private val R = Color(0xFFFF557F)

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
@Composable private fun K(text: String, color: Color = M) {
    Text(text, color = color, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
}
@Composable private fun Line() { Box(Modifier.fillMaxWidth().height(1.dp).background(L)) }
@Composable private fun Heading(text: String, sub: String? = null) {
    Text(text, color = I, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.5).sp)
    if (sub != null) Text(sub, color = M, fontSize = 10.sp, lineHeight = 15.sp)
}

@Composable
internal fun AtelierHeader(english: Boolean) {
 Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B)))).padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
  Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(B),contentAlignment=Alignment.Center) {
   Text("Y/",color=P,fontSize=19.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp)
  }
  Spacer(Modifier.width(10.dp))
  Column { Text("YEKI VPN",color=I,fontSize=15.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp); Text(nLabel(english,"اتصال خصوصی تو","YOUR PRIVATE CONNECTION"),color=M,fontSize=8.sp) }
  Spacer(Modifier.weight(1f)); Box(Modifier.size(8.dp).clip(CircleShape).background(A))
 }
}

@Composable
private fun ConnectStamp(active: Boolean, busy: Boolean, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "stamp").animateFloat(.94f, 1f,
        infiniteRepeatable(tween(950), RepeatMode.Reverse), label = "pulse")
    Box(Modifier.size(116.dp).graphicsLayer { scaleX = if (busy) pulse else 1f; scaleY = if (busy) pulse else 1f }
        .clip(CircleShape).background(A).border(1.dp, I, CircleShape)
        .clickable(enabled = !busy, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(9.dp)) {
            drawCircle(I.copy(alpha = .15f), style = Stroke(1.dp.toPx()))
            drawArc(B, -90f, if (active) 300f else 118f, false, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(if (active) Icons.Default.Power else Icons.Default.ArrowUpward, null, tint = B, modifier = Modifier.size(31.dp))
            Text(if (active) "LIVE" else if (busy) "LINKING" else "CONNECT", color = B, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
    }
}

@Composable
internal fun AtelierHomeScreen(english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
 onServers: () -> Unit, onActivate: () -> Unit, onConnect: () -> Unit, servers: List<ServerEntry> = emptyList(), onSelectServer: (String) -> Unit = {}) {
 val connected=connectionStatus=="connected"; val busy=connectionStatus=="connecting"; val failed=connectionStatus=="error"
 val accent=if(connected) A else if(failed) R else B
 LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B)))),contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
  item { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
    Text(nLabel(english,"خوش اومدی","WELCOME BACK"),color=B,fontSize=10.sp,fontWeight=FontWeight.Bold)
    Text(nLabel(english,"اتصال تو آماده‌ست","YOUR CONNECTION"),color=I,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
    Text(nLabel(english,"سرور رو انتخاب کن و وصل شو.","Choose a route and connect."),color=M,fontSize=11.sp)
   }; Icon(Icons.Default.Shield,null,tint=A,modifier=Modifier.size(30.dp))
  } }
  item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(W).border(1.dp,L,RoundedCornerShape(28.dp)).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Text(nLabel(english,"وضعیت اتصال","CONNECTION"),color=M,fontSize=10.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.weight(1f))
    Box(Modifier.size(7.dp).clip(CircleShape).background(accent)); Spacer(Modifier.width(5.dp))
    Text(if(connected)nLabel(english,"محافظت فعاله","PROTECTED") else if(busy)nLabel(english,"در حال اتصال","CONNECTING") else if(failed)nLabel(english,"خطا","ERROR") else nLabel(english,"آماده","READY"),color=accent,fontSize=9.sp,fontWeight=FontWeight.Bold)
   }
   Box(Modifier.size(190.dp),contentAlignment=Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) { drawCircle(accent.copy(alpha=.07f),size.minDimension*.49f); drawCircle(accent.copy(alpha=.32f),size.minDimension*.43f,style=Stroke(2.dp.toPx())); drawArc(accent,-90f,if(connected)330f else 115f,false,style=Stroke(4.dp.toPx(),cap=StrokeCap.Round)) }
    Surface(onClick=onConnect,enabled=!busy,shape=CircleShape,color=accent,modifier=Modifier.size(126.dp),shadowElevation=10.dp) {
     Box(contentAlignment=Alignment.Center) { Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
      if(busy) CircularProgressIndicator(Modifier.size(30.dp),color=P,strokeWidth=2.dp) else Icon(if(connected)Icons.Default.PowerOff else Icons.Default.PowerSettingsNew,null,tint=P,modifier=Modifier.size(34.dp))
      Text(if(connected)nLabel(english,"قطع اتصال","DISCONNECT") else nLabel(english,"اتصال","CONNECT"),color=P,fontSize=12.sp,fontWeight=FontWeight.Black)
     } }
    }
   }
   Text(if(connected)nLabel(english,"اتصال VPN برقرار است","VPN TUNNEL IS ACTIVE") else if(busy)nLabel(english,"در حال ساخت تونل امن","BUILDING SECURE TUNNEL") else if(failed)nLabel(english,"اتصال برقرار نشد؛ دوباره تلاش کن","CONNECTION FAILED") else nLabel(english,"برای شروع دکمه را بزن","TAP TO START"),color=M,fontSize=10.sp)
   Divider(color=L)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
    Column(horizontalAlignment=Alignment.CenterHorizontally){Text(nLabel(english,"سرورها","SERVERS"),color=M,fontSize=9.sp);Text(serverCount.toString(),color=I,fontSize=16.sp,fontWeight=FontWeight.Bold)}
    Column(horizontalAlignment=Alignment.CenterHorizontally){Text(nLabel(english,"موتور","ENGINE"),color=M,fontSize=9.sp);Text("XRAY",color=I,fontSize=13.sp,fontWeight=FontWeight.Bold)}
    Column(horizontalAlignment=Alignment.CenterHorizontally){Text(nLabel(english,"رمزگذاری","ROUTE"),color=M,fontSize=9.sp);Text("ACTIVE",color=A,fontSize=11.sp,fontWeight=FontWeight.Bold)}
   }
  } }
  item { Row(verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)){Text(nLabel(english,"سرور انتخاب‌شده","SELECTED SERVER"),color=M,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(server?:nLabel(english,"انتخاب هوشمند","Smart Connect"),color=I,fontSize=16.sp,fontWeight=FontWeight.Bold)}
   TextButton(onClick=onServers){Text(nLabel(english,"تغییر","CHANGE"),color=B)}
  } }
  item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
   Surface(onClick=onServers,modifier=Modifier.weight(1f),color=W,shape=RoundedCornerShape(18.dp),border=androidx.compose.foundation.BorderStroke(1.dp,L)) {
    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.Public,null,tint=B,modifier=Modifier.size(23.dp));Text(nLabel(english,"سرورهای اشتراکی","PREMIUM SERVERS"),color=I,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"از اشتراک تلگرام","FROM TELEGRAM KEY"),color=M,fontSize=9.sp)}
   }
   Surface(onClick=onActivate,modifier=Modifier.weight(1f),color=W,shape=RoundedCornerShape(18.dp),border=androidx.compose.foundation.BorderStroke(1.dp,L)) {
    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.Key,null,tint=A,modifier=Modifier.size(23.dp));Text(nLabel(english,"مدیریت اشتراک","MEMBERSHIP"),color=I,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"کلید و حجم مصرفی","KEY & DATA USAGE"),color=M,fontSize=9.sp)}
   }
  } }
 }
}

@Composable
internal fun AtelierServersScreen(
    english: Boolean, selected: String, servers: List<ServerEntry>, refreshing: Boolean, lastSync: String?,
    vpnStatus: String, favorites: Set<String>, onToggleFavorite: (String) -> Unit, onRefresh: () -> Unit,
    onSelect: (String) -> Unit, syncError: String? = null
) {
    var search by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    val filtered = remember(servers, search, favorites, onlyFavorites) {
        servers.filter {
            (search.isBlank() || it.name.contains(search, true) || it.tag.contains(search, true) ||
                it.protocol.contains(search, true) || it.host.contains(search, true)) &&
                (!onlyFavorites || it.tag in favorites)
        }
    }
    val online = servers.count { it.online == true }
    val offline = servers.count { it.online == false }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B))))) {
        Column(Modifier.padding(horizontal = 18.dp).padding(top = 13.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            K("YEKI / PAID ROUTES", B)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "سرورهای اختصاصی", "SUBSCRIPTION SERVERS"), color = I, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(nLabel(english, "سرورهای فعال‌شده با کلید اشتراک تو در این بخش نمایش داده می‌شوند.", "Your activated subscription servers appear here."), color = M, fontSize = 10.sp)
                }
                IconButton(onClick = onRefresh, enabled = !refreshing) {
                    if (refreshing) CircularProgressIndicator(Modifier.size(19.dp), color = B, strokeWidth = 2.dp)
                    else Icon(Icons.Default.Refresh, null, tint = B)
                }
            }
            if (lastSync != null) Text(nLabel(english, "آخرین همگام‌سازی: ", "Last synced: ") + lastSync, color = M, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(
                Triple(servers.size.toString(), nLabel(english, "کل سرورها", "TOTAL"), I),
                Triple(online.toString(), nLabel(english, "در دسترس", "ONLINE"), B),
                Triple(offline.toString(), nLabel(english, "قطع", "OFFLINE"), R)
            ).forEach { metric ->
                Surface(Modifier.weight(1f), color = W, shape = RoundedCornerShape(13.dp), border = androidx.compose.foundation.BorderStroke(1.dp, L)) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                        Text(metric.first, color = metric.third, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text(metric.second, color = M, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        OutlinedTextField(
            value = search, onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp),
            placeholder = { Text(nLabel(english, "جست‌وجوی نام، کشور یا پروتکل", "Search name, location or protocol"), color = M, fontSize = 10.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = B) },
            trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null, tint = M) } },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = I, unfocusedTextColor = I, cursorColor = B,
                focusedBorderColor = B, unfocusedBorderColor = L, focusedContainerColor = W, unfocusedContainerColor = W)
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nLabel(english, "انتخاب سرور", "CHOOSE A SERVER"), color = I, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onlyFavorites = !onlyFavorites }) {
                Icon(if (onlyFavorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (onlyFavorites) R else B, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(nLabel(english, "علاقه‌مندی‌ها", "FAVORITES"), color = B, fontSize = 9.sp)
            }
        }
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp).clickable { onSelect("smart") },
            color = if (selected == "smart") Color(0xFF203027) else W,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (selected == "smart") B else L)
        ) {
            Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = B, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "انتخاب خودکار", "AUTO SELECT"), color = I, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "برنامه یک سرور در دسترس را انتخاب می‌کند.", "The app chooses an available server."), color = M, fontSize = 9.sp)
                }
                if (selected == "smart") Icon(Icons.Default.CheckCircle, null, tint = B)
            }
        }
        if (vpnStatus == "connected" || vpnStatus == "connecting") {
            Text(nLabel(english, "برای سنجش تأخیر جدید، ابتدا اتصال VPN را قطع کن.", "Disconnect VPN before measuring fresh latency."), color = R, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp))
        }
        if (syncError != null) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp), color = Color(0xFF351426), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(nLabel(english, "دریافت سرورها ناموفق بود", "Server sync failed"), color = R, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(syncError, color = I, fontSize = 9.sp)
                    TextButton(onClick = onRefresh, enabled = !refreshing) { Text(nLabel(english, "تلاش دوباره", "TRY AGAIN"), color = B) }
                }
            }
        }
        if (servers.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Dns, null, tint = B, modifier = Modifier.size(34.dp))
                    Text(nLabel(english, "برای نمایش سرورهای اشتراک، ابتدا اشتراک را فعال و همگام‌سازی کن.", "Activate a subscription and sync to load its servers."), color = M, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 30.dp))
                    Button(onClick = onRefresh, enabled = !refreshing) { Text(nLabel(english, "دریافت سرورها", "LOAD SERVERS")) }
                }
            }
        } else if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(nLabel(english, "سروری با این مشخصات پیدا نشد.", "No matching servers found."), color = M, fontSize = 11.sp)
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                items(filtered, key = { it.tag }) { item ->
                    val chosen = selected == item.tag
                    val rowMotion = rememberInfiniteTransition(label = "paid-node-${item.tag}")
                    val rowPulse by rowMotion.animateFloat(.992f, 1.008f,
                        infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "paid-node-pulse")
                    Row(
                        Modifier.fillMaxWidth().graphicsLayer { scaleX = if (chosen) rowPulse else 1f; scaleY = if (chosen) rowPulse else 1f }.clip(RoundedCornerShape(13.dp))
                            .background(if (chosen) Color(0xFF203027) else W)
                            .clickable { onSelect(item.tag) }.padding(horizontal = 11.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(nFlag(item.name + " " + item.tag), fontSize = 23.sp)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.name, color = I, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.protocol.uppercase() + if (item.host.isNotBlank()) "  ·  " + item.host else "", color = M, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(item.latencyMs?.let { "TCP · $it ms" } ?: "—", color = if (item.online == true) B else M, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(if (item.online == true) nLabel(english, "در دسترس", "ONLINE") else if (item.online == false) nLabel(english, "قطع", "OFFLINE") else nLabel(english, "تست‌نشده", "NOT TESTED"), color = M, fontSize = 8.sp)
                        }
                        IconButton(onClick = { onToggleFavorite(item.tag) }) {
                            Icon(if (item.tag in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (item.tag in favorites) R else M, modifier = Modifier.size(16.dp))
                        }
                        if (chosen) Icon(Icons.Default.CheckCircle, null, tint = B, modifier = Modifier.size(17.dp))
                    }
                    HorizontalDivider(color = L.copy(alpha = .7f), thickness = .6.dp)
                }
            }
        }
    }
}
private fun subscriptionBytes(value: Long): String {
    if (value < 1024L) return "$value B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var amount = value.toDouble()
    var index = -1
    do {
        amount /= 1024.0
        index++
    } while (amount >= 1024.0 && index < units.lastIndex)
    return String.format(java.util.Locale.US, "%.1f %s", amount, units[index])
}

@Composable
internal fun AtelierSubscriptionScreen(
    english: Boolean, key: String, activation: ActivationResult?, subscriptions: List<ActivationResult>,
    selectedSubscriptionId: String?, onSelectSubscription: (String) -> Unit, onRemoveSubscription: (String) -> Unit,
    usage: SubscriptionUsage?, activating: Boolean, activationError: String?, onKey: (String) -> Unit,
    onActivate: () -> Unit, onClear: () -> Unit
) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    val selected = subscriptions.firstOrNull { it.id == selectedSubscriptionId }
    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B)))),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            K("YEKI / ACCOUNT", B)
            Spacer(Modifier.height(5.dp))
            Text(nLabel(english, "اشتراک و حساب", "Subscription & account"), color = I, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(nLabel(english, "کلید، سرویس فعال و حجم مصرفی را از همین‌جا مدیریت کن.", "Manage your key, active service and data here."), color = M, fontSize = 11.sp)
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = I,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, null, tint = A, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(nLabel(english, "افزودن اشتراک", "ADD SUBSCRIPTION"), color = W, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(nLabel(english, "کلید را از ربات رسمی Yeki دریافت کن.", "Get your key from the official Yeki bot."), color = Color(0xFFB9C0BC), fontSize = 10.sp)
                        }
                    }
                    OutlinedTextField(
                        value = key, onValueChange = onKey, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("YEKI-XXXX-XXXX-XXXX", color = Color(0xFF9AA39E), fontSize = 11.sp) },
                        label = { Text(nLabel(english, "کلید فعال‌سازی", "Activation key")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = W, unfocusedTextColor = W, cursorColor = A,
                            focusedBorderColor = A, unfocusedBorderColor = Color(0xFF58615C),
                            focusedLabelColor = A, unfocusedLabelColor = Color(0xFFB9C0BC)
                        )
                    )
                    if (activationError != null) {
                        Text(activationError, color = Color(0xFFFFA18F), fontSize = 10.sp)
                    }
                    Button(
                        onClick = onActivate, enabled = !activating && key.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = A, contentColor = I)
                    ) {
                        if (activating) CircularProgressIndicator(Modifier.size(18.dp), color = I, strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Default.VerifiedUser, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(nLabel(english, "بررسی و فعال‌سازی کلید", "VERIFY & ACTIVATE"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(nLabel(english, "اشتراک‌های من", "MY SUBSCRIPTIONS"), color = I, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(nLabel(english, "هر اشتراک جداگانه سرورها و حجم خودش را دارد.", "Each subscription has its own servers and data."), color = M, fontSize = 10.sp)
                }
                Surface(color = Color(0xFF203027), shape = CircleShape) {
                    Text(subscriptions.size.toString(), Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = B, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
        if (subscriptions.isEmpty()) {
            item {
                Surface(Modifier.fillMaxWidth(), color = W, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, L)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Default.Inventory2, null, tint = B, modifier = Modifier.size(30.dp))
                        Text(nLabel(english, "هنوز اشتراکی اضافه نشده", "No subscription added yet"), color = I, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(nLabel(english, "کلید خریداری‌شده را بالا وارد کن تا سرویس به این دستگاه اضافه شود.", "Enter your purchased key above to add a service to this device."), color = M, fontSize = 10.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(subscriptions, key = { it.id }) { item ->
                val chosen = selectedSubscriptionId == item.id
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { if (!chosen) onSelectSubscription(item.id) },
                    color = if (chosen) Color(0xFF203027) else W,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(if (chosen) 1.5.dp else 1.dp, if (chosen) B else L)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = if (chosen) B else Color(0xFFE8EAE4), shape = RoundedCornerShape(11.dp)) {
                                Icon(Icons.Default.VpnKey, null, tint = if (chosen) W else B, modifier = Modifier.padding(9.dp).size(19.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.serviceName, color = I, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(nLabel(english, "حجم پلن: ", "Plan size: ") + item.trafficGb + " GB", color = M, fontSize = 10.sp)
                            }
                            if (chosen) {
                                Surface(color = B, shape = CircleShape) {
                                    Text(nLabel(english, "فعال", "ACTIVE"), Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = W, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                TextButton(onClick = { onSelectSubscription(item.id) }) { Text(nLabel(english, "انتخاب", "SELECT"), color = B, fontSize = 10.sp) }
                            }
                            IconButton(onClick = { confirmRemove = item.id }) { Icon(Icons.Default.DeleteOutline, null, tint = R) }
                        }
                        if (chosen && usage != null) {
                            val fraction = (usage.used.toFloat() / usage.total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                            LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = B, trackColor = L)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(nLabel(english, "مصرف‌شده", "USED"), color = M, fontSize = 8.sp)
                                    Text(subscriptionBytes(usage.used), color = I, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(nLabel(english, "باقی‌مانده", "REMAINING"), color = M, fontSize = 8.sp)
                                    Text(subscriptionBytes(usage.remaining), color = B, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (chosen) {
                            Text(nLabel(english, "اطلاعات مصرف پس از همگام‌سازی اشتراک نمایش داده می‌شود.", "Usage details appear after the subscription is synced."), color = M, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        if (activation != null) {
            item {
                TextButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
                    Text(nLabel(english, "حذف اشتراک انتخاب‌شده از این دستگاه", "REMOVE SELECTED SUBSCRIPTION FROM DEVICE"), color = R, fontSize = 10.sp)
                }
            }
        }
    }
    if (confirmRemove != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(nLabel(english, "حذف اشتراک؟", "Remove subscription?")) },
            text = { Text(nLabel(english, "این اشتراک از فهرست همین دستگاه حذف می‌شود.", "This subscription will be removed from this device.")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove?.let(onRemoveSubscription)
                    confirmRemove = null
                }) { Text(nLabel(english, "حذف", "REMOVE"), color = R) }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = null }) { Text(nLabel(english, "انصراف", "CANCEL")) } }
        )
    }
}
@Composable
internal fun AtelierFreeServersScreen(english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,
 onRefresh:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean) {
 var query by remember { mutableStateOf("") }
 val filtered=remember(servers,query){servers.filter{query.isBlank()||it.name.contains(query,true)||it.protocol.contains(query,true)||it.host.contains(query,true)}}
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B))))) {
  Column(Modifier.padding(horizontal=18.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    Column(Modifier.weight(1f)){Text(nLabel(english,"دسترسی آزاد","FREE ACCESS"),color=A,fontSize=10.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"سرورهای آزاد","FREE SERVERS"),color=I,fontSize=24.sp,fontWeight=FontWeight.ExtraBold);Text(nLabel(english,"بدون نیاز به کلید اشتراک","No subscription key required"),color=M,fontSize=10.sp)}
    IconButton(onClick=onRefresh,enabled=!refreshing){if(refreshing)CircularProgressIndicator(Modifier.size(20.dp),color=B,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=B)}
   }
   Surface(color=Color(0xFF332A17),shape=RoundedCornerShape(14.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF6B5425))) {
    Row(Modifier.padding(11.dp),verticalAlignment=Alignment.Top){Icon(Icons.Default.WarningAmber,null,tint=Color(0xFFFFC66D),modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp));Text(nLabel(english,"سرورهای رایگان متعلق به اشخاص ثالث‌اند؛ پایداری و حریم خصوصی آن‌ها تضمین‌شده نیست. برای اطلاعات حساس استفاده نکن.","Free servers are operated by third parties. Privacy and uptime are not guaranteed; avoid sensitive activity."),color=Color(0xFFFFDDA3),fontSize=9.sp,lineHeight=14.sp)}
   }
   OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),placeholder={Text(nLabel(english,"جست‌وجوی کشور یا پروتکل","Search country or protocol"),fontSize=11.sp)},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true,shape=RoundedCornerShape(16.dp))
   Text(filtered.size.toString()+"  "+nLabel(english,"سرور","SERVERS"),color=M,fontSize=10.sp,fontWeight=FontWeight.Bold)
  }
  if(syncError!=null) Text(syncError,color=R,fontSize=10.sp,modifier=Modifier.padding(horizontal=18.dp,vertical=5.dp))
  if(servers.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.CloudDownload,null,tint=B,modifier=Modifier.size(34.dp));Text(if(refreshing)nLabel(english,"در حال دریافت سرورهای رایگان…","Loading free servers…")else nLabel(english,"هنوز سروری دریافت نشده","No free servers loaded"),color=I,fontSize=12.sp);if(!refreshing)Button(onClick=onRefresh){Text(nLabel(english,"دریافت سرورها","LOAD SERVERS"))}}}
  else LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(horizontal=14.dp,vertical=4.dp)){
   items(filtered,key={"free-"+it.tag}){item->
    val chosen=selected==item.tag
    val rowMotion=rememberInfiniteTransition(label="free-node-${item.tag}")
    val rowPulse by rowMotion.animateFloat(.992f,1.008f,infiniteRepeatable(tween(1650),RepeatMode.Reverse),label="free-node-pulse")
    Row(Modifier.fillMaxWidth().graphicsLayer{scaleX=if(chosen)rowPulse else 1f;scaleY=if(chosen)rowPulse else 1f}.clip(RoundedCornerShape(14.dp)).background(if(chosen)Color(0xFF203027)else W).clickable{onSelect(item.tag)}.padding(horizontal=13.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
     Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF202A24)),contentAlignment=Alignment.Center){Icon(Icons.Default.Public,null,tint=B,modifier=Modifier.size(20.dp))}
     Spacer(Modifier.width(11.dp))
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(item.name,color=I,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.protocol,color=M,fontSize=9.sp)}
     Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(2.dp)){Text(item.latencyMs?.let{"TCP · $it ms"}?:"—",color=if(item.online==true)A else M,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(if(item.online==true)nLabel(english,"پورت باز","TCP OPEN")else if(item.online==false)nLabel(english,"پاسخ نمی‌دهد","NO TCP")else nLabel(english,"بررسی‌نشده","NOT TESTED"),color=M,fontSize=8.sp)}
     if(chosen)Icon(Icons.Default.CheckCircle,null,tint=A,modifier=Modifier.padding(start=8.dp))
    };Spacer(Modifier.height(6.dp))
   }
  }
  Surface(color=W,tonalElevation=2.dp){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text(nLabel(english,"سرور انتخاب‌شده","SELECTED"),color=M,fontSize=9.sp);Text(servers.firstOrNull{it.tag==selected}?.name?:nLabel(english,"انتخاب کن","Choose a server"),color=I,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1)}
   Button(onClick=onConnect,enabled=connected||(!refreshing&&servers.any{it.tag==selected&&it.online==true}),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=if(connected)R else A,contentColor=P)){Icon(if(connected)Icons.Default.PowerOff else Icons.Default.PowerSettingsNew,null,modifier=Modifier.size(16.dp));Spacer(Modifier.width(6.dp));Text(if(connected)nLabel(english,"قطع اتصال","DISCONNECT")else nLabel(english,"اتصال رایگان","CONNECT FREE"))}
  }}
 }
}

@Composable
internal fun AtelierSettingsScreen(english: Boolean, selectedTheme: String, onLanguage: () -> Unit, onTheme: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF0D1410), Color(0xFF080C0B)))).verticalScroll(rememberScrollState()).padding(horizontal = 21.dp, vertical = 17.dp)) {
        K("YEKI / PREFERENCES     04", B)
        Spacer(Modifier.height(8.dp))
        Heading(nLabel(english, "مرکز تنظیمات.", "SETTINGS CENTER."), nLabel(english, "زبان، ظاهر و کنترل‌های برنامه.", "Language, appearance and app controls."))
        Spacer(Modifier.height(20.dp))
        Line()
        Row(Modifier.fillMaxWidth().clickable(onClick = onLanguage).padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("01", color = B, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(nLabel(english, "زبان برنامه", "LANGUAGE"), color = I, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text(if (english) "English" else "فارسی", color = M, fontSize = 9.sp)
            }
            Icon(Icons.Default.ArrowOutward, null, tint = B)
        }
        Line()
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("02", color = B, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(nLabel(english, "حالت روشن", "LIGHT APPEARANCE"), color = I, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text(nLabel(english, "تغییر ظاهر برنامه", "Change app appearance"), color = M, fontSize = 9.sp)
            }
            Switch(checked = selectedTheme == "light", onCheckedChange = { onTheme(if (it) "light" else "yeki") },
                colors = SwitchDefaults.colors(checkedThumbColor = W, checkedTrackColor = B))
        }
        Line()
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("03", color = B, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(nLabel(english, "پشتیبانی Yeki", "YEKI SUPPORT"), color = I, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text("@AJIBMASTM", color = M, fontSize = 9.sp)
            }
            Icon(Icons.Default.SupportAgent, null, tint = B)
        }
        Line()
        Spacer(Modifier.height(18.dp))
        AppUpdateCard(english)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Y/", color = B, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("YEKI", color = I, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("INDEPENDENT CONNECTION", color = M, fontSize = 6.sp, letterSpacing = 1.sp)
            }
            Spacer(Modifier.weight(1f)); K("BUILT FOR YOU")
        }
    }
}

@Composable
internal fun AtelierBottomNavigation(current:Tab,english:Boolean,onSelect:(Tab)->Unit){
 NavigationBar(containerColor=W,contentColor=I,tonalElevation=8.dp){
  val entries=listOf(Triple(Tab.HOME,Icons.Default.Home,nLabel(english,"خانه","HOME")),Triple(Tab.FREE,Icons.Default.Wifi,nLabel(english,"رایگان","FREE")),Triple(Tab.SERVERS,Icons.Default.Public,nLabel(english,"اشتراکی","PRO")),Triple(Tab.SUBSCRIPTION,Icons.Default.Key,nLabel(english,"اشتراک","KEY")),Triple(Tab.SETTINGS,Icons.Default.Settings,nLabel(english,"تنظیمات","SETTINGS")))
  entries.forEach{(tab,icon,label)->NavigationBarItem(selected=current==tab,onClick={onSelect(tab)},icon={Icon(icon,null)},label={Text(label,fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=B,selectedTextColor=B,indicatorColor=Color(0xFF203027),unselectedIconColor=M,unselectedTextColor=M))}
 }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080C0B), Color(0xFF101813), Color(0xFF080C0B)))), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            YekiRobotMascot(Modifier.size(190.dp, 205.dp))
            Text("YEKI", color = I, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text(nLabel(english, "اتصال مستقل. بدون مرز.", "INDEPENDENT CONNECTION. NO BORDERS."),
                color = M, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(15.dp))
            Box(Modifier.fillMaxWidth(.76f).height(3.dp).clip(CircleShape).background(L)) {
                Box(Modifier.fillMaxWidth(if (ready) 1f else .62f).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(B, A))))
            }
            K("PRIVATE NETWORK / EST. 2026", B)
        }
    }
}