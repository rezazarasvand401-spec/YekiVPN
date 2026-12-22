package com.yekivpn.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

internal fun yekiThemeColor(argb: Long): Color = if (activeTheme == "light") {
    val c = Color(argb)
    if (c.luminance() < .38f) Color(0xFF17231E) else c
} else Color(argb)

private val Void = Color(0xFF0A0E0C)
private val Deep = Color(0xFF101712)
private val Mint = Color(0xFFC5F36B)
private val Aqua = Color(0xFF66D9C0)
private val White = Color(0xFFF4F6F0)
private val Dim = Color(0xFF9AA59B)
private val Edge = Color(0xFF2A342D)
private val Coral = Color(0xFFFF6B6B)

private fun nLabel(en:Boolean,fa:String,us:String)=if(en)us else fa
private fun subscriptionBytes(bytes:Long):String {
    val v=bytes.coerceAtLeast(0).toDouble()
    val units=listOf("B","KB","MB","GB","TB")
    var x=v; var u=0
    while(x>=1024 && u<units.lastIndex){x/=1024;u++}
    return if(u==0) "${x.toLong()} ${units[u]}" else String.format(java.util.Locale.ROOT,"%.1f %s",x,units[u])
}
private fun nFlag(value:String):String {
    val n=value.lowercase()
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
@Composable private fun Eyebrow(text:String, color:Color=Mint) {
    Text(text,color=color,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=2.2.sp)
}
@Composable private fun PageTitle(title:String,subtitle:String?=null) {
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(title,color=White,fontSize=27.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp,lineHeight=31.sp)
        if(subtitle!=null) Text(subtitle,color=Dim,fontSize=11.sp,lineHeight=16.sp)
    }
}
@Composable private fun Atmosphere(modifier:Modifier=Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF071217),Void,Color(0xFF08110F))))
        drawCircle(Color(0xFF1C755C).copy(alpha=.12f),size.minDimension*.78f,Offset(size.width*.92f,size.height*.18f))
        drawCircle(Color(0xFF176B82).copy(alpha=.10f),size.minDimension*.58f,Offset(size.width*.02f,size.height*.72f))
        val step=30.dp.toPx()
        for(x in 0..(size.width/step).toInt()) for(y in 0..(size.height/step).toInt()) {
            drawCircle(Color(0xFF8AB7A8).copy(alpha=.12f),1.dp.toPx(),Offset(x*step,y*step))
        }
    }
}
@Composable private fun Stage(modifier:Modifier=Modifier,content:@Composable BoxScope.()->Unit) {
    Box(modifier.background(Void)) { Atmosphere(Modifier.matchParentSize()); content() }
}
@Composable private fun ActionRail(label:String,detail:String,icon:@Composable ()->Unit,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF142A2B),Color(0xFF0B171A)))).border(1.dp,Edge,RoundedCornerShape(18.dp)).clickable(onClick=onClick).padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF1E3C37)),contentAlignment=Alignment.Center){icon()}
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(label,color=White,fontWeight=FontWeight.Bold,fontSize=12.sp);Text(detail,color=Dim,fontSize=9.sp)}
        Icon(Icons.Default.ChevronRight,null,tint=Mint)
    }
}
@Composable private fun Metric(value:String,label:String) {
    Column(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge.copy(alpha=.7f),RoundedCornerShape(14.dp)).padding(horizontal=13.dp,vertical=11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(value,color=Mint,fontSize=18.sp,fontWeight=FontWeight.Black)
        Text(label,color=Dim,fontSize=8.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable private fun ServerLine(server:ServerEntry,selected:Boolean,favorite:Boolean,onSelect:()->Unit,onFavorite:()->Unit) {
    val good=server.online==true
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if(selected)Color(0xFF17332D) else Color(0xFF0B171A)).border(1.dp,if(selected)Mint.copy(alpha=.65f) else Edge,RoundedCornerShape(17.dp)).clickable(onClick=onSelect).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF142A2B)),contentAlignment=Alignment.Center){Text(nFlag(server.name),fontSize=22.sp)}
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(server.name,color=White,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text("${server.protocol.uppercase()}  ·  ${server.host}:${server.port}",color=Dim,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(server.latencyMs?.let{"${it} ms"} ?: if(server.online==false)"OFFLINE" else "—",color=if(good)Mint else if(server.online==false)Coral else Dim,fontSize=10.sp,fontWeight=FontWeight.Black)
            IconButton(onClick=onFavorite,modifier=Modifier.size(25.dp)){Icon(if(favorite)Icons.Default.Star else Icons.Default.StarBorder,null,tint=if(favorite)Mint else Dim,modifier=Modifier.size(15.dp))}
        }
    }
}

