package com.znaky.core.art
import diagrams.*

import com.znaky.feature.learn.Medicine
import com.znaky.feature.learn.MarkingCatalog
import com.znaky.feature.learn.allSigns
import kotlin.js.json
import kotlin.math.PI

internal object Math {
    const val PI = kotlin.math.PI
    fun toDegrees(v: Double) = v * 180 / PI
    fun toRadians(v: Double) = v * PI / 180
}

private fun css(v: Long) = "rgba(${v shr 16 and 255},${v shr 8 and 255},${v and 255},${(v shr 24 and 255)/255.0})"

private class Surface(val ctx: dynamic, override val width: Float, override val height: Float) : ArtCanvas, ArtPath.PathSink {
    override fun save() { ctx.save() }
    override fun restore() { ctx.restore() }
    override fun translate(dx:Float,dy:Float) { ctx.translate(dx,dy) }
    override fun scale(sx:Float,sy:Float) { ctx.scale(sx,sy) }
    override fun rotate(degrees:Float,px:Float,py:Float) {
        translate(px,py); ctx.rotate(degrees*PI/180); translate(-px,-py)
    }
    override fun moveTo(x:Float,y:Float) { ctx.moveTo(x,y) }
    override fun lineTo(x:Float,y:Float) { ctx.lineTo(x,y) }
    override fun quadTo(x1:Float,y1:Float,x:Float,y:Float) { ctx.quadraticCurveTo(x1,y1,x,y) }
    override fun cubicTo(x1:Float,y1:Float,x2:Float,y2:Float,x:Float,y:Float) { ctx.bezierCurveTo(x1,y1,x2,y2,x,y) }
    override fun close() { ctx.closePath() }
    override fun clip(path:ArtPath) { ctx.beginPath();path.replay(this);ctx.clip(if(path.evenOdd)"evenodd" else "nonzero") }
    private fun finish(p:Paint, holes:Boolean=false) {
        val color:dynamic = when(val s=p.shader) {
            null -> css(p.color)
            is Shader.Linear -> gradient(ctx.createLinearGradient(s.x0,s.y0,s.x1,s.y1),s.colors,s.stops)
            is Shader.Radial -> gradient(ctx.createRadialGradient(s.cx,s.cy,0,s.cx,s.cy,s.r),s.colors,s.stops)
        }
        ctx.globalAlpha=p.alpha
        if(p.stroke>0) {
            ctx.strokeStyle=color;ctx.lineWidth=p.stroke
            ctx.lineCap=p.cap.name.lowercase();ctx.lineJoin=if(p.roundJoin)"round" else "miter"
            ctx.setLineDash(p.dash?.toTypedArray() ?: emptyArray<Float>());ctx.lineDashOffset=p.dashPhase
            ctx.stroke()
        } else {ctx.fillStyle=color;ctx.fill(if(holes)"evenodd" else "nonzero")}
    }
    private fun gradient(g:dynamic,colors:LongArray,stops:FloatArray?):dynamic {
        colors.forEachIndexed { i,v -> g.addColorStop(stops?.get(i) ?: i.toFloat()/(colors.size-1),css(v)) }
        return g
    }
    override fun path(path:ArtPath,paint:Paint) {ctx.beginPath();path.replay(this);finish(paint,path.evenOdd)}
    override fun polygon(xs:FloatArray,ys:FloatArray,count:Int,paint:Paint) {
        if(count==0)return
        ctx.beginPath();moveTo(xs[0],ys[0]);for(i in 1 until count)lineTo(xs[i],ys[i]);close();finish(paint)
    }
    override fun circle(cx:Float,cy:Float,r:Float,paint:Paint) {
        ctx.beginPath();ctx.arc(cx,cy,r.coerceAtLeast(0f),0,2*PI);finish(paint)
    }
    override fun oval(left:Float,top:Float,right:Float,bottom:Float,paint:Paint) = arc(left,top,right,bottom,0f,360f,paint)
    override fun rect(left:Float,top:Float,right:Float,bottom:Float,paint:Paint,radius:Float) {
        ctx.beginPath();ctx.roundRect(left,top,right-left,bottom-top,radius.coerceAtLeast(0f));finish(paint)
    }
    override fun line(x1:Float,y1:Float,x2:Float,y2:Float,paint:Paint) {
        ctx.beginPath();moveTo(x1,y1);lineTo(x2,y2);finish(paint)
    }
    override fun arc(left:Float,top:Float,right:Float,bottom:Float,startDeg:Float,sweepDeg:Float,paint:Paint) {
        ctx.beginPath();ctx.ellipse((left+right)/2,(top+bottom)/2,kotlin.math.abs(right-left)/2,kotlin.math.abs(bottom-top)/2,
            0,startDeg*PI/180,(startDeg+sweepDeg)*PI/180,sweepDeg<0);finish(paint)
    }
    override fun text(text:String,cx:Float,cy:Float,size:Float,color:Long,condensed:Boolean) {
        ctx.globalAlpha=1;ctx.fillStyle=css(color);ctx.font="bold ${size}px system-ui";ctx.textAlign="center";ctx.textBaseline="middle";ctx.fillText(text,cx,cy)
    }
}

