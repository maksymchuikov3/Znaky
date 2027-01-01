package diagrams
import com.znaky.core.art.*

import kotlin.math.PI

internal data class Color(val value:Long, val alpha:Float=1f) {
    companion object { val Black = Color(0xff000000L); val White = Color(0xffffffffL) }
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
internal data class Stroke(val width:Float,val cap:StrokeCap?=null)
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

internal enum class Vehicle { CAR, MOTO, BOAT }
internal class RoundRect(val l:Float,val t:Float,val r:Float,val b:Float,val radius:CornerRadius)
internal class Rect(val l:Float,val t:Float,val r:Float,val b:Float){
    constructor(p:Offset,r:Float):this(p.x-r,p.y-r,p.x+r,p.y+r)
}
internal class Path(d:String=""){
    var obj:dynamic=js("(function(s){return new Path2D(s)})")(d)
    fun rewind(){obj=js("new Path2D()")}
    fun addRoundRect(r:RoundRect){obj.roundRect(r.l,r.t,r.r-r.l,r.b-r.t,r.radius.x)}
    fun addOval(r:Rect){obj.moveTo(r.r,(r.t+r.b)/2);obj.ellipse((r.l+r.r)/2,(r.t+r.b)/2,(r.r-r.l)/2,(r.b-r.t)/2,0,0,2*PI)}
    fun moveTo(x:Float,y:Float){obj.moveTo(x,y)}
    fun lineTo(x:Float,y:Float){obj.lineTo(x,y)}
    fun quadraticTo(x:Float,y:Float,u:Float,v:Float){obj.quadraticCurveTo(x,y,u,v)}
    fun close(){obj.closePath()}
}
private fun Color.css()="rgba(${value shr 16 and 255},${value shr 8 and 255},${value and 255},${alpha})"
internal class Brush(val make:(dynamic)->dynamic){
    companion object {
        private fun gradient(g:dynamic,colors:List<Color>):dynamic {
            colors.forEachIndexed { i,c -> g.addColorStop(i.toFloat()/(colors.size-1),c.css()) }
            return g
        }
        fun verticalGradient(colors:List<Color>,a:Float,b:Float)=Brush { gradient(it.createLinearGradient(0,a,0,b),colors) }
        fun radialGradient(colors:List<Color>,p:Offset,r:Float)=Brush { gradient(it.createRadialGradient(p.x,p.y,0,p.x,p.y,r),colors) }
    }
}
internal fun DrawScope.withTransform(transform:DrawScope.()->Unit,block:()->Unit){
    c.save();transform();block();c.restore()
}
internal fun DrawScope.translate(x:Float,y:Float)=c.translate(x,y)
internal fun DrawScope.scale(x:Float,y:Float,pivot:Offset){
    c.translate(pivot.x,pivot.y);c.scale(x,y);c.translate(-pivot.x,-pivot.y)
}
internal fun DrawScope.rotate(angle:Float,p:Offset)=c.rotate(angle,p.x,p.y)
internal fun DrawScope.clipRect(block:()->Unit)=block()
internal fun DrawScope.clipPath(p:Path,block:()->Unit){c.save();ctx.clip(p.obj);block();c.restore()}
internal fun DrawScope.drawPath(p:Path,ink:Color,style:Stroke?=null) {
    ctx.globalAlpha=1
    if(style==null){ctx.fillStyle=ink.css();ctx.fill(p.obj)}
    else{ctx.strokeStyle=ink.css();ctx.lineWidth=style.width;ctx.lineCap=if(style.cap==null)"butt" else "round";ctx.stroke(p.obj)}
}
internal fun DrawScope.drawPath(p:Path,b:Brush){ctx.globalAlpha=1;ctx.fillStyle=b.make(ctx);ctx.fill(p.obj)}
internal fun DrawScope.drawCircle(b:Brush,r:Float,p:Offset){ctx.globalAlpha=1;ctx.fillStyle=b.make(ctx);ctx.beginPath();ctx.arc(p.x,p.y,r,0,2*PI);ctx.fill()}
internal fun DrawScope.drawRect(b:Brush,p:Offset,s:Size){ctx.globalAlpha=1;ctx.fillStyle=b.make(ctx);ctx.fillRect(p.x,p.y,s.width,s.height)}
internal fun DrawScope.drawRoundRect(b:Brush,p:Offset,s:Size,r:CornerRadius){
    ctx.beginPath();ctx.roundRect(p.x,p.y,s.width,s.height,r.x);ctx.globalAlpha=1;ctx.fillStyle=b.make(ctx);ctx.fill()
}
