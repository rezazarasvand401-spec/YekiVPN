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

/** Shared adaptive palette bridge for legacy literal colors.
 * Dark themes retain their exact colors; Light theme remaps dark surfaces and
 * pale foregrounds while preserving vivid brand accents.
 */
internal fun yekiThemeColor(argb: Long): Color {
    if (activeTheme != "light") return Color(argb)
    // Keep dark foregrounds used on bright brand buttons at full contrast.
    if (argb in setOf(0xFF061018L, 0xFF07110DL, 0xFF062416L, 0xFF041E12L, 0xFF172216L, 0xFF152216L, 0xFF344A35L)) return Color(argb)
    val source = Color(argb)
    val r = source.red
    val g = source.green
    val b = source.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val saturation = if (max <= 0f) 0f else (max - min) / max
    val luminance = .2126f * r + .7152f * g + .0722f * b
    return when {
        saturation > .52f && luminance < .24f -> Color(0xFFE4F0E7)
        saturation > .38f && luminance < .40f -> Color(0xFFEAF2EC)
        saturation > .38f -> source
        luminance < .16f -> Color(0xFFF5F7F4)
        luminance < .34f -> Color(0xFFE8EEE9)
        luminance < .70f -> Color(0xFF647168)
        else -> Color(0xFF1B2920)
    }.copy(alpha = source.alpha)
}

// YEKI / TRANSMISSION — a complete editorial visual language, not a dashboard.
private val P get() = yekiThemeColor(0xFF080C0B)
private val I get() = yekiThemeColor(0xFFF3F5EF)
private val M get() = yekiThemeColor(0xFFA3ADA5)
private val L get() = yekiThemeColor(0xFF2B3830)
private val B get() = yekiThemeColor(0xFFB7F36B)
private val A get() = yekiThemeColor(0xFF69DDBD)
private val W get() = yekiThemeColor(0xFF141A17)
private val R get() = yekiThemeColor(0xFFFF557F)

