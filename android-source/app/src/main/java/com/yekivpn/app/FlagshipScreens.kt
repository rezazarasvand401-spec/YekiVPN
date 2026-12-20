package com.yekivpn.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private val K0=Color(0xFF101114)
private val K1=Color(0xFF1C1F25)
private val K2=Color(0xFFF0EEE8)
private val K3=Color(0xFFFFFEFA)
private val K4=Color(0xFF17191D)
private val K5=Color(0xFF92949A)
private val K6=Color(0xFF355CFF)
private val K7=Color(0xFFFF6338)
private val K8=Color(0xFFE9B75A)

@Composable private fun KBrand(light:Boolean=false) {
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
  Box(Modifier.size(29.dp).background(K7,RoundedCornerShape(5.dp)),contentAlignment=Alignment.Center){Text("Y",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Black)}
  Column { Text("YEKI",color=if(light) K4 else K3,fontSize=20.sp,fontWeight=FontWeight.Black,letterSpacing=3.sp); Text("PRIVATE NETWORK",color=K5,fontSize=7.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp) }
 }
}

@Composable private fun KCore(compact:Boolean=false,live:Boolean=false) {
 val t=rememberInfiniteTransition(label="kinetic")
 val spin by t.animateFloat(0f,360f,infiniteRepeatable(tween(10000,easing=LinearEasing)),label="spin")
 val orbit by t.animateFloat(360f,0f,infiniteRepeatable(tween(16000,easing=LinearEasing)),label="orbit")
 val breath by t.animateFloat(.94f,1.04f,infiniteRepeatable(tween(1800),RepeatMode.Reverse),label="breath")
 val pulse by t.animateFloat(.12f,.4f,infiniteRepeatable(tween(1500),RepeatMode.Reverse),label="pulse")
 val d=if(compact) 156.dp else 246.dp
 Box(Modifier.size(d),contentAlignment=Alignment.Center) {
  Canvas(Modifier.fillMaxSize()) {
   val c=Offset(size.width/2,size.height/2); val r=size.minDimension*.37f
   drawCircle(Color(0xFF282B33),r*1.35f,c,style=Stroke(1.dp.toPx()))
   drawCircle(K6.copy(alpha=.12f),r*1.22f,c)
   drawCircle(Color(0xFF343740),r*1.08f,c,style=Stroke(8.dp.toPx()))
   drawArc(K6,spin,105f,false,Offset(c.x-r*1.08f,c.y-r*1.08f),androidx.compose.ui.geometry.Size(r*2.16f,r*2.16f),style=Stroke(8.dp.toPx()))
   drawArc(K7,spin+180f,52f,false,Offset(c.x-r*1.08f,c.y-r*1.08f),androidx.compose.ui.geometry.Size(r*2.16f,r*2.16f),style=Stroke(5.dp.toPx()))
   drawArc(K8,orbit,30f,false,Offset(c.x-r*.88f,c.y-r*.88f),androidx.compose.ui.geometry.Size(r*1.76f,r*1.76f),style=Stroke(2.dp.toPx()))
   for(i in 0 until 48) { val a=Math.toRadians((i*7.5+spin*.1).toDouble()); val x=r*1.13f; val y=x+if(i%4==0) 8.dp.toPx() else 3.dp.toPx(); drawLine(if(i%4==0) K3.copy(alpha=.8f) else K5.copy(alpha=.4f),Offset(c.x+cos(a).toFloat()*x,c.y+sin(a).toFloat()*x),Offset(c.x+cos(a).toFloat()*y,c.y+sin(a).toFloat()*y),1.2.dp.toPx()) }
   val a=Math.toRadians(spin.toDouble()); drawCircle(K7,5.dp.toPx(),Offset(c.x+cos(a).toFloat()*r*1.08f,c.y+sin(a).toFloat()*r*1.08f))
   drawCircle(K6.copy(alpha=pulse),r*.72f,c); drawCircle(Color(0xFF363941),r*.61f,c); drawCircle(Color(0xFF17191E),r*.53f,c); drawCircle(K6.copy(alpha=.6f),r*.49f,c,style=Stroke(1.dp.toPx()))
   drawLine(Color.White.copy(alpha=.12f),Offset(c.x-r*.35f,c.y-r*.28f),Offset(c.x+r*.32f,c.y+r*.3f),1.dp.toPx())
  }
  Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.graphicsLayer{scaleX=breath;scaleY=breath;rotationX=8f;rotationY=(-9f);cameraDistance=22f*density}) {
   Text(if(live) "LIVE" else "YK",color=K3,fontSize=if(compact) 29.sp else 42.sp,fontWeight=FontWeight.Black,letterSpacing=(-2).sp)
   Text(if(live) "ENCRYPTED" else "CORE",color=K7,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=2.5.sp)
  }
 }
}

