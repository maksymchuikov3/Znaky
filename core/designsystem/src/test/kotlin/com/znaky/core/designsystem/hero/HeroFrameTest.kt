package com.znaky.core.designsystem.hero

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Test

/** The home picture never cuts the vehicle, whatever the width of the screen. */
class HeroFrameTest {
    @Test
    fun theWholeVehicleIsInTheHomePicture() {
        for (width in 220..1200) for (kind in HeroKind.entries) {
            // The picture fills the frame like a crop: the larger of the two scales wins.
            val height = heroBannerHeight(width.dp).value
            val rows = height / maxOf(width / 1200f, height / 520f)
            val top = heroTopRow(kind, rows)
            assertTrue("$kind at $width dp: rows $top–${top + rows}", top >= 0f && top <= kind.top && top + rows >= kind.bottom && top + rows <= 520.01f)
        }
    }
}
