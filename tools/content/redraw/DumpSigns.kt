package com.znaky.core.art
import java.io.File
import javax.imageio.ImageIO
fun main() {
    val dir = File("/tmp/allsigns"); dir.mkdirs()
    RoadSigns.codes.forEach { code ->
        val c = Java2DCanvas(100f, 100f, density = 8f); RoadSigns.draw(c, code)
        ImageIO.write(c.image, "png", File(dir, "$code.png"))
    }
}
