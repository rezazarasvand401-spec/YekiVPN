package com.yekivpn.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

private val PBg = Color(0xFF090B10)
private val PSurface = Color(0xFF151923)
private val PLine = Color(0xFF292F3D)
private val PWhite = Color(0xFFF5F3EF)
private val PMuted = Color(0xFF9298A7)
private val PMint = Color(0xFFFF7548)
private val PAqua = Color(0xFFA78BFA)
private val PRed = Color(0xFFFF5368)
private fun pl(en:Boolean, fa:String, us:String) = if(en) us else fa
private fun premiumBytes(bytes:Long):String { val v=bytes.coerceAtLeast(0L); return when { v >= (1L shl 30) -> String.format(java.util.Locale.US, "%.2f GB", v.toDouble()/(1L shl 30)); v >= (1L shl 20) -> String.format(java.util.Locale.US, "%.0f MB", v.toDouble()/(1L shl 20)); else -> String.format(java.util.Locale.US, "%.0f KB", v.toDouble()/1024.0) } }

@Composable private fun PAtmosphere(modifier:Modifier=Modifier) {
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF111621),PBg,Color(0xFF0D1018)))))
}
@Composable private fun PHeading(kicker:String,title:String,subtitle:String?=null,action:(@Composable ()->Unit)?=null) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(kicker,color=PAqua,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.8.sp)
            Text(title,color=PWhite,fontSize=19.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.35).sp,lineHeight=24.sp)
            if(subtitle!=null) Text(subtitle,color=PMuted,fontSize=10.sp,lineHeight=15.sp)
        }
        if(action!=null) action()
    }
}
@Composable private fun PRefreshControl(english:Boolean,refreshing:Boolean,compact:Boolean=false,onClick:()->Unit) {
    val motion=rememberInfiniteTransition(label="route-refresh")
    val angle by motion.animateFloat(0f,360f,infiniteRepeatable(tween(900,easing=LinearEasing),RepeatMode.Restart),label="refresh-angle")
    Row(Modifier.clickable(enabled=!refreshing,onClick=onClick).padding(start=5.dp,top=4.dp,bottom=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Icon(if(refreshing)Icons.Default.Sync else Icons.Default.Refresh,null,tint=if(refreshing)PAqua else PMint,
            modifier=Modifier.size(15.dp).graphicsLayer { rotationZ=if(refreshing)angle else 0f })
        Text(if(refreshing)pl(english,"در حال بررسی","SCANNING") else pl(english,"تازه‌سازی","REFRESH"),
            color=if(refreshing)PAqua else PMint,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=.25.sp)
    }
}

@Composable private fun PRouteHero(english:Boolean,free:Boolean,refreshing:Boolean,onRefresh:()->Unit) {
    Column(Modifier.fillMaxWidth().padding(top=7.dp,bottom=7.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(if(free)"YEKI  /  OPEN NETWORK" else "YEKI  /  ROUTE INTELLIGENCE",
                    color=PAqua,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.25.sp)
                Text(if(free)pl(english,"شبکهٔ رایگان","FREE NETWORK") else pl(english,"سرورها","SERVERS"),
                    color=PWhite,fontSize=18.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.35).sp,lineHeight=22.sp)
                Text(if(free)pl(english,"آزمون مسیرهای عمومی و بررسی اتصال واقعی.","Test public routes and validate the tunnel.")
                    else pl(english,"وضعیت و تأخیر مسیرهای اشتراک.","Subscription route status and latency."),
                    color=PMuted,fontSize=9.sp,lineHeight=13.sp)
            }
            PRefreshControl(english,refreshing,true,onRefresh)
        }
        HorizontalDivider(color=PLine.copy(alpha=.65f),thickness=.6.dp)
    }
}