@Composable internal fun FlagshipStartupScreen(english:Boolean,ready:Boolean) {
 val p by animateFloatAsState(if(ready) 1f else .72f,tween(850),label="boot")
 val t=rememberInfiniteTransition(label="boot-float")
 val drift by t.animateFloat(-13f,13f,infiniteRepeatable(tween(2600),RepeatMode.Reverse),label="drift")
 Box(Modifier.fillMaxSize().background(K0)) {
  Canvas(Modifier.fillMaxSize()){drawCircle(K6.copy(alpha=.1f),size.width*.65f,Offset(size.width*.88f,size.height*.36f));drawCircle(K7.copy(alpha=.07f),size.width*.42f,Offset(size.width*.08f,size.height*.78f));for(i in 0..12){val x=size.width*i/12f;drawLine(Color.White.copy(alpha=.025f),Offset(x,0f),Offset(x,size.height),1f)};drawLine(K7,Offset(0f,size.height*.14f),Offset(size.width*.26f,size.height*.14f),2.dp.toPx())}
  Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(25.dp),horizontalAlignment=Alignment.CenterHorizontally){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){KBrand();Spacer(Modifier.weight(1f));Text("EST. 2026 / 001",color=K5,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp)}
   Spacer(Modifier.weight(1f));Box(Modifier.offset(x=drift.dp)){KCore()}
   Spacer(Modifier.height(20.dp));Text(if(english) "MOVE WITHOUT LIMITS." else "بدون مرز حرکت کن.",color=K3,fontSize=21.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
   Spacer(Modifier.height(7.dp));Text(if(english) "Building your private route" else "در حال ساخت مسیر اختصاصی تو",color=K5,fontSize=12.sp)
   Spacer(Modifier.weight(1f));Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(if(ready) "CORE ONLINE" else "CALIBRATING CORE",color=K7,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp);Spacer(Modifier.weight(1f));Text(if(ready) "100%" else "72%",color=K3,fontSize=12.sp,fontWeight=FontWeight.Black)}
   Spacer(Modifier.height(9.dp));Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF30323A))){Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(Brush.horizontalGradient(listOf(K6,K7))))}
   Spacer(Modifier.height(12.dp));Text("YEKI / SECURE TRANSPORT SYSTEM",color=Color(0xFF686B73),fontSize=8.sp,letterSpacing=1.6.sp)
  }
 }
}

