package jp.rankoi.tesma.data.model

import java.time.LocalDate

/**
 * タスク（ドメインモデル）。元 タスクDB の1行に対応する。
 *
 * 注意（§9.1）: alertDays は入力された**生値**を保持する。
 * UI 側では 0 を 3 として扱う（本家 getTasks の `Number(v) || 3` に忠実）。
 * 通知側では生値をそのまま使う（本家 checkAndSendAlerts の row[4] に忠実）。
 */
data class Task(
    val id: String,
    val subject: String,
    val type: String,        // "課題" または "テスト"（原文字列をそのまま保持）
    val deadline: LocalDate, // 期限・実施日（時刻は 00:00）
    val alertDays: Int,      // 生値
    val link: String,
    val memo: String,
    val status: String,      // "未完了" / "完了"
    val submitted: Boolean = false, // issue #5: 提出フラグ（status と独立なフラグ。レビュー指摘で分割）
    val createdAt: Long,     // 登録日時（epoch millis）
    val content: String,
    val customColor: String  // 教科色（JOIN 付与。見つからなければ #007bff）
) {
    val isQuiz: Boolean get() = type == TYPE_QUIZ
    val isCompleted: Boolean get() = status == STATUS_COMPLETED
    val isSubmitted: Boolean get() = submitted

    companion object {
        const val STATUS_PENDING = "未完了"
        const val STATUS_COMPLETED = "完了"
        const val TYPE_ASSIGNMENT = "課題"
        const val TYPE_QUIZ = "テスト"
    }
}
