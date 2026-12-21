package com.yekivpn.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

private val PBg = Color(0xFF090A17)
private val PSurface = Color(0xFF14162B)
private val PLine = Color(0xFF2D3158)
private val PWhite = Color(0xFFF4F3FF)
private val PMuted = Color(0xFF969BB8)
private val PMint = Color(0xFF9B8CFF)
private val PAqua = Color(0xFF42E8D5)
private val PRed = Color(0xFFFF6B6B)
private fun pl(en:Boolean, fa:String, us:String) = if(en) us else fa
private fun premiumBytes(bytes:Long):String {
    val v=bytes.coerceAtLeast(0L)
    return when {
        v >= (1L shl 30) -> String.format(java.util.Locale.US,"%.2f GB",v.toDouble()/(1L shl 30))
        v >= (1L shl 20) -> String.format(java.util.Locale.US,"%.0f MB",v.toDouble()/(1L shl 20))
        else -> String.format(java.util.Locale.US,"%.0f KB",v.toDouble()/1024.0)
    }
}

@Composable
private fun FreshHeading(kicker:String,title:String,subtitle:String?=null,action:(@Composable ()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().padding(top=15.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(kicker,color=PMint,fontSize=9.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.35.sp)
            Text(title,color=PWhite,fontSize=23.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-.5).sp)
            if(subtitle!=null) Text(subtitle,color=PMuted,fontSize=10.sp,lineHeight=15.sp)
        }
        action?.invoke()
    }
}
@Composable
private fun FreshRule(modifier:Modifier=Modifier) { HorizontalDivider(modifier,color=PLine,thickness=1.dp) }

@Composable
internal fun YekiPremiumHeader(english:Boolean,status:String) {
    val protected=status=="connected"
    val pending=status=="connecting"||status=="disconnecting"
    val stateColor=if(protected)PAqua else if(pending)Color(0xFFFFC56E) else PMint
    Row(Modifier.fillMaxWidth().background(PBg).padding(horizontal=20.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(37.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF9B8CFF),Color(0xFF42E8D5)))),contentAlignment=Alignment.Center) {
            Text("Y",color=Color(0xFF090A17),fontSize=24.sp,fontWeight=FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
            Text("YekiVPN",color=PWhite,fontSize=17.sp,fontWeight=FontWeight.Black,letterSpacing=(-.4).sp)
            Text(pl(english,"شبکهٔ خصوصی هوشمند","INTELLIGENT PRIVATE NETWORK"),color=PMuted,fontSize=7.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(20.dp)).background(PSurface).border(1.dp,PLine,RoundedCornerShape(20.dp)).padding(horizontal=10.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(stateColor))
            Text(when{protected->pl(english,"محافظت فعال","PROTECTED");pending->pl(english,"در حال اتصال","CONNECTING");else->pl(english,"آماده","READY")},color=stateColor,fontSize=7.sp,fontWeight=FontWeight.Black,letterSpacing=.4.sp)
        }
    }
}

@Composable
internal fun YekiPremiumBottomNavigation(current:Tab,english:Boolean,onSelect:(Tab)->Unit) {
    val entries=listOf(
        Triple(Tab.HOME,Icons.Default.Home,pl(english,"خانه","HOME")),
        Triple(Tab.FREE,Icons.Default.Wifi,pl(english,"رایگان","FREE")),
        Triple(Tab.SERVERS,Icons.Default.Public,pl(english,"سرورها","LOCATIONS")),
        Triple(Tab.SUBSCRIPTION,Icons.Default.Key,pl(english,"اشتراک","ACCESS")),
        Triple(Tab.SETTINGS,Icons.Default.Settings,pl(english,"تنظیمات","SETTINGS"))
    )
    Column(Modifier.fillMaxWidth().background(PBg)) {
        FreshRule()
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=7.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            entries.forEach { (tab,icon,label) ->
                val active=current==tab
                Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).clickable{onSelect(tab)}.padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(if(active)31.dp else 27.dp).clip(CircleShape).background(if(active)Color(0xFF27234B)else Color.Transparent),contentAlignment=Alignment.Center) {
                        Icon(icon,null,tint=if(active)PMint else PMuted,modifier=Modifier.size(17.dp))
                    }
                    Text(label,color=if(active)PWhite else PMuted,fontSize=7.sp,fontWeight=if(active)FontWeight.Black else FontWeight.Medium,maxLines=1)
                    Box(Modifier.width(if(active)16.dp else 4.dp).height(2.dp).clip(CircleShape).background(if(active)PMint else Color(0xFF414466)))
                }
            }
        }
    }
}