@Composable internal fun FlagshipActivationScreen(english:Boolean,key:String,activating:Boolean,activationError:String?,onKey:(String)->Unit,onActivate:()->Unit,onLanguage:()->Unit) {
 Box(Modifier.fillMaxSize().background(K2)){
  Canvas(Modifier.fillMaxSize()){drawCircle(K6.copy(alpha=.09f),size.width*.55f,Offset(size.width*.98f,size.height*.12f));drawLine(K4.copy(alpha=.1f),Offset(0f,size.height*.22f),Offset(size.width,size.height*.22f),1.dp.toPx())}
  Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal=23.dp,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){KBrand(true);Spacer(Modifier.weight(1f));TextButton(onClick=onLanguage){Text(if(english) "فارسی" else "EN",color=K4,fontWeight=FontWeight.Black)}}
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Box(Modifier.width(26.dp).height(3.dp).background(K7));Text("MEMBER ACCESS / 01",color=K6,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)}
   Text(if(english) "YOUR\nWORLD.\nYOUR WAY." else "جهانِ تو.\nمسیرِ تو.",color=K4,fontSize=43.sp,lineHeight=45.sp,fontWeight=FontWeight.Black,letterSpacing=(-1.8).sp)
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(if(english) "Private access starts here." else "دسترسی خصوصی از اینجا شروع می‌شود.",color=Color(0xFF666970),fontSize=12.sp);Spacer(Modifier.weight(1f));KCore(true)}
   Column(Modifier.fillMaxWidth().shadow(18.dp,RoundedCornerShape(4.dp)).background(K3).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(if(english) "ACTIVATION KEY" else "کلید فعال‌سازی",color=K4,fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp);Text(if(english) "Paste the key received from Yeki" else "کلیدی که از ربات Yeki گرفتی وارد کن",color=K5,fontSize=9.sp)};Icon(Icons.Default.Key,null,tint=K7,modifier=Modifier.size(25.dp))}
    OutlinedTextField(value=key,onValueChange=onKey,modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("YEKI-XXXX-XXXX",color=K5)},keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),shape=RoundedCornerShape(3.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=K6,unfocusedBorderColor=Color(0xFFD8D8D5),focusedTextColor=K4,unfocusedTextColor=K4,cursorColor=K6,focusedContainerColor=K2,unfocusedContainerColor=K2))
    Button(onClick=onActivate,enabled=!activating,modifier=Modifier.fillMaxWidth().height(56.dp),shape=RoundedCornerShape(3.dp),colors=ButtonDefaults.buttonColors(containerColor=K6,contentColor=Color.White)){if(activating)CircularProgressIndicator(Modifier.size(18.dp),color=Color.White,strokeWidth=2.dp)else{Text(if(english) "UNLOCK MY NETWORK" else "فعال‌سازی شبکه",fontSize=11.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp);Spacer(Modifier.width(9.dp));Icon(Icons.Default.ArrowForward,null)}}
    if(activationError!=null)Text(activationError,color=K7,fontSize=10.sp)
   }
   Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Security,null,tint=K6,modifier=Modifier.size(16.dp));Spacer(Modifier.width(7.dp));Text(if(english) "ENCRYPTED KEY VALIDATION" else "اعتبارسنجی امن کلید",color=K5,fontSize=8.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)}
  }
 }
}

