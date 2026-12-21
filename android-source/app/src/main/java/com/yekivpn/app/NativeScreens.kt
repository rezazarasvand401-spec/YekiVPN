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

private val Void = Color(0xFF050A0C)
private val Deep = Color(0xFF09151A)
private val Mint = Color(0xFFB8FF6A)
private val Aqua = Color(0xFF61E7D0)
private val White = Color(0xFFF1F8F5)
private val Dim = Color(0xFF8A9C9B)
private val Edge = Color(0xFF203B3D)
private val Coral = Color(0xFFFF6D82)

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
@Composable private fun HoloCore(status:String,onClick:()->Unit,diameter:Int=244) {
    val connected=status=="connected"; val busy=status=="connecting"; val failed=status=="error"
    val tint=if(connected) Aqua else if(failed) Coral else Mint
    val spin by rememberInfiniteTransition(label="core").animateFloat(0f,360f,infiniteRepeatable(tween(18000,easing=LinearEasing)),label="spin")
    val pulse by rememberInfiniteTransition(label="pulse").animateFloat(.96f,1.035f,infiniteRepeatable(tween(1600),RepeatMode.Reverse),label="pulse")
    Box(Modifier.size(diameter.dp).scale(if(busy)pulse else 1f).clickable(enabled=!busy,onClick=onClick),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c=Offset(this.size.width/2,this.size.height/2); val r=this.size.minDimension*.46f
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=.18f),tint.copy(alpha=.035f),Color.Transparent),c,r),r)
            drawCircle(tint.copy(alpha=.18f),r*.88f, c,style=Stroke(1.dp.toPx()))
            drawCircle(tint.copy(alpha=.5f),r*.74f,c,style=Stroke(1.5.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),8.dp.toPx()))))
            drawArc(Brush.sweepGradient(listOf(Color.Transparent,tint,Color.White,tint,Color.Transparent)),spin,112f,false,topLeft=Offset(c.x-r*.92f,c.y-r*.92f),size=androidx.compose.ui.geometry.Size(r*1.84f,r*1.84f),style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
            drawArc(Brush.sweepGradient(listOf(Color.Transparent,Aqua,Color.Transparent)), -spin*.7f,78f,false,topLeft=Offset(c.x-r*.67f,c.y-r*.67f),size=androidx.compose.ui.geometry.Size(r*1.34f,r*1.34f),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            for(i in 0..11){val a=(i*30+spin*.12f)*Math.PI/180; val p=Offset(c.x+cos(a).toFloat()*r*.99f,c.y+sin(a).toFloat()*r*.99f);drawCircle(tint.copy(alpha=.7f),2.2.dp.toPx(),p)}
        }
        Box(Modifier.size((diameter*.48f).dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF28483F),Color(0xFF0D2827),Color(0xFF071114)))).border(1.dp,tint.copy(alpha=.75f),CircleShape),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=.35f),Color.Transparent)),this.size.minDimension*.5f)
                drawCircle(Color.White.copy(alpha=.13f),style=Stroke(1.dp.toPx()))
                drawArc(tint.copy(alpha=.9f),210f,120f,false,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Icon(if(connected)Icons.Default.Shield else Icons.Default.Bolt,null,tint=tint,modifier=Modifier.size(36.dp))
                Text(if(connected)"SECURED" else if(busy)"LINKING" else if(failed)"RETRY" else "YEKI CORE",color=White,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
            }
        }
    }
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
internal fun AtelierHomeScreen(english:Boolean,server:String?,serverCount:Int,connectionStatus:String,onServers:()->Unit,onActivate:()->Unit,onConnect:()->Unit,servers:List<ServerEntry> = emptyList(),onSelectServer:(String)->Unit = {}) {
    val connected=connectionStatus=="connected"; val busy=connectionStatus=="connecting"
    Stage {
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=20.dp,end=20.dp,top=15.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(17.dp)) {
            item {
                val headerMotion = rememberInfiniteTransition(label="home-header-motion")
                val headerPulse by headerMotion.animateFloat(.72f,1f,infiniteRepeatable(tween(2100),RepeatMode.Reverse),label="home-header-pulse")
                Row(Modifier.fillMaxWidth().height(126.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.width(19.dp).height(2.dp).background(Brush.horizontalGradient(listOf(Mint,Aqua))))
                            Eyebrow("YEKI  /  PRIVATE NETWORK")
                        }
                        Text(nLabel(english,"جهانی فراتر از مرزها","A WORLD\nWITHOUT LIMITS"),color=White,fontSize=29.sp,fontWeight=FontWeight.Black,letterSpacing=(-1.25).sp,lineHeight=31.sp)
                        Text(nLabel(english,"اتصال امن؛ آزاد، هوشمند، همیشه همراه","SECURE. OPEN. ALWAYS YOURS."),color=Dim,fontSize=9.sp,letterSpacing=.35.sp)
                    }
                    Box(Modifier.size(112.dp),contentAlignment=Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val c=Offset(size.width*.5f,size.height*.5f)
                            for(i in 0..3) drawCircle(Aqua.copy(alpha=(.08f+i*.025f)*headerPulse),size.minDimension*(.19f+i*.105f),c,style=Stroke(if(i==3)1.2.dp.toPx() else .7.dp.toPx(),pathEffect=if(i%2==0)PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(),5.dp.toPx())) else null))
                            drawArc(Brush.sweepGradient(listOf(Color.Transparent,Mint.copy(alpha=.9f),Aqua,Color.Transparent)),215f,105f,false,topLeft=Offset(size.width*.12f,size.height*.12f),size=androidx.compose.ui.geometry.Size(size.width*.76f,size.height*.76f),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                            drawCircle(Mint.copy(alpha=.16f),size.minDimension*.12f,c)
                            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=.9f),Aqua,Mint.copy(alpha=.4f))),3.2.dp.toPx(),Offset(size.width*.79f,size.height*.24f))
                        }
                        Icon(Icons.Default.Public,null,tint=Aqua,modifier=Modifier.size(37.dp))
                    }
                }
            }
            item {
                Box(Modifier.fillMaxWidth().height(330.dp),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val center=Offset(size.width/2,size.height*.49f)
                        for(i in 0..4) drawCircle(Mint.copy(alpha=.035f+i*.012f),size.width*(.24f+i*.065f),center,style=Stroke(1.dp.toPx()))
                        drawLine(Brush.horizontalGradient(listOf(Color.Transparent,Aqua.copy(alpha=.28f),Color.Transparent)),Offset(0f,size.height*.49f),Offset(size.width,size.height*.49f),1.dp.toPx())
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        HoloCore(connectionStatus,onConnect,244)
                        Text(if(connected)nLabel(english,"اتصال امن برقرار است","SECURE LINK ESTABLISHED") else if(busy)nLabel(english,"در حال ساخت مسیر امن","ESTABLISHING SECURE LINK") else nLabel(english,"برای اتصال لمس کن","TAP TO CONNECT"),color=if(connected)Aqua else Mint,fontSize=10.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
                        Text(if(server.isNullOrBlank())nLabel(english,"مسیر هوشمند","SMART ROUTE") else server,color=Dim,fontSize=10.sp)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Metric(serverCount.toString(),nLabel(english,"مسیر موجود","ROUTES"))
                    Metric(servers.count{it.online==true}.toString(),nLabel(english,"پاسخ‌گو","RESPONSIVE"))
                    Metric(if(connected)"ON" else "OFF",nLabel(english,"وضعیت","STATUS"))
                }
            }
            item { ActionRail(nLabel(english,"انتخاب مسیر اتصال","CHOOSE YOUR ROUTE"),nLabel(english,"سرورها و مسیر هوشمند","Servers and smart routing"),{Icon(Icons.Default.Public,null,tint=Mint) },onServers) }
            item { ActionRail(nLabel(english,"فعال‌سازی اشتراک","ACTIVATE MEMBERSHIP"),nLabel(english,"کلید اختصاصی Yeki را وارد کن","Enter your personal Yeki key"),{Icon(Icons.Default.Key,null,tint=Aqua)},onActivate) }
        }
    }
}


