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
 * §9.6 の日付表記（0埋めなし）と §6.5 のバリデーション、issue #3 のリンク
 * スキーム検証のテスト。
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

    /** issue #3: リンクは http/https スキームのみ開く。 */
    @Test
    fun linkSchemeValidation() {
        // 許可: http / https（大文字・前後の空白も許容）
        assertTrue(FormValidation.isSafeLink("https://example.com"))
        assertTrue(FormValidation.isSafeLink("http://example.com/path?q=1#x"))
        assertTrue(FormValidation.isSafeLink("  HTTPS://Example.com  "))
        // 不可: 空・スキームなし
        assertFalse(FormValidation.isSafeLink(""))
        assertFalse(FormValidation.isSafeLink("   "))
        assertFalse(FormValidation.isSafeLink("example.com"))
        assertFalse(FormValidation.isSafeLink("://example.com"))
        // 不可: 危険なスキーム
        assertFalse(FormValidation.isSafeLink("file:///sdcard/note.txt"))
        assertFalse(FormValidation.isSafeLink("content://jp.rankoi.tesma.provider/x"))
        assertFalse(FormValidation.isSafeLink("intent://scan/#Intent;scheme=zxing;end"))
        assertFalse(FormValidation.isSafeLink("javascript:alert(1)"))
        assertFalse(FormValidation.isSafeLink("data:text/html,<script>alert(1)</script>"))
        assertFalse(FormValidation.isSafeLink("mailto:someone@example.com"))
        // 不可: スキームだけ・本体なし
        assertFalse(FormValidation.isSafeLink("https:"))
        assertFalse(FormValidation.isSafeLink("http:"))
        // 不可: スキームと // だけ・ホストなし（レビュー指摘: 不完全 URL）
        assertFalse(FormValidation.isSafeLink("https://"))
        assertFalse(FormValidation.isSafeLink("http://"))
        assertFalse(FormValidation.isSafeLink("https:///path"))
        // 許可: ホストのみ（パスなし）は妥当な URL として許可
        assertTrue(FormValidation.isSafeLink("https://a"))
        assertTrue(FormValidation.isSafeLink("https://example.com/path?query=1#frag"))
    }
}