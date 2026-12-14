package jp.rankoi.tesma.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val createdAt: Long,
    val content: String
)