@Composable
private fun PrismReactor(
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = status == "connected"
    val connecting = status == "connecting"
    val failed = status == "error"
    val accent = when {
        connected -> Color(0xFF55F5D0)
        connecting -> Color(0xFFFFC46B)
        failed -> Color(0xFFFF627F)
        else -> Color(0xFFB7FF62)
    }
    val motion = rememberInfiniteTransition(label = "prism-reactor")
    val orbit by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(17000, easing = LinearEasing)), label = "prism-orbit")
    val counter by motion.animateFloat(360f, 0f, infiniteRepeatable(tween(23000, easing = LinearEasing)), label = "prism-counter")
    val breathe by motion.animateFloat(.94f, 1.045f, infiniteRepeatable(tween(1850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "prism-breathe")
    val flare by motion.animateFloat(.35f, .95f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "prism-flare")
    Box(modifier.size(286.dp).graphicsLayer {
        rotationX = 7f
        rotationY = -7f
        cameraDistance = 30f * density
    }.clickable(enabled = !connecting, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width * .5f, size.height * .5f)
            val unit = size.minDimension
            val outer = unit * .455f
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .22f * flare), accent.copy(alpha = .045f), Color.Transparent), c, outer * 1.08f), outer * 1.08f, c)
            rotate(orbit, c) {
                drawOval(Brush.sweepGradient(listOf(Color.Transparent, accent.copy(alpha = .9f), Color.White.copy(alpha = .9f), accent.copy(alpha = .2f), Color.Transparent), c),
                    topLeft = Offset(c.x - outer, c.y - outer * .39f), size = androidx.compose.ui.geometry.Size(outer * 2f, outer * .78f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                drawOval(accent.copy(alpha = .32f), topLeft = Offset(c.x - outer * .88f, c.y - outer * .34f),
                    size = androidx.compose.ui.geometry.Size(outer * 1.76f, outer * .68f), style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 7.dp.toPx()))))
            }
            rotate(-19f + counter, c) {
                drawOval(Brush.sweepGradient(listOf(Color.Transparent, Color(0xFF61DDF5), Color.White, Color.Transparent), c),
                    topLeft = Offset(c.x - outer * .78f, c.y - outer * .54f), size = androidx.compose.ui.geometry.Size(outer * 1.56f, outer * 1.08f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
            }
            for (i in 0 until 48) {
                val a = (i * 7.5 + orbit * .08) * Math.PI / 180.0
                val inner = outer * if (i % 4 == 0) .91f else .96f
                val p1 = Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner * .48f)
                val p2 = Offset(c.x + kotlin.math.cos(a).toFloat() * outer, c.y + kotlin.math.sin(a).toFloat() * outer * .5f)
                drawLine(accent.copy(alpha = if (i % 4 == 0) .8f else .25f), p1, p2, if (i % 4 == 0) 1.4.dp.toPx() else .7.dp.toPx())
            }
            val nodes = listOf(.03f, .28f, .53f, .78f)
            nodes.forEachIndexed { index, v ->
                val a = (v * 360f + orbit * if (index % 2 == 0) .12f else -.09f) * Math.PI / 180.0
                val p = Offset(c.x + kotlin.math.cos(a).toFloat() * outer * .98f, c.y + kotlin.math.sin(a).toFloat() * outer * .48f)
                drawCircle(accent.copy(alpha = .25f), 8.dp.toPx(), p)
                drawCircle(if (index == 0) Color.White else accent, (if (index == 0) 3.5f else 2.3f).dp.toPx(), p)
            }
            val r = unit * .245f
            fun hex(radius: Float): Path = Path().apply {
                for (i in 0..5) {
                    val a = (i * 60.0 - 30.0) * Math.PI / 180.0
                    val p = Offset(c.x + kotlin.math.cos(a).toFloat() * radius, c.y + kotlin.math.sin(a).toFloat() * radius)
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(hex(r * 1.23f), Brush.linearGradient(listOf(Color(0xFFB5C7B9), Color(0xFF354D4C), Color(0xFF101D22)), Offset(c.x-r,c.y-r), Offset(c.x+r,c.y+r)))
            drawPath(hex(r * 1.10f), Brush.linearGradient(listOf(Color(0xFF243E3D), Color(0xFF071316), Color(0xFF1B3431))))
            drawPath(hex(r * .98f), accent.copy(alpha = .24f), style = Stroke(1.2.dp.toPx()))
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .38f), Color(0xFF112426), Color(0xFF050D11)), c, r * .86f), r * .86f, c)
            drawCircle(Color.White.copy(alpha = .22f), r * .68f, c, style = Stroke(1.dp.toPx()))
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, accent, Color.White, Color.Transparent), c), orbit * .6f, 105f, false,
                topLeft = Offset(c.x-r*.72f,c.y-r*.72f), size = androidx.compose.ui.geometry.Size(r*1.44f,r*1.44f),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            for (i in 0..5) {
                val a = (i * 60.0 + orbit * .035) * Math.PI / 180.0
                val p = Offset(c.x + kotlin.math.cos(a).toFloat() * r * .61f, c.y + kotlin.math.sin(a).toFloat() * r * .61f)
                drawLine(accent.copy(alpha = .5f), c, p, 1.dp.toPx())
            }
            drawCircle(Color.White.copy(alpha = .85f), 2.2.dp.toPx(), c)
        }
        Column(Modifier.size(92.dp).scale(breathe).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF416C5C), Color(0xFF102B2A), Color(0xFF061014)))).border(1.dp, accent.copy(alpha = .8f), CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(if (connected) Icons.Default.Shield else Icons.Default.Bolt, null, tint = accent, modifier = Modifier.size(34.dp))
            Text(if (connected) "SECURED" else if (connecting) "LINKING" else if (failed) "RETRY" else "YEKI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        }
    }
}

