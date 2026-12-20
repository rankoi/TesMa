package jp.rankoi.tesma.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

/**
 * tasks テーブル。元 タスクDB の列 A〜J に対応する。
 * deadline は "yyyy-MM-dd" 文字列（時刻 00:00 基準）。alertDays は生値（§9.1）。
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val type: String,
    val deadline: String,
    val alertDays: Int,
    val link: String,
    val memo: String,
    val status: String,
    /** issue #5: 提出フラグ（v2 で追加。§8 データ保全のため ALTER TABLE で移行）。 */
    @ColumnInfo(name = "submitted", defaultValue = "0") val submitted: Boolean,
    val createdAt: Long,
    val content: String
)
