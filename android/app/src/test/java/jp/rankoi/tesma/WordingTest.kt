package jp.rankoi.tesma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * §6.6 文言一覧の差分テスト + §11-1/-2（INTERNET 権限なし・Google 依存ゼロ）の機械的検査。
 * 作業ディレクトリは app モジュール（Gradle の単体テスト慣例）。
 */
class WordingTest {

    private val mainDir = File("src/main")

    private fun loadStringValues(): Set<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(mainDir, "res/values/strings.xml"))
        val values = mutableSetOf<String>()
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            // Android リソースの \n エスケープを改変換して比較する
            values += nodes.item(i).textContent.replace("\\n", "\n")
        }
        return values
    }

    /**
     * §6.6 の文言一覧（原文）。N は %1$d に相当。
     * 2026-12-14 ユーザー指示: タグライン・一覧説明文・追加画面説明文×2・教科名管理説明文の
     * 5 項目を削除（strings.xml 側も削除済み）、フッターを noriki → rankoi に変更。
     * それ以外は原文どおり部分集合検査する。
     */
    private val expectedWording = listOf(
        "TesMa - スマートな課題管理",
        "一覧を見る",
        "課題を登録",
        "小テストを登録",
        "課題一覧",
        "データを読み込み中...",
        "現在登録されているタスクはありません。",
        "ホーム画面から新しく追加してみましょう。",
        "課題を追加",
        "小テストを追加",
        "登録が完了しました！続けて入力できます。",
        "期限・実施日",
        "教科名",
        "内容",
        "範囲",
        "何日前に警告する？",
        "日前",
        "リンク (任意)",
        "メモ (任意)",
        "読込中...",
        "選択してください",
        "例：問題集 P20〜25",
        "例：第3章〜第5章",
        "https://example.com",
        "補足事項があれば入力してください",
        "登録する",
        "登録中...",
        "保存",
        "保存中...",
        "編集",
        "完了",
        "対策完了",
        "完了を取り消す",
        // issue #5（移植側追加）: 提出は完了と独立したアクション
        "提出",
        "提出を取り消す",
        "処理中...",
        "ホームに戻る",
        "戻る",
        "あと N 日",
        "本日！",
        "期限切れ (N日超過)",
        "完了済み",
        "対策完了済み",
        // issue #5（移植側追加）: 提出済みバッジ
        "提出済み",
        "内容",
        "範囲",
        "期限",
        "実施日",
        "メモ",
        "関連リンクを開く",
        "確認",
        "エラー",
        "通信エラー",
        "完了を取り消す",
        "このタスクを「未完了」に戻しますか？",
        "タスクの削除",
        "本当にこのタスクを削除しますか？\n一度削除すると元に戻せません。",
        "過去の日付は登録できません。",
        "OK",
        "キャンセル",
        "© 2026 rankoi All rights reserved."
    )

    @Test
    fun wordingListMatchesStringsXml() {
        val values = loadStringValues()
        // %1$d を N に正規化して §6.6 と照合する
        val normalized = values.map { it.replace("%1\$d", "N") }.toSet()
        val missing = expectedWording.filter { it !in normalized }
        assertTrue("文言が不足: $missing", missing.isEmpty())
    }

    @Test
    fun manifestHasNoInternetPermission() {
        val manifest = File(mainDir, "AndroidManifest.xml").readText()
        assertFalse("INTERNET 権限は宣言してはいけない（§2.4）", manifest.contains("android.permission.INTERNET"))
        assertTrue("通知権限は宣言する（§7.2）", manifest.contains("android.permission.POST_NOTIFICATIONS"))
    }

    @Test
    fun noGooglePlayServicesDependencies() {
        val appBuild = File("build.gradle.kts").readText()
        assertFalse(appBuild.contains("play-services"))
        assertFalse(appBuild.contains("google-play"))
        assertFalse(appBuild.contains("gms"))
        // Google 連携ライブラリは追加しない（§2.2）
    }
}