@Composable
private fun PrismDataSlab(title: String, value: String, detail: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 5.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = Color(0xFF91A8A0), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp, maxLines = 1)
        Text(value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(detail, color = Color(0xFF718782), fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
internal fun PrismHomeScreen(
    english: Boolean, server: String?, serverCount: Int, connectionStatus: String,
    freeServerCount: Int, readyServerCount: Int, hasSubscription: Boolean,
    usage: SubscriptionUsage?, onServers: () -> Unit, onFree: () -> Unit,
    onActivate: () -> Unit, onConnect: () -> Unit
) {
    val connected = connectionStatus == "connected"
    val connecting = connectionStatus == "connecting"
    val failed = connectionStatus == "error"
    val accent = when { connected -> Color(0xFF55F5D0); connecting -> Color(0xFFFFC46B); failed -> Color(0xFFFF627F); else -> Color(0xFFB7FF62) }
    val motion = rememberInfiniteTransition(label = "prism-home")
    val scan by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "scan")
    Stage {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 11.dp, bottom = 25.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Eyebrow("YEKI  /  BEYOND THE NETWORK", Color(0xFF7DE8D2))
                        Text(nLabel(english, "شبکهٔ خصوصی، بی‌مرز", "YOUR PRIVATE WORLD"), color = White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = (-.8).sp)
                        Text(nLabel(english, "جهان خصوصی تو، با یک لمس.", "Your private world, one touch away."), color = Dim, fontSize = 10.sp)
                    }
                    Box(Modifier.size(43.dp).graphicsLayer { rotationZ = -8f; rotationY = 12f; cameraDistance = 24f * density }
                        .clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFB7FF62), Color(0xFF5FE3D1), Color(0xFF163B3B))))
                        .border(1.dp, Color.White.copy(alpha = .32f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Text("Y", color = Color(0xFF07120F), fontSize = 29.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            item {
                Box(Modifier.fillMaxWidth()) {
                    Canvas(Modifier.matchParentSize()) {
                        val step = 24.dp.toPx()
                        for (x in 0..(size.width / step).toInt()) for (y in 0..(size.height / step).toInt()) drawCircle(Color(0xFF8FE8C4).copy(alpha = .055f), 1.dp.toPx(), Offset(x * step, y * step))
                        val y = size.height * scan
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF80E8C8).copy(alpha = .09f), Color.Transparent)), topLeft = Offset(0f, y - 24.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width, 48.dp.toPx()))
                        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .12f), Color.Transparent)), size.minDimension * .58f, Offset(size.width * .52f, size.height * .46f))
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 15.dp, bottom = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("QUANTUM LINK / 01", color = Color(0xFF9BB8AA), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                                Text(nLabel(english, "هستهٔ اتصال", "CONNECTION ENGINE"), color = White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                            Row(Modifier.clip(CircleShape).background(accent.copy(alpha = .10f)).border(1.dp, accent.copy(alpha = .45f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(accent)); Spacer(Modifier.width(6.dp))
                                Text(when { connected -> nLabel(english, "محافظت فعال", "PROTECTED"); connecting -> nLabel(english, "در حال اتصال", "LINKING"); failed -> nLabel(english, "نیاز به بررسی", "RETRY"); else -> nLabel(english, "آماده", "STANDBY") }, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        PrismReactor(connectionStatus, onConnect)
                        Text(when { connected -> nLabel(english, "تونل امن برقرار است", "SECURE TUNNEL ESTABLISHED"); connecting -> nLabel(english, "در حال ساخت مسیر امن", "BUILDING SECURE ROUTE"); failed -> nLabel(english, "برای تلاش دوباره لمس کن", "TAP TO RETRY"); else -> nLabel(english, "برای اتصال، هسته را لمس کن", "TOUCH THE CORE TO CONNECT") }, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(server ?: nLabel(english, "مسیر هوشمند", "SMART ROUTE"), color = Color(0xFF9BB0A7), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(13.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismDataSlab(nLabel(english, "مسیرها", "ROUTES"), serverCount.toString(), nLabel(english, "اشتراک", "MEMBERSHIP"), Color(0xFFB7FF62), Modifier.weight(1f))
                            PrismDataSlab(nLabel(english, "پاسخ TCP", "TCP READY"), readyServerCount.toString(), nLabel(english, "آخرین سنجش", "LAST PROBE"), Color(0xFF69E5D0), Modifier.weight(1f))
                            PrismDataSlab(nLabel(english, "شبکه رایگان", "FREE NET"), freeServerCount.toString(), nLabel(english, "عمومی", "PUBLIC"), Color(0xFFFFC46B), Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Surface(onClick = onServers, modifier = Modifier.weight(1f), color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(vertical = 7.dp, horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Public, null, tint = Color(0xFFB7FF62), modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Text(nLabel(english, "انتخاب مسیر", "CHOOSE ROUTE"), color = White, fontSize = 10.sp, fontWeight = FontWeight.Black); Text(nLabel(english, "سرورها و هوشمند", "NODES / SMART"), color = Dim, fontSize = 8.sp) }
                        }
                    }
                    Surface(onClick = onFree, modifier = Modifier.weight(1f), color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(vertical = 7.dp, horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Wifi, null, tint = Color(0xFF69E5D0), modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Text(nLabel(english, "شبکه رایگان", "FREE NETWORK"), color = White, fontSize = 10.sp, fontWeight = FontWeight.Black); Text(nLabel(english, "آزمایش و اتصال", "TEST / CONNECT"), color = Dim, fontSize = 8.sp) }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clickable(onClick = onActivate).padding(horizontal = 5.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).graphicsLayer { rotationY = 12f; rotationX = -8f; cameraDistance = 24f * density }.clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Color(0xFFB7FF62), Color(0xFF3C846D))),), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Key, null, tint = Color(0xFF07120F), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { Text(nLabel(english, "خزانه اشتراک Yeki", "YEKI ACCESS VAULT"), color = White, fontSize = 11.sp, fontWeight = FontWeight.Black); Text(if (hasSubscription) nLabel(english, "اشتراک فعال و قابل مدیریت", "Membership ready to manage") else nLabel(english, "کلید اختصاصی را فعال کن", "Activate your personal key"), color = Dim, fontSize = 9.sp) }
                    Icon(Icons.Default.ArrowForwardIos, null, tint = Color(0xFFB7FF62), modifier = Modifier.size(14.dp))
                }
            }
            if (usage != null) {
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Color(0xFF0C1A1C)).border(1.dp, Color(0xFF2B4541), RoundedCornerShape(19.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text(nLabel(english, "حجم مصرف اشتراک", "SUBSCRIPTION TRAFFIC"), color = White, fontSize = 10.sp, fontWeight = FontWeight.Black); Spacer(Modifier.weight(1f)); Text(subscriptionBytes(usage.remaining) + " " + nLabel(english, "باقی‌مانده", "LEFT"), color = Color(0xFFB7FF62), fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                        val fraction = if (usage.total > 0L) (usage.used.toDouble() / usage.total.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF1C302D))) { Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFB7FF62), Color(0xFF58E5D0))))) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(nLabel(english, "مصرف‌شده", "USED") + "  " + subscriptionBytes(usage.used), color = Dim, fontSize = 8.sp); Text(nLabel(english, "کل", "TOTAL") + "  " + subscriptionBytes(usage.total), color = Dim, fontSize = 8.sp) }
                    }
                }
            }
            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { Text("YEKI  /  PRIVATE BY DESIGN  /  2026", color = Color(0xFF526B63), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp) } }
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
    Stage { Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) { HoloCore("connecting",{}) ; Spacer(Modifier.height(15.dp));Text("YekiVPN",color=White,fontSize=30.sp,fontWeight=FontWeight.Black);Eyebrow(if(ready)"SECURE NETWORK READY" else "INITIALIZING CORE",Mint) } }
}