@Composable private fun PStat(value:String,label:String,accent:Color=PMint,modifier:Modifier=Modifier) {
    Column(modifier.padding(vertical=5.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Text(value,color=accent,fontSize=19.sp,fontWeight=FontWeight.Black,maxLines=1)
        Text(label,color=PMuted,fontSize=9.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}
@Composable private fun PTextAction(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,detail:String?=null,accent:Color=PMint,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=11.dp,horizontal=3.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=accent,modifier=Modifier.size(21.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold)
            if(detail!=null) Text(detail,color=PMuted,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Icon(Icons.Default.ChevronRight,null,tint=PMuted,modifier=Modifier.size(17.dp))
    }
}
@Composable private fun PServerRow(english:Boolean,server:ServerEntry,selected:Boolean,favorite:Boolean,showFavorite:Boolean=true,onSelect:()->Unit,onFavorite:()->Unit) {
    val online=server.online==true
    val pingColor=if(online)PMint else if(server.online==false)PRed else PMuted
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
            .background(if(selected)Color(0xFF34231F)else PSurface)
            .border(1.dp,if(selected)PMint.copy(alpha=.78f)else PLine,RoundedCornerShape(15.dp))
            .clickable(onClick=onSelect).padding(horizontal=12.dp,vertical=11.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if(selected)Color(0xFF59311F)else Color(0xFF222735)),contentAlignment=Alignment.Center) {
            if(selected) Icon(Icons.Default.CheckCircle,null,tint=PMint,modifier=Modifier.size(23.dp))
            else Text(when { "turkey" in server.name.lowercase() || "ترکیه" in server.name -> "🇹🇷"; "usa" in server.name.lowercase() || "united states" in server.name.lowercase() -> "🇺🇸"; "germany" in server.name.lowercase() || "آلمان" in server.name -> "🇩🇪"; "netherlands" in server.name.lowercase() || "هلند" in server.name -> "🇳🇱"; "france" in server.name.lowercase() || "فرانسه" in server.name -> "🇫🇷"; "uk" in server.name.lowercase() || "انگلیس" in server.name -> "🇬🇧"; else -> "🌐" },fontSize=20.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(server.name,color=PWhite,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text("${server.protocol.uppercase()}  ·  ${server.host}:${server.port}",color=PMuted,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(selected) Text(pl(english,"مسیر انتخاب‌شده","SELECTED ROUTE"),color=PMint,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=.7.sp)
        }
        Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Surface(color=pingColor.copy(alpha=.12f),shape=RoundedCornerShape(8.dp),border=BorderStroke(1.dp,pingColor.copy(alpha=.35f))) {
                Text(server.latencyMs?.let { "${it} ms" } ?: if(server.online==false) "OFFLINE" else "—",
                    Modifier.padding(horizontal=8.dp,vertical=5.dp),color=pingColor,fontSize=11.sp,fontWeight=FontWeight.Black)
            }
            Text(if(server.latencySource=="TUNNEL")pl(english,"پینگ تونل","VPN PING")else pl(english,"پاسخ TCP","TCP RTT"),color=PMuted,fontSize=7.sp,fontWeight=FontWeight.Bold)
            if(showFavorite) IconButton(onClick=onFavorite,modifier=Modifier.size(23.dp)) { Icon(if(favorite)Icons.Default.Star else Icons.Default.StarBorder,null,tint=if(favorite)PMint else PMuted,modifier=Modifier.size(14.dp)) }
        }
    }
    Spacer(Modifier.height(5.dp))
}

@Composable
internal fun YekiPremiumHeader(english:Boolean) {
    Row(
        Modifier.fillMaxWidth().background(PBg).padding(horizontal=20.dp, vertical=11.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(PMint, Color(0xFFFFA06E)))),
            contentAlignment=Alignment.Center
        ) {
            Text("Y", color=PBg, fontSize=23.sp, fontWeight=FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
            Text("YekiVPN", color=PWhite, fontSize=16.sp, fontWeight=FontWeight.Black, letterSpacing=(-.3).sp)
            Text(pl(english,"PRIVATE NETWORK","شبکهٔ خصوصی"), color=PMuted, fontSize=8.sp, fontWeight=FontWeight.Bold, letterSpacing=1.15.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(CircleShape).background(PSurface).border(1.dp,PLine,CircleShape)
                .padding(horizontal=10.dp, vertical=6.dp),
            verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(PMint))
            Text(pl(english,"SECURE","امن"), color=PMuted, fontSize=8.sp, fontWeight=FontWeight.Black, letterSpacing=.7.sp)
        }
    }
}

@Composable
internal fun YekiPremiumBottomNavigation(current:Tab,english:Boolean,onSelect:(Tab)->Unit) {
    val entries=listOf(
        Triple(Tab.HOME,Icons.Default.Home,pl(english,"خانه","HOME")),
        Triple(Tab.FREE,Icons.Default.Wifi,pl(english,"رایگان","FREE")),
        Triple(Tab.SERVERS,Icons.Default.Public,pl(english,"سرورها","NODES")),
        Triple(Tab.SUBSCRIPTION,Icons.Default.Key,pl(english,"اشتراک","ACCESS")),
        Triple(Tab.SETTINGS,Icons.Default.Tune,pl(english,"تنظیمات","SETTINGS"))
    )
    Surface(color=PBg, shadowElevation=12.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(start=8.dp,end=8.dp,top=7.dp,bottom=5.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            entries.forEach { (tab,icon,label) ->
                val active=current==tab
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                        .background(if(active)PMint.copy(alpha=.11f) else Color.Transparent)
                        .clickable { onSelect(tab) }.padding(vertical=7.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(3.dp)
                ) {
                    Icon(icon,null,tint=if(active)PMint else PMuted,modifier=Modifier.size(19.dp))
                    Text(label,color=if(active)PMint else PMuted,fontSize=8.sp,fontWeight=if(active)FontWeight.Black else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
internal fun YekiPremiumServersScreen(
    english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,vpnStatus:String,
    favorites:Set<String>,onToggleFavorite:(String)->Unit,onRefresh:()->Unit,onSelect:(String)->Unit,syncError:String?=null
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val filtered=remember(servers,search,filter,favorites) {
        servers.filter { (search.isBlank() || it.name.contains(search,true) || it.host.contains(search,true) || it.protocol.contains(search,true)) &&
            (filter!="ready" || it.online==true) && (filter!="favorites" || it.tag in favorites) }
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111621),PBg,Color(0xFF0D1018)))).padding(horizontal=17.dp)) {
        PRouteHero(english,false,refreshing,onRefresh)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                .background(if(selected=="smart")Color(0xFF34231F)else PSurface)
                .border(1.dp,if(selected=="smart")PMint.copy(alpha=.78f)else PLine,RoundedCornerShape(15.dp))
                .clickable { onSelect("smart") }.padding(horizontal=12.dp,vertical=11.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF34231F)),contentAlignment=Alignment.Center) {
                Icon(Icons.Default.AutoAwesome,null,tint=PMint,modifier=Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(pl(english,"انتخاب هوشمند","SMART ROUTE"),color=PWhite,fontSize=12.sp,fontWeight=FontWeight.Black)
                Text(pl(english,"آزمایش مسیرها و جابه‌جایی خودکار در صورت خطا","Measure routes and fail over when a tunnel fails"),color=PMuted,fontSize=8.sp)
            }
            if(selected=="smart") Icon(Icons.Default.CheckCircle,null,tint=PMint,modifier=Modifier.size(21.dp))
            else Text(pl(english,"انتخاب","SELECT"),color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(PSurface).padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.Search,null,tint=PAqua,modifier=Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Box(Modifier.weight(1f)) {
                if(search.isEmpty()) Text(pl(english,"جست‌وجوی کشور، نام یا آدرس سرور","Search country, name or server address"),color=PMuted,fontSize=10.sp)
                BasicTextField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=PWhite,fontSize=11.sp))
            }
            if(search.isNotEmpty()) Icon(Icons.Default.Close,null,tint=PMuted,modifier=Modifier.size(16.dp).clickable{search=""})
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
            listOf("all" to pl(english,"همه","ALL"),"ready" to pl(english,"پاسخ‌گو","ONLINE"),"favorites" to pl(english,"علاقه‌مندی","SAVED")).forEach { (id,label) ->
                val active=filter==id
                Surface(onClick={filter=id},shape=RoundedCornerShape(9.dp),color=if(active)Color(0xFF34231F)else Color(0xFF171B25),border=BorderStroke(1.dp,if(active)PMint.copy(alpha=.65f)else PLine)) {
                    Text(label,Modifier.padding(horizontal=12.dp,vertical=7.dp),color=if(active)PMint else PMuted,fontSize=9.sp,fontWeight=FontWeight.Bold,maxLines=1)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}/${servers.size}",color=PMuted,fontSize=9.sp,fontWeight=FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=7.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if(vpnStatus=="connected")PAqua else PMint))
            Spacer(Modifier.width(7.dp))
            Text(if(vpnStatus=="connected")pl(english,"اتصال محافظت‌شده فعال است","PROTECTED CONNECTION") else pl(english,"آمادهٔ انتخاب سرور","READY TO SELECT"),color=if(vpnStatus=="connected")PAqua else PMint,fontSize=8.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(lastSync?.let { pl(english,"به‌روزرسانی $it","Updated $it") } ?: pl(english,"هنوز همگام‌سازی نشده","NOT SYNCED"),color=PMuted,fontSize=7.sp,maxLines=1)
        }
        if(syncError!=null) Text(syncError,color=PRed,fontSize=9.sp,modifier=Modifier.padding(bottom=5.dp))
        HorizontalDivider(color=PLine.copy(alpha=.8f),thickness=.7.dp)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(top=3.dp,bottom=12.dp)) {
            items(filtered,key={it.tag}) { server ->
                PServerRow(english,server,server.tag==selected,server.tag in favorites,true,{onSelect(server.tag)},{onToggleFavorite(server.tag)})
            }
            if(filtered.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top=38.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.TravelExplore,null,tint=PMuted,modifier=Modifier.size(30.dp))
                    Text(pl(english,"سروری با این مشخصات پیدا نشد","No matching servers found"),color=PMuted,fontSize=11.sp)
                }
            }
        }
    }
}

