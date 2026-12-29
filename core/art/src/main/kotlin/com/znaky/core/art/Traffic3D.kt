package com.znaky.core.art

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A small 3D street for «Ситуації в 3D»: a crossroads, a roundabout or a straight road with
 * houses, trees, signs and traffic lights, and vehicles that drive along routes in time.
 *
 * World units are metres: x to the east, z to the south, y up. Traffic keeps to the right,
 * so a car going north (−z) uses the lane at x = +2 and one going east uses z = +2.
 * Everything is drawn with the painter's algorithm on an [ArtCanvas], so the same scene
 * renders in the app and into PNG previews.
 */
object Traffic3D {
    enum class Layout { CROSS, ROUNDABOUT, ROAD }
    enum class View { CITY, SCHEME, TICKET }
    enum class Kind {
        CAR, BUS, TRUCK, TRAM, AMBULANCE, PEDESTRIAN, BROKEN, TRAIN,
        /** The traffic officer: arms to the sides, right arm forward, or a hand raised. */
        OFFICER_SIDES, OFFICER_FORWARD, OFFICER_UP;

        val officer: Boolean get() = this == OFFICER_SIDES || this == OFFICER_FORWARD || this == OFFICER_UP
        val small: Boolean get() = this == PEDESTRIAN || officer
    }
    enum class Blink { NONE, LEFT, RIGHT, HAZARD }
    enum class Light { RED, YELLOW, GREEN, FLASH_YELLOW }

    /** Half of the carriageway width: two 4 m lanes. */
    const val HALF = 4f
    /** Lane centre offset from the road axis. */
    const val LANE = 2f

    /** Calm, pastel colours of the vehicles; the same in both themes. */
    object Colors {
        const val ME = 0xFFF03C35
        const val CAR = 0xFF368AE4
        const val BUS = 0xFF86C2A3
        const val TRUCK = 0xFFA59BD8
        const val TRAM = 0xFFF0C35A
        const val AMBULANCE = 0xFFF7F7F2
        const val PED = 0xFF7E9FC9
        const val BROKEN = 0xFFB8B3A8
        const val GOLD = 0xFFE7A12E
        const val TRAIN = 0xFF7FB7B2
        const val OFFICER = 0xFFC9DB5A
    }

    // ---------------------------------------------------------------- routes and timing

    /** A smooth path on the ground, sampled every half metre. */
    class Route private constructor(private val xs: FloatArray, private val zs: FloatArray, private val cum: FloatArray) {
        val length: Float get() = cum.last()

        /** Writes x, z and the unit heading (dx, dz) at distance [s] into [out]. */
        fun at(s: Float, out: FloatArray) {
            val d = s.coerceIn(0f, length)
            var lo = 0
            var hi = cum.size - 1
            while (hi - lo > 1) {
                val mid = (lo + hi) ushr 1
                if (cum[mid] <= d) lo = mid else hi = mid
            }
            val seg = (cum[hi] - cum[lo]).coerceAtLeast(1e-4f)
            val k = ((d - cum[lo]) / seg).coerceIn(0f, 1f)
            out[0] = xs[lo] + (xs[hi] - xs[lo]) * k
            out[1] = zs[lo] + (zs[hi] - zs[lo]) * k
            val len = hypot(xs[hi] - xs[lo], zs[hi] - zs[lo]).coerceAtLeast(1e-4f)
            out[2] = (xs[hi] - xs[lo]) / len
            out[3] = (zs[hi] - zs[lo]) / len
        }

        /** Points every [step] metres between [from] and [to] (distances along the route). */
        fun samples(from: Float, to: Float, step: Float = 1f): List<FloatArray> {
            val out = ArrayList<FloatArray>()
            var s = from
            val tmp = FloatArray(4)
            while (s < to) {
                at(s, tmp); out += floatArrayOf(tmp[0], tmp[1]); s += step
            }
            at(to, tmp); out += floatArrayOf(tmp[0], tmp[1])
            return out
        }

        companion object {
            /**
             * A route through the corner points (x0, z0, x1, z1, …); every inner corner is rounded
             * with a curve of about [radius] metres.
             */
            fun of(radius: Float, vararg xz: Float): Route {
                val n = xz.size / 2
                val pts = ArrayList<FloatArray>()
                pts += floatArrayOf(xz[0], xz[1])
                for (i in 1 until n - 1) {
                    val px = xz[i * 2]; val pz = xz[i * 2 + 1]
                    val ax = xz[i * 2 - 2]; val az = xz[i * 2 - 1]
                    val bx = xz[i * 2 + 2]; val bz = xz[i * 2 + 3]
                    val la = hypot(ax - px, az - pz); val lb = hypot(bx - px, bz - pz)
                    val r = min(radius, min(la, lb) * 0.5f)
                    val ex = px + (ax - px) / la * r; val ez = pz + (az - pz) / la * r
                    val fx = px + (bx - px) / lb * r; val fz = pz + (bz - pz) / lb * r
                    for (j in 0..12) {
                        val t = j / 12f; val u = 1 - t
                        pts += floatArrayOf(u * u * ex + 2 * u * t * px + t * t * fx, u * u * ez + 2 * u * t * pz + t * t * fz)
                    }
                }
                pts += floatArrayOf(xz[xz.size - 2], xz[xz.size - 1])
                return fromPoints(pts)
            }

            /** An arc of a circle around ([cx], [cz]) from angle [a0] to [a1] (degrees, 0 = east, 90 = south). */
            fun arc(cx: Float, cz: Float, r: Float, a0: Float, a1: Float): List<FloatArray> {
                val steps = max(4, (abs(a1 - a0) / 6f).toInt())
                return List(steps + 1) { i ->
                    val a = ((a0 + (a1 - a0) * i / steps) * PI / 180).toFloat()
                    floatArrayOf(cx + r * cos(a), cz + r * sin(a))
                }
            }

            fun fromPoints(raw: List<FloatArray>): Route {
                // Resample to ~0.5 m so that speed along the route is even.
                val xs = ArrayList<Float>(); val zs = ArrayList<Float>(); val cum = ArrayList<Float>()
                var total = 0f
                xs += raw[0][0]; zs += raw[0][1]; cum += 0f
                for (i in 1 until raw.size) {
                    val ax = raw[i - 1][0]; val az = raw[i - 1][1]; val bx = raw[i][0]; val bz = raw[i][1]
                    val len = hypot(bx - ax, bz - az)
                    if (len < 1e-3f) continue
                    val parts = max(1, (len / 0.5f).toInt())
                    for (j in 1..parts) {
                        val t = j.toFloat() / parts
                        xs += ax + (bx - ax) * t; zs += az + (bz - az) * t
                        total += len / parts; cum += total
                    }
                }
                return Route(xs.toFloatArray(), zs.toFloatArray(), cum.toFloatArray())
            }
        }
    }

    /**
     * Where a vehicle is on its [route] over time: [keys] are pairs (seconds, metres along the route).
     * The vehicle eases in when it starts from standing and eases out when it stops.
     */
    class Drive(val route: Route, vararg val keys: Float) {
        fun distance(t: Float): Float {
            val n = keys.size / 2
            if (t <= keys[0]) return keys[1]
            if (t >= keys[(n - 1) * 2]) return keys[(n - 1) * 2 + 1]
            var i = 0
            while (i < n - 2 && t > keys[(i + 1) * 2]) i++
            val t0 = keys[i * 2]; val s0 = keys[i * 2 + 1]; val t1 = keys[i * 2 + 2]; val s1 = keys[i * 2 + 3]
            if (s0 == s1) return s0
            val easeIn = i == 0 || keys[i * 2 - 1] == s0
            val easeOut = i == n - 2 || keys[i * 2 + 5] == s1
            val u = ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)
            val e = when {
                easeIn && easeOut -> u * u * (3 - 2 * u)
                easeIn -> u * u
                easeOut -> 1 - (1 - u) * (1 - u)
                else -> u
            }
            return s0 + (s1 - s0) * e
        }

