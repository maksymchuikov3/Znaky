package com.znaky.core.art

/*
 * Signs that have no official vector artwork in [OfficialSigns], redrawn after the pictures of
 * the official МВС theory course (pdr.infotech.gov.ua/theory/road-signs). Where an official
 * sign is a close relative (5.10.x, 5.27.x, service signs, plates) its artwork is reused and
 * only the differing part is drawn, so blanks, colours and type match exactly.
 * These entries replace the older hand-drawn versions of the same codes.
 */

/** Draws official sign [code] in the 100 × 100 box. */
private fun ArtCanvas.official(code: String) { OfficialSigns.draw(this, code) }

private fun ArtCanvas.dashV(x: Float, y0: Float, y1: Float, w: Float = 1.6f, dash: Float = 5f, gap: Float = 4f, color: Long = S_WHITE) =
    line(x, y0, x, y1, stroke(color, w, cap = Cap.BUTT, dash = floatArrayOf(dash, gap)))

/** Small «no trucks» disc used on 5.19.x. */
private fun ArtCanvas.noTrucksDisc(cx: Float, cy: Float, r: Float) {
    circle(cx, cy, r, fill(S_WHITE))
    circle(cx, cy, r * 0.92f, fill(S_RED))
    circle(cx, cy, r * 0.7f, fill(S_WHITE))
    at(cx, cy + r * 0.04f, r * 0.026f) { truckSide(S_BLACK, S_WHITE) }
}

/** Blue service blank of 5.45.1 with an empty white panel (x 25…74.6, y 15.6…65.6). */
private fun ArtCanvas.servicePanel(content: ArtCanvas.() -> Unit) {
    official("5.45.1")
    rect(24.6f, 15.2f, 75f, 66f, fill(S_WHITE), radius = 1.4f)
    content()
}

/** Blank of 6.7.1 with its panel cleared, keeping «800 м» below. */
private fun ArtCanvas.fuelPanel(content: ArtCanvas.() -> Unit) {
    official("6.7.1")
    rect(22.6f, 14.6f, 77f, 69f, fill(S_WHITE), radius = 1.4f)
    content()
}

/** Chevron board 1.4.4–1.4.7: red board with [n] white chevrons pointing [dir]. */
private fun ArtCanvas.chevrons(n: Int, dir: Int) {
    val w = if (n == 3) 92f else 42f
    val h = if (n == 3) 38f else 40f
    rectBlank(w, h, S_RED)
    val pitch = if (n == 3) 26f else 0f
    val t = 4.4f
    val d = h * 0.32f
    for (i in 0 until n) {
        val cx = 50f + (i - (n - 1) / 2f) * pitch
        val k = dir.toFloat()
        val top = 50f - h / 2 + 3.4f; val bot = 50f + h / 2 - 3.4f
        layer {
            clip(ArtPath.roundRect(50f - w / 2 + 1.6f, top, 50f + w / 2 - 1.6f, bot, 0f))
            path(
                ArtPath().moveTo(cx - d * k - t * k, top).lineTo(cx - d * k, top).lineTo(cx + d * k * 0.6f, 50f)
                    .lineTo(cx - d * k, bot).lineTo(cx - d * k - t * k, bot).lineTo(cx + d * k * 0.6f - t * k, 50f).close(),
                fill(S_WHITE),
            )
        }
    }
}

/** Plate of group 7 with a black «+» and a vehicle (7.28.2–7.28.4). */
private fun ArtCanvas.plusPlate(vehicle: ArtCanvas.() -> Unit) = plate {
    rect(14f, 47.4f, 30f, 52.6f, fill(S_BLACK)); rect(19.4f, 42f, 24.6f, 58f, fill(S_BLACK))
    vehicle()
}

