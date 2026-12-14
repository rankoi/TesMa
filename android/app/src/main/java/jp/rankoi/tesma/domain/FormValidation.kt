package jp.rankoi.tesma.domain

import java.time.LocalDate

/** 入力バリデーション（pure Kotlin・テスト可能）。 */
object FormValidation {

    /** 期限が今日より過去なら不可（§6.5: 「過去の日付は登録できません。」）。 */
    fun isPastDate(date: LocalDate, today: LocalDate): Boolean = date.isBefore(today)

    /**
     * alertDays 入力の解析。数値入力（min=0）に忠実:
     * 数字のみ・0以上なら値を返し、それ以外は null（登録ブロック）。
     */
    fun parseAlertDays(input: String): Int? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.all { it.isDigit() }) return null
        return trimmed.toIntOrNull()?.takeIf { it >= 0 }
    }
}