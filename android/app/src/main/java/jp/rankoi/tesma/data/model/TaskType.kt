package jp.rankoi.tesma.data.model

/** 追加画面の種別選択（ナビゲーション用）。タスク本体の type は原文字列をそのまま使う。 */
enum class TaskType(val raw: String) {
    ASSIGNMENT("課題"),
    QUIZ("テスト");

    companion object {
        fun fromRaw(value: String): TaskType = entries.firstOrNull { it.raw == value } ?: ASSIGNMENT
    }
}