/** 7.6.4–7.6.6: side view of a car and the kerb step under it. */
private fun ArtCanvas.kerbPlate(step: Float, carX: Float, tilt: Float, onHigh: Boolean) = plate {
    val low = 64f; val high = 58f
    layer {
        clip(ArtPath.roundRect(5.2f, 28.2f, 94.8f, 71.8f, 3.4f))
        rect(0f, low, step, 80f, fill(S_BLACK))
        rect(step, high, 100f, 80f, fill(S_BLACK))
    }
    val ground = if (onHigh) high else low
    at(carX, ground - 11.4f, 1.02f) { if (tilt != 0f) rotate(tilt); carSide(S_BLACK, S_WHITE) }
}

/** 7.29.2–7.29.6: bicycle with direction arrows. */
private fun ArtCanvas.bikePlate(bx: Float, by: Float, extra: ArtCanvas.() -> Unit) = plate {
    at(bx, by, 0.8f) { bicycle(S_BLACK, 2.8f) }
    extra()
}

/** Green emergency-exit direction board, pointed towards the exit (5.80.x, 5.81). */
private fun ArtCanvas.exitBoard(left: Boolean, right: Boolean, content: ArtCanvas.() -> Unit) {
    val l = 3f; val r = 97f; val t = 36f; val b = 64f; val tip = 10f
    fun outline(g: Float) = ArtPath().moveTo(if (left) l + tip - g * 0.4f else l - g, t - g).lineTo(if (right) r - tip + g * 0.4f else r + g, t - g)
        .lineTo(if (right) r + g * 1.4f else r + g, 50f).lineTo(if (right) r - tip + g * 0.4f else r + g, b + g)
        .lineTo(if (left) l + tip - g * 0.4f else l - g, b + g).lineTo(if (left) l - g * 1.4f else l - g, 50f).close()
    path(outline(0f), fill(S_WHITE))
    path(outline(0f), stroke(S_EDGE, 0.6f))
    path(outline(-1.6f), fill(S_GREEN))
    content()
}

private fun ArtCanvas.exitDoor(x: Float) {
    rect(x - 3.4f, 41f, x + 3.4f, 59f, fill(S_WHITE))
}

private fun ArtCanvas.trainFront() {
    // High-speed train, nose to the left, with its pantograph.
    svgFill("M-24 8 L-24 2 Q-24 -8 -10 -10 L22 -10 L22 8 Z", S_BLACK)
    rect(-14f, -6.6f, -6f, -1.6f, fill(S_WHITE), radius = 0.6f)
    for (i in 0 until 3) rect(-2f + i * 7.4f, -6.6f, 3.4f + i * 7.4f, -1.6f, fill(S_WHITE), radius = 0.6f)
    rect(-24f, 9.4f, 22f, 11f, fill(S_BLACK))
    poly(S_BLACK, 1.4f, 8f, -10f, 12f, -16f, 4f, -20f)
    line(-26f, -21.6f, 26f, -21.6f, stroke(S_BLACK, 1.6f))
}

private fun ArtCanvas.clock(cx: Float, cy: Float, r: Float) {
    circle(cx, cy, r, fill(S_WHITE)); circle(cx, cy, r, stroke(S_BLACK, 1.4f))
    poly(S_BLACK, 1.3f, cx, cy - r * 0.62f, cx, cy, cx + r * 0.5f, cy)
}

private fun ArtCanvas.pram() {
    // Pram, hood on the right, handle to the right.
    svgFill("M-16 -4 L12 -4 Q12 8 -2 8 Q-16 8 -16 -4 Z", S_BLACK)
    svgFill("M-2 -6 L-2 -22 Q12 -22 14 -6 Z", S_BLACK)
    poly(S_BLACK, 2.4f, 12f, -4f, 16f, -18f, 22f, -18f)
    listOf(-10f, 6f).forEach { circle(it, 14f, 4.6f, fill(S_BLACK)); circle(it, 14f, 2.2f, fill(S_WHITE)) }
}