@Composable
private fun FreshServerRow(english:Boolean,server:ServerEntry,selected:Boolean,favorite:Boolean,showFavorite:Boolean,onSelect:()->Unit,onFavorite:()->Unit) {
    val stateColor=when(server.online){true->PMint;false->PRed;null->PMuted}
    Row(Modifier.fillMaxWidth().clickable(onClick=onSelect).padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if(selected)Color(0xFF27234B)else PSurface),contentAlignment=Alignment.Center) {
            Icon(Icons.Default.Dns,null,tint=if(selected)PMint else PAqua,modifier=Modifier.size(19.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(server.name,color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(server.protocol.uppercase()+"  ·  "+server.host,color=PMuted,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(server.latencyMs?.let{"$it ms"}?:if(server.online==false)pl(english,"بی‌پاسخ","OFFLINE") else pl(english,"بررسی نشده","NOT TESTED"),color=stateColor,fontSize=9.sp,fontWeight=FontWeight.Bold)
            Text(when(server.online){true->pl(english,"در دسترس","REACHABLE");false->pl(english,"ناموفق","UNREACHABLE");null->pl(english,"نامشخص","UNKNOWN")},color=PMuted,fontSize=7.sp)
        }
        if(showFavorite) IconButton(onClick=onFavorite,modifier=Modifier.size(34.dp)) {
            Icon(if(favorite)Icons.Default.Star else Icons.Default.StarBorder,null,tint=if(favorite)PMint else PMuted,modifier=Modifier.size(17.dp))
        }
        if(selected) Icon(Icons.Default.CheckCircle,null,tint=PMint,modifier=Modifier.padding(start=5.dp).size(16.dp))
    }
    FreshRule()
}

@Composable
internal fun YekiPremiumServersScreen(
    english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,vpnStatus:String,
    favorites:Set<String>,onToggleFavorite:(String)->Unit,onRefresh:()->Unit,onSelect:(String)->Unit,syncError:String?=null
) {
    var search by remember{mutableStateOf("")}
    var filter by remember{mutableStateOf("all")}
    val filtered=remember(servers,search,filter,favorites) {
        servers.filter{(search.isBlank()||it.name.contains(search,true)||it.host.contains(search,true)||it.protocol.contains(search,true)) &&
            (filter!="ready"||it.online==true) && (filter!="favorites"||it.tag in favorites)}
    }
    Column(Modifier.fillMaxSize().background(PBg).padding(horizontal=18.dp)) {
        FreshHeading("YEKI  /  LOCATIONS",pl(english,"موقعیت‌های اتصال","Choose a location"),pl(english,"مسیر مناسب را پیدا کن یا انتخاب هوشمند را بسپار به Yeki.", "Find a route or let Yeki choose the best available one."),
            action={IconButton(onClick=onRefresh,enabled=!refreshing){if(refreshing)CircularProgressIndicator(Modifier.size(19.dp),color=PMint,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=PMint)}})
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PSurface).padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.Search,null,tint=PMuted,modifier=Modifier.size(18.dp));Spacer(Modifier.width(9.dp))
            Box(Modifier.weight(1f)) {
                if(search.isBlank()) Text(pl(english,"جست‌وجوی کشور، سرور یا پروتکل","Search country, server or protocol"),color=PMuted,fontSize=10.sp)
                BasicTextField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=PWhite,fontSize=11.sp))
            }
            if(search.isNotBlank()) Icon(Icons.Default.Close,null,tint=PMuted,modifier=Modifier.size(16.dp).clickable{search=""})
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
            listOf("all" to pl(english,"همه","ALL"),"ready" to pl(english,"پاسخ‌گو","ONLINE"),"favorites" to pl(english,"نشان‌شده","SAVED")).forEach{(id,label)->
                val active=filter==id
                Surface(onClick={filter=id},shape=RoundedCornerShape(8.dp),color=if(active)Color(0xFF27234B)else PSurface,border=BorderStroke(1.dp,if(active)PMint else PLine)) {
                    Text(label,Modifier.padding(horizontal=11.dp,vertical=7.dp),color=if(active)PMint else PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} / ${servers.size}",color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Color(0xFF171A36)).clickable{onSelect("smart")}.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome,null,tint=PMint,modifier=Modifier.size(21.dp));Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(pl(english,"انتخاب هوشمند","SMART LOCATION"),color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold)
                Text(pl(english,"اولویت با بهترین مسیر قابل‌استفاده","Prioritize the best available route"),color=PMuted,fontSize=8.sp)
            }
            if(selected=="smart") Icon(Icons.Default.CheckCircle,null,tint=PMint,modifier=Modifier.size(18.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if(vpnStatus=="connected")PAqua else PMint))
            Spacer(Modifier.width(7.dp))
            Text(if(vpnStatus=="connected")pl(english,"تونل فعال است","VPN IS ACTIVE")else pl(english,"آمادهٔ انتخاب","READY TO CONNECT"),color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(lastSync?.let{pl(english,"به‌روزرسانی $it","Updated $it")}?:pl(english,"همگام‌سازی نشده","NOT SYNCED"),color=PMuted,fontSize=7.sp)
        }
        if(syncError!=null) Text(syncError,color=PRed,fontSize=9.sp,modifier=Modifier.padding(bottom=6.dp))
        if(servers.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                Icon(Icons.Default.Public,null,tint=PMuted,modifier=Modifier.size(34.dp))
                Spacer(Modifier.height(10.dp));Text(pl(english,"هنوز موقعیتی دریافت نشده","No locations loaded"),color=PWhite,fontSize=12.sp,fontWeight=FontWeight.Bold)
                Text(pl(english,"برای دریافت فهرست، تازه‌سازی را بزن.","Refresh to load your locations."),color=PMuted,fontSize=9.sp)
            }
        } else if(filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Text(pl(english,"نتیجه‌ای پیدا نشد","No matching locations"),color=PMuted,fontSize=11.sp)}
        } else {
            LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=12.dp)) {
                items(filtered,key={it.tag}){s->FreshServerRow(english,s,s.tag==selected,s.tag in favorites,true,{onSelect(s.tag)},{onToggleFavorite(s.tag)})}
            }
        }
    }
}

