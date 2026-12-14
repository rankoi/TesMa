package jp.rankoi.tesma

import jp.rankoi.tesma.domain.SubjectColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 教科色の正規化（移植側追加: 教科名管理）。
 * §4.2: color 空 → 既定 #007bff。16進（#RRGGBB / #RGB、# 任意）を検証・正規化する。
 */
class SubjectColorsTest {

    @Test
    fun emptyAndBlankReturnDefault() {
        assertEquals(SubjectColors.DEFAULT, SubjectColors.normalize(""))
        assertEquals(SubjectColors.DEFAULT, SubjectColors.normalize("   "))
        assertEquals(SubjectColors.DEFAULT, SubjectColors.normalize("#"))
    }

    @Test
    fun sixDigitHexIsKeptWithLeadingHash() {
        assertEquals("#FF0000", SubjectColors.normalize("#FF0000"))
        assertEquals("#FF0000", SubjectColors.normalize("FF0000"))
        assertEquals("#ff0000", SubjectColors.normalize("#ff0000"))
        assertEquals("#007bff", SubjectColors.normalize("007bff"))
    }

    @Test
    fun threeDigitHexIsExpanded() {
        assertEquals("#ff0000", SubjectColors.normalize("#f00"))
        assertEquals("#FFFFFF", SubjectColors.normalize("#FFF")) // 大文字は保持
        assertEquals("#000088", SubjectColors.normalize("008"))
    }

    @Test
    fun invalidReturnsNull() {
        assertNull(SubjectColors.normalize("#12345"))   // 5桁
        assertNull(SubjectColors.normalize("#1234567")) // 7桁
        assertNull(SubjectColors.normalize("#GG0000"))  // 不正文字
        assertNull(SubjectColors.normalize("hello"))
        assertNull(SubjectColors.normalize("#12 34"))   // 空白入り
    }
}