private fun ArtCanvas.routeBox(label: String, x0: Float, x1: Float, cy: Float, h: Float, field: Long, ink: Long = S_WHITE, frame: Long? = null) {
    rect(x0, cy - h / 2, x1, cy + h / 2, fill(field), radius = 1f)
    if (frame != null) rect(x0, cy - h / 2, x1, cy + h / 2, stroke(frame, 0.7f), radius = 1f)
    text(label, (x0 + x1) / 2, cy, h * 0.72f, ink, condensed = true)
}

internal val redrawnSigns: Map<String, SignArt> = linkedMapOf(
    "1.4.4" to { chevrons(3, 1) },
    "1.4.5" to { chevrons(3, -1) },
    "1.4.6" to { chevrons(1, 1) },
    "1.4.7" to { chevrons(1, -1) },
    "3.45" to {
        prohibitory()
        listOf(-90f, 30f, 150f).forEach { a ->
            val rad = Math.toRadians(a.toDouble())
            line(50f, 50f, 50f + 37f * kotlin.math.cos(rad).toFloat(), 50f + 37f * kotlin.math.sin(rad).toFloat(), stroke(S_RED, 3.2f, cap = Cap.BUTT))
        }
        at(34f, 41f, 0.5f) { horseCart(S_BLACK, S_WHITE) }
        at(67f, 40f, 0.5f) { tractorSide(S_BLACK, S_WHITE) }
        at(50f, 70f, 0.5f) { motoSide(S_BLACK, S_WHITE) }
    },
    "5.10.3" to {
        official("5.10.2")
        rect(6f, 6f, 94f, 46f, fill(S_BLUE))
        layer { clip(ArtPath.roundRect(6f, 6f, 94f, 46f, 0f)); translate(0f, -48f); official("5.10.1") }
    },
    "5.10.4" to {
        official("5.10.1")
        rect(6f, 54f, 94f, 94f, fill(S_BLUE))
        layer { clip(ArtPath.roundRect(6f, 54f, 94f, 94f, 0f)); translate(0f, 48f); official("5.10.2") }
    },
    "5.19.1" to {
        rectBlank(98f, 50f, S_BLUE)
        listOf(26.5f, 50f, 73.5f).forEach { dashV(it, 30f, 73f) }
        arrow(14f, 72f, 14f, 32f, 3.4f, 9f, 6.4f, S_WHITE)
        bentArrow(14f, 72f, 4.6f, 46f, -1, 3.4f, 9f, 6.4f, S_WHITE, r = 5f)
        arrow(38f, 72f, 38f, 32f, 3.4f, 9f, 6.4f, S_WHITE)
        arrow(62f, 72f, 62f, 32f, 3.4f, 9f, 6.4f, S_WHITE)
        noTrucksDisc(62f, 56f, 6.4f)
        bentArrow(84f, 72f, 96f, 38f, 1, 3.4f, 9f, 6.4f, S_WHITE, r = 6f)
    },
    "5.19.3" to {
        squareBlank(S_BLUE)
        dashV(31f, 50f, 94f, w = 2f, dash = 7f, gap = 5f); dashV(69f, 50f, 94f, w = 2f, dash = 7f, gap = 5f)
        arrow(50f, 96f, 50f, 10f, 7f, 20f, 15f, S_WHITE)
        noTrucksDisc(50f, 76f, 10f)
    },
    "5.24" to {
        rectBlank(98f, 50f, S_BLUE)
        dashV(33f, 28f, 73f); dashV(60f, 28f, 50f)
        listOf(18f, 46f).forEachIndexed { i, x ->
            arrow(x, 73f, x, 29f, 3.6f, 10f, 7f, S_WHITE)
            circle(x, 58f, 7.6f, fill(S_WHITE)); circle(x, 58f, 6.6f, fill(S_BLUE))
            text(if (i == 0) "90" else "50", x, 58f, 7f, S_WHITE, condensed = true)
        }
        path(ArtPath().moveTo(56f, 73f).lineTo(56f, 66f).cubicTo(56f, 58f, 70f, 50f, 78f, 44f).lineTo(84f, 39f), stroke(S_WHITE, 3.6f, cap = Cap.BUTT))
        arrowHead(88f, 31f, -60f, 10f, 9f, S_WHITE)
    },
    "5.25" to {
        squareBlank(S_BLUE)
        dashV(50f, 4f, 96f, w = 2f, dash = 7f, gap = 5f)
        arrow(27f, 96f, 27f, 12f, 7f, 20f, 15f, S_WHITE)
        arrow(73f, 96f, 73f, 12f, 7f, 20f, 15f, S_WHITE)
        circle(27f, 66f, 13f, fill(S_WHITE)); circle(27f, 66f, 11.4f, fill(S_BLUE)); text("50", 27f, 66f, 11f, S_WHITE, condensed = true)
    },
    "5.26" to { laneSpeeds(listOf("100", "80", "50"), min = false) },
    "5.27.1" to {
        mirrored { official("5.27.2") }
        // The official 5.27.1 carries the «Рух заборонено» disc instead of «В’їзд заборонено».
        circle(68f, 18.5f, 10f, fill(S_RED)); circle(68f, 18.5f, 7.4f, fill(S_WHITE))
    },
    "5.58" to {
        rectBlank(92f, 84f, S_BLUE)
        routeBox("M-05", 9f, 29f, 19f, 8f, S_RED, frame = S_WHITE)
        routeBox("E 95", 9f, 29f, 28f, 8f, S_GREEN, frame = S_WHITE)
        text("Жашків", 62f, 18f, 8.6f, S_WHITE); text("Zhashkiv", 62f, 26f, 5f, S_WHITE)
        text("Умань", 62f, 40f, 8.6f, S_WHITE); text("Uman", 62f, 48f, 5f, S_WHITE)
        text("Одеса", 62f, 62f, 8.6f, S_WHITE); text("Odesa", 62f, 70f, 5f, S_WHITE)
        arrow(19f, 82f, 19f, 50f, 3.4f, 10f, 7f, S_WHITE)
    },
    "5.59" to {
        rectBlank(96f, 34f, S_GREEN)
        at(14f, 50f, 0.36f) { airplane(S_WHITE) }
        line(25f, 37f, 25f, 63f, stroke(S_WHITE, 0.8f))
        text("аерп. Бориспіль", 49f, 45f, 6.4f, S_WHITE, condensed = true)
        text("Boryspil Airport", 46f, 55f, 4.6f, S_WHITE, condensed = true)
        text("3", 78f, 50f, 10f, S_WHITE)
        arrow(83f, 50f, 94f, 50f, 2.8f, 8f, 5f, S_WHITE)
    },
    "5.60" to {
        rectBlank(96f, 76f, S_BLUE)
        line(4f, 37f, 96f, 37f, stroke(S_WHITE, 0.8f))
        rect(4.6f, 62f, 95.4f, 85.4f, fill(S_WHITE), radius = 2f)
        arrow(11f, 32f, 11f, 16f, 2.8f, 8f, 5f, S_WHITE)
        routeBox("M-06", 18f, 32f, 20f, 7f, S_RED, frame = S_WHITE); routeBox("E 417", 18f, 32f, 28f, 7f, S_GREEN, frame = S_WHITE)
        text("Львів", 56f, 20f, 7.6f, S_WHITE); text("Lviv", 56f, 28.6f, 4.6f, S_WHITE); text("73", 86f, 24f, 8.6f, S_WHITE)
        arrow(16f, 49.4f, 6f, 49.4f, 2.8f, 8f, 5f, S_WHITE)
        routeBox("T-14-18", 18f, 35f, 49.4f, 7f, S_BLUE, frame = S_WHITE)
        text("Дрогобич", 58f, 46f, 7.2f, S_WHITE); text("Drohobych", 58f, 54f, 4.6f, S_WHITE); text("40", 86f, 49.4f, 8.6f, S_WHITE)
        arrow(18f, 73.6f, 7f, 73.6f, 2.8f, 8f, 5f, S_BLACK)
        rect(21f, 68.6f, 31f, 78.6f, stroke(S_BLACK, 0.8f), radius = 0.8f); at(26f, 74f, 0.17f) { trainFront() }
        text("ст. Стрий", 56f, 73.6f, 7.2f, S_BLACK); text("2", 86f, 73.6f, 8.6f, S_BLACK)
    },
    "5.67.2" to {
        rectBlank(96f, 40f, S_RED)
        line(35f, 32f, 35f, 68f, stroke(S_WHITE, 1.4f))
        arrow(28f, 61f, 11f, 39f, 4.4f, 13f, 8f, S_WHITE)
        text("M-01", 66f, 50f, 15f, S_WHITE, condensed = true)
    },
    "5.67.3" to {
        rectBlank(96f, 34f, S_BLUE)
        line(76f, 35f, 76f, 65f, stroke(S_WHITE, 1.2f))
        text("T-25-01", 40f, 50f, 12f, S_WHITE, condensed = true)
        arrow(80f, 50f, 94f, 50f, 3.6f, 10f, 6f, S_WHITE)
    },
    "5.72" to { servicePanel { at(50f, 45f, 0.82f) { trainFront() }; clock(33f, 28f, 5.4f) } },
    "5.73" to { servicePanel { at(50f, 46f, 1.05f) { busSide(S_BLACK, S_WHITE) }; clock(34f, 26f, 5.4f) } },
    "5.74" to { servicePanel { tunnelPortal() } },
    "5.75" to {
        servicePanel { tunnelPortal() }
        layer { clip(ArtPath.roundRect(18.6f, 2.6f, 81.4f, 97.4f, 4f)); line(18f, 96f, 82f, 4f, stroke(S_RED, 5.4f, cap = Cap.BUTT)) }
    },
    "5.76" to {
        servicePanel {
            rect(36f, 32f, 60f, 54f, fill(S_BLACK), radius = 3.4f)
            circle(44f, 39f, 4.2f, fill(S_WHITE)); circle(44f, 39f, 2.4f, fill(S_BLACK))
            circle(44f, 48.6f, 3.4f, fill(S_WHITE))
            shape(S_BLACK, 59f, 38f, 66f, 33f, 66f, 53f, 59f, 48f)
        }
    },
    "5.78" to {
        servicePanel {
            text("РАДІО", 50f, 33f, 11f, S_BLACK)
            text("RADIO", 50f, 47f, 7.4f, S_BLACK)
        }
        text("68,0", 50f, 76f, 9f, S_WHITE)
        text("МГц", 50f, 88f, 9f, S_WHITE)
    },
    "5.80.1" to {
        exitBoard(left = true, right = false) {
            exitDoor(22f)
            arrow(52f, 44f, 38f, 44f, 2.2f, 6f, 4f, S_WHITE)
            text("100м", 46f, 56.4f, 7.4f, S_WHITE, condensed = true)
            at(76f, 50f, 0.36f) { runner(S_WHITE) }
        }
    },
    "5.80.2" to {
        exitBoard(left = false, right = true) {
            at(20f, 50f, 0.36f) { runner(S_WHITE) }
            arrow(38f, 44f, 56f, 44f, 2.2f, 6f, 4f, S_WHITE)
            text("150м", 50f, 56.4f, 7.4f, S_WHITE, condensed = true)
        }
    },
    "5.81" to {
        exitBoard(left = true, right = true) {
            exitDoor(17f); exitDoor(83f)
            arrow(40f, 46f, 26f, 46f, 2f, 5.6f, 4f, S_WHITE); text("100м", 33f, 56f, 6f, S_WHITE, condensed = true)
            at(50f, 49f, 0.3f) { runner(S_WHITE) }
            arrow(60f, 46f, 74f, 46f, 2f, 5.6f, 4f, S_WHITE); text("50м", 67f, 56f, 6f, S_WHITE, condensed = true)
        }
    },
    "5.83.1" to { tollRoadBoard() },
    "5.83.2" to { tollRoadBoard(); endSlash(w = 96f, h = 34f) },
    "5.88" to { squareBlank(S_BLUE); arrow(50f, 46f, 50f, 10f, 5.4f, 17f, 12f, S_WHITE); at(50f, 70f, 1.1f) { bicycle(S_WHITE, 2.6f) } },
    "5.89" to {
        squareBlank(S_BLUE); arrow(50f, 46f, 50f, 10f, 5.4f, 17f, 12f, S_WHITE); at(50f, 70f, 1.1f) { bicycle(S_WHITE, 2.6f) }
        endSlash()
    },
    "5.94.1" to { contraflowBikeLane() },
    "5.94.2" to { contraflowBikeLane(); endSlash(w = 80f, h = 96f) },
    "6.7.6" to {
        fuelPanel {
            at(40f, 43f, 0.82f) { fuelPump(S_GAS, S_WHITE) }
            at(62f, 40f, 0.82f) { charger(S_EV) }
        }
    },
    "6.7.7" to {
        fuelPanel {
            at(60f, 38f, 0.62f) { charger(S_EV) }
            at(50f, 41f, 0.66f) { fuelPump(S_GAS, S_WHITE) }
            at(38f, 46f, 0.7f) { fuelPump(S_BLACK, S_WHITE) }
        }
    },
    "7.2.7" to {
        plate {
            line(50f, 30f, 50f, 70f, stroke(S_BLACK, 1.2f))
            text("10м", 30f, 40f, 11f, S_BLACK); text("10м", 70f, 40f, 11f, S_BLACK)
            arrow(44f, 58f, 8f, 58f, 3f, 9f, 6f, S_BLACK); arrow(56f, 58f, 92f, 58f, 3f, 9f, 6f, S_BLACK)
        }
    },
    "7.6.4" to { kerbPlate(step = 72f, carX = 40f, tilt = 0f, onHigh = false) },
    "7.6.5" to { kerbPlate(step = 26f, carX = 44f, tilt = 0f, onHigh = true) },
    "7.6.6" to { kerbPlate(step = 44f, carX = 66f, tilt = 0f, onHigh = true) },
    "7.26" to {
        plate(h = 56f) {
            text("01.10 - 01.05", 50f, 34f, 10f, S_BLACK)
            // Settlement silhouette crossed out, dipped headlight, car with its beam.
            svgFill("M10 66 L10 54 L14 54 L14 50 L18 46 L22 50 L22 55 L26 55 L26 48 L30 48 L30 56 L34 52 L37 55 L37 66 Z", S_BLACK)
            line(9f, 66f, 37f, 43f, stroke(S_RED, 2.4f, cap = Cap.BUTT))
            path(ArtPath.svg("M47 46 Q42 46 42 50 Q42 54 47 54 Z"), fill(S_BLACK))
            for (i in 0 until 3) line(49f, 47.4f + i * 2.6f, 54f, 48.4f + i * 2.6f, stroke(S_BLACK, 1.2f))
            path(ArtPath.svg("M40 68 L80 58 L80 68 Z"), fill(S_YELLOW))
            at(82f, 62f, 0.5f) { carSide(S_BLACK, S_WHITE) }
        }
    },
    "7.28.1" to { plate { text("+METRO", 50f, 50f, 13f, S_BLACK) } },
    "7.28.2" to { plusPlate { at(60f, 50f, 0.8f) { busSide(S_BLACK, S_WHITE) } } },
    "7.28.3" to { plusPlate { at(60f, 51f, 0.8f) { trolleybusSide(S_BLACK, S_WHITE) } } },
    "7.28.4" to { plusPlate { at(60f, 50f, 0.8f) { tramSide() } } },
    "7.29.2" to {
        bikePlate(50f, 52f) {
            arrow(15f, 32f, 15f, 68f, 3f, 9f, 6f, S_BLACK)
            arrow(85f, 68f, 85f, 32f, 3f, 9f, 6f, S_BLACK)
        }
    },
    "7.29.3" to {
        bikePlate(48f, 52f) {
            arrow(13f, 32f, 13f, 68f, 3f, 9f, 6f, S_BLACK)
            arrow(84f, 68f, 84f, 32f, 3f, 9f, 6f, S_BLACK)
            line(79f, 45f, 89f, 59f, stroke(S_RED, 2.6f, cap = Cap.BUTT)); line(89f, 45f, 79f, 59f, stroke(S_RED, 2.6f, cap = Cap.BUTT))
        }
    },
    "7.29.4" to { bikePlate(50f, 44f) { arrow(26f, 62f, 76f, 62f, 2.2f, 7f, 5f, S_BLACK) } },
    "7.29.5" to { bikePlate(50f, 44f) { arrow(76f, 62f, 26f, 62f, 2.2f, 7f, 5f, S_BLACK) } },
    "7.29.6" to {
        bikePlate(50f, 42f) {
            arrow(26f, 59f, 76f, 59f, 2f, 6.4f, 4.6f, S_BLACK)
            arrow(76f, 66f, 26f, 66f, 2f, 6.4f, 4.6f, S_BLACK)
        }
    },
    "7.30" to { plate { at(50f, 50f, 1.15f) { pram() } } },
)