private fun nLabel(en: Boolean, fa: String, us: String) = if (en) us else fa
private fun subscriptionBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var scaled = value
    var unit = 0
    while (scaled >= 1024.0 && unit < units.lastIndex) {
        scaled /= 1024.0
        unit++
    }
    return if (unit == 0) "${scaled.toLong()} ${units[unit]}" else String.format(java.util.Locale.ROOT, "%.2f %s", scaled, units[unit])
}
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
    Row(Modifier.fillMaxWidth().background(yekiThemeColor(0xFF040B08)).padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF102B1D)).border(1.dp,yekiThemeColor(0xFF1B6843),RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center) {
            Text("Y",color=yekiThemeColor(0xFFB9FF45),fontSize=25.sp,fontWeight=FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("YekiVPN",color=yekiThemeColor(0xFFF2FBF6),fontSize=19.sp,fontWeight=FontWeight.Black,letterSpacing=(-.5).sp)
            Row(verticalAlignment=Alignment.CenterVertically){Text(nLabel(english,"اتصال سریع، امن و پایدار","FAST, SECURE & STABLE"),color=yekiThemeColor(0xFF91A69D),fontSize=8.sp);Spacer(Modifier.width(5.dp));Icon(Icons.Default.VerifiedUser,null,tint=yekiThemeColor(0xFF21F17D),modifier=Modifier.size(12.dp))}
        }
        Spacer(Modifier.weight(1f))
        Text("Y / 01",color=yekiThemeColor(0xFFB9FF45),fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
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
 LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(yekiThemeColor(0xFF080C0B), yekiThemeColor(0xFF0D1410), yekiThemeColor(0xFF080C0B)))),contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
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
    english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,
    vpnStatus:String,favorites:Set<String>,onToggleFavorite:(String)->Unit,onRefresh:()->Unit,
    onSelect:(String)->Unit,syncError:String?=null
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var protocolFilter by remember { mutableStateOf("all") }
    var fastestFirst by remember { mutableStateOf(true) }
    var expandedTag by remember { mutableStateOf<String?>(null) }
    val ready=servers.count{it.online==true}
    val down=servers.count{it.online==false}
    val pending=servers.size-ready-down
    val protocols=remember(servers){servers.map{it.protocol.uppercase()}.distinct().sorted()}
    val fastest=servers.filter{it.online==true&&it.latencyMs!=null}.minByOrNull{it.latencyMs!!}
    val filtered=remember(servers,search,favorites,filter,protocolFilter,fastestFirst){
        servers.filter{
            (search.isBlank()||it.name.contains(search,true)||it.tag.contains(search,true)||it.protocol.contains(search,true)||it.host.contains(search,true)) &&
            (filter!="favorites"||it.tag in favorites) &&
            (filter!="online"||it.online==true) &&
            (filter!="offline"||it.online==false) &&
            (protocolFilter=="all"||it.protocol.equals(protocolFilter,true))
        }.sortedWith(
            if(fastestFirst) compareBy<ServerEntry>{if(it.online==true)0 else if(it.online==null)1 else 2}.thenBy{it.latencyMs?:Long.MAX_VALUE}.thenBy{it.name}
            else compareBy<ServerEntry>{it.name.lowercase()}
        )
    }
    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,yekiThemeColor(0xFF111B14),P))),
        contentPadding=PaddingValues(start=16.dp,end=16.dp,top=15.dp,bottom=22.dp),
        verticalArrangement=Arrangement.spacedBy(11.dp)
    ) {
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    K("YEKI  /  PRIVATE ROUTES",B)
                    Text(nLabel(english,"مدیریت مسیرهای اختصاصی","Your private routes"),color=I,fontSize=24.sp,fontWeight=FontWeight.Black)
                    Text(nLabel(english,"پایش، مرتب‌سازی و انتخاب مسیر اتصال","Monitor, filter and select your route"),color=M,fontSize=10.sp)
                }
                Surface(onClick=onRefresh,enabled=!refreshing,color=yekiThemeColor(0xFF1D2B21),shape=RoundedCornerShape(14.dp),border=androidx.compose.foundation.BorderStroke(1.dp,L)) {
                    Box(Modifier.size(46.dp),contentAlignment=Alignment.Center) {
                        if(refreshing) CircularProgressIndicator(Modifier.size(19.dp),color=B,strokeWidth=2.dp)
                        else Icon(Icons.Default.Refresh,null,tint=B)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(yekiThemeColor(0xFF121D16)).border(1.dp,L,RoundedCornerShape(17.dp)).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                listOf(
                    Triple(servers.size.toString(),nLabel(english,"کل مسیرها","TOTAL"),I),
                    Triple(ready.toString(),nLabel(english,"پاسخ‌گو","ONLINE"),B),
                    Triple(down.toString(),nLabel(english,"بی‌پاسخ","OFFLINE"),R),
                    Triple(pending.toString(),nLabel(english,"تست‌نشده","PENDING"),yekiThemeColor(0xFFFFC46B))
                ).forEachIndexed{index,metric->
                    if(index>0)Box(Modifier.width(1.dp).height(30.dp).background(L))
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)){
                        Text(metric.first,color=metric.third,fontSize=19.sp,fontWeight=FontWeight.Black)
                        Text(metric.second,color=M,fontSize=8.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value=search,onValueChange={search=it},modifier=Modifier.fillMaxWidth(),
                placeholder={Text(nLabel(english,"نام، آدرس، کشور یا پروتکل…","Search name, host, country or protocol…"),fontSize=10.sp,color=M)},
                leadingIcon={Icon(Icons.Default.Search,null,tint=B)},
                trailingIcon={if(search.isNotEmpty())IconButton(onClick={search=""}){Icon(Icons.Default.Close,null,tint=M)}},
                singleLine=true,shape=RoundedCornerShape(15.dp),
                colors=OutlinedTextFieldDefaults.colors(focusedTextColor=I,unfocusedTextColor=I,cursorColor=B,focusedBorderColor=B,unfocusedBorderColor=L,focusedContainerColor=yekiThemeColor(0xFF151F19),unfocusedContainerColor=yekiThemeColor(0xFF151F19))
            )
        }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(nLabel(english,"فیلتر مسیرها","FILTER ROUTES"),color=I,fontSize=10.sp,fontWeight=FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick={fastestFirst=!fastestFirst}) {
                        Icon(Icons.Default.Sort,null,tint=B,modifier=Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if(fastestFirst)nLabel(english,"سریع‌ترین اول","FASTEST FIRST")else nLabel(english,"نام سرور","NAME"),color=B,fontSize=9.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("all" to nLabel(english,"همه","ALL"),"online" to nLabel(english,"پاسخ‌گو","ONLINE"),"offline" to nLabel(english,"بی‌پاسخ","OFFLINE"),"favorites" to nLabel(english,"نشان‌شده","SAVED")).forEach{(id,label)->
                        val active=filter==id
                        Surface(onClick={filter=id},modifier=Modifier.weight(1f),color=if(active)yekiThemeColor(0xFF263B2A)else yekiThemeColor(0xFF151F19),shape=RoundedCornerShape(11.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(active)B else L)){
                            Box(Modifier.padding(vertical=9.dp,horizontal=2.dp),contentAlignment=Alignment.Center){Text(label,color=if(active)B else M,fontSize=8.sp,fontWeight=FontWeight.Bold,maxLines=1)}
                        }
                    })
                }
                if(protocols.size>1)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    (listOf("all") + protocols).take(5).forEach{id->
                        val active=protocolFilter==id
                        Surface(onClick={protocolFilter=id},color=if(active)yekiThemeColor(0xFF263B2A)else Color.Transparent,shape=CircleShape,border=androidx.compose.foundation.BorderStroke(1.dp,if(active)B else L)){
                            Text(if(id=="all")nLabel(english,"همه پروتکل‌ها","ALL PROTOCOLS") else id,modifier=Modifier.padding(horizontal=10.dp,vertical=6.dp),color=if(active)B else M,fontSize=8.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Surface(onClick={onSelect("smart")},color=if(selected=="smart")yekiThemeColor(0xFF25372A)else yekiThemeColor(0xFF151F19),shape=RoundedCornerShape(15.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(selected=="smart")B else L)){
                Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(yekiThemeColor(0xFF2C3D2E)),contentAlignment=Alignment.Center){Icon(Icons.Default.AutoAwesome,null,tint=B)}
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                        Text(nLabel(english,"انتخاب هوشمند","SMART ROUTE"),color=I,fontSize=11.sp,fontWeight=FontWeight.Black)
                        Text(fastest?.let{nLabel(english,"بهترین نتیجه فعلی: ${it.name} · ${it.latencyMs} ms","Best measured: ${it.name} · ${it.latencyMs} ms")}?:nLabel(english,"انتخاب خودکار مسیر پس از بررسی","Auto-select after route checks"),color=M,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    if(selected=="smart")Icon(Icons.Default.CheckCircle,null,tint=B)
                }
            }
        }
        item {
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(nLabel(english,"فهرست سرورها","SERVER LIST"),color=I,fontSize=11.sp,fontWeight=FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("${filtered.size} / ${servers.size}",color=M,fontSize=9.sp)
            }
            if(vpnStatus=="connected"||vpnStatus=="connecting")Text(nLabel(english,"برای اندازه‌گیری دقیق‌تر، VPN را موقتاً قطع کن.","Disconnect VPN for a more accurate latency check."),color=yekiThemeColor(0xFFFFB76E),fontSize=9.sp,modifier=Modifier.padding(top=5.dp))
            if(lastSync!=null)Text(nLabel(english,"آخرین همگام‌سازی: $lastSync","Last sync: $lastSync"),color=M,fontSize=8.sp,modifier=Modifier.padding(top=4.dp))
            if(syncError!=null)Surface(Modifier.padding(top=7.dp),color=yekiThemeColor(0xFF351C24),shape=RoundedCornerShape(12.dp)){Column(Modifier.padding(10.dp)){Text(nLabel(english,"همگام‌سازی ناموفق بود","SYNC FAILED"),color=R,fontSize=9.sp,fontWeight=FontWeight.Black);Text(syncError,color=I,fontSize=9.sp);TextButton(onClick=onRefresh,enabled=!refreshing){Text(nLabel(english,"تلاش دوباره","RETRY"),color=B)}}}
        }
        if(servers.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical=28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                Icon(Icons.Default.Dns,null,tint=B,modifier=Modifier.size(35.dp))
                Text(nLabel(english,"هنوز سروری از اشتراک دریافت نشده","No subscription routes loaded"),color=I,fontSize=13.sp,fontWeight=FontWeight.Bold)
                Text(nLabel(english,"کلید اشتراک را فعال کن و همگام‌سازی بزن.","Activate your key, then sync routes."),color=M,fontSize=10.sp)
                Button(onClick=onRefresh,enabled=!refreshing,colors=ButtonDefaults.buttonColors(containerColor=B,contentColor=P)){Text(nLabel(english,"همگام‌سازی سرورها","SYNC ROUTES"))}
            }
        }
        else if(filtered.isEmpty()) item {
            Text(nLabel(english,"با این فیلتر سروری پیدا نشد.","No routes match these filters."),color=M,fontSize=11.sp,modifier=Modifier.fillMaxWidth().padding(vertical=22.dp),textAlign=TextAlign.Center)
        }
        else items(filtered,key={it.tag}){node->
            val chosen=selected==node.tag
            val statusColor=if(node.online==true)B else if(node.online==false)R else yekiThemeColor(0xFFFFC46B)
            val expanded=expandedTag==node.tag
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if(chosen)yekiThemeColor(0xFF20372A)else yekiThemeColor(0xFF151F19)).border(1.dp,if(chosen)B.copy(alpha=.8f)else L,RoundedCornerShape(17.dp))) {
                Row(Modifier.fillMaxWidth().clickable{onSelect(node.tag)}.padding(horizontal=12.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF26372B)),contentAlignment=Alignment.Center){Text(nFlag(node.name+" "+node.tag).ifBlank{"🌐"},fontSize=21.sp)}
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Text(node.name,color=I,fontSize=12.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(node.protocol.uppercase()+"  ·  "+node.host,color=M,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor));Spacer(Modifier.width(5.dp));Text(if(node.online==true)nLabel(english,"پاسخ‌گو","REACHABLE")else if(node.online==false)nLabel(english,"بی‌پاسخ","NO RESPONSE")else nLabel(english,"تست‌نشده","NOT TESTED"),color=statusColor,fontSize=8.sp)}
                    }
                    Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Text(node.latencyMs?.let{"$it ms"}?:if(node.online==false)"—" else "—",color=statusColor,fontSize=12.sp,fontWeight=FontWeight.Black)
                        Row(verticalAlignment=Alignment.CenterVertically){
                            IconButton(onClick={onToggleFavorite(node.tag)},modifier=Modifier.size(29.dp)){Icon(if(node.tag in favorites)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(node.tag in favorites)R else M,modifier=Modifier.size(16.dp))}
                            IconButton(onClick={expandedTag=if(expanded)null else node.tag},modifier=Modifier.size(29.dp)){Icon(if(expanded)Icons.Default.ExpandLess else Icons.Default.ExpandMore,null,tint=M,modifier=Modifier.size(18.dp))}
                            if(chosen)Icon(Icons.Default.CheckCircle,null,tint=B,modifier=Modifier.size(16.dp))
                        }
                    }
                }
                if(expanded)Column(Modifier.fillMaxWidth().background(yekiThemeColor(0xFF101A14)).padding(horizontal=14.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Text(nLabel(english,"جزئیات مسیر","ROUTE DETAILS"),color=B,fontSize=8.sp,fontWeight=FontWeight.Black)
                    Text(nLabel(english,"آدرس: ${node.host}:${node.port}","Endpoint: ${node.host}:${node.port}"),color=I,fontSize=9.sp)
                    Text(nLabel(english,"شناسه: ${node.tag}","Route ID: ${node.tag}"),color=M,fontSize=8.sp)
                    Text(nLabel(english,"پروتکل: ${node.protocol.uppercase()}","Protocol: ${node.protocol.uppercase()}"),color=M,fontSize=8.sp)
                }
            }
        }
    }
}