@Composable
internal fun AtelierHeader(english:Boolean) {
    Row(Modifier.fillMaxWidth().background(Color(0xFF071014)).padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Mint,Aqua))),contentAlignment=Alignment.Center){Text("Y",color=Void,fontSize=23.sp,fontWeight=FontWeight.Black)}
        Spacer(Modifier.width(10.dp))
        Column { Text("YekiVPN",color=White,fontSize=17.sp,fontWeight=FontWeight.Black); Eyebrow("PRIVATE NETWORK  /  01",Dim) }
        Spacer(Modifier.weight(1f)); Icon(Icons.Default.VerifiedUser,null,tint=Mint,modifier=Modifier.size(20.dp))
    }
}
@Composable
private fun YekiConnectSwitch(english:Boolean,status:String,onClick:()->Unit) {
    val connected=status=="connected"
    val connecting=status=="connecting"||status=="disconnecting"
    val failed=status=="error"
    val accent=when { connected->Color(0xFF42E8D5); connecting->Color(0xFFFFC56E); failed->Color(0xFFFF6B86); else->Color(0xFF9B8CFF) }
    val motion=rememberInfiniteTransition(label="yeki-orbit")
    val rotation by motion.animateFloat(0f,360f,infiniteRepeatable(tween(14500,easing=LinearEasing)),label="orbit-rotation")
    val counterRotation by motion.animateFloat(360f,0f,infiniteRepeatable(tween(21000,easing=LinearEasing)),label="orbit-counter")
    val pulse by motion.animateFloat(.96f,1.035f,infiniteRepeatable(tween(1700,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="core-pulse")
    Column(Modifier.fillMaxWidth().padding(top=3.dp,bottom=2.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(224.dp),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center=Offset(size.width/2f,size.height/2f)
                val radius=size.minDimension*.43f
                drawCircle(brush=Brush.radialGradient(listOf(accent.copy(alpha=.20f),Color(0xFF111327).copy(alpha=.04f),Color.Transparent),center=center,radius=size.minDimension*.49f),radius=size.minDimension*.49f,center=center)
                drawCircle(color=Color(0xFF34365D).copy(alpha=.62f),radius=radius,center=center,style=Stroke(width=1.2.dp.toPx()))
                rotate(rotation) {
                    drawArc(brush=Brush.sweepGradient(listOf(Color.Transparent,accent.copy(alpha=.12f),accent,Color.Transparent)),startAngle=205f,sweepAngle=116f,useCenter=false,topLeft=Offset(center.x-radius,center.y-radius),size=androidx.compose.ui.geometry.Size(radius*2,radius*2),style=Stroke(width=3.dp.toPx(),cap=StrokeCap.Round))
                    drawCircle(color=accent,radius=4.dp.toPx(),center=Offset(center.x,center.y-radius))
                }
                rotate(counterRotation) {
                    drawArc(color=Color(0xFF8A7BFF).copy(alpha=.75f),startAngle=25f,sweepAngle=66f,useCenter=false,topLeft=Offset(center.x-radius*.82f,center.y-radius*.82f),size=androidx.compose.ui.geometry.Size(radius*1.64f,radius*1.64f),style=Stroke(width=2.dp.toPx(),cap=StrokeCap.Round))
                    drawCircle(color=Color(0xFF8A7BFF),radius=3.dp.toPx(),center=Offset(center.x,center.y-radius*.82f))
                }
                drawCircle(color=accent.copy(alpha=.10f),radius=radius*.69f,center=center,style=Stroke(width=1.dp.toPx()))
            }
            Box(
                Modifier.size(142.dp).graphicsLayer { scaleX=pulse; scaleY=pulse }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF33356C),Color(0xFF191B3C),Color(0xFF101225))))
                    .border(1.dp,accent.copy(alpha=.65f),CircleShape)
                    .clickable(onClick=onClick),
                contentAlignment=Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(brush=Brush.radialGradient(listOf(accent.copy(alpha=.22f),Color.Transparent),radius=size.minDimension*.48f),radius=size.minDimension*.48f)
                    drawCircle(color=Color.White.copy(alpha=.07f),radius=size.minDimension*.43f,style=Stroke(width=1.dp.toPx()))
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Default.PowerSettingsNew,null,tint=Color.White,modifier=Modifier.size(39.dp))
                    Text(when { connected->nLabel(english,"متصل","CONNECTED");connecting->nLabel(english,"در حال اتصال","CONNECTING");failed->nLabel(english,"تلاش دوباره","RETRY");else->nLabel(english,"اتصال","CONNECT") },color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Black,letterSpacing=1.3.sp)
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(when { connected->nLabel(english,"اتصال امن برقرار است","YOUR CONNECTION IS SECURE");connecting->nLabel(english,"در حال ساخت تونل امن","ESTABLISHING SECURE TUNNEL");failed->nLabel(english,"اتصال برقرار نشد","CONNECTION INTERRUPTED");else->nLabel(english,"برای اتصال، هسته را لمس کن","TAP THE CORE TO CONNECT") },color=accent,fontSize=9.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=.9.sp)
        Text(when { connected->nLabel(english,"ترافیک دستگاه از مسیر خصوصی عبور می‌کند","Device traffic is routed through your private tunnel");connecting->nLabel(english,"در حال بررسی مسیر انتخاب‌شده","Checking the selected route");else->nLabel(english,"یک لمس تا اینترنت خصوصی فاصله داری","One tap away from a private network") },color=Color(0xFF969BB8),fontSize=8.sp)
    }
}
@Composable
private fun YekiHomeAction(icon:androidx.compose.ui.graphics.vector.ImageVector,title:String,detail:String,tint:Color,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF1B241D)),contentAlignment=Alignment.Center) {
            Icon(icon,null,tint=tint,modifier=Modifier.size(20.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,color=Color(0xFFF4F6F0),fontSize=10.sp,fontWeight=FontWeight.Bold)
            Text(detail,color=Color(0xFF9AA59B),fontSize=8.sp)
        }
        Icon(Icons.Default.ArrowForwardIos,null,tint=Color(0xFF718077),modifier=Modifier.size(12.dp))
    }
}

