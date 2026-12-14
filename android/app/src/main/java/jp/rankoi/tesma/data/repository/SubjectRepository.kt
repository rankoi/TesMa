package jp.rankoi.tesma.data.repository

import jp.rankoi.tesma.data.local.SubjectDao
import jp.rankoi.tesma.data.local.SubjectEntity
import jp.rankoi.tesma.data.model.Subject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 教科リポジトリ。元 getSubjects() に対応。
 * name 空除外・color 空なら #007bff はインポート時（SeedImporter）に適用済み。
 */
class SubjectRepository(private val subjectDao: SubjectDao) {

    fun observeAll(): Flow<List<Subject>> =
        subjectDao.observeAll().map { list -> list.map { Subject(it.name, it.color) } }

    suspend fun getAll(): List<Subject> = subjectDao.getAll().map { Subject(it.name, it.color) }

    suspend fun count(): Int = subjectDao.count()

    suspend fun insertAll(subjects: List<Subject>) =
        subjectDao.insertAll(subjects.map { SubjectEntity(it.name, it.color) })

    /** 教科の追加（移植側追加: 教科名管理）。 */
    suspend fun insert(subject: Subject) =
        subjectDao.insert(SubjectEntity(subject.name, subject.color))

    /** 色のみ更新（移植側追加: 教科名管理）。 */
    suspend fun updateColor(name: String, color: String) =
        subjectDao.updateColor(name, color)

    /** 教科名・色を更新（移植側追加: 教科名管理）。既存タスクの教科名は変更されない。 */
    suspend fun rename(oldName: String, newName: String, color: String) =
        subjectDao.rename(oldName, newName, color)

    /** 教科の削除（移植側追加: 教科名管理）。参照タスクは残る（色は既定に）。 */
    suspend fun delete(name: String) =
        subjectDao.deleteByName(name)

    /** 同名の教科が既に存在するか（重複チェック用）。 */
    suspend fun exists(name: String): Boolean =
        subjectDao.countByName(name) > 0
}