@Composable
internal fun AtelierSubscriptionScreen(
    english:Boolean,key:String,activation:ActivationResult?,subscriptions:List<ActivationResult>,
    selectedSubscriptionId:String?,onSelectSubscription:(String)->Unit,onRemoveSubscription:(String)->Unit,
    usage:SubscriptionUsage?,activating:Boolean,activationError:String?,onKey:(String)->Unit,
    onActivate:()->Unit,onClear:()->Unit
) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    val selected=subscriptions.firstOrNull{it.id==selectedSubscriptionId}
    LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,yekiThemeColor(0xFF111A14),P))),
        contentPadding=PaddingValues(start=19.dp,end=19.dp,top=17.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            K("YEKI  /  MEMBERSHIP",B)
            Text(nLabel(english,"اشتراک تو","Your membership"),color=I,fontSize=29.sp,fontWeight=FontWeight.Black)
            Text(nLabel(english,"کلید و سرویس‌های اختصاصی‌ات را مدیریت کن.","Manage your Yeki key and active services."),color=M,fontSize=10.sp)
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFF263B2A),yekiThemeColor(0xFF17231B)))).border(1.dp,yekiThemeColor(0xFF435C43),RoundedCornerShape(22.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(B),contentAlignment=Alignment.Center){Icon(Icons.Default.Key,null,tint=P,modifier=Modifier.size(21.dp))}
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"فعال‌سازی کلید","ACTIVATE YOUR KEY"),color=I,fontSize=12.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"کلید خریداری‌شده از ربات رسمی Yeki را وارد کن.","Enter the key purchased from the official Yeki bot."),color=yekiThemeColor(0xFFBDCCBD),fontSize=9.sp)}
                }
                OutlinedTextField(value=key,onValueChange=onKey,modifier=Modifier.fillMaxWidth(),placeholder={Text("YEKI-XXXX-XXXX-XXXX",color=M,fontSize=11.sp)},label={Text(nLabel(english,"کلید اختصاصی","Activation key"))},singleLine=true,keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(13.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=I,unfocusedTextColor=I,cursorColor=B,focusedBorderColor=B,unfocusedBorderColor=yekiThemeColor(0xFF536354),focusedLabelColor=B,unfocusedLabelColor=M,focusedContainerColor=yekiThemeColor(0xFF121C15),unfocusedContainerColor=yekiThemeColor(0xFF121C15)))
                if(activationError!=null)Text(activationError,color=yekiThemeColor(0xFFFFA18F),fontSize=10.sp)
                Button(onClick=onActivate,enabled=!activating&&key.isNotBlank(),modifier=Modifier.fillMaxWidth().height(49.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=B,contentColor=P)){
                    if(activating)CircularProgressIndicator(Modifier.size(18.dp),color=P,strokeWidth=2.dp)else{Icon(Icons.Default.VerifiedUser,null,modifier=Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text(nLabel(english,"بررسی و فعال‌سازی","VERIFY & ACTIVATE"),fontWeight=FontWeight.Black)}
                }
            }
        }
        item {
            Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"سرویس‌های من","MY SERVICES"),color=I,fontSize=17.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"اشتراک‌های فعال روی این دستگاه","Services activated on this device"),color=M,fontSize=9.sp)};Text(subscriptions.size.toString().padStart(2,'0'),color=B,fontSize=25.sp,fontWeight=FontWeight.Black)}
        }
        if(subscriptions.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical=22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.Inventory2,null,tint=B,modifier=Modifier.size(35.dp));Text(nLabel(english,"هنوز سرویسی اضافه نشده","No service added yet"),color=I,fontSize=13.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"کلید اشتراک را بالا وارد کن تا سرویس نمایش داده شود.","Activate a key above to see your service here."),color=M,fontSize=10.sp,textAlign=TextAlign.Center)}
        } else {
            items(subscriptions,key={it.id}){item->
                val chosen=selectedSubscriptionId==item.id
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if(chosen)yekiThemeColor(0xFF203329)else yekiThemeColor(0xFF151F19)).border(1.dp,if(chosen)B.copy(alpha=.75f)else L,RoundedCornerShape(18.dp)).clickable{if(!chosen)onSelectSubscription(item.id)}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if(chosen)B else yekiThemeColor(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.VpnKey,null,tint=if(chosen)P else B,modifier=Modifier.size(21.dp))}
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(item.serviceName,color=I,fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.trafficGb+" GB  ·  "+nLabel(english,"طرح اشتراک","SUBSCRIPTION PLAN"),color=M,fontSize=9.sp)}
                        if(chosen)Icon(Icons.Default.CheckCircle,null,tint=B)else TextButton(onClick={onSelectSubscription(item.id)}){Text(nLabel(english,"انتخاب","SELECT"),color=B,fontSize=9.sp)}
                        IconButton(onClick={confirmRemove=item.id}){Icon(Icons.Default.DeleteOutline,null,tint=R)}
                    }
                    if(chosen&&usage!=null){
                        val fraction=(usage.used.toFloat()/usage.total.coerceAtLeast(1L)).coerceIn(0f,1f)
                        Row(verticalAlignment=Alignment.Bottom){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"مصرف‌شده","USED"),color=M,fontSize=8.sp);Text(subscriptionBytes(usage.used),color=I,fontSize=15.sp,fontWeight=FontWeight.Black)};Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"باقی‌مانده","REMAINING"),color=M,fontSize=8.sp);Text(subscriptionBytes(usage.remaining),color=B,fontSize=15.sp,fontWeight=FontWeight.Black)}}
                        LinearProgressIndicator({fraction},Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),color=B,trackColor=yekiThemeColor(0xFF3A493D))
                    }else if(chosen)Text(nLabel(english,"مصرف پس از همگام‌سازی نمایش داده می‌شود.","Usage appears after the next sync."),color=M,fontSize=9.sp)
                }
            }
        }
        if(activation!=null)item{TextButton(onClick=onClear,modifier=Modifier.fillMaxWidth()){Text(nLabel(english,"حذف اشتراک انتخاب‌شده از این دستگاه","REMOVE SELECTED SUBSCRIPTION"),color=R,fontSize=9.sp)}}
    }
    if(confirmRemove!=null)AlertDialog(onDismissRequest={confirmRemove=null},title={Text(nLabel(english,"حذف سرویس؟","Remove service?"))},text={Text(nLabel(english,"این سرویس از فهرست همین دستگاه حذف می‌شود.","This service will be removed from this device."))},confirmButton={TextButton(onClick={confirmRemove?.let(onRemoveSubscription);confirmRemove=null}){Text(nLabel(english,"حذف","REMOVE"),color=R)}},dismissButton={TextButton(onClick={confirmRemove=null}){Text(nLabel(english,"انصراف","CANCEL"))}})
}
@Composable
private fun FreeServerGlowCore(scanning:Boolean,onClick:()->Unit) {
 val pulse=rememberInfiniteTransition(label="free-core").animateFloat(.96f,1.035f,infiniteRepeatable(tween(1500,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="pulse").value
 Box(Modifier.fillMaxWidth().height(145.dp),contentAlignment=Alignment.Center) {
  Canvas(Modifier.fillMaxSize()) {
   val c=Offset(size.width/2f,size.height/2f);val r=size.minDimension*.33f
   drawCircle(Brush.radialGradient(listOf(yekiThemeColor(0xFF00F58A).copy(alpha=.2f),Color.Transparent),c,r*1.8f),r*1.8f,c)
   val dots=listOf(.08f to .34f,.12f to .28f,.16f to .31f,.19f to .39f,.23f to .35f,.27f to .43f,.30f to .48f,.39f to .32f,.43f to .27f,.47f to .34f,.51f to .29f,.55f to .37f,.59f to .32f,.63f to .39f,.69f to .29f,.73f to .34f,.77f to .31f,.82f to .38f,.86f to .34f,.90f to .42f,.17f to .57f,.21f to .62f,.25f to .58f,.29f to .65f,.35f to .61f,.43f to .55f,.48f to .62f,.57f to .57f,.62f to .64f,.68f to .58f,.74f to .64f,.80f to .57f,.85f to .63f)
   dots.forEachIndexed{index,p->drawCircle(yekiThemeColor(0xFF58C99A).copy(alpha=if(index%3==0).2f else .09f),if(index%4==0)2.dp.toPx() else 1.3.dp.toPx(),Offset(size.width*p.first,size.height*p.second))}
   drawCircle(yekiThemeColor(0xFF20F58A).copy(alpha=.12f),r*1.34f*pulse,c)
   drawCircle(yekiThemeColor(0xFF21F58A).copy(alpha=.5f),r*1.08f,c,style=Stroke(2.dp.toPx()))
   drawArc(Brush.sweepGradient(listOf(Color.Transparent,yekiThemeColor(0xFF8CFFB8),yekiThemeColor(0xFF00E878),Color.Transparent)),-85f,250f,false,Offset(c.x-r,c.y-r),androidx.compose.ui.geometry.Size(r*2,r*2),style=Stroke(4.dp.toPx(),cap=StrokeCap.Round))
  }
  Surface(onClick=onClick,enabled=!scanning,shape=CircleShape,color=yekiThemeColor(0xFF062B20),modifier=Modifier.size(108.dp).graphicsLayer{scaleX=pulse;scaleY=pulse},border=androidx.compose.foundation.BorderStroke(3.dp,yekiThemeColor(0xFF26F58B)),shadowElevation=24.dp){
   Box(contentAlignment=Alignment.Center){Canvas(Modifier.fillMaxSize().padding(8.dp)){drawCircle(yekiThemeColor(0xFF7BFFB5).copy(alpha=.16f),style=Stroke(1.dp.toPx()))};if(scanning)CircularProgressIndicator(Modifier.size(47.dp),color=yekiThemeColor(0xFFB9FF45),strokeWidth=4.dp)else Icon(Icons.Default.PowerSettingsNew,null,tint=Color.White,modifier=Modifier.size(51.dp))}
  }
 }
}

@Composable
internal fun AtelierFreeServersScreen(
 english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,smartScanning:Boolean,
 onRefresh:()->Unit,onSmartConnect:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean
) {
 var query by remember{mutableStateOf("")}
 val filtered=remember(servers,query){servers.filter{query.isBlank()||it.name.contains(query,true)||it.protocol.contains(query,true)||it.host.contains(query,true)}}
 val visible=filtered.take(10);val verified=servers.count{it.online==true};val failed=servers.count{it.online==false}
 val green=yekiThemeColor(0xFF21F17D);val dark=yekiThemeColor(0xFF030B09);val panel=yekiThemeColor(0xFF0B1915);val muted=yekiThemeColor(0xFF91A69D);val paper=yekiThemeColor(0xFFF2FBF6);val stroke=yekiThemeColor(0xFF1D3D31)
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(yekiThemeColor(0xFF03130D),dark,yekiThemeColor(0xFF020806))))) {
  LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(start=17.dp,end=17.dp,top=8.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"سرورهای رایگان","FREE SERVERS"),color=paper,fontSize=21.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"سریع‌ترین مسیر قابل اتصال را پیدا کن","Find your fastest working route"),color=muted,fontSize=9.sp)}
     Surface(onClick=onRefresh,enabled=!refreshing&&!smartScanning,shape=RoundedCornerShape(15.dp),color=yekiThemeColor(0xFF0D241B),border=androidx.compose.foundation.BorderStroke(1.dp,stroke)){Box(Modifier.size(43.dp),contentAlignment=Alignment.Center){if(refreshing)CircularProgressIndicator(Modifier.size(18.dp),color=green,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=green,modifier=Modifier.size(21.dp))}}
    }
   }
   item{
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFF0C2021),yekiThemeColor(0xFF071713),yekiThemeColor(0xFF071F18)))).border(1.dp,yekiThemeColor(0xFF176B4A),RoundedCornerShape(28.dp)).padding(horizontal=11.dp,vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
     FreeServerGlowCore(smartScanning,if(connected)onConnect else onSmartConnect)
     Text(if(smartScanning)nLabel(english,"در حال پیدا کردن سرور سالم","FINDING A WORKING SERVER")else if(connected)nLabel(english,"اتصال برقرار است","CONNECTED")else nLabel(english,"اتصال قطع است","DISCONNECTED"),color=if(connected)green else paper,fontSize=18.sp,fontWeight=FontWeight.Black)
     Text(if(smartScanning)nLabel(english,"در حال آزمایش اتصال واقعی","Testing real connectivity")else if(connected)nLabel(english,"برای قطع اتصال هسته را لمس کن","Tap the core to disconnect")else nLabel(english,"برای اتصال، دکمه را بزنید","Tap the core to connect"),color=muted,fontSize=10.sp)
    }
   }
   item{
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(yekiThemeColor(0xFF0B1A16)).border(1.dp,stroke,RoundedCornerShape(22.dp)).padding(horizontal=7.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){Icon(Icons.Default.Bolt,null,tint=green,modifier=Modifier.size(20.dp));Text(nLabel(english,"پینگ متوسط","AVG PING"),color=muted,fontSize=8.sp);Text(servers.filter{it.online==true}.mapNotNull{it.latencyMs}.takeIf{it.isNotEmpty()}?.average()?.toInt()?.toString()?.plus(" ms")?:"-- ms",color=paper,fontSize=14.sp,fontWeight=FontWeight.Black)}
     Box(Modifier.width(1.dp).height(40.dp).background(stroke))
     Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){Icon(Icons.Default.Dns,null,tint=green,modifier=Modifier.size(20.dp));Text(nLabel(english,"سرورهای سالم","WORKING SERVERS"),color=muted,fontSize=8.sp);Text(verified.toString()+" / "+servers.size.toString(),color=paper,fontSize=14.sp,fontWeight=FontWeight.Black)}
     Box(Modifier.width(1.dp).height(40.dp).background(stroke))
     Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){Icon(Icons.Default.Public,null,tint=green,modifier=Modifier.size(20.dp));Text(nLabel(english,"کشورها","COUNTRIES"),color=muted,fontSize=8.sp);Text(servers.map{nFlag(it.name)}.distinct().size.toString(),color=paper,fontSize=14.sp,fontWeight=FontWeight.Black)}
    }
   }
   item{
    Surface(onClick=onSmartConnect,enabled=!refreshing&&!smartScanning&&!connected&&servers.isNotEmpty(),shape=RoundedCornerShape(22.dp),color=Color.Transparent){
     Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(yekiThemeColor(0xFFB9FF45),yekiThemeColor(0xFF2AF17D),yekiThemeColor(0xFF00D989)))).border(1.dp,yekiThemeColor(0xFF8DFF6B),RoundedCornerShape(22.dp)).padding(horizontal=15.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
      Icon(Icons.Default.Bolt,null,tint=yekiThemeColor(0xFF062416),modifier=Modifier.size(31.dp));Spacer(Modifier.width(11.dp))
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"اتصال هوشمند","SMART CONNECT"),color=yekiThemeColor(0xFF041E12),fontSize=17.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"انتخاب سریع‌ترین سرور سالم","Find the fastest working server"),color=yekiThemeColor(0xFF17452D),fontSize=9.sp)}
      Box(Modifier.size(39.dp).clip(CircleShape).background(yekiThemeColor(0xFF06351F).copy(alpha=.13f)).border(1.dp,yekiThemeColor(0xFF06351F).copy(alpha=.5f),CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Default.ArrowForward,null,tint=yekiThemeColor(0xFF062416),modifier=Modifier.size(22.dp))}
     }
    }
   }
   item{
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(8.dp).clip(CircleShape).background(green));Spacer(Modifier.width(7.dp));Text(nLabel(english,"سرورهای رایگان","FREE SERVERS"),color=paper,fontSize=18.sp,fontWeight=FontWeight.Black)};Text(nLabel(english,"مسیرهای قابل آزمایش روی دستگاه","Routes tested on this device"),color=muted,fontSize=8.sp)}
     Surface(onClick=onRefresh,enabled=!refreshing&&!smartScanning,color=yekiThemeColor(0xFF10251C),shape=RoundedCornerShape(22.dp),border=androidx.compose.foundation.BorderStroke(1.dp,stroke)){Row(Modifier.padding(horizontal=12.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){if(refreshing)CircularProgressIndicator(Modifier.size(15.dp),color=green,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=green,modifier=Modifier.size(17.dp));Spacer(Modifier.width(6.dp));Text(nLabel(english,"تست مجدد","RETEST"),color=paper,fontSize=9.sp,fontWeight=FontWeight.Bold)}}
    }
   }
   if(syncError!=null)item{Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF351A23)).padding(10.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Warning,null,tint=yekiThemeColor(0xFFFF8294),modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp));Text(syncError,color=yekiThemeColor(0xFFFFB0B7),fontSize=9.sp,lineHeight=13.sp)}}
   if(query.isNotBlank())item{OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),placeholder={Text(nLabel(english,"جست‌وجوی سرور","Search servers"),fontSize=10.sp,color=muted)},singleLine=true,shape=RoundedCornerShape(16.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=paper,unfocusedTextColor=paper,focusedBorderColor=green,unfocusedBorderColor=stroke,focusedContainerColor=panel,unfocusedContainerColor=panel))}
   when{
    servers.isEmpty()->item{Column(Modifier.fillMaxWidth().padding(vertical=25.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.CloudDownload,null,tint=green,modifier=Modifier.size(35.dp));Text(if(refreshing)nLabel(english,"در حال دریافت سرورها…","Loading servers…")else nLabel(english,"سروری دریافت نشده","No servers loaded"),color=paper,fontSize=12.sp,fontWeight=FontWeight.Bold);if(!refreshing)TextButton(onClick=onRefresh){Text(nLabel(english,"تلاش دوباره","TRY AGAIN"),color=green)}}}
    filtered.isEmpty()->item{Box(Modifier.fillMaxWidth().padding(25.dp),contentAlignment=Alignment.Center){Text(nLabel(english,"سروری پیدا نشد","No servers found"),color=muted,fontSize=11.sp)}}
    else->items(visible,key={"free-"+it.tag}){server->
     val isSelected=selected==server.tag;val healthy=server.online==true;val down=server.online==false;val state=when{healthy->green;down->yekiThemeColor(0xFFFF8194);else->yekiThemeColor(0xFFFFBD68)}
     Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(if(isSelected)yekiThemeColor(0xFF102B1E)else panel).border(1.dp,if(isSelected)yekiThemeColor(0xFF57F49A)else stroke,RoundedCornerShape(21.dp)).clickable{onSelect(server.tag)}.padding(horizontal=11.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(47.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF182B24)),contentAlignment=Alignment.Center){Text(nFlag(server.name+" "+server.tag),fontSize=26.sp)}
      Spacer(Modifier.width(10.dp))
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(server.name,color=paper,fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).clip(CircleShape).background(state));Spacer(Modifier.width(5.dp));Text(if(healthy)nLabel(english,"پایدار","STABLE")else if(down)nLabel(english,"وصل نشد","FAILED")else nLabel(english,"در انتظار تست","NOT TESTED"),color=state,fontSize=9.sp,fontWeight=FontWeight.SemiBold);Text(" · "+server.protocol.uppercase(),color=muted,fontSize=8.sp)}}
      Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(5.dp)){Text(server.latencyMs?.takeIf{healthy}?.toString()?.plus(" ms")?:"-- ms",color=if(healthy)green else muted,fontSize=12.sp,fontWeight=FontWeight.Black);Surface(onClick={if(isSelected)onConnect()else onSelect(server.tag)},enabled=healthy&&!connected&&!smartScanning,shape=RoundedCornerShape(13.dp),color=if(isSelected)yekiThemeColor(0xFF24E977)else yekiThemeColor(0xFF123A29)){Row(Modifier.padding(horizontal=11.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Text(if(isSelected)nLabel(english,"اتصال","CONNECT")else nLabel(english,"انتخاب","SELECT"),color=if(isSelected)yekiThemeColor(0xFF062416)else green,fontSize=9.sp,fontWeight=FontWeight.Black);if(isSelected){Spacer(Modifier.width(4.dp));Icon(Icons.Default.Bolt,null,tint=yekiThemeColor(0xFF062416),modifier=Modifier.size(13.dp))}}}}
     }
    }
   }
  }
 }
}
@Composable
internal fun AtelierSettingsScreen(english:Boolean,selectedTheme:String,onLanguage:()->Unit,onTheme:(String)->Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,yekiThemeColor(0xFF111A14),P))).verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        K("YEKI  /  CONTROL ROOM",B)
        Text(nLabel(english,"تنظیمات","Settings"),color=I,fontSize=30.sp,fontWeight=FontWeight.Black)
        Text(nLabel(english,"تجربهٔ یِکی را مطابق سلیقه‌ات تنظیم کن.","Make Yeki feel like yours."),color=M,fontSize=10.sp)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(yekiThemeColor(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.Language,null,tint=B,modifier=Modifier.size(21.dp))}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"زبان برنامه","APP LANGUAGE"),color=I,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(if(english)"English" else "فارسی",color=M,fontSize=9.sp)}
            Surface(onClick=onLanguage,color=yekiThemeColor(0xFF26382A),shape=RoundedCornerShape(11.dp)){Text(nLabel(english,"تغییر","CHANGE"),Modifier.padding(horizontal=13.dp,vertical=8.dp),color=B,fontSize=9.sp,fontWeight=FontWeight.Bold)}
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(yekiThemeColor(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.DarkMode,null,tint=B,modifier=Modifier.size(21.dp))}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"ظاهر روشن","LIGHT THEME"),color=I,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"حالت روشن برنامه","Use a light appearance"),color=M,fontSize=9.sp)}
            Switch(checked=selectedTheme=="light",onCheckedChange={onTheme(if(it)"light" else "yeki")},colors=SwitchDefaults.colors(checkedThumbColor=P,checkedTrackColor=B))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(yekiThemeColor(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(yekiThemeColor(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.SupportAgent,null,tint=B,modifier=Modifier.size(21.dp))}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"پشتیبانی یِکی","YEKI SUPPORT"),color=I,fontSize=12.sp,fontWeight=FontWeight.Bold);Text("@AJIBMASTM",color=M,fontSize=9.sp)}
            Icon(Icons.Default.VerifiedUser,null,tint=A)
        }
        K(nLabel(english,"UPDATES & MAINTENANCE","به‌روزرسانی و نگهداری"),B)
        AppUpdateCard(english)
        Row(Modifier.fillMaxWidth().padding(top=4.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text("YEKI VPN",color=I,fontSize=15.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp);Text(nLabel(english,"اتصال مستقل؛ تجربه‌ای یکپارچه","Independent connection. One experience."),color=M,fontSize=8.sp)}
            Text("Y/",color=B,fontSize=29.sp,fontWeight=FontWeight.Black,letterSpacing=(-2).sp)
        }
    }
}
@Composable
internal fun AtelierBottomNavigation(current:Tab,english:Boolean,onSelect:(Tab)->Unit){
 val entries=listOf(
  Triple(Tab.HOME,Icons.Default.Home,nLabel(english,"خانه","HOME")),
  Triple(Tab.FREE,Icons.Default.Wifi,nLabel(english,"رایگان","FREE")),
  Triple(Tab.SERVERS,Icons.Default.Public,nLabel(english,"اشتراکی","SERVERS")),
  Triple(Tab.SUBSCRIPTION,Icons.Default.Key,nLabel(english,"اشتراک","KEY")),
  Triple(Tab.SETTINGS,Icons.Default.Settings,nLabel(english,"تنظیمات","SETTINGS"))
 )
 Surface(color=yekiThemeColor(0xFF08130F),shape=RoundedCornerShape(topStart=23.dp,topEnd=23.dp),
  border=androidx.compose.foundation.BorderStroke(1.dp,yekiThemeColor(0xFF1B382D)),tonalElevation=0.dp) {
  Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=6.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
   entries.forEach{(tab,icon,label)->
    val active=current==tab
    Surface(onClick={onSelect(tab)},modifier=Modifier.weight(1f),color=if(active)yekiThemeColor(0xFF173B2A)else Color.Transparent,
     shape=RoundedCornerShape(17.dp),border=if(active)androidx.compose.foundation.BorderStroke(1.dp,yekiThemeColor(0xFF2E8A53).copy(alpha=.55f))else null) {
     Column(Modifier.padding(vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
      Icon(icon,null,tint=if(active)yekiThemeColor(0xFFB9FF45)else yekiThemeColor(0xFF98A9A0),modifier=Modifier.size(21.dp))
      Text(label,color=if(active)yekiThemeColor(0xFFB9FF45)else yekiThemeColor(0xFF98A9A0),fontSize=8.sp,fontWeight=if(active)FontWeight.Black else FontWeight.Medium,maxLines=1)
     }
    }
   }
  }
 }
}

@Composable
internal fun AtelierStartupScreen(english: Boolean, ready: Boolean) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(yekiThemeColor(0xFF080C0B), yekiThemeColor(0xFF101813), yekiThemeColor(0xFF080C0B)))), contentAlignment = Alignment.Center) {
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