@Composable
internal fun YekiPremiumFreeScreen(
    english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,smartScanning:Boolean,
    onRefresh:()->Unit,onSmartConnect:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean
) {
    val tunnelGood=servers.count{it.online==true && it.latencySource=="TUNNEL"}; val tcpGood=servers.count{it.online==true && it.latencySource!="TUNNEL"}; val failed=servers.count{it.online==false}; val waiting=(servers.size-tunnelGood-tcpGood-failed).coerceAtLeast(0)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111621),PBg,Color(0xFF0D1018)))).padding(horizontal=18.dp)) {
        PRouteHero(english,true,refreshing,onRefresh)
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
            PStat(tunnelGood.toString(),pl(english,"تونل تأییدشده","VPN VERIFIED"),PMint)
            PStat(tcpGood.toString(),pl(english,"فقط پاسخ TCP","TCP ONLY"),PAqua)
            PStat((failed+waiting).toString(),pl(english,"نیازمند بررسی","UNVERIFIED"),Color(0xFFFFC46B))
        }
        HorizontalDivider(color=PLine)
        Text(pl(english,"آزمایش پورت، تضمین عبور ترافیک VPN نیست؛ اتصال واقعی جداگانه بررسی می‌شود.","A port probe does not guarantee a working VPN tunnel; real traffic is validated separately."),color=PMuted,fontSize=8.sp,lineHeight=13.sp,modifier=Modifier.padding(vertical=10.dp))
        Row(Modifier.fillMaxWidth().clickable(enabled=!smartScanning&&servers.isNotEmpty()&&!connected,onClick=onSmartConnect).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(39.dp).clip(CircleShape).background(Brush.linearGradient(listOf(PMint,PAqua))),contentAlignment=Alignment.Center){if(smartScanning)CircularProgressIndicator(Modifier.size(19.dp),color=PBg,strokeWidth=2.dp)else Icon(Icons.Default.AutoAwesome,null,tint=PBg)}
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(pl(english,"اتصال هوشمند","SMART CONNECT"),color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Black);Text(pl(english,"بهترین گزینه را با آزمون تونل پیدا کن","Find the best candidate using tunnel validation"),color=PMuted,fontSize=8.sp)}
            Icon(Icons.Default.ArrowForwardIos,null,tint=PMint,modifier=Modifier.size(13.dp))
        }
        HorizontalDivider(color=PLine)
        Row(Modifier.fillMaxWidth().clickable(onClick=onConnect).padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(if(connected)Icons.Default.PowerSettingsNew else Icons.Default.Link,null,tint=if(connected)PRed else PAqua,modifier=Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(if(connected)pl(english,"قطع اتصال رایگان","DISCONNECT FREE VPN") else pl(english,"اتصال به سرور انتخاب‌شده","CONNECT SELECTED SERVER"),color=if(connected)PRed else PAqua,fontSize=9.sp,fontWeight=FontWeight.Black)
        }
        if(syncError!=null) Text(syncError,color=PRed,fontSize=9.sp,modifier=Modifier.padding(vertical=6.dp))
        Text(pl(english,"سرورهای قابل بررسی","TESTABLE ROUTES"),color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.3.sp,modifier=Modifier.padding(top=9.dp,bottom=2.dp))
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=18.dp)) {
            items(servers.take(10),key={it.tag}) { s -> PServerRow(english,s,s.tag==selected,false,false,{onSelect(s.tag)},{}) }
        }
    }
}

