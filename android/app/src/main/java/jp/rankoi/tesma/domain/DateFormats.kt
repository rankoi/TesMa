package jp.rankoi.tesma.domain

import java.time.LocalDate

/** 日付の表記ユーティリティ。 */
object DateFormats {

    /** ISO 形式 yyyy-MM-dd（保存・交換用）。 */
    fun iso(date: LocalDate): String = date.toString()

    fun parseIso(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()

    /** カードの期限表記: YYYY年M月D日（**0埋めなし**、§9.6）。 */
    fun yearMonthDay(date: LocalDate): String = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

    /** 通知の期限表記: YYYY/M/D（**0埋めなし**、§9.6）。 */
    fun slash(date: LocalDate): String = "${date.year}/${date.monthValue}/${date.dayOfMonth}"
}