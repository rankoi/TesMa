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

    /**
     * リンクを外部ブラウザで開いてよいかのスキーム検証（issue #3）。
     * http/https のみ許可する。file://・content://・intent://・javascript:・
     * スキームなし（例: "example.com"）などはすべて不可。
     * "https://" のようにホストがない文字列も不可（レビュー指摘: 不完全 URL の排除）。
     */
    fun isSafeLink(url: String): Boolean {
        val trimmed = url.trim()
        val schemeEnd = trimmed.indexOf(':')
        // スキームがない・空のスキーム（"://..."）は不可
        if (schemeEnd <= 0) return false
        val scheme = trimmed.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return false
        // "https:" のように本体が空の文字列も不可
        if (trimmed.length <= schemeEnd + 1) return false
        // "scheme://host/..." 形式であり、host が空でないこと
        // （"https://"・"http://"・"https:///path" は不可）
        val afterScheme = trimmed.substring(schemeEnd + 1)
        if (!afterScheme.startsWith("//")) return false
        val host = afterScheme.substring(2)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        return host.isNotEmpty()
    }
}