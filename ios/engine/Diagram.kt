package diagrams
import com.znaky.core.art.*

import kotlin.math.PI

internal data class Color(val value:Long, val alpha:Float=1f) {
    companion object { val White = Color(0xffffffffL) }
    val paint get()=fill(value,alpha)
}
internal data class Offset(val x:Float,val y:Float) {
    operator fun plus(o:Offset)=Offset(x+o.x,y+o.y)
    operator fun minus(o:Offset)=Offset(x-o.x,y-o.y)
    operator fun times(k:Float)=Offset(x*k,y*k)
    companion object { val Zero=Offset(0f,0f) }
}
internal data class Size(val width:Float,val height:Float)
internal data class CornerRadius(val x:Float,val y:Float=x)
internal data class Stroke(val width:Float)
internal enum class StrokeCap { Round }

internal class DrawScope(val c:ArtCanvas,val ctx:dynamic) {
    val size=Size(c.width,c.height)
    fun drawRect(ink:Color,p:Offset,s:Size,style:Stroke?=null) = c.rect(p.x,p.y,p.x+s.width,p.y+s.height,if(style==null) ink.paint else stroke(ink.value,style.width,alpha=ink.alpha))
    fun drawRoundRect(ink:Color,p:Offset,s:Size,r:CornerRadius) =
        c.rect(p.x,p.y,p.x+s.width,p.y+s.height,ink.paint,r.x)
    fun drawLine(ink:Color,p:Offset,q:Offset,width:Float,cap:StrokeCap=StrokeCap.Round) =
        c.line(p.x,p.y,q.x,q.y,stroke(ink.value,width,alpha=ink.alpha))
    fun drawCircle(ink:Color,r:Float,p:Offset,style:Stroke?=null) =
        c.circle(p.x,p.y,r,if(style==null) ink.paint else stroke(ink.value,style.width,alpha=ink.alpha))
    fun drawOval(ink:Color,p:Offset,s:Size) =
        c.oval(p.x,p.y,p.x+s.width,p.y+s.height,ink.paint)
    fun drawArc(ink:Color,start:Float,sweep:Float,center:Boolean,p:Offset,s:Size) {
        c.save()
        val x=p.x+s.width/2; val y=p.y+s.height/2
        ctx.beginPath()
        if(center) ctx.moveTo(x,y)
        ctx.ellipse(x,y,s.width/2,s.height/2,0,start*PI/180,(start+sweep)*PI/180)
        ctx.closePath()
        ctx.fillStyle="#"+(ink.value and 0xffffffL).toString(16).padStart(6,'0')
        ctx.globalAlpha=ink.alpha
        ctx.fill()
        c.restore()
    }
    fun scale(f:Float,pivot:Offset,block:()->Unit) {
        c.save();c.translate(pivot.x,pivot.y);c.scale(f);c.translate(-pivot.x,-pivot.y);block();c.restore()
    }
    fun rotate(a:Float,pivot:Offset,block:()->Unit) {
        c.save();c.rotate(a,pivot.x,pivot.y);block();c.restore()
    }
}