private fun ArtCanvas.tunnelPortal() {
    svgFill("M34 60 L34 40 Q34 22 50 22 Q66 22 66 40 L66 60 L61 60 L61 41 Q61 28 50 28 Q39 28 39 41 L39 60 Z", S_BLACK)
    // Brick joints of the portal.
    for (a in listOf(-60f, -30f, 0f, 30f, 60f)) {
        val rad = Math.toRadians((a - 90f).toDouble())
        line(50f + 11f * kotlin.math.cos(rad).toFloat(), 41f + 13f * kotlin.math.sin(rad).toFloat(), 50f + 16f * kotlin.math.cos(rad).toFloat(), 41f + 19f * kotlin.math.sin(rad).toFloat(), stroke(S_WHITE, 0.8f))
    }
    shape(S_BLACK, 46f, 60f, 54f, 60f, 52f, 44f, 48f, 44f)
}

private fun ArtCanvas.tollRoadBoard() {
    rectBlank(96f, 34f, S_BLUE)
    rect(7f, 38f, 23f, 62f, fill(S_WHITE), radius = 1f)
    rect(8.4f, 39.4f, 21.6f, 60.6f, fill(S_BLACK), radius = 0.6f)
    shape(S_WHITE, 13.6f, 60.6f, 14.8f, 41f, 15.2f, 41f, 16.4f, 60.6f)
    text("ПЛАТНА ДОРОГА", 60f, 44f, 6.8f, S_WHITE, condensed = true)
    text("TOLL ROAD", 60f, 56f, 6.8f, S_WHITE, condensed = true)
}

private fun ArtCanvas.contraflowBikeLane() {
    rectBlank(80f, 96f, S_BLUE)
    line(50f, 4f, 50f, 96f, stroke(S_WHITE, 1.6f))
    at(31f, 24f, 0.62f) { bicycle(S_WHITE, 3f) }
    arrow(31f, 44f, 31f, 78f, 4f, 13f, 9f, S_WHITE)
    arrow(70f, 94f, 70f, 22f, 9f, 24f, 16f, S_WHITE)
}

private fun ArtCanvas.tramSide() {
    svgFill("M-26 8 L-26 -6 Q-26 -10 -22 -10 L22 -10 Q26 -10 26 -6 L26 8 Z", S_BLACK)
    for (i in 0 until 5) rect(-22f + i * 9f, -7f, -16f + i * 9f, -1f, fill(S_WHITE), radius = 0.6f)
    listOf(-16f, -8f, 8f, 16f).forEach { circle(it, 9.6f, 2.8f, fill(S_BLACK)) }
    poly(S_BLACK, 1.4f, -4f, -10f, 0f, -16f, 4f, -10f)
    line(-8f, -16f, 8f, -16f, stroke(S_BLACK, 1.4f))
}
