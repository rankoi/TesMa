package jp.rankoi.tesma.domain

import jp.rankoi.tesma.data.model.Task
import java.time.LocalDate

/**
 * 通知判定ルール。本家 checkAndSendAlerts()（§7.1）に忠実。
 * Discord 向けの Markdown `**` / `*` は §7.2 に従い除去したプレーンテキストとする。
 * alertDays は**生値**を使う（本家 row[4] をそのまま比較。0 はどの diffDays にも一致しない）。
 */
object AlertRules {

    /** 完了済みタスクの接頭辞（`✅ **[完了済]**` の Markdown 除去版）。 */
    const val COMPLETED_PREFIX = "✅ [完了済] "

    /** 完了済みタスクの接尾辞（`💡 *...*` の Markdown 除去版）。 */
    const val COMPLETED_SUFFIX =
        "\n💡 バッチリ終わっていますね！当日に忘れないよう、早めにカバンに入れて準備しておきましょう！"

    /** 項目区切り（本家 `"\n\n-----------------\n\n"`、ダッシュ17個）。 */
    val BATCH_SEPARATOR = "\n\n" + "-".repeat(17) + "\n\n"

    /** バッチ通知のタイトル（`📢 **本日のTesMaリマインド**` の Markdown 除去版）。 */
    const val BATCH_TITLE = "📢 本日のTesMaリマインド"

    /** バッチ末尾の挨拶。 */
    const val BATCH_TAIL = "\n\n今日も頑張りましょう！"

    data class Item(
        val alertType: String,
        val subject: String,
        val type: String,
        val content: String,
        val deadline: LocalDate,
        val completed: Boolean
    )

    /**
     * 1行分の判定。通知しない場合は null。
     * - 提出済みタスクは通知しない（issue #5: 提出したものはリマインドしない）
     * - diffDays <= 0（当日・過去）は通知しない
     * - テスト: 1日前 → 「🚨 【テスト前日】」 / 2日前 → 「⚠️ 【テスト2日前】」 / alertDays → 「🔔 【テストまであとN日】」
     * - 課題・その他: 1日前 → 「🚨 【提出前日】」 / alertDays → 「🔔 【期限まであとN日】」
     * 完了済みも対象（item.completed で本文装飾を変える）。
     */
    fun itemFor(task: Task, today: LocalDate): Item? {
        if (task.isSubmitted) return null
        val diff = TaskDisplayLogic.diffDays(today, task.deadline)
        if (diff <= 0) return null
        val days = diff.toInt()
        val alertDays = task.alertDays
        val alertType: String = when {
            task.isQuiz -> when {
                days == 1 -> "🚨 【テスト前日】"
                days == 2 -> "⚠️ 【テスト2日前】"
                days == alertDays -> "🔔 【テストまであと${days}日】"
                else -> return null
            }
            else -> when {
                days == 1 -> "🚨 【提出前日】"
                days == alertDays -> "🔔 【期限まであと${days}日】"
                else -> return null
            }
        }
        return Item(alertType, task.subject, task.type, task.content, task.deadline, task.isCompleted)
    }

    /** 1項目分のメッセージ。期限は YYYY/M/D・0埋めなし（§9.6）。 */
    fun itemMessage(item: Item): String {
        val dStr = DateFormats.slash(item.deadline)
        val body = "${item.alertType}\n${item.subject} (${item.type})\n内容: ${item.content}\n期限: ${dStr}"
        return if (item.completed) "$COMPLETED_PREFIX$body$COMPLETED_SUFFIX" else body
    }

    /** バッチ本文: 項目をセパレータで結合 + 末尾の挨拶。 */
    fun batchBody(items: List<Item>): String =
        items.joinToString(BATCH_SEPARATOR) { itemMessage(it) } + BATCH_TAIL
}