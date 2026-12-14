package jp.rankoi.tesma

import jp.rankoi.tesma.domain.DateFormats
import jp.rankoi.tesma.domain.FormValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * §9.6 の日付表記（0埋めなし）と §6.5 のバリデーションのテスト。
 */
class DateAndValidationTest {

    @Test
    fun yearMonthDayWithoutZeroPadding() {
        assertEquals("2026年4月7日", DateFormats.yearMonthDay(LocalDate.of(2026, 4, 7)))
        assertEquals("2026年10月19日", DateFormats.yearMonthDay(LocalDate.of(2026, 10, 19)))
        assertEquals("2026年12月13日", DateFormats.yearMonthDay(LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun slashWithoutZeroPadding() {
        assertEquals("2026/4/7", DateFormats.slash(LocalDate.of(2026, 4, 7)))
        assertEquals("2026/10/19", DateFormats.slash(LocalDate.of(2026, 10, 19)))
    }

    @Test
    fun isoRoundTrip() {
        val date = LocalDate.of(2026, 4, 7)
        assertEquals(date, DateFormats.parseIso(DateFormats.iso(date)))
        assertNull(DateFormats.parseIso("not-a-date"))
    }

    @Test
    fun pastDateIsBlocked() {
        assertTrue(FormValidation.isPastDate(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 13)))
        assertFalse(FormValidation.isPastDate(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 13)))
        assertFalse(FormValidation.isPastDate(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun alertDaysParsing() {
        assertEquals(3, FormValidation.parseAlertDays("3"))
        assertEquals(0, FormValidation.parseAlertDays("0"))
        assertNull(FormValidation.parseAlertDays(""))
        assertNull(FormValidation.parseAlertDays("abc"))
        assertNull(FormValidation.parseAlertDays("-1"))
        assertNull(FormValidation.parseAlertDays("3.5"))
    }
}