@Composable
internal fun YekiHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    freeServerCount: Int, readyServerCount: Int, hasSubscription: Boolean,
    usage: SubscriptionUsage?, onServers: () -> Unit, onFree: () -> Unit,
    onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting" || connectionStatus == "disconnecting"
    val stateColor = if (connected) Color(0xFF55D2FF) else if (connecting) Color(0xFFFFD15C) else Color(0xFF7288FF)
    val bg = Color(0xFF202D43)
    val blue = Color(0xFF536BFA)
    val cyan = Color(0xFF55D2FF)
    LazyColumn(Modifier.fillMaxSize().background(bg), contentPadding=PaddingValues(start=18.dp,end=18.dp,top=8.dp,bottom=20.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top=4.dp), verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF344760)),contentAlignment=Alignment.Center){Icon(Icons.Default.Menu,null,tint=Color.White,modifier=Modifier.size(19.dp))}
                Spacer(Modifier.weight(1f))
                Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFF3A286B)).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.Star,null,tint=Color(0xFFFFD45C),modifier=Modifier.size(15.dp)); Spacer(Modifier.width(6.dp))
                    Text("Yeki Premium",color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF344760)),contentAlignment=Alignment.Center){Icon(Icons.Default.Settings,null,tint=Color.White,modifier=Modifier.size(19.dp))}
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF3A286B)).padding(horizontal=13.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser,null,tint=Color.White,modifier=Modifier.size(14.dp)); Spacer(Modifier.width(6.dp))
                    Text(if(connected)nLabel(english,"اتصال امن برقرار است","CONNECTION SECURE") else if(connecting)nLabel(english,"در حال اتصال","CONNECTING") else nLabel(english,"آمادهٔ اتصال","READY TO CONNECT"),color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(250.dp),contentAlignment=Alignment.Center) {
                Canvas(Modifier.size(250.dp)) {
                    val c=Offset(size.width/2f,size.height/2f); val r=size.minDimension*.42f
                    drawCircle(Color(0xFF657FFF).copy(alpha=.10f),size.minDimension*.49f,c)
                    listOf(.55f,.70f,.86f,1f).forEachIndexed{i,f->drawCircle(Color(0xFF9BB1FF).copy(alpha=.12f+i*.035f),r*f,c,style=Stroke(width=(1.2f+i*.45f).dp.toPx()))}
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF6A8BFF).copy(alpha=.28f),Color.Transparent),c,r*1.3f),r*1.3f,c)
                    drawArc(Brush.sweepGradient(listOf(Color.Transparent,cyan,blue,Color.Transparent)),205f,128f,false,Offset(c.x-r,c.y-r),androidx.compose.ui.geometry.Size(r*2,r*2),style=Stroke(width=3.dp.toPx(),cap=StrokeCap.Round))
                }
                Surface(onClick=onConnect,modifier=Modifier.size(136.dp),shape=CircleShape,color=Color(0xFF4C35A7),border=BorderStroke(7.dp,Color(0xFF9DAAFF)),shadowElevation=18.dp) {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF8B9CFF),Color(0xFF5146CF),Color(0xFF33266F)))),contentAlignment=Alignment.Center) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.PowerSettingsNew,null,tint=Color.White,modifier=Modifier.size(34.dp))
                            Text(if(connected)nLabel(english,"قطع","STOP") else nLabel(english,"شروع","START"),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Light,letterSpacing=1.2.sp)
                        }
                    }
                }
            }
            Text(if(connected)nLabel(english,"متصل","CONNECTED") else if(connecting)nLabel(english,"در حال اتصال","CONNECTING") else nLabel(english,"قطع","DISCONNECTED"),Modifier.fillMaxWidth(),color=stateColor,fontSize=14.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(blue).clickable(onClick=onServers).padding(horizontal=13.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(nFlag(server?: "USA"),fontSize=24.sp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text(nLabel(english,"موقعیت","LOCATION"),color=Color.White.copy(alpha=.78f),fontSize=9.sp)
                    Text(server?:nLabel(english,"انتخاب هوشمند","Smart location"),color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.ExpandMore,null,tint=Color.White,modifier=Modifier.size(22.dp))
            }
        }
        item {
            val metrics=listOf(
                Triple(nLabel(english,"سرورها","SERVERS"),serverCount.toString(),blue),
                Triple(nLabel(english,"پینگ","PING"),"—",Color(0xFF16BFD2)),
                Triple(nLabel(english,"رایگان","FREE"),freeServerCount.toString(),blue),
                Triple(nLabel(english,"پاسخ‌گو","ONLINE"),readyServerCount.toString(),Color(0xFF16BFD2))
            )
            Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                metrics.chunked(2).forEach { group -> Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    group.forEach { m -> Column(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(m.third).padding(horizontal=13.dp,vertical=11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(m.first,color=Color.White.copy(alpha=.78f),fontSize=9.sp); Text(m.second,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)
                    } }
                } }
            }
        }
        if(hasSubscription && usage!=null) item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF2B3A52)).padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(nLabel(english,"مصرف اشتراک","DATA USAGE"),color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold)
                    Spacer(Modifier.weight(1f)); Text(subscriptionBytes(usage.remaining)+" "+nLabel(english,"باقی‌مانده","LEFT"),color=cyan,fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
                val fraction=if(usage.total>0L)(usage.used.toDouble()/usage.total.toDouble()).toFloat().coerceIn(0f,1f)else 0f
                LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),color=cyan,trackColor=Color(0xFF465872))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(onClick=onFree,modifier=Modifier.weight(1f).height(44.dp),shape=RoundedCornerShape(9.dp),colors=ButtonDefaults.buttonColors(containerColor=blue)) {
                    Icon(Icons.Default.Wifi,null,modifier=Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text(nLabel(english,"سرور رایگان","FREE SERVERS"),fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
                OutlinedButton(onClick=onActivate,modifier=Modifier.weight(1f).height(44.dp),shape=RoundedCornerShape(9.dp),border=BorderStroke(1.dp,Color(0xFF8FA5C6))) {
                    Icon(Icons.Default.Key,null,tint=Color.White,modifier=Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text(nLabel(english,"اشتراک","SUBSCRIPTION"),color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title:String,detail:String,accent:Color,onClick:()->Unit,modifier:Modifier=Modifier
) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF151923))
            .border(1.dp,Color(0xFF292F3D),RoundedCornerShape(16.dp))
            .clickable(onClick=onClick).padding(horizontal=11.dp,vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Icon(icon,null,tint=accent,modifier=Modifier.size(21.dp))
        Spacer(Modifier.width(9.dp))
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=Color(0xFFF5F3EF),fontSize=10.sp,fontWeight=FontWeight.Bold)
            Text(detail,color=Color(0xFF9298A7),fontSize=8.sp)
        }
    }
}

