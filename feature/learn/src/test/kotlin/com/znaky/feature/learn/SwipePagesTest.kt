package com.znaky.feature.learn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SwipePagesTest {
    @get:Rule val rule = createComposeRule()

    private lateinit var pager: PagerState
    private var taps = 0

    /** Pages 0, 1, 3 are short; page 2 is long and must scroll before the pager moves. */
    private fun setPages(horizontal: Boolean = false) = rule.setContent {
        pager = rememberPagerState { 4 }
        Box(Modifier.fillMaxSize()) {
            SwipePages(pager, onMiddleTap = { taps++ }, modifier = Modifier.fillMaxSize(), horizontal = horizontal) { i ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Text("п. $i")
                    if (i == 2) Box(Modifier.fillMaxWidth().height(3000.dp))
                }
            }
            // The bottom bar / top bar sit above the pager, like in the reader: they must not block swipes.
            Box(Modifier.fillMaxWidth().height(80.dp))
        }
    }

    private fun swipe(up: Boolean) {
        rule.onNodeWithTag("reader-pager").performTouchInput { if (up) swipeUp() else swipeDown() }
        rule.waitForIdle()
    }

    @Test fun shortPointSwipesUpAndDown() {
        setPages()
        swipe(up = true)
        assertEquals(1, pager.currentPage)
        swipe(up = false)
        assertEquals(0, pager.currentPage)
    }

    @Test fun firstPointSwipeDownStays() {
        setPages()
        swipe(up = false)
        assertEquals(0, pager.currentPage)
    }

    @Test fun longPointScrollsToItsEndFirst() {
        setPages()
        rule.runOnIdle { kotlinx.coroutines.runBlocking { pager.scrollToPage(2) } }
        swipe(up = true)
        assertEquals("one swipe only scrolls the long text", 2, pager.currentPage)
        repeat(40) { if (pager.currentPage == 2) swipe(up = true) }
        assertEquals(3, pager.currentPage)
        swipe(up = true)
        assertEquals("last point: nothing further", 3, pager.currentPage)
    }

    @Test fun tapsTurnPagesAtEdgesAndToggleChromeInMiddle() {
        setPages()
        rule.onNodeWithTag("reader-pager").performTouchInput { click(Offset(width - 10f, centerY)) }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        rule.onNodeWithTag("reader-pager").performTouchInput { click(Offset(10f, centerY)) }
        rule.waitForIdle()
        assertEquals(0, pager.currentPage)
        rule.onNodeWithTag("reader-pager").performTouchInput { click(center) }
        rule.waitForIdle()
        assertEquals(1, taps)
    }

    @Test fun swipeIsNotATap() {
        setPages()
        swipe(up = true)
        assertTrue(taps == 0)
    }

    @Test fun tapZoneSplitsTheScreen() {
        assertEquals(-1, tapZone(10f, 1000, 100f))
        assertEquals(0, tapZone(500f, 1000, 100f))
        assertEquals(1, tapZone(950f, 1000, 100f))
    }

    @Test fun horizontalModeSwipesLeftAndRight() {
        setPages(horizontal = true)
        rule.onNodeWithTag("reader-pager").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        rule.onNodeWithTag("reader-pager").performTouchInput { swipeRight() }
        rule.waitForIdle()
        assertEquals(0, pager.currentPage)
    }

    /** A slow, short drag (a quarter of the page, no fling) must turn the page: the old half-page threshold felt «too hard». */
    private fun shortSlowSwipe(dx: Float, dy: Float) {
        rule.onNodeWithTag("reader-pager").performTouchInput {
            val from = center
            swipe(from, Offset(from.x + width * dx, from.y + height * dy), durationMillis = 900)
        }
        rule.waitForIdle()
    }

    @Test fun shortSlowVerticalSwipeTurnsThePage() {
        setPages()
        shortSlowSwipe(0f, -0.25f)
        assertEquals(1, pager.currentPage)
        shortSlowSwipe(0f, 0.25f)
        assertEquals(0, pager.currentPage)
    }

    @Test fun shortSlowHorizontalSwipeTurnsThePage() {
        setPages(horizontal = true)
        shortSlowSwipe(-0.25f, 0f)
        assertEquals(1, pager.currentPage)
        shortSlowSwipe(0.25f, 0f)
        assertEquals(0, pager.currentPage)
    }

    @Test fun tinyDragDoesNotTurnThePage() {
        setPages()
        shortSlowSwipe(0f, -0.05f)
        assertEquals(0, pager.currentPage)
    }

    @Test fun fastFlickTurnsOnlyOnePage() {
        setPages(horizontal = true)
        rule.onNodeWithTag("reader-pager").performTouchInput { swipeLeft(durationMillis = 60) }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }

    @Test fun defaultModeIsHorizontal() {
        rule.setContent {
            pager = rememberPagerState { 4 }
            SwipePages(pager, onMiddleTap = {}, modifier = Modifier.fillMaxSize()) { i -> Text("п. $i") }
        }
        rule.onNodeWithTag("reader-pager").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }

    @Test fun horizontalModeIgnoresVerticalSwipe() {
        setPages(horizontal = true)
        swipe(up = true)
        assertEquals(0, pager.currentPage)
    }

    private var laidOutPages by mutableStateOf(listOf("a", "b", "c", "d"), referentialEqualityPolicy())
    private var place = 1

    /** Like the reader: opened on page 1, [place] follows the pages turned. */
    private fun setReader(horizontal: Boolean) = rule.setContent {
        pager = rememberPagerState(initialPage = 1) { laidOutPages.size }
        PageTurns(pager, laidOutPages, samePlace = { place }) { place = pager.currentPage }
        SwipePages(pager, onMiddleTap = {}, modifier = Modifier.fillMaxSize(), horizontal = horizontal) { i -> Text("п. $i") }
    }

    private fun relayout(pages: List<String>) {
        rule.runOnIdle { laidOutPages = pages }
        rule.waitForIdle()
    }

    /** The text laid out again with the same result: pages used to jump back half-way through every swipe. */
    @Test fun pagesTurnAfterTheSameLayoutAgain() {
        setReader(horizontal = false)
        relayout(laidOutPages.toList())
        swipe(up = false)
        assertEquals(0, pager.currentPage)
        swipe(up = true)
        swipe(up = true)
        assertEquals(2, pager.currentPage)
        assertEquals(2, place)
    }

    @Test fun aNewLayoutKeepsThePlaceAndPagesStillTurn() {
        setReader(horizontal = true)
        place = 2
        relayout(listOf("a1", "a2", "b", "c", "d"))
        assertEquals(2, pager.currentPage)
        rule.onNodeWithTag("reader-pager").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(3, pager.currentPage)
    }
}
