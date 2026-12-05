package com.huanchengfly.tieba.post.ui.widgets.compose.feed

import org.junit.Assert.assertEquals
import org.junit.Test

class FeedActionButtonCountTest {
    @Test
    fun emptyCountReturnsNull() {
        assertEquals(null, feedActionButtonCount(""))
    }

    @Test
    fun zeroCountReturnsNull() {
        assertEquals(null, feedActionButtonCount("0"))
    }

    @Test
    fun largeCountIsShortened() {
        assertEquals("1.2W", feedActionButtonCount("12000"))
    }

    @Test
    fun nonNumericCountKeepsRawText() {
        assertEquals("abc", feedActionButtonCount("abc"))
    }
}