@Composable
internal fun AtelierServersScreen(english:Boolean,selected:String,servers:List<ServerEntry>,refreshing:Boolean,lastSync:String?,vpnStatus:String,favorites:Set<String>,onToggleFavorite:(String)->Unit,onRefresh:()->Unit,onSelect:(String)->Unit,syncError:String?=null) {
    var search by remember{mutableStateOf("")}; var filter by remember{mutableStateOf("all")}
    val filtered=remember(servers,search,filter,favorites){servers.filter{(search.isBlank()||it.name.contains(search,true)||it.host.contains(search,true)||it.protocol.contains(search,true))&&(filter!="ready"||it.online==true)&&(filter!="favorites"||it.tag in favorites)}}
    Stage {
        Column(Modifier.fillMaxSize().padding(horizontal=17.dp)) {
            Row(Modifier.fillMaxWidth().padding(top=18.dp,bottom=13.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)){Eyebrow("ROUTE MATRIX  /  PRIVATE");PageTitle(nLabel(english,"مسیرهای اتصال","YOUR ROUTES"),nLabel(english,"مسیر مناسب را انتخاب کن.","Choose a route for your connection."))}
                IconButton(onClick=onRefresh,enabled=!refreshing){if(refreshing)CircularProgressIndicator(Modifier.size(20.dp),color=Mint,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=Mint)}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.padding(bottom=10.dp)) {
                listOf("all" to nLabel(english,"همه","ALL"),"ready" to nLabel(english,"پاسخ‌گو","READY"),"favorites" to nLabel(english,"نشان‌شده","SAVED")).forEach{(v,l)->Surface(onClick={filter=v},color=if(filter==v)Color(0xFF1B3A31)else Color(0xFF0D1B1E),shape=RoundedCornerShape(30.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(filter==v)Mint.copy(alpha=.6f)else Edge)){Text(l,Modifier.padding(horizontal=14.dp,vertical=8.dp),color=if(filter==v)Mint else Dim,fontSize=9.sp,fontWeight=FontWeight.Bold)}}
            }
            OutlinedTextField(search,{search=it},Modifier.fillMaxWidth().padding(bottom=10.dp),placeholder={Text(nLabel(english,"جست‌وجوی کشور یا سرور","Search country or server"),fontSize=11.sp,color=Dim)},leadingIcon={Icon(Icons.Default.Search,null,tint=Dim)},singleLine=true,shape=RoundedCornerShape(15.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=White,unfocusedTextColor=White,focusedBorderColor=Mint,unfocusedBorderColor=Edge,cursorColor=Mint))
            Row(Modifier.fillMaxWidth().padding(bottom=10.dp),horizontalArrangement=Arrangement.SpaceBetween){Text("${filtered.size}  /  ${servers.size}  ROUTES",color=Dim,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(lastSync?:nLabel(english,"همگام‌سازی نشده","NOT SYNCED"),color=Dim,fontSize=9.sp)}
            if(syncError!=null) Text(syncError,color=Coral,fontSize=10.sp,modifier=Modifier.padding(bottom=8.dp))
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=18.dp)){items(filtered,key={it.tag}){s->ServerLine(s,s.tag==selected,s.tag in favorites,{onSelect(s.tag)},{onToggleFavorite(s.tag)})}}
        }
    }
}