@Composable
internal fun YekiPremiumAccessScreen(
    english:Boolean,key:String,activation:ActivationResult?,subscriptions:List<ActivationResult>,selectedSubscriptionId:String?,
    onSelectSubscription:(String)->Unit,onRemoveSubscription:(String)->Unit,usage:SubscriptionUsage?,activating:Boolean,
    activationError:String?,onKey:(String)->Unit,onActivate:()->Unit,onClear:()->Unit
) {
    val clipboard=LocalClipboardManager.current
    LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111621),PBg,Color(0xFF0D1018)))),contentPadding=PaddingValues(horizontal=18.dp,vertical=15.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
        item { PHeading("YEKI  /  ACCESS VAULT",pl(english,"اشتراک من","MY MEMBERSHIP"),pl(english,"کلید اختصاصی و سرویس‌های فعال را مدیریت کن.","Manage your private key and active services.")) }
        item {
            Column(Modifier.fillMaxWidth().padding(top=4.dp,bottom=3.dp)) {
                Text(pl(english,"کلید فعال‌سازی","ACTIVATION KEY"),color=PAqua,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)
                Spacer(Modifier.height(9.dp))
                OutlinedTextField(value=key,onValueChange=onKey,modifier=Modifier.fillMaxWidth(),placeholder={Text("YEKI-XXXX-XXXX-XXXX",color=PMuted,fontSize=11.sp)},singleLine=true,keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(13.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=PWhite,unfocusedTextColor=PWhite,focusedBorderColor=PMint,unfocusedBorderColor=PLine,cursorColor=PMint,focusedContainerColor=PSurface,unfocusedContainerColor=PSurface))
                Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(pl(english,"فعال‌سازی کلید","ACTIVATE KEY"),Modifier.clickable(enabled=!activating&&key.isNotBlank(),onClick=onActivate).padding(vertical=10.dp),color=if(key.isNotBlank())PMint else PMuted,fontSize=10.sp,fontWeight=FontWeight.Black)
                    Text(pl(english,"پاک‌کردن","CLEAR"),Modifier.clickable(onClick=onClear).padding(vertical=10.dp),color=PMuted,fontSize=9.sp)
                    if(activating) CircularProgressIndicator(Modifier.size(15.dp),color=PMint,strokeWidth=2.dp)
                }
                if(activationError!=null) Text(activationError,color=PRed,fontSize=9.sp)
            }
        }
        item { HorizontalDivider(color=PLine);Text(pl(english,"سرویس‌های فعال","ACTIVE SERVICES"),color=PAqua,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp,modifier=Modifier.padding(top=4.dp)) }
        if(subscriptions.isEmpty()) item { Column(Modifier.fillMaxWidth().padding(vertical=23.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){Icon(Icons.Default.KeyOff,null,tint=PMuted,modifier=Modifier.size(27.dp));Text(pl(english,"هنوز اشتراکی اضافه نشده","No membership added yet"),color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(pl(english,"کلید خریداری‌شده را در بالا وارد کن.","Enter your purchased key above."),color=PMuted,fontSize=9.sp)} }
        items(subscriptions,key={it.id}) { sub ->
            val active=sub.id==selectedSubscriptionId
            Column(Modifier.fillMaxWidth().clickable{onSelectSubscription(sub.id)}.padding(vertical=10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield,null,tint=if(active)PMint else PAqua,modifier=Modifier.size(21.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text(sub.serviceName,color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold)
                        Text("${sub.trafficGb} GB",color=PMuted,fontSize=9.sp)
                    }
                    Text(if(active)pl(english,"فعال","ACTIVE") else pl(english,"انتخاب","SELECT"),color=if(active)PMint else PMuted,fontSize=8.sp,fontWeight=FontWeight.Black)
                    IconButton(onClick={onRemoveSubscription(sub.id)},modifier=Modifier.size(31.dp)){Icon(Icons.Default.DeleteOutline,null,tint=PRed,modifier=Modifier.size(17.dp))}
                }
                if(active&&usage!=null) {
                    val fraction=if(usage.total>0L)(usage.used.toDouble()/usage.total).toFloat().coerceIn(0f,1f) else 0f
                    Spacer(Modifier.height(9.dp))
                    LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),color=PMint,trackColor=PLine)
                    Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("${premiumBytes(usage.used)} / ${premiumBytes(usage.total)}",color=PMuted,fontSize=8.sp)
                        Text("${premiumBytes(usage.remaining)} ${pl(english,"باقی‌مانده","LEFT")}",color=PMint,fontSize=8.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
            HorizontalDivider(color=PLine.copy(alpha=.7f))
        }
        if(activation!=null) item {
            Column(Modifier.fillMaxWidth().padding(top=5.dp)) {
                Text(pl(english,"لینک خصوصی اشتراک","PRIVATE SUBSCRIPTION LINK"),color=PAqua,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.1.sp)
                Text(activation.subscriptionUrl,color=PMuted,fontSize=8.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(vertical=7.dp))
                Text(pl(english,"کپی لینک","COPY LINK"),Modifier.clickable{clipboard.setText(AnnotatedString(activation.subscriptionUrl))}.padding(vertical=7.dp),color=PMint,fontSize=9.sp,fontWeight=FontWeight.Black)
            }
        }
    }
}
