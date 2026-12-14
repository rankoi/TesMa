package jp.rankoi.tesma.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** subjects テーブル。元 教科名管理 に対応（name が主キー）。 */
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val name: String,
    val color: String
)