@Composable
internal fun AtelierSubscriptionScreen(english:Boolean,key:String,activation:ActivationResult?,subscriptions:List<ActivationResult>,selectedSubscriptionId:String?,onSelectSubscription:(String)->Unit,onRemoveSubscription:(String)->Unit,usage:SubscriptionUsage?,activating:Boolean,activationError:String?,onKey:(String)->Unit,onActivate:()->Unit,onClear:()->Unit) {
    val clipboard = LocalClipboardManager.current
    Stage {
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(19.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
            item { Eyebrow("YEKI  /  ACCESS ID");PageTitle(nLabel(english,"دسترسی اختصاصی","YOUR ACCESS"),nLabel(english,"کلید Yeki را فعال کن و سرویس‌هایت را مدیریت کن.","Activate your key and manage your services.")) }
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF23483D),Color(0xFF10272A),Color(0xFF0A171C)))).border(1.dp,Color(0xFF477A62),RoundedCornerShape(24.dp)).padding(17.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Key,null,tint=Mint,modifier=Modifier.size(24.dp));Spacer(Modifier.width(9.dp));Text(nLabel(english,"کلید فعال‌سازی","ACTIVATION KEY"),color=White,fontWeight=FontWeight.Black,fontSize=12.sp)}
                    OutlinedTextField(key,onKey,Modifier.fillMaxWidth(),placeholder={Text("YEKI-XXXX-XXXX-XXXX",color=Dim)},singleLine=true,keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(14.dp),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=White,unfocusedTextColor=White,focusedBorderColor=Mint,unfocusedBorderColor=Edge,cursorColor=Mint))
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Button(onClick=onActivate,enabled=!activating&&key.isNotBlank(),modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Mint,contentColor=Void),shape=RoundedCornerShape(13.dp)){if(activating)CircularProgressIndicator(Modifier.size(17.dp),color=Void,strokeWidth=2.dp)else Text(nLabel(english,"فعال‌سازی","ACTIVATE"),fontWeight=FontWeight.Black)}
                        OutlinedButton(onClick=onClear,shape=RoundedCornerShape(13.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Edge)){Text(nLabel(english,"پاک‌کردن","CLEAR"),color=Dim)}
                    }
                    if(activationError!=null) Text(activationError,color=Coral,fontSize=10.sp)
                }
            }
            item {
                Eyebrow("ACTIVE SERVICES")
                PageTitle(nLabel(english,"سرویس‌های من","MY SERVICES"))
            }
            if(subscriptions.isEmpty()) item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge,RoundedCornerShape(20.dp)).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.LockOpen,null,tint=Mint,modifier=Modifier.size(28.dp));Text(nLabel(english,"هنوز اشتراکی فعال نیست","No active membership yet"),color=White,fontWeight=FontWeight.Bold);Text(nLabel(english,"کلید خریداری‌شده را بالا وارد کن.","Enter your purchased key above."),color=Dim,fontSize=10.sp)} }
            items(subscriptions,key={it.id}) { sub ->
                val active=sub.id==selectedSubscriptionId
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(if(active)Color(0xFF17332D)else Color(0xFF0C1B1F)).border(1.dp,if(active)Mint.copy(alpha=.6f)else Edge,RoundedCornerShape(19.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Shield,null,tint=if(active)Mint else Aqua);Spacer(Modifier.width(9.dp));Column(Modifier.weight(1f)){Text(sub.serviceName,color=White,fontWeight=FontWeight.Black,fontSize=13.sp);Text("${sub.trafficGb} GB",color=Dim,fontSize=10.sp)};if(active)Text("ACTIVE",color=Mint,fontSize=8.sp,fontWeight=FontWeight.Black)}
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={onSelectSubscription(sub.id)},modifier=Modifier.weight(1f),shape=RoundedCornerShape(12.dp)){Text(nLabel(english,"انتخاب سرویس","SELECT"),color=Mint,fontSize=9.sp)};IconButton(onClick={onRemoveSubscription(sub.id)}){Icon(Icons.Default.DeleteOutline,null,tint=Coral)}}
                    if(active&&usage!=null){val fraction=if(usage.total>0)(usage.used.toFloat()/usage.total).coerceIn(0f,1f)else 0f;LinearProgressIndicator(progress={fraction},modifier=Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),color=Mint,trackColor=Edge);Text("${subscriptionBytes(usage.used)}  /  ${subscriptionBytes(usage.total)}",color=Dim,fontSize=9.sp)}
                }
            }
            if(activation!=null) item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge,RoundedCornerShape(18.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Eyebrow(nLabel(english,"لینک خصوصی اشتراک","PRIVATE SUBSCRIPTION LINK"),Aqua)
                    Text(activation.subscriptionUrl,color=Dim,fontSize=9.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                    OutlinedButton(onClick={clipboard.setText(AnnotatedString(activation.subscriptionUrl))},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Aqua.copy(alpha=.55f))) {
                        Icon(Icons.Default.ContentCopy,null,tint=Aqua)
                        Spacer(Modifier.width(8.dp))
                        Text(nLabel(english,"کپی لینک اشتراک","COPY SUBSCRIPTION LINK"),color=Aqua,fontSize=10.sp,fontWeight=FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AtelierFreeServersScreen(english:Boolean,servers:List<ServerEntry>,selected:String,refreshing:Boolean,syncError:String?,smartScanning:Boolean,onRefresh:()->Unit,onSmartConnect:()->Unit,onSelect:(String)->Unit,onConnect:()->Unit,connected:Boolean) {
    val good=servers.count{it.online==true}; val bad=servers.count{it.online==false}
    Stage {
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
            item { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Eyebrow("OPEN NETWORK  /  COMMUNITY");PageTitle(nLabel(english,"مسیرهای رایگان","FREE ROUTES"),nLabel(english,"فقط وضعیت واقعی آزمون‌ها نمایش داده می‌شود.","Only measured route status is shown."))};IconButton(onClick=onRefresh,enabled=!refreshing&&!smartScanning){if(refreshing)CircularProgressIndicator(Modifier.size(19.dp),color=Mint,strokeWidth=2.dp)else Icon(Icons.Default.Refresh,null,tint=Mint)}} }
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(Brush.linearGradient(listOf(Color(0xFF1C463A),Color(0xFF0D2529)))).border(1.dp,Color(0xFF396D58),RoundedCornerShape(21.dp)).padding(15.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Eyebrow("LIVE DIAGNOSTICS",Aqua);Text(nLabel(english,"وضعیت بررسی سرورها","ROUTE DIAGNOSTICS"),color=White,fontWeight=FontWeight.Black,fontSize=13.sp)}
                    Column(horizontalAlignment=Alignment.End){Text("$good / ${servers.size}",color=Mint,fontSize=22.sp,fontWeight=FontWeight.Black);Text(nLabel(english,"پاسخ‌گو","RESPONSIVE"),color=Dim,fontSize=8.sp)}
                }
            }
            item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric(good.toString(),nLabel(english,"سالم","WORKING"));Metric(bad.toString(),nLabel(english,"ناموفق","FAILED"));Metric((servers.size-good-bad).toString(),nLabel(english,"در انتظار","PENDING"))} }
            item {
                Button(onClick=onSmartConnect,enabled=!smartScanning&&!connected&&good>0,modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Mint,contentColor=Void),shape=RoundedCornerShape(16.dp)){if(smartScanning)CircularProgressIndicator(Modifier.size(19.dp),color=Void,strokeWidth=2.dp)else Icon(Icons.Default.AutoAwesome,null);Spacer(Modifier.width(8.dp));Text(nLabel(english,"اتصال هوشمند به بهترین سرور","SMART CONNECT TO BEST ROUTE"),fontWeight=FontWeight.Black,fontSize=10.sp)}
            }
            item {
                OutlinedButton(
                    onClick=onConnect,
                    enabled=!smartScanning && (connected || selected.isNotBlank()),
                    modifier=Modifier.fillMaxWidth().height(48.dp),
                    shape=RoundedCornerShape(15.dp),
                    border=androidx.compose.foundation.BorderStroke(1.dp,if(connected)Coral.copy(alpha=.65f)else Mint.copy(alpha=.55f)),
                    colors=ButtonDefaults.outlinedButtonColors(contentColor=if(connected)Coral else Mint)
                ) {
                    Icon(if(connected)Icons.Default.PowerSettingsNew else Icons.Default.Link,null)
                    Spacer(Modifier.width(8.dp))
                    Text(if(connected)nLabel(english,"قطع اتصال رایگان","DISCONNECT FREE VPN") else nLabel(english,"اتصال به سرور انتخاب‌شده","CONNECT SELECTED SERVER"),fontWeight=FontWeight.Black,fontSize=10.sp)
                }
            }
            if(syncError!=null)item{Text(syncError,color=Coral,fontSize=10.sp)}
            items(servers.take(10),key={it.tag}){s->ServerLine(s,s.tag==selected,false,{onSelect(s.tag)},{})}
        }
    }
}