@Composable internal fun FlagshipTopHeader(english:Boolean,onLanguage:()->Unit) {
 Row(Modifier.fillMaxWidth().background(K0).padding(horizontal=20.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){KBrand();Spacer(Modifier.weight(1f));Text(if(english) "فارسی" else "EN",Modifier.clip(RoundedCornerShape(3.dp)).background(K1).clickable(onClick=onLanguage).padding(horizontal=13.dp,vertical=9.dp),color=K3,fontSize=10.sp,fontWeight=FontWeight.Black)}
}

@Composable internal fun FlagshipHomeScreen(english:Boolean,server:String?,serverCount:Int,connectionStatus:String,onServers:()->Unit,onActivate:()->Unit,onConnect:()->Unit) {
 val connected=connectionStatus=="connected";val connecting=connectionStatus=="connecting";val failed=connectionStatus=="error"
 val stateColor=when{connected->Color(0xFF49C68A);connecting->K8;failed->K7;else->K6}
 val t=rememberInfiniteTransition(label="home-float");val float by t.animateFloat(-5f,5f,infiniteRepeatable(tween(2100),RepeatMode.Reverse),label="float")
 LazyColumn(Modifier.fillMaxSize().background(K0),contentPadding=PaddingValues(start=20.dp,end=20.dp,top=10.dp,bottom=25.dp),verticalArrangement=Arrangement.spacedBy(17.dp)){
  item{Row(verticalAlignment=Alignment.Top){Column(Modifier.weight(1f)){Text(if(english) "CONTROL / 01" else "کنترل / ۰۱",color=K7,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp);Text(if(english) "Take the\nfast lane." else "مسیر سریع\nمال توست.",color=K3,fontSize=31.sp,lineHeight=33.sp,fontWeight=FontWeight.Black)};Column(horizontalAlignment=Alignment.End){Text("YEKI",color=K3,fontSize=13.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp);Text("NETWORK",color=K5,fontSize=7.sp,letterSpacing=1.7.sp)}}}
  item{Box(Modifier.fillMaxWidth().height(315.dp).background(Brush.verticalGradient(listOf(Color(0xFF22252D),Color(0xFF14161B))),RoundedCornerShape(5.dp)),contentAlignment=Alignment.Center){Canvas(Modifier.fillMaxSize()){drawCircle(K6.copy(alpha=.07f),size.width*.58f,Offset(size.width*.5f,size.height*.48f));drawLine(Color.White.copy(alpha=.05f),Offset(0f,size.height*.83f),Offset(size.width,size.height*.83f),1.dp.toPx())};Column(horizontalAlignment=Alignment.CenterHorizontally){Box(Modifier.offset(y=float.dp)){KCore(live=connected)};Text(if(connected) "CONNECTION ACTIVE" else if(connecting) "ESTABLISHING ROUTE" else if(failed) "ROUTE INTERRUPTED" else "SYSTEM STANDBY",color=stateColor,fontSize=9.sp,fontWeight=FontWeight.Black,letterSpacing=1.7.sp)};Text("01",Modifier.align(Alignment.TopStart).padding(14.dp),color=Color.White.copy(alpha=.22f),fontSize=11.sp,fontWeight=FontWeight.Black);Text("CORE ENGINE",Modifier.align(Alignment.BottomEnd).padding(14.dp),color=K5,fontSize=8.sp,letterSpacing=1.5.sp)}}
  item{Button(onClick=onConnect,modifier=Modifier.fillMaxWidth().height(58.dp),shape=RoundedCornerShape(3.dp),colors=ButtonDefaults.buttonColors(containerColor=if(connected||connecting)K7 else K6,contentColor=Color.White)){Icon(Icons.Default.Bolt,null);Spacer(Modifier.width(10.dp));Text(if(connected)(if(english)"DISCONNECT" else "قطع اتصال")else if(connecting)(if(english)"CANCEL CONNECTION" else "لغو اتصال")else(if(english)"IGNITE CONNECTION" else "شروع اتصال"),fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)}}
  item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){KTile("ROUTE",server?:"Smart",Icons.Default.Public,Modifier.weight(1f),onServers);KTile("NODES",serverCount.toString(),Icons.Default.SettingsEthernet,Modifier.weight(1f),onServers)}}
  item{Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(K1).clickable(onClick=onActivate).padding(15.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Security,null,tint=K7);Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text(if(english)"MEMBERSHIP & DATA" else "اشتراک و حجم",color=K3,fontSize=11.sp,fontWeight=FontWeight.Black);Text(if(english)"Manage private access" else "مدیریت دسترسی اختصاصی",color=K5,fontSize=9.sp)};Icon(Icons.Default.ChevronRight,null,tint=K5)}}
 }
}

@Composable private fun KTile(label:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier,onClick:()->Unit){
 Column(modifier.clip(RoundedCornerShape(3.dp)).background(K1).clickable(onClick=onClick).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Row(verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=K7,modifier=Modifier.size(15.dp));Spacer(Modifier.width(6.dp));Text(label,color=K5,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)};Text(value,color=K3,fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=1)}
}

@Composable internal fun FlagshipBottomNavigation(tab:Tab,english:Boolean,onSelect:(Tab)->Unit){
 val items=listOf(Triple(Tab.HOME,if(english)"HOME" else "خانه",Icons.Default.Bolt),Triple(Tab.SERVERS,if(english)"ROUTES" else "سرورها",Icons.Default.Public),Triple(Tab.SUBSCRIPTION,if(english)"ACCESS" else "اشتراک",Icons.Default.Key),Triple(Tab.SETTINGS,if(english)"SETUP" else "تنظیمات",Icons.Default.Speed))
 Row(Modifier.fillMaxWidth().background(K0).padding(horizontal=8.dp,vertical=8.dp),horizontalArrangement=Arrangement.SpaceAround){items.forEach{(item,label,icon)->val selected=item==tab;Column(Modifier.weight(1f).clickable { onSelect(item) }.padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){Icon(icon,null,tint=if(selected)K7 else K5,modifier=Modifier.size(19.dp));Text(label,color=if(selected)K3 else K5,fontSize=7.sp,fontWeight=if(selected)FontWeight.Black else FontWeight.Medium,letterSpacing=.4.sp);if(selected)Box(Modifier.width(16.dp).height(2.dp).background(K7))}}}
}
