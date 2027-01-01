package com.znaky.core.art

/**
 * Official artwork of the Ukrainian road signs (ДСТУ 4100:2021), traced from the public-domain
 * vector files of Wikimedia Commons («SVG road signs in Ukraine», via the MIT package
 * `@road-signs/ua`) and flattened by `tools/signs/convert.py` into `ua-signs.txt`.
 * Signs that the annex of the Rules
 * (Додаток 1 до ПДР, КМУ № 1091) shows differently are rebuilt by `tools/signs/pdr_annex.py`.
 * Every sign is fitted in the 100 × 100 box, one line per filled or stroked shape.
 *
 * Line format: `# code w h` starts a sign; `F argb evenOdd d [| clip]` is a fill,
 * `S argb width capJoin d [| clip]` a stroke, where `d` is SVG path data with absolute commands.
 * Signs are parsed on first use and kept.
 */
internal object OfficialSigns {
    private class Op(val path: ArtPath, val paint: Paint, val clip: ArtPath?)

    // Absolute path: R8 moves this class to another package in release builds, so a path
    // relative to the class would miss the file and every sign would fall back to hand-drawn art.
    private val raw: Map<String, List<String>> by lazy {
        val text = OfficialSigns::class.java.getResourceAsStream("/com/znaky/core/art/ua-signs.txt")?.bufferedReader()?.use { it.readText() }.orEmpty()
        val out = LinkedHashMap<String, MutableList<String>>()
        var cur: MutableList<String>? = null
        text.lineSequence().forEach { line ->
            when {
                line.startsWith("# ") -> cur = ArrayList<String>().also { out[line.substring(2).substringBefore(' ')] = it }
                line.isNotBlank() -> cur?.add(line)
            }
        }
        out
    }
    private val parsed = HashMap<String, List<Op>>()

    val codes: Set<String> get() = raw.keys

    fun has(code: String) = code in raw

    private fun ops(code: String): List<Op>? = synchronized(parsed) {
        parsed[code] ?: raw[code]?.map(::parse)?.also { parsed[code] = it }
    }

    private fun parse(line: String): Op {
        val body = line.substringBefore(" | ")
        val clip = line.substringAfter(" | ", "").takeIf { it.isNotEmpty() }?.let { ArtPath.svg(it) }
        val f = body.split(' ', limit = 5)
        val color = f[1].toLong(16)
        return if (f[0] == "F") {
            val d = body.split(' ', limit = 4)[3]
            Op(ArtPath.svg(d).apply { evenOdd = f[2] == "1" }, fill(color), clip)
        } else {
            val cj = f[3]
            val cap = when (cj[0]) { 'R' -> Cap.ROUND; 'S' -> Cap.SQUARE; else -> Cap.BUTT }
            Op(ArtPath.svg(f[4]), stroke(color, f[2].toFloat(), cap = cap, roundJoin = cj[1] == 'R'), clip)
        }
    }

    /** Draws [code] in the 100 × 100 box; false when there is no official artwork for it. */
    fun draw(c: ArtCanvas, code: String): Boolean {
        val list = ops(code) ?: return false
        list.forEach { op ->
            if (op.clip != null) c.layer { clip(op.clip); path(op.path, op.paint) } else c.path(op.path, op.paint)
        }
        return true
    }
}
