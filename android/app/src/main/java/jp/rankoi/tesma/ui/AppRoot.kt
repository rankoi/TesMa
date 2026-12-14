package jp.rankoi.tesma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.rankoi.tesma.ui.add.AddScreen
import jp.rankoi.tesma.ui.components.AppDialogHost
import jp.rankoi.tesma.ui.components.EditDialogHost
import jp.rankoi.tesma.ui.components.SettingsDialogHost
import jp.rankoi.tesma.ui.home.HomeScreen
import jp.rankoi.tesma.ui.list.ListScreen
import jp.rankoi.tesma.ui.subjects.SubjectEditorDialogHost
import jp.rankoi.tesma.ui.subjects.SubjectsScreen
import jp.rankoi.tesma.ui.theme.Background

/** 3画面 SPA のルート（§6.2）+ 教科名管理（移植側追加）。 */
@Composable
fun AppRoot(vm: AppViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize().background(Background)) {
        when (state.screen) {
            Screen.Home -> HomeScreen(vm)
            Screen.List -> ListScreen(vm)
            is Screen.Add -> AddScreen(vm)
            Screen.Subjects -> SubjectsScreen(vm)
        }

        // オーバーレイ（§6.5）
        AppDialogHost(dialog = state.dialog) { vm.onDialogResult(it) }
        EditDialogHost(edit = state.edit, vm = vm)
        SettingsDialogHost(visible = state.settingsVisible, vm = vm)
        SubjectEditorDialogHost(editor = state.subjectEditor, vm = vm)
    }

    // List / Add / Subjects でのシステム戻る → ホーム（Home では既定動作＝終了）
    BackHandler(enabled = state.screen != Screen.Home) {
        vm.goHome()
    }
}