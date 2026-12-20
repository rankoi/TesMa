package jp.rankoi.tesma.domain

import jp.rankoi.tesma.data.model.Task
import java.time.LocalDate

/**
 * 通知判定ルール。
 *
 * issue #6: 従来の 1 回バッチ通知（既定 07:00）を**朝 / 夕方の 2 スロット**に分割し、
 * スロットごとに通知内容を変える:
 *  - 朝: 期限まであとN日 + テスト2日前（当日・過去は通知しない — 本家 §7.1 忠実）
 *  - 夕: 前日の項目（「提出前日」「テスト前日」）+ 「今夜カバンに入れて準備」の文言
 *
 * 根拠（issue #6）: 「朝通知するのと夜通知するのでは少し意味が変わってくる。
 * 翌日提出の課題に前日にカバンに入れたかを聞くのはあまり意味がない」。
 * 前日リマインドは準備の時間（夕方）に届くようになった。
 *
 * レビュー判断（issue #6）: issue #6 で新設していた「本日提出」「本日実施」（当日通知）は
 * 削除した。本家 §7.1 は diffDays <= 0 を通知しない（当日・過去は通知しない）が忠実。
 *
 * 実行基準（AGENTS.md §7.2）: `today` は Worker 実行日の LocalDate.now()。
 * WorkManager の周期通知は Doze 等により遅延することがあり、判定は常に実行日基準で行う。
 *
 * alertDays は**生値**を使う（本家 row[4] をそのまま比較。0 はどの diffDays にも一致しない）。
 * Discord 向けの Markdown `**` / `*` は §7.2 に従い除去したプレーンテキストとする。
 */
object AlertRules {

    /** 通知スロット（issue #6）。 */
    enum class Slot { MORNING, EVENING }

    /** 完了済みタスクの接頭辞（`✅ **[完了済]**` の Markdown 除去版）。 */
    const val COMPLETED_PREFIX = "✅ [完了済] "

    /** 完了済みタスクの接尾辞（`💡 *...*` の Markdown 除去版）。 */
    const val COMPLETED_SUFFIX =
        "\n💡 バッチリ終わっていますね！当日に忘れないよう、早めにカバンに入れて準備しておきましょう！"

    /** 項目区切り（本家 `"\n\n-----------------\n\n"`、ダッシュ17個）。 */
    val BATCH_SEPARATOR = "\n\n" + "-".repeat(17) + "\n\n"

    /** 朝バッチのタイトル（`📢 **本日のTesMaリマインド**` の Markdown 除去版）。 */
    const val BATCH_TITLE = "📢 本日のTesMaリマインド"

    /** 朝バッチ末尾の挨拶。 */
    const val BATCH_TAIL = "\n\n今日も頑張りましょう！"

    /** 夕バッチのタイトル（issue #6）。 */
    const val EVENING_TITLE = "🎒 明日のTesMaリマインド"

    /** 夕バッチ末尾の挨拶（issue #6）。 */
    const val EVENING_TAIL = "\n\n明日も頑張りましょう！"

    /**
     * 夕方の「前日」準備文言（issue #6）。未完了項目の末尾に追加する。
     * 完了済みには 💡 接尾辞（カバン文言入り）があるため追加しない。
     */
    const val EVENING_PREP_LINE = "\n🎒 今夜カバンに入れて準備しておきましょう！"

    data class Item(
        val alertType: String,
        val subject: String,
        val type: String,
        val content: String,
        val deadline: LocalDate,
        val completed: Boolean
    )

    /**
     * 1行×スロット分の判定。通知しない場合は null。
     * - 提出済みタスクは通知しない（issue #5: 提出したものはリマインドしない）
     * - 朝（MORNING）:
     *   - テスト: 2日前 → 「⚠️ 【テスト2日前】」 / alertDays → 「🔔 【テストまであとN日】」
     *   - 課題・その他: alertDays → 「🔔 【期限まであとN日】」
     *   - 当日（days==0）・過去は通知しない（本家 §7.1 忠実。レビュー判断で「本日」通知は削除）
     *   - 前日（days==1）は夕通知の担当のため朝では通知しない（二重通知を避ける）
     * - 夕（EVENING）:
     *   - diffDays == 1（前日）→ 「🚨 【提出前日】」/「🚨 【テスト前日】」
     * 完了済みも対象（item.completed で本文装飾を変える）。
     */
    fun itemFor(task: Task, today: LocalDate, slot: Slot): Item? {
        // issue #5: 提出済みタスクはリマインドの対象外（submitted フラグ・status と独立）
        if (task.isSubmitted) return null
        val diff = TaskDisplayLogic.diffDays(today, task.deadline)
        val days = diff.toInt()
        val alertType: String = when (slot) {
            Slot.MORNING -> when {
                task.isQuiz && days == 2 -> "⚠️ 【テスト2日前】"
                // 前日（days==1）は夕通知の担当。alertDays==1 の場合もここで一致させない
                days > 1 && days == task.alertDays ->
                    if (task.isQuiz) "🔔 【テストまであと${days}日】" else "🔔 【期限まであと${days}日】"
                else -> return null
            }
            Slot.EVENING -> when {
                days == 1 -> if (task.isQuiz) "🚨 【テスト前日】" else "🚨 【提出前日】"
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

    /**
     * バッチ本文: 項目をセパレータで結合 + 末尾の挨拶。
     * issue #6: 夕バッチは未完了項目に準備文言（[EVENING_PREP_LINE]）を付け、
     * 末尾挨拶も夕版を使う。
     */
    fun batchBody(items: List<Item>, slot: Slot = Slot.MORNING): String {
        val body = items.joinToString(BATCH_SEPARATOR) { item ->
            val message = itemMessage(item)
            if (slot == Slot.EVENING && !item.completed) message + EVENING_PREP_LINE else message
        }
        return body + if (slot == Slot.EVENING) EVENING_TAIL else BATCH_TAIL
    }
}