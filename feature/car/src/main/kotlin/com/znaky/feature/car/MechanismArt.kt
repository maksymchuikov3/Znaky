package com.znaky.feature.car

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** Compact teaching diagrams, scaled from a common 320-unit drawing board. */
internal fun DrawScope.mechanism(key: String, step: Int, phase: Float, dark: Boolean) {
    val steel = if (dark) Color(0xFF9AAEC5) else Color(0xFF61758D)
    val base = if (dark) Color(0xFF263649) else Color(0xFFE3EAF1)
    val paper = if (dark) Color(0xFF17212D) else Color(0xFFF9FBFD)
    val blue = if (dark) Color(0xFF86BAFF) else Color(0xFF316AC5)
    val copper = if (dark) Color(0xFFFFBE76) else Color(0xFFCF7329)
    val green = if (dark) Color(0xFF68DFBC) else Color(0xFF168168)
    val red = Color(0xFFE15C54)
    val tau = (PI * 2).toFloat()
    val a = phase * 360f
    val wave = sin(tau * phase)
    fun tone(i: Int) = if (step == i) copper else steel
    fun bar(x: Float, y: Float, w: Float, h: Float, ink: Color, r: Float = 4f) =
        drawRoundRect(ink, Offset(x,y), Size(w,h), CornerRadius(r,r))
    fun link(x: Float, y: Float, u: Float, v: Float, ink: Color, thickness: Float = 5f) =
        drawLine(ink, Offset(x,y), Offset(u,v), thickness, StrokeCap.Round)
    fun dot(x: Float, y: Float, r: Float, ink: Color) = drawCircle(ink,r,Offset(x,y))
    fun ring(x: Float,y: Float,r: Float,ink: Color,w: Float = 4f) =
        drawCircle(ink,r,Offset(x,y),style=Stroke(w))
    fun wheel(x: Float,y: Float,r: Float,angle: Float,ink: Color,teeth: Int = 0) {
        val pivot = Offset(x,y)
        rotate(angle,pivot) {
            repeat(teeth) { i -> rotate(360f*i/teeth,pivot) { bar(x-3f,y-r-3f,6f,7f,ink,1f) } }
            dot(x,y,r-1f,ink)
            dot(x,y,r*0.72f,paper)
            repeat(6) { i -> rotate(i*60f,pivot) { link(x,y,x,y-r*0.74f,ink,r*0.14f) } }
            dot(x,y,r*0.32f,ink)
            dot(x,y,r*0.15f,paper)
            dot(x,y-r*0.86f,1.9f,paper)
        }
    }
    fun pack(level: Float) {
        bar(30f,86f,66f,65f,steel,9f)
        bar(39f,79f,13f,9f,steel); bar(74f,79f,13f,9f,steel)
        bar(35f,91f,56f,55f,paper)
        repeat(5) { i -> bar(40f+i*9.5f,97f,7f,43f,if (i < level*5f) green else base) }
    }
    scale(size.width/320f, pivot=Offset.Zero) {
        bar(14f,26f,292f,190f,base.copy(alpha=0.48f),24f)
        when (key) {
            "gearbox" -> {
                // Three pairs of equal module. Only the selected gear locks to the output shaft.
                val input = floatArrayOf(8f,12f,16f)
                val output = floatArrayOf(24f,20f,16f)
                val ratio = if (step == 0) 0f else input[step-1]/output[step-1]
                bar(22f,86f,276f,14f,blue,6f)
                bar(22f,150f,276f,14f,if (step == 0) steel else green,6f)
                repeat(3) { i ->
                    val x = 66f+94f*i
                    val active = step == i+1
                    val r = input[i]*2f
                    val R = output[i]*2f
                    if (active) bar(x-43f,32f,86f,178f,copper.copy(alpha=0.14f),19f)
                    val cy = 125f+(r-R)/2f
                    link(x,93f,x,cy-r,blue)
                    link(x,157f,x,cy+R,steel)
                    wheel(x,cy-r,r,a,if(active) blue else steel,input[i].toInt())
                    wheel(x,cy+R,R,-a*input[i]/output[i]+180f/output[i],if(active) copper else steel,output[i].toInt())
                    if (active) ring(x,cy+R,11f,green,4f)
                }
                rotate(-a*ratio,Offset(288f,157f)) {
                    dot(288f,157f,9f,if(step==0) steel else green)
                    link(288f,157f,288f,152f,paper,2f)
                }
            }
            "clutch" -> {
                val gap = when(step){1,2->22f;3->22f*(1f-phase);else->0f}
                link(32f,120f,141f,120f,blue,16f)
                link(158f,120f,286f,120f,green,14f)
                bar(110f,50f,27f,140f,blue)
                bar(137f+gap,62f,12f,116f,copper)
                bar(150f+gap,54f,19f,132f,steel)
                for (y in listOf(72f,168f)) link(169f+gap,y,218f,120f,steel)
                dot(124f,120f+wave*55f,4f,paper)
                dot(143f+gap,120f+wave*42f*(1f-gap/22f),4f,paper)
            }
            "diff" -> {
                link(160f,44f,160f,120f,blue,13f)
                link(42f,120f,278f,120f,steel,14f)
                wheel(160f,120f,40f,a,copper,20)
                for (side in listOf(-1,1)) {
                    val x=160f+side*111f
                    bar(x-20f,67f,40f,106f,steel,12f)
                    val speed=when(step){1->1f+side*0.4f;2->if(side<0) 0f else 2f;else->1f}
                    repeat(6){ i->bar(x-15f,73f+(i*15f+phase*75f*speed)%90f,30f,5f,paper) }
                    if(step==2 && side>0) bar(x-26f,181f,52f,7f,blue)
                }
            }
            "brake" -> {
                val stop=step==2
                wheel(197f,120f,71f,if(stop)0f else a,steel)
                ring(197f,120f,48f,base,19f)
                val d=if(step==3) wave*5f else 0f
                link(67f,53f,49f+d,115f,steel,9f)
                bar(27f+d,111f,43f,14f,blue)
                link(67f,82f,145f,82f,blue)
                bar(119f+d,76f,37f,72f,if(stop)red else copper,12f)
                bar(133f+d,85f,11f,54f,paper)
            }
            "steer" -> {
                val shift=when(step){1->-23f;2->23f;3->wave*19f;else->0f}
                for (side in listOf(-1,1)) {
                    val x=160f+side*112f
                    rotate(shift,Offset(x,120f)) { bar(x-17f,75f,34f,90f,steel,11f);bar(x-3f,79f,6f,81f,base) }
                }
                link(49f,128f,271f,128f,steel,9f)
                bar(83f+shift,120f,154f,17f,green)
                repeat(14){i->bar(89f+shift+i*10f,114f,5f,8f,green)}
                wheel(160f,88f,28f,-shift*2f,blue,17)
            }
            "susp" -> {
                val drop=if(step==2) wave*17f else wave*9f
                bar(46f,41f,228f,16f,steel)
                link(177f,59f,177f,144f+drop,steel,8f)
                bar(168f,85f+drop,18f,55f,blue)
                repeat(10){ i->
                    val y=(77f+drop)/10
                    val dx=if(i%2==0) 15f else -15f
                    link(130f+dx,61f+y*i,130f-dx,61f+y*(i+1),copper,4f)
                }
                wheel(157f,166f+drop,33f,0f,steel)
                link(72f,202f+drop,245f,202f+drop,steel)
            }
            "oil","cool" -> {
                val fluid=if(key=="oil") copper else blue
                bar(45f,63f,95f,112f,steel,13f)
                bar(52f,71f,81f,96f,paper)
                repeat(3){i->bar(61f+i*23f,81f,16f,68f,base)}
                for (y in listOf(55f,181f)) link(92f,y,233f,y,fluid,7f)
                link(92f,55f,92f,181f,fluid,6f)
                link(233f,55f,233f,181f,fluid,6f)
                bar(201f,75f,64f,89f,tone(1),9f)
                repeat(7){i->link(207f,88f+i*10f,259f,88f+i*10f,base,4f)}
                if(key=="cool") wheel(233f,119f,30f,if(step==2)a else 0f,green)
                else {
                    bar(45f,168f,99f,25f,copper)
                    link(136f,181f,163f,65f,tone(3),4f)
                    ring(165f,59f,6f,tone(3))
                    wheel(93f,175f,14f,a,steel,9)
                }
                repeat(5){i->
                    val x=(phase+i/5f)%1f
                    dot(92f+141f*x,55f,2.5f,paper);dot(233f-141f*x,181f,2.5f,paper)
                }
            }
            "charge","ev" -> {
                pack(if(key=="charge") minOf(1f,(step+phase)/3f) else 1f)
                link(96f,119f,207f,119f,green,7f)
                if(key=="ev"){
                    bar(116f,93f,40f,52f,tone(1))
                    repeat(12){i->rotate(i*30f,Offset(226f,119f)){bar(221f,59f,10f,21f,if(i%2==0)copper else blue)}}
                    wheel(226f,119f,35f,a,green)
                } else {
                    bar(190f,51f,72f,138f,steel,12f)
                    bar(199f,65f,54f,39f,paper)
                    bar(205f,79f,42f*phase,10f,green)
                    ring(226f,142f,17f,base)
                    for(x in listOf(220f,232f))dot(x,142f,3f,paper)
                }
                dot(if(key=="ev") 99f+phase*77f else 185f-phase*82f,119f,3f,paper)
            }
            "chain" -> {
                for(sign in listOf(-1,1)){
                    link(77f,120f+sign*45f,248f,120f+sign*24f,steel)
                    repeat(16){i->
                        val f=(i+1f+phase*sign)%16f/16f
                        dot(77f+171f*f,120f+sign*(45f-21f*f),3.6f,copper)
                    }
                }
                wheel(77f,120f,43f,-a,blue,24)
                wheel(248f,120f,22f,-2*a,steel,12)
            }
            "boat" -> {
                link(25f,163f,294f,163f,blue,3f)
                bar(90f,51f,88f,66f,tone(0),15f)
                bar(115f,109f,33f,83f,steel)
                link(131f,72f,131f,185f,copper,6f)
                link(131f,185f,195f,185f,copper)
                link(195f,185f-25f*wave,195f,185f+25f*wave,green,10f)
                repeat(4){i->link(213f+phase*20f,170f+i*9f,264f+phase*20f,170f+i*9f,blue,2f)}
            }
            "nav" -> {
                val p=Offset(160f,121f)
                for (i in 0..2) {
                    val col=listOf(red,green,Color.White)[i]
                    drawArc(col.copy(alpha=if(step==i||step==3)0.65f else 0.19f),
                        listOf(157.5f,270f,22.5f)[i],if(i==2)135f else 112.5f,true,Offset(69f,30f),Size(182f,182f))
                }
                drawOval(steel,Offset(138f,63f),Size(44f,116f))
                bar(146f,97f,28f,53f,paper)
                dot(p.x-20f,113f,6f,red);dot(p.x+20f,113f,6f,green);dot(p.x,171f,6f,Color.White)
            }
            "moto" -> {
                bar(103f,42f,114f,131f,steel,9f)
                bar(114f,51f,92f,114f,paper)
                val y=99f-35f*cos(tau*phase)
                bar(114f,51f,92f,y-51f,if(step==0)copper else blue.copy(alpha=0.4f))
                bar(114f,y,92f,28f,steel)
                ring(160f,181f,24f,steel)
                link(160f,y+14f,160f+24f*wave,181f-24f*cos(tau*phase),green,8f)
                dot(160f,y+14f,6f,copper)
            }
        }
    }
}