fun main() {
    val api:dynamic = js("globalThis")
    val cases = Situations3D.all
    api.catalog = json(
        "priority" to priorityLevels.map { json("title" to it.title,"situation" to it.situation,"order" to it.order.toTypedArray(),"hint" to it.hint) }.toTypedArray(),
        "traffic" to cases.map { s -> json("id" to s.id,"topic" to s.topic.title,"title" to s.title,"question" to s.question,
            "answers" to s.answers.toTypedArray(),"correct" to s.correct,"why" to s.explanation,"rule" to s.point,
            "duration" to arrayOf(Traffic3D.lastFullFrame(s.stage,s.right.play),Traffic3D.lastFullFrame(s.stage,s.crash.play)),
            "narration" to arrayOf(s.right,s.crash).map { version -> version.cues.map { json("at" to it.t,"text" to it.text) }.toTypedArray() }.toTypedArray())
        }.toTypedArray(),
        "signs" to allSigns.map { json("title" to it.name,"id" to it.code,"why" to it.description) }.toTypedArray(),
        "markings" to MarkingCatalog.items.map { json("id" to it.code, "title" to it.name, "why" to it.plain) }.toTypedArray(),
        "aid" to Medicine.chapters.map { json("title" to it.title,"id" to it.art,"why" to it.short,"steps" to it.steps.toTypedArray(),
            "avoid" to it.never.toTypedArray(),"source" to it.source) }.toTypedArray()
    )
    val models = mutableMapOf<String,Car3D.Renderer>()
    api.drawArt = { ctx:dynamic,w:Float,h:Float,kind:String,key:String,t:Float,dark:Boolean,variant:Int,view:Int,paths:Boolean ->
        val c=Surface(ctx,w,h)
        when(kind){
            "cockpit" -> DrawScope(c,ctx).cockpit(Vehicle.valueOf(key.uppercase()),dark,t,variant.toFloat())
            "junction" -> {
                Street.crossroads(c,dark)
                if(key=="left") Street.trafficLight(c,62f,63f,2)
                if(key=="1") Street.mainRoadSign(c,64f,72f)
                val cars=if(key=="left") turnLeftCars else priorityLevels[key.toInt()].cars
                cars.forEach { car -> car.at(t)?.let { (pos,heading) -> c.drawTrackCar(car,pos,heading) } }
            }
            "traffic" -> {
                val s=cases.first{it.id==key}
                val play=if(variant==1)s.crash.play else s.right.play
                val camera=Traffic3D.camera(s.stage,Traffic3D.View.entries[view],play)
                Traffic3D.draw(c,s.stage,play,t,camera,dark,paths,t)
            }
            "signs" -> RoadSigns.draw(c,key)
            "markings" -> Markings.draw(c,key,dark)
            "officer" -> OfficerScheme.draw(c,key.substringBefore(":"),focus=key.substringAfter(":","SNEW"),dark=dark)
            "aid" -> FirstAid.draw(c,key,dark)
            "anatomy" -> {
                val vehicle=key.substringBefore(":")
                val renderer=models.getOrPut(vehicle) {
                    val model=Anatomy3D.build(Anatomy3D.Kind.valueOf(vehicle.uppercase())) { part ->
                        val color=api.materials["anatomy/parts"].parts[part]?.color as? Int
                        0xff000000L or (color ?: 0x85A5BC).toLong()
                    }
                    Car3D.Renderer(model.mesh)
                }
                renderer.draw(c,t*360f,18f,Car3D.View.entries[view],key.substringAfter(":","").takeIf { it.isNotEmpty() })
            }
            "mechanism" -> with(DrawScope(c,ctx)) {
                when(key) {
                    "ice" -> singleCylinder((variant+t)*180f,dark)
                    "i4" -> fourCylinders((variant+t)*180f+360f,dark)
                    else -> mechanism(key,variant,t,dark)
                }
            }
            "car" -> CarScenes.draw(c,CarScenes.Kind.valueOf(key),t,dark)
            "course" -> CourseScenes.draw(c,CourseScenes.Kind.valueOf(key.uppercase()),t,dark)
            else -> Unit
        }
    }
}