        /** True while the vehicle moves at time [t]. */
        fun moving(t: Float): Boolean = abs(distance(t + 0.05f) - distance(t)) > 0.002f
    }

    class Actor(
        val id: String,
        val label: String,
        val kind: Kind,
        val color: Long,
        val drive: Drive,
        val blink: Blink = Blink.NONE,
        /** Blue flashing beacon on the roof. */
        val beacon: Boolean = false,
        /** Shows a label above the vehicle. */
        val labelled: Boolean = true,
        /** Hidden before this time (s), e.g. a pedestrian stepping out from behind a truck. */
        val appearAt: Float = -1f,
    )

    class Crash(val t: Float, val x: Float, val z: Float)

    /** One animated version of the situation: the right way or what happens if you break the rule. */
    class Play(val actors: List<Actor>, val duration: Float, val crash: Crash? = null)

    class SignPost(val code: String, val x: Float, val z: Float, /** Direction the sign face looks to, degrees: 0 = south (towards +z), 90 = west. */ val facing: Float, val second: String? = null)
    /**
     * A traffic light post. It shows [light], and from [at] seconds [then]. [arrowRight]: an extra
     * section with a green arrow to the right, lit while [arrowOn].
     */
    class TrafficLight(
        val x: Float, val z: Float, val facing: Float, val light: Light,
        val then: Light? = null, val at: Float = 0f,
        val arrowRight: Boolean = false, val arrowOn: Boolean = true,
    ) {
        fun lightAt(t: Float): Light = if (then != null && t >= at) then else light
    }

    /**
     * A railway crossing across a ROAD at [z]: two flashing red lights on each side, lit between
     * [signalFrom] and [signalUntil] seconds (never when [signalFrom] < 0), and raised barriers
     * when [barrier].
     */
    class Rail(val z: Float, val signalFrom: Float = -1f, val signalUntil: Float = 999f, val barrier: Boolean = false, /** False: an unguarded crossing, crossbucks only. */ val lights: Boolean = true) {
        fun flashing(t: Float) = signalFrom >= 0f && t >= signalFrom && t < signalUntil
    }

    /**
     * The fixed part of a scene. [focusX]/[focusZ]: the centre of interest. [crossings]: zebra
     * positions — for CROSS arm names "n", "s", "e", "w"; for ROAD the z of the crossing.
     */
    class Stage(
        val layout: Layout,
        val focusX: Float = 0f,
        val focusZ: Float = 0f,
        val signs: List<SignPost> = emptyList(),
        val lights: List<TrafficLight> = emptyList(),
        val crossArms: Set<String> = setOf("n", "s", "e", "w"),
        val roadCrossingZ: Float? = null,
        /** Tram tracks across the crossroads from west to east (z = 0 axis). */
        val tramEastWest: Boolean = false,
        /** A driveway from a yard on the east side of a ROAD at this z. */
        val yardZ: Float? = null,
        /** A driveway into a yard on the west side of a ROAD at this z. */
        val westYardZ: Float? = null,
        /** ROAD with three lanes in each direction. */
        val wide: Boolean = false,
        /** Solid centre line on a ROAD. */
        val solidCentre: Boolean = false,
        /** CROSS without the north arm: a T-junction. */
        val tee: Boolean = false,
        /** Tram tracks along any route (drawn as two rails). */
        val tramRoute: Route? = null,
        /** A railway across a ROAD. */
        val rail: Rail? = null,
        /** A ROAD narrowed to one lane in the middle between these two z (from, to). */
        val narrow: FloatArray? = null,
        /** A bus bay on the east side of a ROAD centred at this z. */
        val busBayZ: Float? = null,
        /** The «Білет» camera stands behind this ground point and looks [ticketYaw] degrees (0 = north, 90 = west). */
        val ticketX: Float = LANE,
        val ticketZ: Float = 26f,
        val ticketYaw: Float = 0f,
    )

    // ---------------------------------------------------------------- camera

    class Camera(val tx: Float, val ty: Float, val tz: Float, val yaw: Float, val pitch: Float, val dist: Float) {
        fun mix(o: Camera, k: Float): Camera {
            val e = k * k * (3 - 2 * k)
            fun m(a: Float, b: Float) = a + (b - a) * e
            return Camera(m(tx, o.tx), m(ty, o.ty), m(tz, o.tz), m(yaw, o.yaw), m(pitch, o.pitch), m(dist, o.dist))
        }
    }

    /**
     * The last moment (s) at which the scene still shows the cars: after it most vehicles have driven out of
     * the picture. The player holds this frame at the end instead of showing an empty street.
     */
    fun lastFullFrame(stage: Stage, play: Play): Float {
        if (play.actors.isEmpty()) return play.duration
        val pos = FloatArray(4)
        val need = (play.actors.size + 1) / 2
        var t = play.duration
        while (t > 0f) {
            var inside = 0
            for (a in play.actors) {
                a.drive.route.at(a.drive.distance(t), pos)
                val dx = pos[0] - stage.focusX; val dz = pos[1] - stage.focusZ
                if (dx * dx + dz * dz <= HOLD_RADIUS * HOLD_RADIUS) inside++
            }
            if (inside >= need) return t
            t -= 0.1f
        }
        return 0f
    }

    private const val HOLD_RADIUS = 17f

    /** Frame the full starting footprint of visible participants, including long trams.
     * Pull back along the view axis once, without changing the angle or tracking moving cars. */
    fun fitCity(cam: Camera, play: Play?): Camera {
        if (play == null) return cam
        val pr = Proj().apply { set(cam, 1f, 0.65f) }
        var extra = 0f
        val pos = FloatArray(4)
        for (a in play.actors) {
            if (a.appearAt > 0f || !a.labelled) continue
            a.drive.route.at(a.drive.distance(0f), pos)
            val shape = model(a.kind, a.color)
            for (side in -1..1 step 2) for (end in -1..1 step 2) {
                val x = pos[0] + pos[2] * end * shape.length / 2 - pos[3] * side * 1.25f
                val z = pos[1] + pos[3] * end * shape.length / 2 + pos[2] * side * 1.25f
                for (y in floatArrayOf(0f, shape.height)) {
                    val u = (x - pr.ex) * pr.rx + (z - pr.ez) * pr.rz
                    val v = (x - pr.ex) * pr.ux + (y - pr.ey) * pr.uy + (z - pr.ez) * pr.uz
                    val required = max(abs(u) / 0.45f, abs(v) / 0.29f) * pr.focal
                    extra = max(extra, required - pr.depth(x, y, z))
                }
            }
        }
        return Camera(cam.tx, cam.ty, cam.tz, cam.yaw, cam.pitch, cam.dist + extra)
    }

    fun camera(stage: Stage, view: View, play: Play? = null): Camera = when (view) {
        View.CITY -> fitCity(when (stage.layout) {
            Layout.ROAD -> Camera(stage.focusX, 0f, stage.focusZ, 32f, 40f, 48f)
            Layout.ROUNDABOUT -> Camera(stage.focusX, 0f, stage.focusZ + 3f, 30f, 46f, 52f)
            Layout.CROSS -> Camera(stage.focusX + 1f, 0f, stage.focusZ + 3f, 32f, 41f, 48f)
        }, play)
        View.SCHEME -> Camera(stage.focusX, 0f, stage.focusZ + 3f, 0f, 89.5f, if (stage.layout == Layout.ROUNDABOUT) 66f else 58f)
        View.TICKET -> {
            // From behind and above «Ви», looking along the road like the pictures in exam tickets.
            val yaw = (stage.ticketYaw * PI / 180).toFloat()
            // Pull back when someone starts far from «Ви», so every participant is in the picture at the start.
            var far = 0f
            val pos = FloatArray(4)
            play?.actors?.forEach { a ->
                a.drive.route.at(a.drive.distance(0f), pos)
                far = maxOf(far, hypot(pos[0] - stage.ticketX, pos[1] - stage.ticketZ))
            }
            val dist = (34f + (far - 16f).coerceAtLeast(0f) * 0.9f).coerceAtMost(72f)
            if (stage.layout == Layout.CROSS) {
                // Keep the approach facing up, with all starting vehicles inside the frame.
                fitCity(Camera(stage.focusX + sin(yaw) * 2.5f, 0f, stage.focusZ + cos(yaw) * 2.5f,
                    stage.ticketYaw, 47f, 44f), play)
            } else Camera(stage.ticketX - sin(yaw) * 24f, 0f, stage.ticketZ - cos(yaw) * 24f, stage.ticketYaw, 22f + (dist - 34f) * 0.2f, dist)
        }
    }

    private class Proj {
        var ex = 0f; var ey = 0f; var ez = 0f
        var rx = 0f; var rz = 0f
        var ux = 0f; var uy = 0f; var uz = 0f
        var fx = 0f; var fy = 0f; var fz = 0f
        var focal = 0f; var cx = 0f; var cy = 0f

        fun set(cam: Camera, w: Float, h: Float) {
            val yaw = (cam.yaw * PI / 180).toFloat(); val p = (cam.pitch * PI / 180).toFloat()
            val dx = sin(yaw) * cos(p); val dy = sin(p); val dz = cos(yaw) * cos(p)
            ex = cam.tx + dx * cam.dist; ey = cam.ty + dy * cam.dist; ez = cam.tz + dz * cam.dist
            fx = -dx; fy = -dy; fz = -dz
            rx = cos(yaw); rz = -sin(yaw)
            // up = right × forward
            ux = 0f * fz - rz * fy
            uy = rz * fx - rx * fz
            uz = rx * fy - 0f * fx
            focal = w * 1.3f
            cx = w / 2; cy = h * 0.5f
        }

        /** Camera-space depth of a point. */
        fun depth(x: Float, y: Float, z: Float) = (x - ex) * fx + (y - ey) * fy + (z - ez) * fz

        /** Projects into [out] at [i]: returns false when behind the near plane. */
        fun project(x: Float, y: Float, z: Float, xs: FloatArray, ys: FloatArray, i: Int): Boolean {
            val dx = x - ex; val dy = y - ey; val dz = z - ez
            val zc = dx * fx + dy * fy + dz * fz
            if (zc < NEAR) return false
            val xc = dx * rx + dz * rz
            val yc = dx * ux + dy * uy + dz * uz
            xs[i] = cx + xc * focal / zc
            ys[i] = cy - yc * focal / zc
            return true
        }

        /** Size in pixels of [metres] at depth [zc]. */
        fun size(metres: Float, zc: Float) = metres * focal / zc.coerceAtLeast(NEAR)
    }

    private const val NEAR = 1.2f

    // ---------------------------------------------------------------- geometry

    /** A world-space polygon with its outward normal. */
    private class Face(val xs: FloatArray, val ys: FloatArray, val zs: FloatArray, val nx: Float, val ny: Float, val nz: Float, val color: Long, val glow: Boolean = false, val group: Int = 0, val layer: Int = 0)

    private class Mesh {
        val faces = ArrayList<Face>()
        /** Objects (a house, a tree…) are sorted as a whole by their centre, then face by face. */
        val centers = ArrayList<FloatArray>()
        private var group = -1
        /** Faces added after this draw over earlier faces of the same object (windows, lights). */
        var layer = 0

        fun begin(x: Float, y: Float, z: Float) {
            centers += floatArrayOf(x, y, z); group = centers.size - 1; layer = 0
        }

        /** Adds a polygon; its normal is turned to point away from ([ox], [oy], [oz]). */
        fun poly(pts: List<FloatArray>, color: Long, ox: Float, oy: Float, oz: Float, glow: Boolean = false) {
            var nx = 0f; var ny = 0f; var nz = 0f
            for (i in pts.indices) {
                val a = pts[i]; val b = pts[(i + 1) % pts.size]
                nx += (a[1] - b[1]) * (a[2] + b[2])
                ny += (a[2] - b[2]) * (a[0] + b[0])
                nz += (a[0] - b[0]) * (a[1] + b[1])
            }
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len < 1e-6f) return
            nx /= len; ny /= len; nz /= len
            var cxp = 0f; var cyp = 0f; var czp = 0f
            pts.forEach { cxp += it[0]; cyp += it[1]; czp += it[2] }
            cxp /= pts.size; cyp /= pts.size; czp /= pts.size
            if ((cxp - ox) * nx + (cyp - oy) * ny + (czp - oz) * nz < 0) { nx = -nx; ny = -ny; nz = -nz }
            if (group < 0) begin(cxp, cyp, czp)
            faces += Face(FloatArray(pts.size) { pts[it][0] }, FloatArray(pts.size) { pts[it][1] }, FloatArray(pts.size) { pts[it][2] }, nx, ny, nz, color, glow, group, layer)
        }

        /** An axis box rotated by [rot] degrees around y. */
        fun box(cx: Float, cy: Float, cz: Float, w: Float, h: Float, d: Float, color: Long, rot: Float = 0f, top: Long = color) {
            val r = (rot * PI / 180).toFloat(); val c = cos(r); val s = sin(r)
            fun v(x: Float, y: Float, z: Float) = floatArrayOf(cx + x * c - z * s, cy + y, cz + x * s + z * c)
            val x0 = -w / 2; val x1 = w / 2; val y0 = -h / 2; val y1 = h / 2; val z0 = -d / 2; val z1 = d / 2
            poly(listOf(v(x1, y0, z0), v(x1, y1, z0), v(x1, y1, z1), v(x1, y0, z1)), color, cx, cy, cz)
            poly(listOf(v(x0, y0, z0), v(x0, y0, z1), v(x0, y1, z1), v(x0, y1, z0)), color, cx, cy, cz)
            poly(listOf(v(x0, y1, z0), v(x0, y1, z1), v(x1, y1, z1), v(x1, y1, z0)), top, cx, cy, cz)
            poly(listOf(v(x0, y0, z1), v(x1, y0, z1), v(x1, y1, z1), v(x0, y1, z1)), color, cx, cy, cz)
            poly(listOf(v(x0, y0, z0), v(x0, y1, z0), v(x1, y1, z0), v(x1, y0, z0)), color, cx, cy, cz)
        }

        /** A hip roof (pyramid with a ridge) over a w × d footprint at height [y]. */
        fun roof(cx: Float, y: Float, cz: Float, w: Float, d: Float, h: Float, color: Long, rot: Float = 0f) {
            val r = (rot * PI / 180).toFloat(); val c = cos(r); val s = sin(r)
            fun v(x: Float, yy: Float, z: Float) = floatArrayOf(cx + x * c - z * s, yy, cz + x * s + z * c)
            val ridge = max(0f, (w - d) / 2)
            val a = v(-w / 2, y, -d / 2); val b = v(w / 2, y, -d / 2); val cc = v(w / 2, y, d / 2); val dd = v(-w / 2, y, d / 2)
            val r0 = v(-ridge, y + h, 0f); val r1 = v(ridge, y + h, 0f)
            val oy = y
            poly(listOf(a, b, r1, r0), color, cx, oy, cz)
            poly(listOf(cc, dd, r0, r1), Ink.shade(color, 0.92f), cx, oy, cz)
            poly(listOf(b, cc, r1), Ink.shade(color, 0.96f), cx, oy, cz)
            poly(listOf(dd, a, r0), Ink.shade(color, 0.96f), cx, oy, cz)
        }

        /** A low-poly ball of foliage: an 8-sided double pyramid. */
        fun crown(cx: Float, cy: Float, cz: Float, r: Float, color: Long) {
            val n = 7
            fun ring(radius: Float, height: Float) = List(n) { i ->
                val a = (2 * PI * (i + 0.5) / n).toFloat()
                floatArrayOf(cx + r * radius * cos(a), cy + height * r, cz + r * radius * sin(a))
            }
            val lo = ring(0.83f, -0.45f)
            val mid = ring(1f, 0.19f)
            val hi = ring(0.64f, 0.78f)
            val top = floatArrayOf(cx, cy + r, cz)
            val base = floatArrayOf(cx, cy - 0.8f * r, cz)
            for (i in 0 until n) {
                val j = (i + 1) % n
                poly(listOf(lo[i], lo[j], base), Ink.shade(color, 0.78f), cx, cy, cz)
                poly(listOf(lo[i], lo[j], mid[j], mid[i]), color, cx, cy, cz)
                poly(listOf(mid[i], mid[j], hi[j], hi[i]), Ink.shade(color, if (i % 2 == 0) 1.11f else 1.02f), cx, cy, cz)
                poly(listOf(hi[i], hi[j], top), Ink.shade(color, 1.16f), cx, cy, cz)
            }
        }

        /** An n-sided vertical prism (poles, trunks). */
        fun pole(cx: Float, cz: Float, y0: Float, y1: Float, r: Float, color: Long, n: Int = 6) {
            for (i in 0 until n) {
                val a = (2 * PI * i / n).toFloat(); val b = (2 * PI * (i + 1) / n).toFloat()
                poly(
                    listOf(
                        floatArrayOf(cx + r * cos(a), y0, cz + r * sin(a)), floatArrayOf(cx + r * cos(b), y0, cz + r * sin(b)),
                        floatArrayOf(cx + r * cos(b), y1, cz + r * sin(b)), floatArrayOf(cx + r * cos(a), y1, cz + r * sin(a)),
                    ),
                    color, cx, (y0 + y1) / 2, cz,
                )
            }
            poly(List(n) { i -> val a = (2 * PI * i / n).toFloat(); floatArrayOf(cx + r * cos(a), y1, cz + r * sin(a)) }, color, cx, y0, cz)
        }
    }

    /** A vehicle model in local units: x forward, y up, z to the right. */
    private class Model(val faces: List<Face>, val length: Float, val height: Float)

    private fun extrude(m: Mesh, profile: FloatArray, z0: Float, z1: Float, side: Long, edge: (Int) -> Long) {
        val n = profile.size / 2
        var ox = 0f; var oy = 0f
        for (i in 0 until n) { ox += profile[i * 2]; oy += profile[i * 2 + 1] }
        ox /= n; oy /= n
        val oz = (z0 + z1) / 2
        m.poly(List(n) { floatArrayOf(profile[it * 2], profile[it * 2 + 1], z0) }, side, ox, oy, oz)
        m.poly(List(n) { floatArrayOf(profile[it * 2], profile[it * 2 + 1], z1) }, side, ox, oy, oz)
        for (i in 0 until n) {
            val j = (i + 1) % n
            m.poly(
                listOf(
                    floatArrayOf(profile[i * 2], profile[i * 2 + 1], z0), floatArrayOf(profile[j * 2], profile[j * 2 + 1], z0),
                    floatArrayOf(profile[j * 2], profile[j * 2 + 1], z1), floatArrayOf(profile[i * 2], profile[i * 2 + 1], z1),
                ),
                edge(i), ox, oy, oz,
            )
        }
    }

    private const val GLASS = 0xFF38566E
    private const val TYRE = 0xFF333A44
    private const val HEAD = 0xFFFFF6D6
    private const val TAIL = 0xFFE4474F

    private fun wheels(m: Mesh, xs: FloatArray, halfTrack: Float, r: Float, w: Float) {
        for (x in xs) for (side in floatArrayOf(-1f, 1f)) {
            val zc = side * halfTrack
            val n = 8
            val ring = FloatArray(n * 2) { 0f }
            for (i in 0 until n) { val a = (2 * PI * i / n).toFloat(); ring[i * 2] = x + r * cos(a); ring[i * 2 + 1] = r + r * sin(a) }
            extrude(m, ring, zc - w / 2, zc + w / 2, TYRE) { TYRE }
        }
    }

    private val models = HashMap<String, Model>()

    private fun model(kind: Kind, color: Long): Model = models.getOrPut("$kind:$color") {
        val m = Mesh()
        val roof = Ink.shade(color, 1.06f)
        when (kind) {
            Kind.CAR, Kind.BROKEN -> {
                val body = floatArrayOf(-2.15f, 0.3f, 2.1f, 0.3f, 2.2f, 0.62f, 2.05f, 0.92f, 0.85f, 1.02f, -1.95f, 1.04f, -2.18f, 0.86f, -2.2f, 0.45f)
                extrude(m, body, -0.9f, 0.9f, color) { i -> if (i == 0) 0xFF4A525C else color }
                val cabin = floatArrayOf(-1.55f, 1.02f, 0.8f, 1.02f, 0.2f, 1.58f, -1.25f, 1.6f)
                extrude(m, cabin, -0.8f, 0.8f, GLASS) { i -> when (i) { 0 -> color; 2 -> roof; else -> GLASS } }
                for (z in floatArrayOf(-0.55f, 0.55f)) {
                    m.box(2.2f, 0.74f, z, 0.06f, 0.16f, 0.42f, HEAD)
                    m.box(-2.21f, 0.74f, z, 0.06f, 0.16f, 0.42f, TAIL)
                }
                m.box(-2.2f, 0.49f, 0f, 0.07f, 0.17f, 0.56f, 0xFFF3F3EA)
                m.box(-2.18f, 0.33f, 0f, 0.09f, 0.12f, 1.68f, TYRE)
                m.box(2.2f, 0.57f, 0f, 0.06f, 0.22f, 0.72f, TYRE)
                for (side in floatArrayOf(-1f, 1f)) {
                    m.box(0.54f, 1.07f, side * 0.96f, 0.22f, 0.14f, 0.2f, roof)
                    m.box(-0.46f, 1.28f, side * 0.81f, 0.085f, 0.52f, 0.035f, TYRE)
                }
                wheels(m, floatArrayOf(1.35f, -1.35f), 0.82f, 0.36f, 0.26f)
            }
            Kind.AMBULANCE -> {
                val body = floatArrayOf(-2.6f, 0.35f, 2.5f, 0.35f, 2.6f, 0.75f, 2.35f, 1.15f, 1.6f, 1.45f, 1.3f, 2.4f, -2.6f, 2.45f)
                extrude(m, body, -1.0f, 1.0f, color) { i -> when (i) { 0 -> 0xFF4A525C; 4 -> GLASS; else -> color } }
                m.box(-0.5f, 1.25f, 0f, 3.9f, 0.28f, 2.04f, 0xFFE15B5B)
                m.box(2.6f, 0.82f, -0.6f, 0.06f, 0.16f, 0.4f, HEAD); m.box(2.6f, 0.82f, 0.6f, 0.06f, 0.16f, 0.4f, HEAD)
                wheels(m, floatArrayOf(1.6f, -1.6f), 0.88f, 0.38f, 0.28f)
            }
            Kind.BUS -> {
                m.box(0f, 1.05f, 0f, 11f, 1.3f, 2.5f, color)
                m.box(0f, 2.15f, 0f, 10.8f, 0.9f, 2.46f, GLASS)
                m.box(0f, 2.8f, 0f, 11f, 0.4f, 2.5f, color, top = roof)
                m.box(5.52f, 2.15f, 0f, 0.06f, 0.95f, 2.3f, GLASS)
                m.box(5.52f, 0.85f, -0.85f, 0.06f, 0.18f, 0.4f, HEAD); m.box(5.52f, 0.85f, 0.85f, 0.06f, 0.18f, 0.4f, HEAD)
                wheels(m, floatArrayOf(3.6f, -3.3f), 1.05f, 0.5f, 0.36f)
            }
            Kind.TRUCK -> {
                m.box(3.3f, 1.55f, 0f, 2.0f, 2.3f, 2.4f, 0xFFE9EDF2, top = 0xFFF4F6F8)
                m.box(4.32f, 2.0f, 0f, 0.06f, 0.9f, 2.1f, GLASS)
                m.box(-1.2f, 2.0f, 0f, 6.8f, 3.0f, 2.5f, color, top = roof)
                m.box(4.34f, 0.85f, -0.85f, 0.06f, 0.18f, 0.4f, HEAD); m.box(4.34f, 0.85f, 0.85f, 0.06f, 0.18f, 0.4f, HEAD)
                wheels(m, floatArrayOf(3.0f, -2.2f, -3.6f), 1.05f, 0.5f, 0.38f)
            }
            Kind.TRAM -> {
                m.box(0f, 1.25f, 0f, 15f, 1.5f, 2.5f, color)
                m.box(0f, 2.45f, 0f, 14.6f, 0.9f, 2.44f, GLASS)
                m.box(0f, 3.1f, 0f, 15f, 0.4f, 2.5f, 0xFFF7F3E8)
                m.box(7.52f, 2.45f, 0f, 0.06f, 0.95f, 2.3f, GLASS)
                m.box(0f, 1.3f, 0f, 15.04f, 0.18f, 2.54f, 0xFFE59A3C)
                m.box(0f, 3.75f, 0f, 2.2f, 0.12f, 0.12f, 0xFF4A525C)
                m.box(7.52f, 0.95f, -0.85f, 0.06f, 0.18f, 0.4f, HEAD); m.box(7.52f, 0.95f, 0.85f, 0.06f, 0.18f, 0.4f, HEAD)
            }
            Kind.PEDESTRIAN -> {
                m.box(0f, 0.45f, 0f, 0.3f, 0.9f, 0.42f, 0xFF4D5867)
                m.box(0f, 1.2f, 0f, 0.36f, 0.62f, 0.5f, color)
                m.crown(0f, 1.66f, 0f, 0.17f, 0xFFE8C3A3)
            }
            Kind.TRAIN -> {
                for ((cx, front) in listOf(8.6f to true, -8.6f to false)) {
                    m.box(cx, 0.55f, 0f, 16.4f, 0.5f, 2.6f, 0xFF4A525C)
                    m.box(cx, 2.05f, 0f, 16.8f, 2.5f, 3.0f, color)
                    m.box(cx, 2.35f, 0f, 16.84f, 0.7f, 3.04f, GLASS)
                    m.box(cx, 3.45f, 0f, 16.8f, 0.3f, 2.8f, Ink.shade(color, 1.1f))
                    m.box(cx, 1.15f, 0f, 16.84f, 0.2f, 3.04f, 0xFFE4474F)
                    if (front) {
                        m.box(cx + 8.42f, 2.5f, 0f, 0.06f, 0.9f, 2.6f, GLASS)
                        m.box(cx + 8.42f, 1.2f, -0.9f, 0.06f, 0.2f, 0.4f, HEAD); m.box(cx + 8.42f, 1.2f, 0.9f, 0.06f, 0.2f, 0.4f, HEAD)
                    }
                }
            }
            Kind.OFFICER_SIDES, Kind.OFFICER_FORWARD, Kind.OFFICER_UP -> {
                // A bit larger than life so the arms read from the top view.
                val k = 1.7f
                val uniform = 0xFF34435A
                m.box(0f, 0.45f * k, 0f, 0.28f * k, 0.9f * k, 0.42f * k, uniform)
                m.box(0f, 1.2f * k, 0f, 0.34f * k, 0.64f * k, 0.54f * k, color)
                m.crown(0f, 1.68f * k, 0f, 0.16f * k, 0xFFE8C3A3)
                m.box(0f, 1.88f * k, 0f, 0.36f * k, 0.1f * k, 0.36f * k, 0xFFFFFFFF)
                val sh = 1.4f * k
                fun armDown(z: Float) = m.box(0f, 1.12f * k, z * k, 0.14f * k, 0.6f * k, 0.14f * k, uniform)
                when (kind) {
                    Kind.OFFICER_SIDES -> for (z in floatArrayOf(-1f, 1f)) {
                        m.box(0f, sh, z * 0.66f * k, 0.15f * k, 0.15f * k, 0.8f * k, uniform)
                        m.box(0f, sh, z * 1.1f * k, 0.17f * k, 0.17f * k, 0.12f * k, 0xFFFFFFFF)
                    }
                    Kind.OFFICER_FORWARD -> {
                        m.box(0.42f * k, sh, 0.3f * k, 0.8f * k, 0.15f * k, 0.15f * k, uniform)
                        m.box(1.05f * k, sh, 0.3f * k, 0.5f * k, 0.1f * k, 0.1f * k, 0xFFFFFFFF)
                        armDown(-0.34f)
                    }
                    else -> {
                        m.box(0f, sh + 0.42f * k, 0.3f * k, 0.15f * k, 0.8f * k, 0.15f * k, uniform)
                        m.box(0f, sh + 1.05f * k, 0.3f * k, 0.1f * k, 0.5f * k, 0.1f * k, 0xFFFFFFFF)
                        armDown(-0.34f)
                    }
                }
            }
        }
        val len = when (kind) { Kind.BUS -> 11f; Kind.TRUCK -> 9f; Kind.TRAM -> 15f; Kind.TRAIN -> 34.4f; Kind.AMBULANCE -> 5.2f; Kind.PEDESTRIAN -> 0.4f; else -> if (kind.officer) 0.5f else 4.4f }
        val h = when (kind) { Kind.BUS -> 3f; Kind.TRUCK -> 3.5f; Kind.TRAM -> 3.9f; Kind.TRAIN -> 3.6f; Kind.AMBULANCE -> 2.5f; Kind.PEDESTRIAN -> 1.85f; else -> if (kind.officer) 2.5f else 1.6f }
        Model(m.faces.map { f -> if (f.color == HEAD || f.color == TAIL) Face(f.xs, f.ys, f.zs, f.nx, f.ny, f.nz, f.color, true, 0, 1) else f }, len, h)
    }

    // ---------------------------------------------------------------- palette

    private class Palette(dark: Boolean) {
        val sky = if (dark) 0xFF1D2530 else 0xFFF3EBE0
        val ground = if (dark) 0xFF262E36 else 0xFFF0E8DA
        val grass = if (dark) 0xFF223920 else 0xFFA4C66A
        val walk = if (dark) 0xFF524D51 else 0xFFF2DFCF
        val curb = if (dark) 0xFF736A65 else 0xFFC3AD9C
        val road = if (dark) 0xFF292F42 else 0xFF707481
        val paint = if (dark) 0xFFD8DCD6 else 0xFFFFFFFF
        val rail = if (dark) 0xFF8B949C else 0xFF9AA3A9
        val tree = if (dark) longArrayOf(0xFF59732A, 0xFF3C652C, 0xFF8B962B) else longArrayOf(0xFF72A739, 0xFF488137, 0xFFA3CB43)
        val trunk = if (dark) 0xFF6B5644 else 0xFF9C7A5B
        val walls = if (dark) longArrayOf(0xFF6E6159, 0xFF6C6A5C, 0xFF5B6470, 0xFF6C5F63, 0xFF5D6858, 0xFF6C6152)
        else longArrayOf(0xFFF3D8C7, 0xFFF2E6C9, 0xFFDCE6F0, 0xFFF5E1E4, 0xFFE3EEDB, 0xFFF1DFC6)
        val roofs = if (dark) longArrayOf(0xFF7A4F44, 0xFF6E5442, 0xFF4E5B6E, 0xFF74545A, 0xFF4F6249, 0xFF6C5643)
        else longArrayOf(0xFFC9876E, 0xFFB98962, 0xFF7F93AE, 0xFFC98A92, 0xFF88A77C, 0xFFB58B67)
        val window = if (dark) 0xFFFFCF78 else 0xFF637990
        val lamp = if (dark) 0xFFFFE6A0 else 0xFFFFF6D8
        val metal = if (dark) 0xFF272C37 else 0xFF36424E
        val ambient = if (dark) 0.62f else 0.74f
        val sun = if (dark) 0.24f else 0.32f
        val labelBg = if (dark) 0xFF2B333D else 0xFFFFFFFF
        val labelText = if (dark) 0xFFF1F3F5 else 0xFF1F2933
    }

    // ---------------------------------------------------------------- static scene

    private class Flat(val pts: List<FloatArray>, val color: Long, val y: Float = 0f)

    private class Built(val flats: List<Flat>, val mesh: Mesh, val lamps: List<FloatArray>, val signs: List<SignPost>, val lights: List<TrafficLight>)

    // Limit retained city meshes when browsing many different exercises.
    private val built = object : LinkedHashMap<Pair<Stage, Boolean>, Built>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Stage, Boolean>, Built>) = size > 16
    }

    private fun rect(x0: Float, z0: Float, x1: Float, z1: Float) = listOf(floatArrayOf(x0, z0), floatArrayOf(x1, z0), floatArrayOf(x1, z1), floatArrayOf(x0, z1))
    private fun disc(cx: Float, cz: Float, r: Float, n: Int = 48) = List(n) { i -> val a = (2 * PI * i / n).toFloat(); floatArrayOf(cx + r * cos(a), cz + r * sin(a)) }

    @Synchronized private fun build(stage: Stage, dark: Boolean): Built = built.getOrPut(stage to dark) {
        val p = Palette(dark)
        val flats = ArrayList<Flat>()
        val mesh = Mesh()
        val lamps = ArrayList<FloatArray>()
        val far = 160f
        val walkW = 3.2f
        val signs = ArrayList(stage.signs)
        flats += Flat(rect(-far, -far, far, far), p.ground)
        fun house(x: Float, z: Float, w: Float, d: Float, floors: Int, i: Int, rot: Float = 0f) {
            val h = floors * 3f
            val wall = p.walls[i % p.walls.size]
            mesh.begin(x, h / 2, z)
            mesh.box(x, h / 2, z, w, h, d, wall, rot)
            mesh.layer = 1
            mesh.roof(x, h, z, w + 0.4f, d + 0.4f, 2.4f, p.roofs[i % p.roofs.size], rot)
            mesh.box(x, h - 0.14f, z, w + 0.28f, 0.24f, d + 0.28f, p.curb, rot)
            mesh.box(x, 0.28f, z, w + 0.16f, 0.56f, d + 0.16f, Ink.shade(wall, 0.78f), rot)
            // Recessed entrance and projecting awning.
            val entrance = if (z > 0) -1f else 1f
            if (rot == 0f) {
                mesh.box(x, 1.1f, z + entrance * (d / 2 + 0.09f), 1.9f, 2.2f, 0.18f, p.metal)
                mesh.box(x, 2.5f, z + entrance * (d / 2 + 0.59f), 3.1f, 0.25f, 1.24f, p.roofs[i % p.roofs.size])
            }
            // Windows on the two long sides.
            val r = (rot * PI / 180).toFloat(); val c = cos(r); val s = sin(r)
            for (f in 0 until floors) {
                var wx = -w / 2 + 1.6f
                while (wx <= w / 2 - 1.4f) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val lz = side * (d / 2 + 0.03f)
                        val px = x + wx * c - lz * s; val pz = z + wx * s + lz * c
                        mesh.box(px, f * 3f + 1.7f, pz, 1.2f, 1.4f, 0.06f, if (dark && (f + i + (wx * 3).toInt()) % 3 == 0) 0xFF4A5560 else p.window, rot)
                    }
                    wx += 2.4f
                }
            }
        }
        fun tree(x: Float, z: Float, s: Float = 1f) {
            mesh.begin(x, 2f * s, z)
            mesh.pole(x, z, 0f, 1.8f * s, 0.22f * s, p.trunk)
            mesh.crown(x + 0.52f * s, 2.12f * s, z - 0.62f * s, 1.04f * s, p.tree[1])
            mesh.crown(x, 2.7f * s, z, 1.5f * s, p.tree[abs((x * 7 + z * 3).toInt()) % 3])
        }
        // Planted borders, paving joints and street furniture stay outside the carriageway.
        fun garden(x: Float, z: Float, sx: Float, sz: Float) {
            val shade = if (dark) 0xFF172F2C else 0xFF738F45
            flats += Flat(disc(x + sx * 0.55f, z + sz * 0.35f, 1.92f, 12), shade)
            tree(x, z, 1.08f)
            mesh.crown(x - sx * 0.71f, 2.5f, z + sz * 0.68f, 1.13f, p.tree[2])
            mesh.begin(x, 0.5f, z + sz * 6f)
            mesh.box(x - sx * 1.35f, 0.42f, z + sz * 5.4f, 0.69f, 0.84f, 6f, p.tree[1], top = p.tree[2])
            for (k in 0..3) mesh.crown(x + sx * (2.6f + k * 0.38f), 1.12f,
                z + 0.18f * (k % 2), 0.24f, if (dark) 0xFF9768AD else 0xFFE3AAED)
            val bx = x + sx * 3.6f
            mesh.begin(bx, 0.4f, z)
            mesh.box(bx, 0.22f, z, 2.7f, 0.44f, 1.1f, p.curb)
            mesh.box(bx, 0.59f, z, 2.5f, 0.5f, 0.92f, p.tree[1])
            for (k in -1..1) mesh.crown(bx + k * 0.72f, 0.85f, z, 0.35f, p.tree[2])
            val bz = z + sz * 3.6f
            mesh.begin(x, 0.45f, bz)
            for (k in listOf(-1, 1)) mesh.box(x + k * 0.83f, 0.25f, bz, 0.15f, 0.5f, 0.57f, p.metal)
            mesh.box(x, 0.53f, bz, 2.25f, 0.14f, 0.66f, 0xFFB68259)
            mesh.box(x, 0.9f, bz + sz * 0.32f, 2.25f, 0.43f, 0.09f, 0xFFBD9064)
        }
        fun lamp(x: Float, z: Float) {
            mesh.begin(x, 2f, z)
            mesh.box(x, 0.26f, z, 0.34f, 0.52f, 0.34f, p.metal)
            mesh.box(x, 4.82f, z, 0.64f, 0.14f, 0.64f, p.metal)
            mesh.pole(x, z, 0f, 4.5f, 0.09f, p.metal)
            lamps += floatArrayOf(x, 4.65f, z)
        }
        fun zebra(cx: Float, cz: Float, alongX: Boolean) {
            for (k in -3..3) {
                val o = k * 1.15f
                flats += if (alongX) Flat(rect(cx + o - 0.35f, cz - 1.2f, cx + o + 0.35f, cz + 1.2f), p.paint, 0.02f)
                else Flat(rect(cx - 1.2f, cz + o - 0.35f, cx + 1.2f, cz + o + 0.35f), p.paint, 0.02f)
            }
        }
        when (stage.layout) {
            Layout.CROSS -> {
                val rw = HALF
                val north = if (stage.tee) -rw else -far
                flats += Flat(rect(-far, -rw - walkW, far, rw + walkW), p.walk)
                flats += Flat(rect(-rw - walkW, if (stage.tee) -rw - walkW else -far, rw + walkW, far), p.walk)
                for ((sx, sz) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
                    flats += Flat(rect(min(sx * (rw + walkW + 0.6f), sx * 40f), min(sz * (rw + walkW + 0.6f), sz * 40f), max(sx * (rw + walkW + 0.6f), sx * 40f), max(sz * (rw + walkW + 0.6f), sz * 40f)), p.grass)
                }
                if (stage.tee) flats += Flat(rect(-40f, -40f, 40f, -rw - walkW), p.grass)
                flats += Flat(rect(-far, -rw - 0.25f, far, rw + 0.25f), p.curb)
                flats += Flat(rect(-rw - 0.25f, if (stage.tee) -rw - 0.25f else -far, rw + 0.25f, far), p.curb)
                flats += Flat(rect(-far, -rw, far, rw), p.road)
                flats += Flat(rect(-rw, north, rw, far), p.road)
                // Round the four pavement corners with a continuous raised kerb.
                for (sx in listOf(-1f, 1f)) for (sz in listOf(-1f, 1f)) {
                    if (stage.tee && sz < 0f) continue
                    val center = rw + 2.1f
                    for (radius in listOf(1.85f, 2.10f)) {
                        val arc = List(10) { k ->
                            val a = (PI * k / 18).toFloat()
                            floatArrayOf(sx * (center - radius * cos(a)), sz * (center - radius * sin(a)))
                        }
                        flats += Flat(arc + listOf(floatArrayOf(sx * (center - radius), sz * (center - radius))),
                            if (radius < 2f) p.curb else p.road)
                    }
                }
                for (s in floatArrayOf(-1f, 1f)) {
                    for (i in 0 until 16) {
                        val d = rw + 4.5f + i * 4.2f
                        if (!(stage.tee && s < 0f)) flats += Flat(rect(-0.1f, s * d - 1.1f, 0.1f, s * d + 1.1f), p.paint, 0.02f)
                        flats += Flat(rect(s * d - 1.1f, -0.1f, s * d + 1.1f, 0.1f), p.paint, 0.02f)
                    }
                }
                val zd = rw + 1.7f
                if ("n" in stage.crossArms && !stage.tee) zebra(0f, -zd, true)
                if ("s" in stage.crossArms) zebra(0f, zd, true)
                if ("e" in stage.crossArms) zebra(zd, 0f, false)
                if ("w" in stage.crossArms) zebra(-zd, 0f, false)
                // Stop lines on the right half of every approach.
                val sl = rw + 3.4f
                flats += Flat(rect(0f, sl - 0.18f, rw, sl + 0.18f), p.paint, 0.02f)
                if (!stage.tee) flats += Flat(rect(-rw, -sl - 0.18f, 0f, -sl + 0.18f), p.paint, 0.02f)
                flats += Flat(rect(-sl - 0.18f, 0f, -sl + 0.18f, rw), p.paint, 0.02f)
                flats += Flat(rect(sl - 0.18f, -rw, sl + 0.18f, 0f), p.paint, 0.02f)
                if (stage.tramEastWest) {
                    for (z in floatArrayOf(-0.72f, 0.72f)) flats += Flat(rect(-far, z - 0.09f, far, z + 0.09f), p.rail, 0.03f)
                }
                for (sx in listOf(-1f, 1f)) for (sz in listOf(-1f, 1f)) {
                    garden(sx * 9.3f, sz * 9.3f, sx, sz)
                    for (k in 0..6) {
                        val d = 8f + k * 2.5f
                        flats += Flat(rect(sx * 4.3f, sz * d, sx * 7.12f, sz * (d + 0.055f)), p.curb)
                        flats += Flat(rect(sx * d, sz * 4.3f, sx * (d + 0.055f), sz * 7.12f), p.curb)
                    }
                }
                if (stage.tee) house(0f, -20f, 13f, 9f, 3, 1)
                house(-19f, -18f, 12f, 9f, 4, 0); house(-19f, -32f, 10f, 8f, 3, 1)
                house(19f, -18f, 10f, 10f, 5, 2); house(33f, -19f, 9f, 8f, 3, 3)
                house(-19f, 19f, 11f, 9f, 3, 4); house(-33f, 19f, 9f, 8f, 4, 5)
                for ((x, z, s) in listOf(Triple(13f, 13f, 1.1f), Triple(17f, 16f, 0.9f), Triple(14f, 20f, 1.2f), Triple(21f, 22f, 1f), Triple(25f, 14f, 0.8f), Triple(-8.8f, -26f, 0.9f), Triple(8.8f, -27f, 0.9f), Triple(-26f, 8.8f, 0.9f), Triple(27f, -8.8f, 0.9f), Triple(-8.8f, 28f, 1f), Triple(8.8f, 30f, 0.9f), Triple(31f, 8.8f, 0.8f), Triple(-34f, -8.8f, 0.9f))) tree(x, z, s)
                for ((x, z) in listOf(6.3f to 6.3f, -6.3f to -6.3f, 6.3f to -6.3f, -6.3f to 6.3f)) lamp(x, z)
            }
            Layout.ROUNDABOUT -> {
                val ro = 14f; val ri = 7f
                for (a in listOf(true, false)) {
                    flats += if (a) Flat(rect(-far, -HALF - walkW, far, HALF + walkW), p.walk) else Flat(rect(-HALF - walkW, -far, HALF + walkW, far), p.walk)
                }
                flats += Flat(disc(0f, 0f, ro + walkW), p.walk)
                for ((sx, sz) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
                    flats += Flat(rect(min(sx * 19f, sx * 44f), min(sz * 19f, sz * 44f), max(sx * 19f, sx * 44f), max(sz * 19f, sz * 44f)), p.grass)
                }
                flats += Flat(disc(0f, 0f, ro + 0.25f), p.curb)
                flats += Flat(rect(-far, -HALF - 0.25f, far, HALF + 0.25f), p.curb)
                flats += Flat(rect(-HALF - 0.25f, -far, HALF + 0.25f, far), p.curb)
                flats += Flat(disc(0f, 0f, ro), p.road)
                flats += Flat(rect(-far, -HALF, far, HALF), p.road)
                flats += Flat(rect(-HALF, -far, HALF, far), p.road)
                flats += Flat(disc(0f, 0f, ri + 0.3f), p.curb, 0.01f)
                flats += Flat(disc(0f, 0f, ri), p.grass, 0.02f)
                for (s in floatArrayOf(-1f, 1f)) for (i in 0 until 14) {
                    val d = ro + 3f + i * 4.2f
                    flats += Flat(rect(-0.1f, s * d - 1.1f, 0.1f, s * d + 1.1f), p.paint, 0.02f)
                    flats += Flat(rect(s * d - 1.1f, -0.1f, s * d + 1.1f, 0.1f), p.paint, 0.02f)
                }
                // Give-way lines (dashed) at each entry, on the right half.
                for (k in 0 until 4) {
                    val y = ro + 0.6f
                    for (j in 0 until 4) {
                        val a = 0.2f + j * 1f
                        flats += when (k) {
                            0 -> Flat(rect(a, y - 0.15f, a + 0.6f, y + 0.15f), p.paint, 0.02f)
                            1 -> Flat(rect(-a - 0.6f, -y - 0.15f, -a, -y + 0.15f), p.paint, 0.02f)
                            2 -> Flat(rect(y - 0.15f, -a - 0.6f, y + 0.15f, -a), p.paint, 0.02f)
                            else -> Flat(rect(-y - 0.15f, a, -y + 0.15f, a + 0.6f), p.paint, 0.02f)
                        }
                    }
                }
                flats += Flat(disc(0f, 0f, 5.8f), p.walk, 0.03f)
                flats += Flat(disc(0f, 0f, 5.25f), p.grass, 0.04f)
                for (k in 0 until 12) {
                    val a = (PI * k / 6).toFloat()
                    val x = 4.6f * cos(a); val z = 4.6f * sin(a)
                    mesh.begin(x, 0.4f, z)
                    mesh.crown(x, 0.44f, z, 0.65f, p.tree[k % 3])
                }
                tree(0f, 0f, 1.3f); tree(-3f, 2.5f, 0.8f); tree(3f, -2f, 0.9f)
                house(-27f, -27f, 12f, 9f, 4, 0); house(27f, -27f, 10f, 10f, 5, 2)
                house(-27f, 27f, 11f, 9f, 3, 4); house(29f, 27f, 9f, 9f, 3, 3)
                for ((x, z) in listOf(20f to 20f, -20f to -21f, 21f to -19f, -21f to 20f, 10f to 30f, -10f to -32f)) tree(x, z, 1f)
                for ((x, z) in listOf(12.5f to 12.5f, -12.5f to -12.5f, 12.5f to -12.5f, -12.5f to 12.5f)) lamp(x, z)
            }
            Layout.ROAD -> {
                val rw = if (stage.wide) 12f else HALF
                val lane = if (stage.wide) 4f else 4f
                flats += Flat(rect(-rw - walkW, -far, rw + walkW, far), p.walk)
                flats += Flat(rect(-40f, -far, -rw - walkW - 0.6f, far), p.grass)
                flats += Flat(rect(rw + walkW + 0.6f, -far, 40f, far), p.grass)
                flats += Flat(rect(-rw - 0.25f, -far, rw + 0.25f, far), p.curb)
                flats += Flat(rect(-rw, -far, rw, far), p.road)
                if (stage.wide) {
                    flats += Flat(rect(-0.25f, -far, -0.05f, far), p.paint, 0.02f)
                    flats += Flat(rect(0.05f, -far, 0.25f, far), p.paint, 0.02f)
                    for (lx in floatArrayOf(-8f, -4f, 4f, 8f)) {
                        var z = -far
                        while (z < far) { flats += Flat(rect(lx - 0.08f, z, lx + 0.08f, z + 3f), p.paint, 0.02f); z += 9f }
                    }
                } else if (stage.solidCentre) {
                    flats += Flat(rect(-0.1f, -far, 0.1f, far), p.paint, 0.02f)
                } else {
                    var z = -far
                    while (z < far) { flats += Flat(rect(-0.1f, z, 0.1f, z + 3f), p.paint, 0.02f); z += 7f }
                }
                stage.roadCrossingZ?.let { cz ->
                    val n = ((rw - 0.6f) / 1.15f).toInt()
                    for (k in -n..n) flats += Flat(rect(k * 1.15f - 0.35f, cz - 1.5f, k * 1.15f + 0.35f, cz + 1.5f), p.paint, 0.03f)
                }
                stage.rail?.let { r ->
                    val ballast = Ink.shade(p.walk, if (dark) 0.85f else 0.9f)
                    flats += Flat(rect(-far, r.z - 1.9f, -rw, r.z + 1.9f), ballast, 0.01f)
                    flats += Flat(rect(rw, r.z - 1.9f, far, r.z + 1.9f), ballast, 0.01f)
                    flats += Flat(rect(-rw, r.z - 1.5f, rw, r.z + 1.5f), Ink.shade(p.road, 0.88f), 0.015f)
                    var x = -far
                    while (x < far) {
                        if (abs(x) > rw + 0.4f) flats += Flat(rect(x, r.z - 1.25f, x + 0.3f, r.z + 1.25f), p.trunk, 0.02f)
                        x += 1.1f
                    }
                    for (dz in floatArrayOf(-0.72f, 0.72f)) flats += Flat(rect(-far, r.z + dz - 0.09f, far, r.z + dz + 0.09f), p.rail, 0.03f)
                    flats += Flat(rect(0f, r.z + 6.2f - 0.18f, rw, r.z + 6.2f + 0.18f), p.paint, 0.03f)
                    flats += Flat(rect(-rw, r.z - 6.2f - 0.18f, 0f, r.z - 6.2f + 0.18f), p.paint, 0.03f)
                    for ((sx, sz) in listOf(1f to 1f, -1f to -1f)) {
                        val px = sx * (rw + 1.3f); val pz = r.z + sz * 3.4f
                        mesh.begin(px, 1.5f, pz)
                        mesh.pole(px, pz, 0f, 2.9f, 0.09f, p.metal)
                        if (r.barrier) {
                            val bx = sx * (rw + 1.3f); val bz = r.z + sz * 4.6f
                            mesh.begin(bx, 3f, bz)
                            mesh.box(bx, 0.5f, bz, 0.6f, 1f, 0.6f, p.metal)
                            for (k in 0 until 6) mesh.box(bx, 1.3f + k * 0.8f, bz, 0.16f, 0.8f, 0.16f, if (k % 2 == 0) 0xFFE4474F else 0xFFF7F7F2)
                        }
                    }
                }
                stage.narrow?.let { nz ->
                    val za = min(nz[0], nz[1]); val zb = max(nz[0], nz[1])
                    flats += Flat(rect(-rw, za, -1.9f, zb), p.walk, 0.02f)
                    flats += Flat(rect(1.9f, za, rw, zb), p.walk, 0.02f)
                    flats += Flat(rect(-1.9f, za, 1.9f, zb), p.road, 0.025f)
                    var z = za
                    var k = 0
                    while (z <= zb) {
                        for (sx in floatArrayOf(-1f, 1f)) {
                            mesh.begin(sx * 2.2f, 0.4f, z)
                            mesh.box(sx * 2.2f, 0.4f, z, 0.5f, 0.8f, 1.8f, if (k % 2 == 0) 0xFFE4474F else 0xFFF7F7F2)
                        }
                        z += 2f; k++
                    }
                }
                stage.busBayZ?.let { bz ->
                    flats += Flat(rect(rw + 2.8f, bz - 9f, rw + walkW + 3.2f, bz + 9f), p.walk, 0.01f)
                    flats += Flat(listOf(floatArrayOf(rw, bz - 11f), floatArrayOf(rw + 3f, bz - 6.5f), floatArrayOf(rw + 3f, bz + 6.5f), floatArrayOf(rw, bz + 11f)), p.road, 0.015f)
                    val sx = rw + walkW + 1.6f
                    mesh.begin(sx, 1.3f, bz)
                    mesh.box(sx + 0.6f, 1.3f, bz, 0.12f, 2.6f, 5f, p.metal)
                    mesh.box(sx, 2.66f, bz, 1.6f, 0.12f, 5.4f, p.roofs[2])
                    mesh.box(sx, 1.3f, bz - 2.4f, 1.2f, 2.4f, 0.08f, GLASS)
                    mesh.box(sx, 1.3f, bz + 2.4f, 1.2f, 2.4f, 0.08f, GLASS)
                }
                stage.yardZ?.let { yz ->
                    flats += Flat(rect(rw, yz - 3.5f, rw + walkW + 0.6f, yz + 3.5f), p.walk, 0.01f)
                    flats += Flat(rect(rw + walkW + 0.6f, yz - 3.5f, 32f, yz + 3.5f), Ink.shade(p.walk, 0.95f), 0.01f)
                    // A low fence around the yard and a parked car.
                    mesh.begin(23f, 0.5f, yz - 8f)
                    mesh.box(23f, 0.5f, yz - 8f, 18f, 1f, 0.2f, p.metal)
                    mesh.begin(23f, 0.5f, yz + 8f)
                    mesh.box(23f, 0.5f, yz + 8f, 18f, 1f, 0.2f, p.metal)
                }
                stage.westYardZ?.let { yz ->
                    flats += Flat(rect(-rw - walkW - 0.6f, yz - 3.5f, -rw, yz + 3.5f), p.walk, 0.01f)
                    flats += Flat(rect(-32f, yz - 3.5f, -rw - walkW - 0.6f, yz + 3.5f), Ink.shade(p.walk, 0.95f), 0.01f)
                }
                var i = 0
                var z = -80f
                while (z < 80f) {
                    val railNear = { zz: Float -> stage.rail?.let { abs(zz - it.z) < 11f } ?: false }
                    val skipYard = (stage.yardZ?.let { abs(z - it) < 14f } ?: false) || railNear(z) || (stage.busBayZ?.let { abs(z - it) < 14f } ?: false)
                    // Nothing tall on the east side between the camera and the road.
                    val front = z > stage.focusZ - 4f
                    if (!skipYard && !front) garden(rw + walkW + 2.5f, z, 1f, -1f)
                    if (!skipYard && !front) house(rw + walkW + 12f, z, 9f, 11f, 3 + i % 3, i, 90f)
                    val skipWest = (stage.westYardZ?.let { abs(z + 9f - it) < 14f } ?: false) || railNear(z + 9f)
                    if (!skipWest) garden(-rw - walkW - 2.5f, z + 9f, -1f, 1f)
                    if (!skipWest) house(-rw - walkW - 12f, z + 9f, 9f, 11f, 3 + (i + 1) % 3, i + 3, 90f)
                    if (z + 7f < stage.focusZ + 2f && !railNear(z + 7f)) tree(rw + walkW + 3.5f, z + 7f, 0.9f)
                    if (!railNear(z + 2f)) tree(-rw - walkW - 3.5f, z + 2f, 1f)
                    if (!railNear(z + 3f) && stage.busBayZ?.let { abs(z + 3f - it) < 12f } != true) lamp(rw + 0.9f + 1f, z + 3f)
                    i++; z += 22f
                }
            }
        }
        stage.tramRoute?.let { r ->
            val pts = r.samples(0f, r.length, 0.8f)
            val tmp = FloatArray(4)
            for (off in floatArrayOf(-0.72f, 0.72f)) {
                var prev: FloatArray? = null
                var s0 = 0f
                for (pt in pts) {
                    r.at(s0, tmp)
                    val cur = floatArrayOf(pt[0] - tmp[3] * off, pt[1] + tmp[2] * off)
                    prev?.let { a ->
                        val dx = cur[0] - a[0]; val dz = cur[1] - a[1]
                        val l = hypot(dx, dz).coerceAtLeast(1e-3f)
                        val nx = -dz / l * 0.09f; val nzz = dx / l * 0.09f
                        flats += Flat(listOf(floatArrayOf(a[0] + nx, a[1] + nzz), floatArrayOf(cur[0] + nx, cur[1] + nzz), floatArrayOf(cur[0] - nx, cur[1] - nzz), floatArrayOf(a[0] - nx, a[1] - nzz)), p.rail, 0.03f)
                    }
                    prev = cur
                    s0 += 0.8f
                }
            }
        }
        // Sign poles and traffic light posts are part of the mesh; their faces are billboards.
        signs.forEach { s -> mesh.begin(s.x, 1f, s.z); mesh.pole(s.x, s.z, 0f, SIGN_FOOT + 0.2f, 0.09f, p.metal) }
        stage.lights.forEach { l -> mesh.begin(l.x, 1f, l.z); mesh.pole(l.x, l.z, 0f, 3.4f, 0.1f, p.metal) }
        Built(flats, mesh, lamps, signs, stage.lights)
    }

    // ---------------------------------------------------------------- drawing

    /** Sorted far to near by [group] depth, then [layer], then the face's own [depth]. */
    private class Item(val group: Float, val layer: Int, val depth: Float, val draw: () -> Unit)

    /**
     * Draws [stage] with [play] at time [t] (seconds) from [cam].
     * [paths]: draw the dashed routes; [blinkPhase]: 0..1 clock for indicators and beacons.
     */
    fun draw(
        c: ArtCanvas,
        stage: Stage,
        play: Play,
        t: Float,
        cam: Camera,
        dark: Boolean,
        paths: Boolean,
        blinkPhase: Float,
        labels: Boolean = true,
        /** Small numbered badges instead of name pills; the names go to a legend under the scene. */
        pins: Boolean = false,
    ) {
        val p = Palette(dark)
        val b = build(stage, dark)
        val pr = Proj().apply { set(cam, c.width, c.height) }
        c.rect(0f, 0f, c.width, c.height, fill(p.sky))
        val xs = FloatArray(64); val ys = FloatArray(64)

        // Ground layers in order.
        val clipped = ArrayList<FloatArray>(64)
        for (f in b.flats) {
            clipGround(f.pts, f.y, pr, clipped)
            if (clipped.size < 3) continue
            var n = 0
            for (pt in clipped) { if (n < 64 && pr.project(pt[0], pt[1], pt[2], xs, ys, n)) n++ }
            if (n >= 3) c.polygon(xs, ys, n, fill(f.color))
        }

        // Pools of light follow lamp positions, beneath vehicles and signs.
        if (dark) for (lamp in b.lamps) {
            val depth = pr.depth(lamp[0], 0f, lamp[2])
            if (depth < NEAR || !pr.project(lamp[0], 0f, lamp[2], xs, ys, 0)) continue
            val radius = pr.size(5.3f, depth)
            for (k in 5 downTo 1) c.circle(xs[0], ys[0], radius * k / 5f, fill(0xFFFFAE42, 0.115f))
        }
        // Vehicle shadows on the road.
        val states = vehicleStates(play, t)
        play.actors.forEachIndexed { i, a ->
            if (t < a.appearAt) return@forEachIndexed
            val st = states[i]
            val mdl = model(a.kind, a.color)
            val hl = mdl.length / 2 + 0.2f; val hw = if (a.kind.small) 0.35f else if (a.kind == Kind.CAR || a.kind == Kind.BROKEN) 1.05f else if (a.kind == Kind.TRAIN) 1.6f else 1.35f
            val fx = st[2]; val fz = st[3]; val sx = -fz; val sz = fx
            val corners = listOf(
                floatArrayOf(st[0] + fx * hl + sx * hw + 0.4f, 0.04f, st[1] + fz * hl + sz * hw + 0.3f),
                floatArrayOf(st[0] - fx * hl + sx * hw + 0.4f, 0.04f, st[1] - fz * hl + sz * hw + 0.3f),
                floatArrayOf(st[0] - fx * hl - sx * hw + 0.4f, 0.04f, st[1] - fz * hl - sz * hw + 0.3f),
                floatArrayOf(st[0] + fx * hl - sx * hw + 0.4f, 0.04f, st[1] + fz * hl - sz * hw + 0.3f),
            )
            var n = 0
            for (pt in corners) if (pr.project(pt[0], pt[1], pt[2], xs, ys, n)) n++
            if (n == 4) c.polygon(xs, ys, 4, fill(0xFF000000, if (dark) 0.42f else 0.24f))
        }

        // Dashed routes.
        if (paths) {
            play.actors.forEach { a -> drawRoute(c, pr, a, t, dark) }
        }

        // Solid faces and billboards, far to near.
        val items = ArrayList<Item>(1200)
        val light = floatArrayOf(-0.45f, 0.8f, 0.4f).also { normalize(it) }
        fun addFace(f: Face, wx: FloatArray, wy: FloatArray, wz: FloatArray, nx: Float, ny: Float, nz: Float, color: Long, glow: Boolean, groupDepth: Float) {
            var cx = 0f; var cy = 0f; var cz = 0f
            for (k in wx.indices) { cx += wx[k]; cy += wy[k]; cz += wz[k] }
            cx /= wx.size; cy /= wy.size; cz /= wz.size
            if ((pr.ex - cx) * nx + (pr.ey - cy) * ny + (pr.ez - cz) * nz <= 0f) return
            val depth = pr.depth(cx, cy, cz)
            if (depth < NEAR) return
            val lit = p.ambient + p.sun * max(0f, nx * light[0] + ny * light[1] + nz * light[2]) + 0.06f * ny
            val col = if (glow) color else Ink.shade(color, lit.coerceAtMost(1.15f))
            items += Item(groupDepth, f.layer, depth) {
                var n = 0
                for (k in wx.indices) if (pr.project(wx[k], wy[k], wz[k], xs, ys, n)) n++
                if (n >= 3) c.polygon(xs, ys, n, fill(col))
            }
        }
        val groupDepths = FloatArray(b.mesh.centers.size) { val g = b.mesh.centers[it]; pr.depth(g[0], g[1], g[2]) }
        for (f in b.mesh.faces) addFace(f, f.xs, f.ys, f.zs, f.nx, f.ny, f.nz, f.color, f.glow, groupDepths[f.group])
        play.actors.forEachIndexed { i, a ->
            if (t < a.appearAt) return@forEachIndexed
            val st = states[i]
            val mdl = model(a.kind, a.color)
            val fx = st[2]; val fz = st[3]
            val gd = pr.depth(st[0], mdl.height / 2, st[1])
            // local x → (fx, fz); local z → (-fz, fx)
            for (f in mdl.faces) {
                val n = f.xs.size
                val wx = FloatArray(n) { st[0] + f.xs[it] * fx - f.zs[it] * fz }
                val wy = f.ys
                val wz = FloatArray(n) { st[1] + f.xs[it] * fz + f.zs[it] * fx }
                addFace(f, wx, wy, wz, f.nx * fx - f.nz * fz, f.ny, f.nx * fz + f.nz * fx, f.color, f.glow, gd)
            }
            // Indicators and beacons.
            val on = (blinkPhase * 4f).toInt() % 2 == 0
            val half = mdl.length / 2
            fun dot(lx: Float, ly: Float, lz: Float, color: Long, r: Float) {
                val wx = st[0] + lx * fx - lz * fz; val wz = st[1] + lx * fz + lz * fx
                val d = pr.depth(wx, ly, wz)
                if (d < NEAR) return
                items += Item(gd, 2, d) {
                    if (pr.project(wx, ly, wz, xs, ys, 0)) {
                        val rr = pr.size(r, d)
                        c.circle(xs[0], ys[0], rr * 2.2f, fill(color, 0.28f))
                        c.circle(xs[0], ys[0], rr, fill(color))
                    }
                }
            }
            if (a.blink != Blink.NONE && on) {
                val sides = when (a.blink) { Blink.LEFT -> floatArrayOf(-1f); Blink.RIGHT -> floatArrayOf(1f); else -> floatArrayOf(-1f, 1f) }
                val w = if (a.kind == Kind.CAR || a.kind == Kind.BROKEN) 0.86f else 1.22f
                for (s in sides) {
                    dot(half + 0.02f, 0.78f, s * w, 0xFFFFA62B, 0.16f)
                    dot(-half - 0.02f, 0.78f, s * w, 0xFFFFA62B, 0.16f)
                }
            }
            if (a.beacon) {
                val h = mdl.height + 0.12f
                dot(0.9f, h, -0.5f, if (on) 0xFF3B82F6 else 0xFFB9D3FF, 0.2f)
                dot(0.9f, h, 0.5f, if (!on) 0xFF3B82F6 else 0xFFB9D3FF, 0.2f)
            }
        }
        // Lamps glow a little at night.
        for (l in b.lamps) {
            val d = pr.depth(l[0], l[1], l[2])
            if (d < NEAR) continue
            items += Item(d, 2, d) {
                if (pr.project(l[0], l[1], l[2], xs, ys, 0)) {
                    val r = pr.size(0.32f, d)
                    if (dark) for (k in 6 downTo 2) c.circle(xs[0], ys[0], r * k, fill(p.lamp, 0.055f))
                    c.circle(xs[0], ys[0], r, fill(p.lamp))
                }
            }
        }
        // Signs and traffic lights as billboards that turn with the view.
        for (s in b.signs) {
            val d = pr.depth(s.x, SIGN_FOOT, s.z)
            if (d < NEAR) continue
            val facing = signFacing(s, cam, pr)
            // A sign to be read goes over trees, houses and lamp posts.
            items += Item(if (facing < READABLE) d - 0.3f else 0f, 2, d) {
                for ((code, r) in signRects(s, cam, pr, c.width, xs, ys)) {
                    val size = r[2] - r[0]
                    drawSign(c, code, (r[0] + r[2]) / 2, (r[1] + r[3]) / 2, size, if (facing < READABLE) facing else 1f, p)
                }
            }
        }
        for (tl in b.lights) {
            val y = 3.55f
            val d = pr.depth(tl.x, y, tl.z)
            if (d < NEAR) continue
            val faceX = -sin(tl.facing * PI / 180).toFloat(); val faceZ = cos(tl.facing * PI / 180).toFloat()
            val toCamX = pr.ex - tl.x; val toCamZ = pr.ez - tl.z
            val facing = (faceX * toCamX + faceZ * toCamZ) / hypot(toCamX, toCamZ).coerceAtLeast(0.01f)
            items += Item(d - 0.3f, 2, d) {
                if (pr.project(tl.x, y, tl.z, xs, ys, 0)) {
                    val s = pr.size(0.62f, d)
                    val w = s * max(0.35f, abs(facing))
                    c.rect(xs[0] - w, ys[0] - s * 2.6f, xs[0] + w, ys[0] + s * 0.6f, fill(0xFF2F3640), radius = s * 0.4f)
                    if (tl.arrowRight) {
                        // The extra section sits to the right of the green lamp, as seen by the driver.
                        val side = if (facing >= 0f) 1f else -1f
                        val ax = xs[0] + side * w * 1.9f
                        c.rect(ax - w * 0.85f, ys[0] - s * 0.45f, ax + w * 0.85f, ys[0] + s * 0.55f, fill(0xFF2F3640), radius = s * 0.3f)
                        if (facing > 0.05f && tl.arrowOn) {
                            val ay = ys[0] + s * 0.05f
                            c.circle(ax, ay, s * 0.9f, fill(0xFF34C46A, 0.22f))
                            c.polygon(
                                floatArrayOf(ax - w * 0.5f, ax + w * 0.1f, ax + w * 0.1f, ax + w * 0.6f, ax + w * 0.1f, ax + w * 0.1f, ax - w * 0.5f),
                                floatArrayOf(ay - s * 0.09f, ay - s * 0.09f, ay - s * 0.3f, ay, ay + s * 0.3f, ay + s * 0.09f, ay + s * 0.09f),
                                7, fill(0xFF34C46A),
                            )
                        }
                    }
                    if (facing > 0.05f) {
                        val colors = longArrayOf(0xFFEF4444, 0xFFF5B83D, 0xFF34C46A)
                        val now = tl.lightAt(t)
                        val lamp = when (now) {
                            Light.FLASH_YELLOW -> if ((blinkPhase * 2f).toInt() % 2 == 0) 1 else -1
                            else -> now.ordinal
                        }
                        for (k in 0..2) {
                            val lit = lamp == k
                            val cy = ys[0] - s * 2.0f + k * s * 1.0f
                            if (lit) c.circle(xs[0], cy, s * 1.1f, fill(colors[k], 0.25f))
                            c.oval(xs[0] - w * 0.62f, cy - s * 0.4f, xs[0] + w * 0.62f, cy + s * 0.4f, fill(if (lit) colors[k] else 0xFF4B535E))
                        }
                    }
                }
            }
        }
        // Railway crossing lights: two red lamps that flash in turn.
        stage.rail?.let { r ->
            val rw = if (stage.wide) 12f else HALF
            for ((sx, sz, fc) in listOf(Triple(1f, 1f, 0f), Triple(-1f, -1f, 180f))) {
                val px = sx * (rw + 1.3f); val pz = r.z + sz * 3.4f; val y = 2.75f
                val d = pr.depth(px, y, pz)
                if (d < NEAR) continue
                val faceX = -sin(fc * PI / 180).toFloat(); val faceZ = cos(fc * PI / 180).toFloat()
                val toCamX = pr.ex - px; val toCamZ = pr.ez - pz
                val facing = (faceX * toCamX + faceZ * toCamZ) / hypot(toCamX, toCamZ).coerceAtLeast(0.01f)
                items += Item(d - 0.3f, 2, d) {
                    if (pr.project(px, y, pz, xs, ys, 0)) {
                        val s = pr.size(0.5f, d)
                        val w = s * 1.9f * max(0.3f, abs(facing))
                        if (r.lights) c.rect(xs[0] - w, ys[0] - s * 0.8f, xs[0] + w, ys[0] + s * 0.8f, fill(0xFF2F3640), radius = s * 0.8f)
                        if (facing > 0.05f && r.lights) {
                            val on = r.flashing(t)
                            val phase = (blinkPhase * 2f).toInt() % 2
                            for (k in 0..1) {
                                val lit = on && phase == k
                                val lx = xs[0] + (k * 2 - 1) * w * 0.5f
                                if (lit) c.circle(lx, ys[0], s * 1.4f, fill(0xFFEF4444, 0.28f))
                                c.oval(lx - w * 0.32f, ys[0] - s * 0.55f, lx + w * 0.32f, ys[0] + s * 0.55f, fill(if (lit) 0xFFEF4444 else 0xFF4B535E))
                            }
                        }
                        // The crossbuck above the lights.
                        if (pr.project(px, y + 1.1f, pz, xs, ys, 1)) drawSign(c, "1.29", xs[1], ys[1], s * 3.2f, facing, p)
                    }
                }
            }
        }
        items.sortWith(compareByDescending<Item> { it.group }.thenBy { it.layer }.thenByDescending { it.depth })
        items.forEach { it.draw() }

        // Crash burst.
        play.crash?.let { cr ->
            if (t >= cr.t) {
                val k = ((t - cr.t) / 0.6f).coerceIn(0f, 1f)
                if (pr.project(cr.x, 1.1f, cr.z, xs, ys, 0)) {
                    val r = pr.size(1.6f + 1.6f * k, pr.depth(cr.x, 1.1f, cr.z))
                    val cx = xs[0]; val cy = ys[0]
                    val n = 10
                    val bx = FloatArray(n * 2); val by = FloatArray(n * 2)
                    for (i in 0 until n * 2) {
                        val a = (PI * i / n).toFloat() - 0.3f
                        val rr = if (i % 2 == 0) r else r * 0.5f
                        bx[i] = cx + rr * cos(a); by[i] = cy + rr * sin(a) * 0.8f
                    }
                    c.polygon(bx, by, n * 2, fill(0xFFFFC94A, 0.95f))
                    for (i in 0 until n * 2) { bx[i] = cx + (bx[i] - cx) * 0.55f; by[i] = cy + (by[i] - cy) * 0.55f }
                    c.polygon(bx, by, n * 2, fill(0xFFFFF4CC))
                }
            }
        }

        // Labels next to the vehicles: each pill takes the free spot nearest to its own vehicle, clear of
        // every vehicle in the picture and of the labels already placed. A pill moved away gets a leader line.
        if (pins) {
            for (l in layoutPins(pr, play, t, states, signBoxes(b.signs, cam, pr, c.width), c.width, c.height, xs, ys)) {
                val a = play.actors[l.actor]
                pin(c, pinNumber(play, l.actor), l.rect, a.color, a.id == "me")
            }
        } else if (labels) {
            val size = labelSize(c)
            for (l in layoutLabels(pr, play, t, states, c.width, c.height, xs, ys)) {
                val a = play.actors[l.actor]
                label(c, a.label, l.rect, l.box, a.color, a.id == "me", p)
            }
        }
    }

    /** A placed label: the pill [rect] for actor number [actor], whose vehicle covers [box] on screen. */
    internal class PlacedLabel(val actor: Int, val rect: FloatArray, val box: FloatArray)

    /** Vehicle boxes on screen and the labels placed for them, as [draw] would show them (for tests). */
    internal fun labelLayout(play: Play, t: Float, cam: Camera, width: Float, height: Float): Pair<List<FloatArray>, List<PlacedLabel>> {
        val pr = Proj().apply { set(cam, width, height) }
        val xs = FloatArray(4); val ys = FloatArray(4)
        val states = vehicleStates(play, t)
        val boxes = play.actors.indices.mapNotNull { i -> if (t < play.actors[i].appearAt) null else screenBox(pr, states[i], play.actors[i], xs, ys, width, height) }
        return boxes to layoutLabels(pr, play, t, states, width, height, xs, ys)
    }

    private fun vehicleStates(play: Play, t: Float): List<FloatArray> {
        val pos = FloatArray(4)
        return play.actors.map { a -> a.drive.route.at(a.drive.distance(t), pos); floatArrayOf(pos[0], pos[1], pos[2], pos[3]) }
    }

    private fun layoutLabels(pr: Proj, play: Play, t: Float, states: List<FloatArray>, w: Float, h: Float, xs: FloatArray, ys: FloatArray): List<PlacedLabel> {
        val size = w * 0.034f
        val boxes = ArrayList<FloatArray>()
        val owners = ArrayList<Int>()
        play.actors.forEachIndexed { i, a ->
            if (t < a.appearAt) return@forEachIndexed
            screenBox(pr, states[i], a, xs, ys, w, h)?.let { boxes += it; owners += i }
        }
        val order = owners.indices.filter { play.actors[owners[it]].labelled }
            .sortedBy { if (play.actors[owners[it]].id == "me") 0 else 1 }
        val placed = ArrayList<PlacedLabel>()
        for (k in order) {
            val a = play.actors[owners[k]]
            val r = placeLabel(boxes[k], labelWidth(a.label, size), size * 2.1f, boxes, placed.map { it.rect }, w, h)
            placed += PlacedLabel(owners[k], r, boxes[k])
        }
        return placed
    }

    private fun labelSize(c: ArtCanvas) = c.width * 0.034f

    /** Number shown on an actor's badge: its place among the labelled actors, as in [Situations3D.Situation.legend]. */
    fun pinNumber(play: Play, actor: Int): Int = play.actors.take(actor).count { it.labelled } + 1

    private fun pinSize(w: Float) = w * 0.066f

    /** Badges for the labelled vehicles: each on the free spot nearest to its own vehicle. */
    private fun layoutPins(pr: Proj, play: Play, t: Float, states: List<FloatArray>, signs: List<FloatArray>, w: Float, h: Float, xs: FloatArray, ys: FloatArray): List<PlacedLabel> {
        val d = pinSize(w)
        val boxes = ArrayList<FloatArray>()
        val owners = ArrayList<Int>()
        play.actors.forEachIndexed { i, a ->
            if (t < a.appearAt) return@forEachIndexed
            screenBox(pr, states[i], a, xs, ys, w, h)?.let { boxes += it; owners += i }
        }
        val placed = ArrayList<PlacedLabel>()
        for (k in owners.indices.filter { play.actors[owners[it]].labelled }.sortedBy { if (play.actors[owners[it]].id == "me") 0 else 1 }) {
            val b = boxes[k]
            // Badge at the top-right corner of the vehicle first; other spots only when that one is taken.
            val tiny = b[2] - b[0] < d
            val corner = if (tiny) floatArrayOf(b[2] + d * 0.2f, b[1] - d * 0.3f) else floatArrayOf(b[2] - d * 0.35f, b[1] - d * 0.65f)
            val l = corner[0].coerceIn(2f, w - d - 2f); val tp = corner[1].coerceIn(2f, h - d - 2f)
            val r0 = floatArrayOf(l, tp, l + d, tp + d)
            val busy = placed.any { overlap(r0, it.rect) > 0f } || boxes.indices.any { it != k && overlap(r0, boxes[it]) > d * d * 0.25f } || signs.any { overlap(r0, it) > 0f }
            val r = if (busy) placeLabel(b, d, d, boxes + signs, placed.map { it.rect }, w, h) else r0
            placed += PlacedLabel(owners[k], r, b)
        }
        return placed
    }

    /** The circle on screen (x, y, radius) around actor number [actor]; null when it is out of the picture. */
    fun actorSpot(play: Play, actor: Int, t: Float, cam: Camera, width: Float, height: Float): FloatArray? {
        val pr = Proj().apply { set(cam, width, height) }
        val b = screenBox(pr, vehicleStates(play, t)[actor], play.actors[actor], FloatArray(1), FloatArray(1), width, height) ?: return null
        return floatArrayOf((b[0] + b[2]) / 2, (b[1] + b[3]) / 2, max(hypot(b[2] - b[0], b[3] - b[1]) / 2, width * MIN_SPOT))
    }

    /** The same around the head of a traffic light standing at ([x], [z]). */
    fun postSpot(x: Float, z: Float, cam: Camera, width: Float, height: Float): FloatArray? {
        val pr = Proj().apply { set(cam, width, height) }
        val xs = FloatArray(1); val ys = FloatArray(1)
        if (!pr.project(x, POST_HEAD, z, xs, ys, 0)) return null
        val r = max(pr.size(1.5f, pr.depth(x, POST_HEAD, z)), width * MIN_SPOT)
        return floatArrayOf(xs[0], ys[0], r).takeIf { xs[0] in r / 2..width - r / 2 && ys[0] in r / 2..height - r / 2 }
    }

    /** The same around the signs of one post, as large as [draw] shows them. */
    fun signSpot(s: SignPost, cam: Camera, width: Float, height: Float): FloatArray? {
        val pr = Proj().apply { set(cam, width, height) }
        val boxes = signRects(s, cam, pr, width, FloatArray(1), FloatArray(1)).map { it.second }
        if (boxes.isEmpty()) return null
        val l = boxes.minOf { it[0] }; val t = boxes.minOf { it[1] }; val r = boxes.maxOf { it[2] }; val b = boxes.maxOf { it[3] }
        val x = (l + r) / 2; val y = (t + b) / 2
        return floatArrayOf(x, y, max(hypot(r - l, b - t) / 2, width * MIN_SPOT)).takeIf { x in 0f..width && y in 0f..height }
    }

    private const val MIN_SPOT = 0.055f
    private const val POST_HEAD = 3.1f

    /** Pins as [draw] places them (for tests and the screenshot checks). */
    internal fun pinLayout(play: Play, t: Float, cam: Camera, width: Float, height: Float, signs: List<SignPost> = emptyList()): List<PlacedLabel> {
        val pr = Proj().apply { set(cam, width, height) }
        return layoutPins(pr, play, t, vehicleStates(play, t), signBoxes(signs, cam, pr, width), width, height, FloatArray(4), FloatArray(4))
    }

    /** White disc with a coloured ring and the number; the vehicle the question is about is filled red. */
    private fun pin(c: ArtCanvas, n: Int, r: FloatArray, ring: Long, me: Boolean) {
        val cx = (r[0] + r[2]) / 2; val cy = (r[1] + r[3]) / 2; val rad = (r[2] - r[0]) / 2
        val ringColor = if (ring == Colors.AMBULANCE) 0xFFE15B5B else ring
        c.circle(cx + 0.6f, cy + 1.4f, rad, fill(0xFF000000, 0.22f))
        if (me) {
            c.circle(cx, cy, rad, fill(0xFFFFFFFF))
            c.circle(cx, cy, rad * 0.8f, fill(0xFFE2574C))
            c.text("$n", cx, cy, rad * 1.05f, 0xFFFFFFFF)
        } else {
            c.circle(cx, cy, rad, fill(ringColor))
            c.circle(cx, cy, rad * 0.76f, fill(0xFFFFFFFF))
            c.text("$n", cx, cy, rad * 1.05f, 0xFF24211E)
        }
    }

    /** Screen box of a vehicle, or null when it is out of the picture. */
    private fun screenBox(pr: Proj, st: FloatArray, a: Actor, xs: FloatArray, ys: FloatArray, w: Float, h: Float): FloatArray? {
        val mdl = model(a.kind, a.color)
        val hl = mdl.length / 2; val hw = if (a.kind.small) 0.35f else if (a.kind == Kind.CAR || a.kind == Kind.BROKEN) 1.0f else if (a.kind == Kind.TRAIN) 1.5f else 1.25f
        val fx = st[2]; val fz = st[3]; val sx = -fz; val sz = fx
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        for (along in floatArrayOf(-hl, hl)) for (side in floatArrayOf(-hw, hw)) for (y in floatArrayOf(0f, mdl.height)) {
            val x = st[0] + fx * along + sx * side; val z = st[1] + fz * along + sz * side
            if (pr.depth(x, y, z) < NEAR || !pr.project(x, y, z, xs, ys, 0)) return null
            l = min(l, xs[0]); r = max(r, xs[0]); t = min(t, ys[0]); b = max(b, ys[0])
        }
        // Mostly outside the picture: no label.
        val vw = min(r, w) - max(l, 0f); val vh = min(b, h) - max(t, 0f)
        if (vw <= 0f || vh <= 0f || vw * vh < (r - l) * (b - t) * 0.35f) return null
        return floatArrayOf(l, t, r, b)
    }

    private fun overlap(a: FloatArray, b: FloatArray): Float {
        val w = min(a[2], b[2]) - max(a[0], b[0]); val h = min(a[3], b[3]) - max(a[1], b[1])
        return if (w > 0f && h > 0f) w * h else 0f
    }

    /** Tries spots above, below, to the sides and diagonally, nearest first, and keeps the least covered one. */
    private fun placeLabel(box: FloatArray, w: Float, h: Float, boxes: List<FloatArray>, placed: List<FloatArray>, cw: Float, ch: Float): FloatArray {
        val gap = h * 0.15f; val margin = cw * 0.015f
        val cx = (box[0] + box[2]) / 2; val cy = (box[1] + box[3]) / 2
        var best = floatArrayOf(0f, 0f, 0f, 0f); var bestScore = Float.MAX_VALUE
        var n = 0
        for (k in 0..3) {
            val d = gap + k * (h + gap)
            val spots = arrayOf(
                floatArrayOf(cx - w / 2, box[1] - d - h), floatArrayOf(cx - w / 2, box[3] + d),
                floatArrayOf(box[2] + d, cy - h / 2), floatArrayOf(box[0] - d - w, cy - h / 2),
                floatArrayOf(box[2] + d - w * 0.3f, box[1] - d - h), floatArrayOf(box[0] - d - w * 0.7f, box[1] - d - h),
            )
            for (s in spots) {
                val l = s[0].coerceIn(margin, max(margin, cw - margin - w)); val t = s[1].coerceIn(margin, max(margin, ch - margin - h))
                val r = floatArrayOf(l, t, l + w, t + h)
                var score = n++ * h * 0.1f
                for (o in boxes) score += overlap(r, o) * 30f
                for (o in placed) score += overlap(r, floatArrayOf(o[0] - gap, o[1] - gap, o[2] + gap, o[3] + gap)) * 60f
                if (score < bestScore) { bestScore = score; best = r }
            }
        }
        return best
    }

    private fun labelWidth(text: String, size: Float) = text.length * size * 0.8f + size * 2.5f

    /** Small pill with a coloured dot; [me] gets a blue outline. A pill away from its [box] points to it. */
    private fun label(c: ArtCanvas, text: String, r: FloatArray, box: FloatArray, dot: Long, me: Boolean, p: Palette) {
        val size = labelSize(c)
        val h = r[3] - r[1]
        val bx = (box[0] + box[2]) / 2; val by = (box[1] + box[3]) / 2
        val nx = ((r[0] + r[2]) / 2).coerceIn(box[0], box[2]); val ny = ((r[1] + r[3]) / 2).coerceIn(box[1], box[3])
        val px = nx.coerceIn(r[0], r[2]); val py = ny.coerceIn(r[1], r[3])
        if (abs(nx - px) + abs(ny - py) > h * 0.4f) {
            c.line(px, py, bx, by, stroke(p.labelText, size * 0.11f, alpha = 0.55f))
            c.circle(bx, by, size * 0.2f, fill(p.labelText, 0.7f))
        }
        c.rect(r[0] + 1f, r[1] + 2f, r[2] + 1f, r[3] + 2f, fill(0xFF000000, 0.14f), radius = h / 2)
        c.rect(r[0], r[1], r[2], r[3], fill(p.labelBg), radius = h / 2)
        if (me) c.rect(r[0], r[1], r[2], r[3], stroke(0xFF5B6CF0, size * 0.13f), radius = h / 2)
        c.circle(r[0] + size * 0.95f, r[1] + h / 2, size * 0.34f, fill(if (dot == Colors.AMBULANCE) 0xFFE15B5B else dot))
        c.text(text, r[0] + size * 1.75f + (r[2] - r[0] - size * 2.45f) / 2, r[1] + h / 2, size, p.labelText)
    }

    /** Height (m) at which the lowest sign of a post starts. */
    private const val SIGN_FOOT = 1.5f
    /** A sign turned at least this much to the camera is there to be read: it is never drawn small. */
    private const val READABLE = 0.35f

    /** How much the face of [s] looks at the camera: 1 straight at it, below 0 its back is seen. */
    private fun signFacing(s: SignPost, cam: Camera, pr: Proj): Float {
        val a = (s.facing * PI / 180).toFloat()
        var x = pr.ex - s.x; var z = pr.ez - s.z
        // Straight from above the position of the camera says nothing: the sign faces the lower edge of the picture.
        if (cam.pitch > 70f) { val yaw = (cam.yaw * PI / 180).toFloat(); x = sin(yaw); z = cos(yaw) }
        return (-sin(a) * x + cos(a) * z) / hypot(x, z).coerceAtLeast(0.01f)
    }

    /** The signs of one post on screen, top first: code and square box. Readable ones keep a size set by the picture. */
    private fun signRects(s: SignPost, cam: Camera, pr: Proj, w: Float, xs: FloatArray, ys: FloatArray): List<Pair<String, FloatArray>> {
        val d = pr.depth(s.x, SIGN_FOOT, s.z)
        if (d < NEAR || !pr.project(s.x, SIGN_FOOT, s.z, xs, ys, 0)) return emptyList()
        val x = xs[0]
        val size = if (signFacing(s, cam, pr) < READABLE) pr.size(1.5f, d) else pr.size(3.4f, d).coerceIn(w * SIGN_MIN, w * SIGN_MAX)
        fun box(side: Float, bottom: Float) = floatArrayOf(x - side / 2, bottom - side, x + side / 2, bottom)
        val under = s.second
        val low = if (under == null) 0f else size * if (under.startsWith("main:")) 0.8f else 0.9f
        // A post just below the picture still shows its signs whole.
        val floor = pr.cy * 2 - w * 0.012f
        val foot = if (ys[0] - floor in 0f..size + low) floor else ys[0]
        if (under == null) return listOf(s.code to box(size, foot))
        return listOf(s.code to box(size, foot - low), under to box(low, foot))
    }

    private const val SIGN_MIN = 0.105f
    private const val SIGN_MAX = 0.13f

    /** Boxes of the readable signs, kept clear of the number badges. */
    private fun signBoxes(signs: List<SignPost>, cam: Camera, pr: Proj, w: Float): List<FloatArray> {
        val xs = FloatArray(1); val ys = FloatArray(1)
        return signs.filter { signFacing(it, cam, pr) >= READABLE }.flatMap { s -> signRects(s, cam, pr, w, xs, ys).map { it.second } }
    }

    /** For tests: every readable sign of [stage] as [draw] shows it, and the boxes of the vehicles at [t]. */
    internal fun signLayout(stage: Stage, play: Play, t: Float, cam: Camera, width: Float, height: Float): Pair<List<FloatArray>, List<FloatArray>> {
        val pr = Proj().apply { set(cam, width, height) }
        return signBoxes(stage.signs, cam, pr, width) to labelLayout(play, t, cam, width, height).first
    }

    /** Sign [code] or the plate of a scene («main:…») in the middle of [c], as large as it fits. */
    fun sign(c: ArtCanvas, code: String) {
        if (code.startsWith("main:")) mainPlate(c, code.removePrefix("main:"), c.width / 2, c.height / 2, min(c.width, c.height) / 0.84f, 1f)
        else RoadSigns.draw(c, code)
    }

    private fun drawSign(c: ArtCanvas, code: String, cx: Float, cy: Float, size: Float, facing: Float, p: Palette) {
        if (facing < 0.05f) {
            // Back of the sign: plain grey plate.
            c.circle(cx, cy, size * 0.42f, fill(Ink.shade(p.metal, 0.9f)))
            return
        }
        val sx = max(0.25f, facing)
        if (code.startsWith("main:")) {
            mainPlate(c, code.removePrefix("main:"), cx, cy, size * 0.8f, sx)
            return
        }
        c.layer {
            translate(cx, cy)
            scale(sx, 1f)
            translate(-size / 2, -size / 2)
            val minWH = min(c.width, c.height)
            val k = size / minWH
            translate(-(c.width - minWH) / 2 * k, -(c.height - minWH) / 2 * k)
            scale(k)
            RoadSigns.draw(c, code)
        }
    }

    /**
     * Plate 7.8 «Напрямок головної дороги» for this approach: thin lines for all the arms, bold
     * for the main road. [arms] uses B (where you come from), L, T, R; [main] arms are the first two.
     * Format: "BL" (main) or "BL/BLT" (main / all arms).
     */
    private fun mainPlate(c: ArtCanvas, spec: String, cx: Float, cy: Float, size: Float, sx: Float) {
        val main = spec.substringBefore('/')
        val all = if ('/' in spec) spec.substringAfter('/') else "BLTR"
        val w = size * 0.8f * sx; val h = size * 0.8f
        c.rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, fill(0xFFFFFFFF), radius = size * 0.05f)
        c.rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, stroke(0xFF1F2933, size * 0.03f), radius = size * 0.05f)
        fun end(a: Char): FloatArray = when (a) {
            'B' -> floatArrayOf(cx, cy + h * 0.38f)
            'T' -> floatArrayOf(cx, cy - h * 0.38f)
            'L' -> floatArrayOf(cx - w * 0.38f, cy)
            else -> floatArrayOf(cx + w * 0.38f, cy)
        }
        for (a in all) { val e = end(a); c.line(cx, cy, e[0], e[1], stroke(0xFF1F2933, size * 0.035f)) }
        val path = ArtPath()
        val a = end(main[0]); val b = end(main[1])
        path.moveTo(a[0], a[1]); path.lineTo(cx, cy); path.lineTo(b[0], b[1])
        c.path(path, stroke(0xFF1F2933, size * 0.11f, Cap.BUTT))
    }

    private fun drawRoute(c: ArtCanvas, pr: Proj, a: Actor, t: Float, dark: Boolean) {
        val r = a.drive.route
        val keys = a.drive.keys
        val end = keys[keys.size - 1]
        val start = a.drive.distance(t)
        if (end - start < 1f) return
        val pts = r.samples(start, end, 0.8f)
        val path = ArtPath()
        val xs = FloatArray(1); val ys = FloatArray(1)
        var started = false
        var lastX = 0f; var lastY = 0f; var prevX = 0f; var prevY = 0f
        for (pt in pts) {
            if (pr.project(pt[0], 0.08f, pt[1], xs, ys, 0)) {
                if (!started) { path.moveTo(xs[0], ys[0]); started = true } else path.lineTo(xs[0], ys[0])
                prevX = lastX; prevY = lastY; lastX = xs[0]; lastY = ys[0]
            } else started = false
        }
        val color = if (a.color == Colors.AMBULANCE) 0xFFE15B5B else Ink.shade(a.color, if (dark) 1.1f else 0.92f)
        val w = c.width * 0.012f
        c.path(path, stroke(color, w, Cap.ROUND, dash = floatArrayOf(w * 1.6f, w * 1.4f)))
        // Arrow head at the end.
        val dx = lastX - prevX; val dy = lastY - prevY
        val l = hypot(dx, dy)
        if (l > 0.01f) {
            val ux = dx / l; val uy = dy / l
            val s = w * 2.6f
            c.polygon(
                floatArrayOf(lastX + ux * s, lastX - uy * s * 0.8f, lastX + uy * s * 0.8f),
                floatArrayOf(lastY + uy * s, lastY + ux * s * 0.8f, lastY - ux * s * 0.8f),
                3, fill(color),
            )
        }
    }

    /** Lifts a ground polygon to 3D and clips it against the near plane. */
    private fun clipGround(pts: List<FloatArray>, y: Float, pr: Proj, out: ArrayList<FloatArray>) {
        out.clear()
        val n = pts.size
        val near = NEAR + 0.05f
        for (i in 0 until n) {
            val a = pts[i]; val b = pts[(i + 1) % n]
            val da = pr.depth(a[0], y, a[1]); val db = pr.depth(b[0], y, b[1])
            if (da >= near) out += floatArrayOf(a[0], y, a[1])
            if ((da >= near) != (db >= near)) {
                val k = (near - da) / (db - da)
                out += floatArrayOf(a[0] + (b[0] - a[0]) * k, y, a[1] + (b[1] - a[1]) * k)
            }
        }
    }

    private fun normalize(v: FloatArray) {
        val l = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        v[0] /= l; v[1] /= l; v[2] /= l
    }

    /** Heading in degrees (0 = north, 90 = east) of unit vector (dx, dz). */
    fun heading(dx: Float, dz: Float): Float = (atan2(dx, -dz) * 180 / PI).toFloat()
}