@Composable
internal fun AtelierSettingsScreen(english:Boolean,selectedTheme:String,onLanguage:()->Unit,onTheme:(String)->Unit) {
    val uriHandler = LocalUriHandler.current
    Stage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
            Eyebrow("YEKI  /  PERSONALIZATION")
            PageTitle(nLabel(english,"شخصی‌سازی","PERSONALIZE"),nLabel(english,"جزئیات تجربه Yeki را تنظیم کن.","Tune the details of your Yeki experience."))
            ActionRail(nLabel(english,"زبان برنامه","APP LANGUAGE"),if(english)"English" else "فارسی",{Icon(Icons.Default.Language,null,tint=Mint)},onLanguage)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge,RoundedCornerShape(20.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Palette,null,tint=Aqua);Spacer(Modifier.width(10.dp));Column{Text(nLabel(english,"پوستهٔ برنامه","APP APPEARANCE"),color=White,fontWeight=FontWeight.Bold,fontSize=12.sp);Text(nLabel(english,"هویت بصری را انتخاب کن","Choose a visual identity"),color=Dim,fontSize=9.sp)}}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf("yeki" to nLabel(english,"یِکی","YEKI"),"light" to nLabel(english,"روشن","LIGHT"),"ocean" to nLabel(english,"اقیانوس","OCEAN")).forEach{(v,l)->Surface(onClick={onTheme(v)},modifier=Modifier.weight(1f),color=if(selectedTheme==v)Color(0xFF23463A)else Color(0xFF101D20),shape=RoundedCornerShape(13.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(selectedTheme==v)Mint else Edge)){Column(Modifier.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){Box(Modifier.size(23.dp).clip(CircleShape).background(when(v){"light"->Color(0xFFE8F0E9);"ocean"->Aqua;else->Mint}));Spacer(Modifier.height(5.dp));Text(l,color=if(selectedTheme==v)Mint else Dim,fontSize=9.sp,fontWeight=FontWeight.Bold)}}}
                }
            }
            Eyebrow(nLabel(english,"پشتیبانی و راهنما","SUPPORT SYSTEM"))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge,RoundedCornerShape(18.dp)).clickable { uriHandler.openUri("https://t.me/AJIBMASTM") }.padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF17332D)),contentAlignment=Alignment.Center){Icon(Icons.Default.SupportAgent,null,tint=Aqua,modifier=Modifier.size(22.dp))}
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(nLabel(english,"پشتیبانی Yeki","Yeki support"),color=White,fontSize=12.sp,fontWeight=FontWeight.Bold);Text("@AJIBMASTM",color=Dim,fontSize=10.sp);Text(nLabel(english,"فعال‌سازی · سرورها · راهنمای اتصال","Activation · servers · connection help"),color=Dim,fontSize=9.sp)}
                Icon(Icons.Default.ArrowOutward,null,tint=Mint)
            }
            Eyebrow(nLabel(english,"نسخه و به‌روزرسانی","VERSION & UPDATES"))
            AppUpdateCard(english)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF0C1B1F)).border(1.dp,Edge,RoundedCornerShape(18.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text("YEKI VPN",color=Mint,fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp);Text("PRIVATE NETWORK  /  ANDROID",color=Dim,fontSize=8.sp,letterSpacing=1.2.sp);Text(nLabel(english,"ساخته‌شده برای اتصال آزاد و امن.","Built for open and secure connectivity."),color=Dim,fontSize=10.sp)}
        }
    }
}

