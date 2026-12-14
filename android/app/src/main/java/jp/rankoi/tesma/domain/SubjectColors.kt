package jp.rankoi.tesma.domain

/**
 * 教科色の正規化（移植側追加: 教科名管理機能）。
 *
 * 本家 教科名管理 の color 列は 16進カラー（#RRGGBB）。空は既定 #007bff（§4.2）。
 * 学年変更対応で教科の追加・編集・削除ができるよう、入力値を検証・正規化する。
 */
object SubjectColors {

    /** 本家既定色（§4.2: color 空 → #007bff）。 */
    const val DEFAULT = "#007bff"

    /**
     * 入力を #RRGGBB に正規化。
     * - 空（trim 後）→ DEFAULT
     * - #RGB / #RRGGBB（先頭の # は任意）→ #RRGGBB（3桁は各桁を2倍に展開）
     * - 不正な文字列 → null（保存ブロック）
     */
    fun normalize(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return DEFAULT
        val body = trimmed.removePrefix("#")
        if (body.isEmpty()) return DEFAULT
        if (!body.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) return null
        return when (body.length) {
            6 -> "#$body"
            3 -> {
                val sb = StringBuilder(7)
                sb.append('#')
                for (c in body) {
                    sb.append(c)
                    sb.append(c)
                }
                sb.toString()
            }
            else -> null
        }
    }
}