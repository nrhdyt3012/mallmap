package com.example.mallmap

import com.example.mallmap.data.MIN_PASSWORD_LENGTH
import com.example.mallmap.data.dayRanges
import com.example.mallmap.data.loopSeconds
import com.example.mallmap.data.rangesOverlap
import com.example.mallmap.data.validateEmail
import com.example.mallmap.data.validateLatitude
import com.example.mallmap.data.validateLongitude
import com.example.mallmap.data.validatePassword
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdminLogicTest {
    @Test fun emailValid() {
        assertNull(validateEmail("admin@mallmap.test"))
        assertNull(validateEmail("nama.belakang+tag@gmail.com"))
        assertNull(validateEmail("  x@gmail.com "))
    }

    @Test fun emailInvalid() {
        assertNotNull(validateEmail(""))
        assertTrue(validateEmail("adminmallmap.test")!!.contains("@"))
        assertNotNull(validateEmail("a@b"))
        assertNotNull(validateEmail("a@@b.com"))
        assertNotNull(validateEmail("a b@gmail.com"))
    }

    @Test fun passwordMinimumLength() {
        assertEquals(8, MIN_PASSWORD_LENGTH)
        assertNull(validatePassword("admin123"))
        assertNotNull(validatePassword("1234567"))
        assertNotNull(validatePassword(""))
    }

    @Test fun coordinates() {
        assertEquals(-7.25, validateLatitude("-7.25"))
        assertNull(validateLatitude("91"))
        assertEquals(112.7, validateLongitude("112.7"))
        assertNull(validateLongitude("abc"))
    }

    @Test fun scheduleBlocksMayTouchButNotOverlap() {
        assertFalse(rangesOverlap(dayRanges("06:00", "12:00"), dayRanges("12:00", "18:00")))
        assertTrue(rangesOverlap(dayRanges("06:00", "12:30"), dayRanges("12:00", "18:00")))
    }

    @Test fun scheduleBlocksAcrossMidnight() {
        assertTrue(rangesOverlap(dayRanges("18:00", "06:00"), dayRanges("05:00", "07:00")))
        assertFalse(rangesOverlap(dayRanges("18:00", "06:00"), dayRanges("06:00", "18:00")))
        assertFalse(rangesOverlap(dayRanges("18:00", "00:00"), dayRanges("00:00", "06:00")))
    }

    @Test fun loopDuration() = assertEquals(25, loopSeconds(listOf(10, 15)))
}