@Composable
internal fun AtelierBottomNavigation(current:Tab,english:Boolean,onSelect:(Tab)->Unit) {
    val entries=listOf(Triple(Tab.HOME,Icons.Default.Home,nLabel(english,"خانه","HOME")),Triple(Tab.FREE,Icons.Default.Wifi,nLabel(english,"رایگان","FREE")),Triple(Tab.SERVERS,Icons.Default.Public,nLabel(english,"سرورها","ROUTES")),Triple(Tab.SUBSCRIPTION,Icons.Default.Key,nLabel(english,"اشتراک","ACCESS")),Triple(Tab.SETTINGS,Icons.Default.Tune,nLabel(english,"تنظیمات","SETTINGS")))
    Surface(color=Color(0xFF071014),shape=RoundedCornerShape(topStart=22.dp,topEnd=22.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Edge)) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=5.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            entries.forEach{(tab,icon,label)->
                val active=current==tab
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if(active)Color(0xFF193A31)else Color.Transparent).clickable{onSelect(tab)}.padding(vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Icon(icon,null,tint=if(active)Mint else Dim,modifier=Modifier.size(20.dp))
                    Text(label,color=if(active)Mint else Dim,fontSize=8.sp,fontWeight=if(active)FontWeight.Black else FontWeight.Medium,maxLines=1)
                    Box(Modifier.width(if(active)17.dp else 4.dp).height(2.dp).clip(CircleShape).background(if(active)Mint else Color.Transparent))
                }
            }
        }
    }
}

@Composable internal fun AtelierStartupScreen(english:Boolean,ready:Boolean) {
    val pulse=rememberInfiniteTransition(label="yeki-startup")
    val scale by pulse.animateFloat(.97f,1.03f,infiniteRepeatable(tween(1000),RepeatMode.Reverse),label="startup-scale")
    Box(Modifier.fillMaxSize().background(Void),contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(11.dp)) {
            Box(Modifier.size(76.dp).graphicsLayer{scaleX=scale;scaleY=scale}.clip(RoundedCornerShape(22.dp)).background(Mint),contentAlignment=Alignment.Center) {
                Text("Y",color=Void,fontSize=48.sp,fontWeight=FontWeight.Black)
            }
            Text("YekiVPN",color=White,fontSize=28.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-.6).sp)
            Text(nLabel(english,"شبکهٔ خصوصی، آمادهٔ اتصال","PRIVATE NETWORK  /  INITIALIZING"),color=Dim,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(modifier=Modifier.width(90.dp).height(3.dp).clip(CircleShape),color=Mint,trackColor=Edge)
        }
    }
}
