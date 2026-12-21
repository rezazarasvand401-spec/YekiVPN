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
    Row(Modifier.fillMaxWidth().background(Color(0xFF090F0B)).padding(horizontal=19.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF25133B)),contentAlignment=Alignment.Center) {
            Text("Y",color=Color(0xFFB7F36B),fontSize=23.sp,fontWeight=FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("YEKI VPN",color=I,fontSize=14.sp,fontWeight=FontWeight.Black,letterSpacing=1.6.sp)
            Text(nLabel(english,"شبکهٔ خصوصی تو","YOUR PRIVATE NETWORK"),color=M,fontSize=8.sp,letterSpacing=.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("01  /  26",color=B,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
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
    english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,
    vpnStatus:String,favorites:Set<String>,onToggleFavorite:(String)->Unit,onRefresh:()->Unit,
    onSelect:(String)->Unit,syncError:String?=null
) {
    var search by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    val filtered=remember(servers,search,favorites,onlyFavorites){servers.filter{(search.isBlank()||it.name.contains(search,true)||it.tag.contains(search,true)||it.protocol.contains(search,true)||it.host.contains(search,true))&&(!onlyFavorites||it.tag in favorites)}}
    val ready=servers.count{it.online==true};val down=servers.count{it.online==false}
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,Color(0xFF111B14),P)))) {
        Column(Modifier.padding(start=20.dp,end=20.dp,top=17.dp,bottom=11.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    K("YEKI  /  PRIVATE ROUTES",B)
                    Text(nLabel(english,"سرورهای اختصاصی","Your routes"),color=I,fontSize=28.sp,fontWeight=FontWeight.Black)
                    Text(nLabel(english,"مسیرهای متصل به اشتراک تو","Routes linked to your subscription"),color=M,fontSize=10.sp)
                }
                Surface(onClick=onRefresh,enabled=!refreshing,color=Color(0xFF1D2B21),shape=RoundedCornerShape(14.dp)) {
                    Box(Modifier.size(43.dp),contentAlignment=Alignment.Center){if(refreshing)CircularProgressIndicator(Modifier.size(19.dp),color=B,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=B)}
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                listOf(Triple(servers.size.toString(),nLabel(english,"کل مسیرها","TOTAL"),I),Triple(ready.toString(),nLabel(english,"پاسخ‌گو","REACHABLE"),B),Triple(down.toString(),nLabel(english,"بی‌پاسخ","OFFLINE"),R)).forEachIndexed{index,metric->
                    if(index>0)Box(Modifier.width(1.dp).height(28.dp).background(L))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){Text(metric.first,color=metric.third,fontSize=19.sp,fontWeight=FontWeight.Black);Text(metric.second,color=M,fontSize=8.sp,fontWeight=FontWeight.Bold)}
                }
                if(lastSync!=null)Icon(Icons.Default.CloudDone,null,tint=A,modifier=Modifier.size(18.dp))
            }
            OutlinedTextField(value=search,onValueChange={search=it},modifier=Modifier.fillMaxWidth(),
                placeholder={Text(nLabel(english,"نام، کشور یا پروتکل را جست‌وجو کن","Search name, country or protocol"),fontSize=10.sp,color=M)},
                leadingIcon={Icon(Icons.Default.Search,null,tint=B)},
                trailingIcon={if(search.isNotEmpty())IconButton(onClick={search=""}){Icon(Icons.Default.Close,null,tint=M)}},
                singleLine=true,shape=RoundedCornerShape(15.dp),
                colors=OutlinedTextFieldDefaults.colors(focusedTextColor=I,unfocusedTextColor=I,cursorColor=B,focusedBorderColor=B,unfocusedBorderColor=L,focusedContainerColor=Color(0xFF151F19),unfocusedContainerColor=Color(0xFF151F19)))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(nLabel(english,"مسیر اتصال","CONNECTION ROUTES"),color=I,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f))
                Surface(onClick={onlyFavorites=!onlyFavorites},color=if(onlyFavorites)Color(0xFF2A3A2C)else Color.Transparent,shape=CircleShape,border=androidx.compose.foundation.BorderStroke(1.dp,if(onlyFavorites)B else L)) {
                    Row(Modifier.padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){Icon(if(onlyFavorites)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(onlyFavorites)R else M,modifier=Modifier.size(14.dp));Spacer(Modifier.width(5.dp));Text(nLabel(english,"علاقه‌مندی‌ها","FAVORITES"),color=if(onlyFavorites)B else M,fontSize=8.sp,fontWeight=FontWeight.Bold)}
                }
            }
            Surface(onClick={onSelect("smart")},color=if(selected=="smart")Color(0xFF25372A)else Color(0xFF151F19),shape=RoundedCornerShape(15.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(selected=="smart")B else L)) {
                Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(37.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF2C3D2E)),contentAlignment=Alignment.Center){Icon(Icons.Default.AutoAwesome,null,tint=B)}
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){Text(nLabel(english,"انتخاب هوشمند","SMART ROUTE"),color=I,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"انتخاب مسیر پاسخ‌گو به‌صورت خودکار","Automatically choose a reachable route"),color=M,fontSize=9.sp)}
                    if(selected=="smart")Icon(Icons.Default.CheckCircle,null,tint=B)
                }
            }
            if(vpnStatus=="connected"||vpnStatus=="connecting")Text(nLabel(english,"برای آزمایش تازهٔ تأخیر، ابتدا VPN را قطع کن.","Disconnect VPN before a fresh latency test."),color=Color(0xFFFFB76E),fontSize=9.sp)
            if(syncError!=null)Surface(color=Color(0xFF351C24),shape=RoundedCornerShape(13.dp)){Column(Modifier.padding(11.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(nLabel(english,"همگام‌سازی ناموفق بود","SYNC FAILED"),color=R,fontSize=9.sp,fontWeight=FontWeight.Black);Text(syncError,color=I,fontSize=9.sp);TextButton(onClick=onRefresh,enabled=!refreshing){Text(nLabel(english,"تلاش دوباره","TRY AGAIN"),color=B)}}}
        }
        when {
            servers.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){Icon(Icons.Default.Dns,null,tint=B,modifier=Modifier.size(35.dp));Text(nLabel(english,"هنوز سروری از اشتراک دریافت نشده","No subscription routes loaded"),color=I,fontSize=13.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"کلید اشتراک را فعال کن و دوباره همگام‌سازی بزن.","Activate your key, then sync again."),color=M,fontSize=10.sp);Button(onClick=onRefresh,enabled=!refreshing,colors=ButtonDefaults.buttonColors(containerColor=B,contentColor=P)){Text(nLabel(english,"همگام‌سازی سرورها","SYNC ROUTES"))}}}
            filtered.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Text(nLabel(english,"نتیجه‌ای پیدا نشد","No matching routes"),color=M,fontSize=11.sp)}
            else->LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(start=17.dp,end=17.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                items(filtered,key={it.tag}){item->
                    val chosen=selected==item.tag
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if(chosen)Color(0xFF24372A)else Color(0xFF151F19)).border(1.dp,if(chosen)B.copy(alpha=.75f)else L,RoundedCornerShape(16.dp)).clickable{onSelect(item.tag)}.padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(nFlag(item.name+" "+item.tag),fontSize=23.sp);Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(item.name,color=I,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.protocol.uppercase()+if(item.host.isNotBlank())"  ·  "+item.host else "",color=M,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}
                        Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){Text(item.latencyMs?.let{"$it ms"}?:"—",color=if(item.online==true)B else M,fontSize=10.sp,fontWeight=FontWeight.Black);Text(if(item.online==true)nLabel(english,"پاسخ TCP","TCP OPEN")else if(item.online==false)nLabel(english,"بدون پاسخ","NO TCP")else nLabel(english,"تست نشده","NOT TESTED"),color=M,fontSize=7.sp)}
                        IconButton(onClick={onToggleFavorite(item.tag)}){Icon(if(item.tag in favorites)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(item.tag in favorites)R else M,modifier=Modifier.size(16.dp))}
                        if(chosen)Icon(Icons.Default.CheckCircle,null,tint=B,modifier=Modifier.size(17.dp))
                    }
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
    LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,Color(0xFF111A14),P))),
        contentPadding=PaddingValues(start=19.dp,end=19.dp,top=17.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            K("YEKI  /  MEMBERSHIP",B)
            Text(nLabel(english,"اشتراک تو","Your membership"),color=I,fontSize=29.sp,fontWeight=FontWeight.Black)
            Text(nLabel(english,"کلید و سرویس‌های اختصاصی‌ات را مدیریت کن.","Manage your Yeki key and active services."),color=M,fontSize=10.sp)
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF263B2A),Color(0xFF17231B)))).border(1.dp,Color(0xFF435C43),RoundedCornerShape(22.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(B),contentAlignment=Alignment.Center){Icon(Icons.Default.Key,null,tint=P,modifier=Modifier.size(21.dp))}
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"فعال‌سازی کلید","ACTIVATE YOUR KEY"),color=I,fontSize=12.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"کلید خریداری‌شده از ربات رسمی Yeki را وارد کن.","Enter the key purchased from the official Yeki bot."),color=Color(0xFFBDCCBD),fontSize=9.sp)}
                }
                OutlinedTextField(value=key,onValueChange=onKey,modifier=Modifier.fillMaxWidth(),placeholder={Text("YEKI-XXXX-XXXX-XXXX",color=M,fontSize=11.sp)},label={Text(nLabel(english,"کلید اختصاصی","Activation key"))},singleLine=true,keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(13.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=I,unfocusedTextColor=I,cursorColor=B,focusedBorderColor=B,unfocusedBorderColor=Color(0xFF536354),focusedLabelColor=B,unfocusedLabelColor=M,focusedContainerColor=Color(0xFF121C15),unfocusedContainerColor=Color(0xFF121C15)))
                if(activationError!=null)Text(activationError,color=Color(0xFFFFA18F),fontSize=10.sp)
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
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if(chosen)Color(0xFF203329)else Color(0xFF151F19)).border(1.dp,if(chosen)B.copy(alpha=.75f)else L,RoundedCornerShape(18.dp)).clickable{if(!chosen)onSelectSubscription(item.id)}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if(chosen)B else Color(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.VpnKey,null,tint=if(chosen)P else B,modifier=Modifier.size(21.dp))}
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(item.serviceName,color=I,fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.trafficGb+" GB  ·  "+nLabel(english,"طرح اشتراک","SUBSCRIPTION PLAN"),color=M,fontSize=9.sp)}
                        if(chosen)Icon(Icons.Default.CheckCircle,null,tint=B)else TextButton(onClick={onSelectSubscription(item.id)}){Text(nLabel(english,"انتخاب","SELECT"),color=B,fontSize=9.sp)}
                        IconButton(onClick={confirmRemove=item.id}){Icon(Icons.Default.DeleteOutline,null,tint=R)}
                    }
                    if(chosen&&usage!=null){
                        val fraction=(usage.used.toFloat()/usage.total.coerceAtLeast(1L)).coerceIn(0f,1f)
                        Row(verticalAlignment=Alignment.Bottom){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"مصرف‌شده","USED"),color=M,fontSize=8.sp);Text(subscriptionBytes(usage.used),color=I,fontSize=15.sp,fontWeight=FontWeight.Black)};Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"باقی‌مانده","REMAINING"),color=M,fontSize=8.sp);Text(subscriptionBytes(usage.remaining),color=B,fontSize=15.sp,fontWeight=FontWeight.Black)}}
                        LinearProgressIndicator({fraction},Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),color=B,trackColor=Color(0xFF3A493D))
                    }else if(chosen)Text(nLabel(english,"مصرف پس از همگام‌سازی نمایش داده می‌شود.","Usage appears after the next sync."),color=M,fontSize=9.sp)
                }
            }
        }
        if(activation!=null)item{TextButton(onClick=onClear,modifier=Modifier.fillMaxWidth()){Text(nLabel(english,"حذف اشتراک انتخاب‌شده از این دستگاه","REMOVE SELECTED SUBSCRIPTION"),color=R,fontSize=9.sp)}}
    }
    if(confirmRemove!=null)AlertDialog(onDismissRequest={confirmRemove=null},title={Text(nLabel(english,"حذف سرویس؟","Remove service?"))},text={Text(nLabel(english,"این سرویس از فهرست همین دستگاه حذف می‌شود.","This service will be removed from this device."))},confirmButton={TextButton(onClick={confirmRemove?.let(onRemoveSubscription);confirmRemove=null}){Text(nLabel(english,"حذف","REMOVE"),color=R)}},dismissButton={TextButton(onClick={confirmRemove=null}){Text(nLabel(english,"انصراف","CANCEL"))}})
}
@Composable
internal fun AtelierFreeServersScreen(
 english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,smartScanning:Boolean,
 onRefresh:()->Unit,onSmartConnect:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean
) {
 var query by remember { mutableStateOf("") }
 val filtered=remember(servers,query){servers.filter{query.isBlank()||it.name.contains(query,true)||it.protocol.contains(query,true)||it.host.contains(query,true)}}
 val visible=filtered.take(10);val verified=servers.count{it.online==true};val failed=servers.count{it.online==false}
 val chosen=servers.firstOrNull{it.tag==selected}
 val green=Color(0xFF35F27B);val acid=Color(0xFFB9FF45);val bg=Color(0xFF030A09)
 val panel=Color(0xFF0D1916);val muted=Color(0xFF91A5A0);val paper=Color(0xFFF1FBF5);val line=Color(0xFF203B32)
 Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07150F),bg,Color(0xFF06110D))))) {
  LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(16.dp,10.dp,16.dp,12.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
   item { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text("YEKI  /  FREE NETWORK",color=green,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.7.sp);Text(nLabel(english,"سرورهای رایگان","FREE SERVERS"),color=paper,fontSize=24.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"مسیر واقعی اتصال را پیدا کن","Find a route that really connects"),color=muted,fontSize=9.sp)}
    Surface(onClick=onRefresh,enabled=!refreshing&&!smartScanning,shape=RoundedCornerShape(15.dp),color=panel,border=androidx.compose.foundation.BorderStroke(1.dp,line)){Box(Modifier.size(43.dp),contentAlignment=Alignment.Center){if(refreshing)CircularProgressIndicator(Modifier.size(18.dp),color=green,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=acid,modifier=Modifier.size(21.dp))}}
   } }
   item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF123322),Color(0xFF0B1917),Color(0xFF10202A)))).border(1.dp,Color(0xFF23764C),RoundedCornerShape(26.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(if(smartScanning)nLabel(english,"در حال پیدا کردن سرور سالم","FINDING A WORKING SERVER")else nLabel(english,"اتصال هوشمند","SMART CONNECT"),color=paper,fontSize=17.sp,fontWeight=FontWeight.Black);Text(if(smartScanning)nLabel(english,"تست اتصال واقعی روی گوشی…","Testing real connectivity…")else nLabel(english,"سریع‌ترین مسیر قابل‌اتصال را پیدا کن","Find the fastest reachable route"),color=muted,fontSize=9.sp);Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).clip(CircleShape).background(if(verified>0)green else Color(0xFFFFB86B)));Spacer(Modifier.width(5.dp));Text(if(verified>0)"$verified "+nLabel(english,"سرور تأییدشده","verified")else nLabel(english,"هنوز اتصال موفقی تأیید نشده","No successful connection verified"),color=if(verified>0)green else Color(0xFFFFC477),fontSize=8.sp,fontWeight=FontWeight.Bold)}}
     Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0xFF173B2A)).border(1.dp,green.copy(alpha=.7f),CircleShape),contentAlignment=Alignment.Center){if(smartScanning)CircularProgressIndicator(Modifier.size(35.dp),color=acid,strokeWidth=3.dp)else Icon(Icons.Default.Bolt,null,tint=acid,modifier=Modifier.size(39.dp))}
    }
    Surface(onClick=onSmartConnect,enabled=!refreshing&&!smartScanning&&!connected&&servers.isNotEmpty(),shape=RoundedCornerShape(17.dp),color=Color.Transparent){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFB9FF45),Color(0xFF39EA78),Color(0xFF0EDB86)))).padding(horizontal=15.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Bolt,null,tint=Color(0xFF082116),modifier=Modifier.size(23.dp));Spacer(Modifier.width(9.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){Text(nLabel(english,"اتصال هوشمند","SMART CONNECT"),color=Color(0xFF062015),fontSize=12.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"آزمایش تا پیدا شدن اتصال واقعی","Test until a real connection is found"),color=Color(0xFF16442A),fontSize=8.sp)};Icon(Icons.Default.ArrowForward,null,tint=Color(0xFF062015),modifier=Modifier.size(22.dp))}}
   } }
   item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Color(0xFF0C1714)).border(1.dp,line,RoundedCornerShape(19.dp)).padding(vertical=11.dp,horizontal=7.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){Icon(Icons.Default.Dns,null,tint=green,modifier=Modifier.size(18.dp));Text(nLabel(english,"مسیرها","ROUTES"),color=muted,fontSize=8.sp);Text(servers.size.toString(),color=paper,fontSize=15.sp,fontWeight=FontWeight.Black)}
    Box(Modifier.width(1.dp).height(35.dp).background(line))
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){Icon(Icons.Default.Verified,null,tint=green,modifier=Modifier.size(18.dp));Text(nLabel(english,"سالم","WORKING"),color=muted,fontSize=8.sp);Text(verified.toString(),color=green,fontSize=15.sp,fontWeight=FontWeight.Black)}
    Box(Modifier.width(1.dp).height(35.dp).background(line))
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){Icon(Icons.Default.SignalWifiOff,null,tint=Color(0xFFFF8294),modifier=Modifier.size(18.dp));Text(nLabel(english,"ناموفق","FAILED"),color=muted,fontSize=8.sp);Text(failed.toString(),color=Color(0xFFFF8294),fontSize=15.sp,fontWeight=FontWeight.Black)}
   } }
   item { OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),placeholder={Text(nLabel(english,"جست‌وجوی کشور یا سرور","Search country or server"),color=muted,fontSize=10.sp)},leadingIcon={Icon(Icons.Default.Search,null,tint=acid,modifier=Modifier.size(19.dp))},trailingIcon={if(query.isNotEmpty())IconButton(onClick={query=""}){Icon(Icons.Default.Close,null,tint=muted)}},singleLine=true,shape=RoundedCornerShape(17.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=paper,unfocusedTextColor=paper,cursorColor=acid,focusedBorderColor=green,unfocusedBorderColor=line,focusedContainerColor=panel,unfocusedContainerColor=panel)) }
   item { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(nLabel(english,"سرورهای قابل انتخاب","AVAILABLE SERVERS"),color=paper,fontSize=11.sp,fontWeight=FontWeight.Black);Spacer(Modifier.weight(1f));Text(visible.size.toString()+" / 10",color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold)} }
   if(syncError!=null)item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFF321B24)).padding(10.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Warning,null,tint=Color(0xFFFF8294),modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp));Text(syncError,color=Color(0xFFFFB0B7),fontSize=9.sp,lineHeight=13.sp)} }
   when {
    servers.isEmpty()->item { Column(Modifier.fillMaxWidth().padding(vertical=25.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.CloudDownload,null,tint=green,modifier=Modifier.size(34.dp));Text(if(refreshing)nLabel(english,"در حال دریافت سرورها…","Loading servers…")else nLabel(english,"سروری دریافت نشده","No servers loaded"),color=paper,fontSize=12.sp,fontWeight=FontWeight.Bold);if(!refreshing)TextButton(onClick=onRefresh){Text(nLabel(english,"تلاش دوباره","TRY AGAIN"),color=green)}} }
    filtered.isEmpty()->item { Box(Modifier.fillMaxWidth().padding(25.dp),contentAlignment=Alignment.Center){Text(nLabel(english,"سروری پیدا نشد","No servers found"),color=muted,fontSize=11.sp)} }
    else->items(visible,key={"free-"+it.tag}) { server->
     val chosenNow=selected==server.tag;val healthy=server.online==true;val down=server.online==false;val state=when{healthy->green;down->Color(0xFFFF8294);else->Color(0xFFFFC477)}
     Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(if(chosenNow)Color(0xFF10291D)else panel).border(1.dp,if(chosenNow)Color(0xFF67F39B)else line,RoundedCornerShape(19.dp)).clickable{onSelect(server.tag)}.padding(horizontal=11.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF1B3028)),contentAlignment=Alignment.Center){Text(nFlag(server.name+" "+server.tag),fontSize=23.sp)}
      Spacer(Modifier.width(10.dp))
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(server.name,color=paper,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).clip(CircleShape).background(state));Spacer(Modifier.width(5.dp));Text((if(healthy)nLabel(english,"اتصال واقعی تأیید شد","VERIFIED")else if(down)nLabel(english,"روی این گوشی وصل نشد","FAILED ON DEVICE")else nLabel(english,"آزمایش‌نشده","NOT TESTED"))+" · "+server.protocol.uppercase(),color=state,fontSize=8.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)}}
      Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)){Text(server.latencyMs?.takeIf{healthy}?.let{"$it ms"}?:"—",color=if(healthy)green else muted,fontSize=11.sp,fontWeight=FontWeight.Black);Text(if(chosenNow)nLabel(english,"انتخاب‌شده","SELECTED")else nLabel(english,"انتخاب","SELECT"),color=if(chosenNow)acid else muted,fontSize=8.sp,fontWeight=FontWeight.Bold)}
      Spacer(Modifier.width(5.dp));Icon(if(chosenNow)Icons.Default.CheckCircle else Icons.Default.ChevronRight,null,tint=if(chosenNow)acid else muted,modifier=Modifier.size(18.dp))
     }
    }
   }
  }
  Surface(color=Color(0xFF091511),shape=RoundedCornerShape(topStart=22.dp,topEnd=22.dp),border=androidx.compose.foundation.BorderStroke(1.dp,line)){
   Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=15.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"سرور انتخابی","SELECTED SERVER"),color=muted,fontSize=7.sp,fontWeight=FontWeight.Bold);Text(chosen?.name?:nLabel(english,"سروری انتخاب نشده","No server selected"),color=paper,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)}
    Button(onClick=onConnect,enabled=connected||(!refreshing&&chosen!=null&&chosen.protocol.lowercase() in setOf("vless","vmess","trojan","shadowsocks")&&chosen.host.isNotBlank()&&chosen.port in 1..65535),shape=RoundedCornerShape(14.dp),contentPadding=PaddingValues(horizontal=17.dp,vertical=11.dp),colors=ButtonDefaults.buttonColors(containerColor=if(connected)Color(0xFFFF7187)else green,contentColor=Color(0xFF07180F))){Icon(if(connected)Icons.Default.PowerOff else Icons.Default.PowerSettingsNew,null,modifier=Modifier.size(16.dp));Spacer(Modifier.width(6.dp));Text(if(connected)nLabel(english,"قطع اتصال","DISCONNECT")else nLabel(english,"اتصال","CONNECT"),fontSize=10.sp,fontWeight=FontWeight.Black)}
   }
  }
 }
}
@Composable
internal fun AtelierSettingsScreen(english:Boolean,selectedTheme:String,onLanguage:()->Unit,onTheme:(String)->Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(P,Color(0xFF111A14),P))).verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        K("YEKI  /  CONTROL ROOM",B)
        Text(nLabel(english,"تنظیمات","Settings"),color=I,fontSize=30.sp,fontWeight=FontWeight.Black)
        Text(nLabel(english,"تجربهٔ یِکی را مطابق سلیقه‌ات تنظیم کن.","Make Yeki feel like yours."),color=M,fontSize=10.sp)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.Language,null,tint=B,modifier=Modifier.size(21.dp))}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"زبان برنامه","APP LANGUAGE"),color=I,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(if(english)"English" else "فارسی",color=M,fontSize=9.sp)}
            Surface(onClick=onLanguage,color=Color(0xFF26382A),shape=RoundedCornerShape(11.dp)){Text(nLabel(english,"تغییر","CHANGE"),Modifier.padding(horizontal=13.dp,vertical=8.dp),color=B,fontSize=9.sp,fontWeight=FontWeight.Bold)}
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.DarkMode,null,tint=B,modifier=Modifier.size(21.dp))}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"ظاهر روشن","LIGHT THEME"),color=I,fontSize=12.sp,fontWeight=FontWeight.Bold);Text(nLabel(english,"حالت روشن برنامه","Use a light appearance"),color=M,fontSize=9.sp)}
            Switch(checked=selectedTheme=="light",onCheckedChange={onTheme(if(it)"light" else "yeki")},colors=SwitchDefaults.colors(checkedThumbColor=P,checkedTrackColor=B))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF19251D)).padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2B3B2C)),contentAlignment=Alignment.Center){Icon(Icons.Default.SupportAgent,null,tint=B,modifier=Modifier.size(21.dp))}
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