@Composable
internal fun YekiPremiumFreeScreen(
    english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,smartScanning:Boolean,
    onRefresh:()->Unit,onSmartConnect:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean
) {
    val verified=servers.count{it.online==true&&it.latencySource=="TUNNEL"}
    val tcp=servers.count{it.online==true&&it.latencySource!="TUNNEL"}
    val failed=servers.count{it.online==false}
    val waiting=(servers.size-verified-tcp-failed).coerceAtLeast(0)
    Column(Modifier.fillMaxSize().background(PBg).padding(horizontal=18.dp)) {
        FreshHeading("YEKI  /  FREE NETWORK",pl(english,"اتصال رایگان","Free access"),pl(english,"مسیرهای عمومی را بررسی کن و با اتصال هوشمند بهترین گزینه را امتحان کن.","Explore public routes and let Smart Connect test the best candidate."),
            action={IconButton(onClick=onRefresh,enabled=!refreshing&&!smartScanning){if(refreshing)CircularProgressIndicator(Modifier.size(19.dp),color=PMint,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=PMint)}})
        Row(Modifier.fillMaxWidth().padding(vertical=7.dp),horizontalArrangement=Arrangement.spacedBy(0.dp)) {
            listOf(verified to pl(english,"تونل تأیید","VPN VERIFIED"),tcp to pl(english,"پاسخ TCP","TCP ONLY"),(failed+waiting) to pl(english,"نیازمند بررسی","UNVERIFIED")).forEachIndexed{index,pair->
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(pair.first.toString(),color=if(index==0)PMint else if(index==1)PAqua else PMuted,fontSize=22.sp,fontWeight=FontWeight.ExtraBold)
                    Text(pair.second,color=PMuted,fontSize=7.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        FreshRule(Modifier.padding(vertical=8.dp))
        Text(pl(english,"آزمایش پورت به‌تنهایی سلامت تونل را ثابت نمی‌کند.","A port check alone does not prove a working VPN tunnel."),color=PMuted,fontSize=8.sp,lineHeight=13.sp)
        Spacer(Modifier.height(12.dp))
        Button(onClick=onSmartConnect,enabled=!smartScanning&&!connected&&servers.isNotEmpty(),modifier=Modifier.fillMaxWidth().height(51.dp),shape=RoundedCornerShape(11.dp),colors=ButtonDefaults.buttonColors(containerColor=PMint,contentColor=PBg)) {
            if(smartScanning)CircularProgressIndicator(Modifier.size(18.dp),color=PBg,strokeWidth=2.dp)else Icon(Icons.Default.AutoAwesome,null)
            Spacer(Modifier.width(9.dp));Text(pl(english,"اتصال هوشمند رایگان","SMART CONNECT"),fontSize=10.sp,fontWeight=FontWeight.Black)
        }
        Row(Modifier.fillMaxWidth().clickable(onClick=onConnect).padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(if(connected)Icons.Default.PowerSettingsNew else Icons.Default.Link,null,tint=if(connected)PRed else PAqua,modifier=Modifier.size(19.dp))
            Spacer(Modifier.width(9.dp));Text(if(connected)pl(english,"قطع اتصال رایگان","DISCONNECT FREE VPN")else pl(english,"اتصال به سرور انتخاب‌شده","CONNECT SELECTED ROUTE"),color=if(connected)PRed else PAqua,fontSize=9.sp,fontWeight=FontWeight.Bold)
        }
        if(syncError!=null)Text(syncError,color=PRed,fontSize=9.sp,modifier=Modifier.padding(bottom=6.dp))
        FreshRule()
        Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(pl(english,"مسیرهای عمومی","PUBLIC ROUTES"),color=PWhite,fontSize=10.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=.7.sp)
            Spacer(Modifier.weight(1f));Text("${servers.size} "+pl(english,"موقعیت","ROUTES"),color=PMuted,fontSize=8.sp)
        }
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=12.dp)) {
            items(servers.take(10),key={it.tag}){s->FreshServerRow(english,s,s.tag==selected,false,false,{onSelect(s.tag)},{})}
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
    LazyColumn(Modifier.fillMaxSize().background(PBg),contentPadding=PaddingValues(horizontal=18.dp,vertical=3.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { FreshHeading("YEKI  /  ACCOUNT",pl(english,"حساب و اشتراک","Your account"),pl(english,"کلید دسترسی، سرویس‌ها و مصرف اینترنت را مدیریت کن.","Manage your access key, services and data usage.")) }
        item {
            Column(Modifier.fillMaxWidth().background(PSurface).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pl(english,"وضعیت اشتراک","MEMBERSHIP STATUS"),color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
                        Text(activation?.serviceName?:pl(english,"بدون اشتراک فعال","No active membership"),color=PWhite,fontSize=16.sp,fontWeight=FontWeight.ExtraBold)
                    }
                    Box(Modifier.clip(RoundedCornerShape(7.dp)).background(if(activation!=null)Color(0xFF27234B)else Color(0xFF30294A)).padding(horizontal=9.dp,vertical=6.dp)) {
                        Text(if(activation!=null)pl(english,"فعال","ACTIVE")else pl(english,"رایگان","FREE"),color=if(activation!=null)PMint else Color(0xFFE7BD70),fontSize=8.sp,fontWeight=FontWeight.Black)
                    }
                }
                if(activation!=null) {
                    Text(activation.trafficGb+" GB",color=PMint,fontSize=23.sp,fontWeight=FontWeight.ExtraBold)
                    if(usage!=null) {
                        val fraction=if(usage.total>0L)(usage.used.toDouble()/usage.total.toDouble()).toFloat().coerceIn(0f,1f)else 0f
                        LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),color=PMint,trackColor=PLine)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(pl(english,"مصرف‌شده ","USED ")+premiumBytes(usage.used),color=PMuted,fontSize=8.sp)
                            Text(pl(english,"باقی‌مانده ","LEFT ")+premiumBytes(usage.remaining),color=PMint,fontSize=8.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top=4.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(pl(english,"افزودن کلید دسترسی","ADD ACCESS KEY"),color=PMint,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)
                OutlinedTextField(value=key,onValueChange=onKey,modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("YEKI-XXXX-XXXX-XXXX",color=PMuted,fontSize=10.sp)},keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(10.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=PWhite,unfocusedTextColor=PWhite,focusedBorderColor=PMint,unfocusedBorderColor=PLine,cursorColor=PMint,focusedContainerColor=PSurface,unfocusedContainerColor=PSurface))
                if(activationError!=null)Text(activationError,color=PRed,fontSize=9.sp)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                    Text(pl(english,"فعال‌سازی","ACTIVATE"),Modifier.clickable(enabled=!activating&&key.isNotBlank(),onClick=onActivate).padding(vertical=8.dp),color=if(key.isNotBlank())PMint else PMuted,fontSize=10.sp,fontWeight=FontWeight.Black)
                    Text(pl(english,"پاک‌کردن","CLEAR"),Modifier.clickable(onClick=onClear).padding(vertical=8.dp),color=PMuted,fontSize=9.sp)
                    if(activating)CircularProgressIndicator(Modifier.size(16.dp),color=PMint,strokeWidth=2.dp)
                }
            }
        }
        item { FreshRule();Text(pl(english,"سرویس‌های ذخیره‌شده","SAVED SERVICES"),color=PWhite,fontSize=10.sp,fontWeight=FontWeight.Black,modifier=Modifier.padding(top=4.dp)) }
        if(subscriptions.isEmpty()) item {
            Text(pl(english,"هنوز سرویسی اضافه نکرده‌ای. کلید خریداری‌شده را بالا وارد کن.","No services added yet. Enter your purchased key above."),color=PMuted,fontSize=10.sp,modifier=Modifier.padding(vertical=14.dp))
        }
        items(subscriptions,key={it.id}) { sub ->
            val active=sub.id==selectedSubscriptionId
            Row(Modifier.fillMaxWidth().clickable{onSelectSubscription(sub.id)}.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.Shield,null,tint=if(active)PMint else PAqua,modifier=Modifier.size(21.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(sub.serviceName,color=PWhite,fontSize=11.sp,fontWeight=FontWeight.Bold)
                    Text(sub.trafficGb+" GB",color=PMuted,fontSize=8.sp)
                }
                Text(if(active)pl(english,"انتخاب‌شده","ACTIVE")else pl(english,"انتخاب","SELECT"),color=if(active)PMint else PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold)
                IconButton(onClick={onRemoveSubscription(sub.id)},modifier=Modifier.size(31.dp)){Icon(Icons.Default.DeleteOutline,null,tint=PRed,modifier=Modifier.size(16.dp))}
            }
            FreshRule()
        }
        if(activation!=null) item {
            Column(Modifier.fillMaxWidth().padding(top=6.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Text(pl(english,"لینک خصوصی اشتراک","PRIVATE SUBSCRIPTION LINK"),color=PMuted,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
                Text(activation.subscriptionUrl,color=PAqua,fontSize=8.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(pl(english,"کپی لینک","COPY LINK"),Modifier.clickable{clipboard.setText(AnnotatedString(activation.subscriptionUrl))}.padding(vertical=8.dp),color=PMint,fontSize=9.sp,fontWeight=FontWeight.Black)
            }
        }
    }
}
