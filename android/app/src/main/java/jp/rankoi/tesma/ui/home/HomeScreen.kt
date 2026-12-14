package jp.rankoi.tesma.ui.home

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import jp.rankoi.tesma.R
import jp.rankoi.tesma.data.model.TaskType
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.components.rememberPressScale
import jp.rankoi.tesma.ui.theme.Background
import jp.rankoi.tesma.ui.theme.OnPrimary
import jp.rankoi.tesma.ui.theme.OnSecondaryContainer
import jp.rankoi.tesma.ui.theme.OnSurfaceVariant
import jp.rankoi.tesma.ui.theme.Primary
import jp.rankoi.tesma.ui.theme.PrimaryContainer
import jp.rankoi.tesma.ui.theme.SecondaryContainer
import jp.rankoi.tesma.ui.theme.TertiaryContainer

/** ① ホーム（§6.2①）。 */
@Composable
fun HomeScreen(vm: AppViewModel) {
    val wide = LocalConfiguration.current.screenWidthDp >= 768

    Box(modifier = Modifier.fillMaxSize().background(Background)) {
        BackgroundDecor()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // タイトル「TesMa」（primary、text-6xl〜7xl、extrabold）。
                Text(
                    text = stringResource(R.string.app_name),
                    color = Primary,
                    fontSize = if (wide) 72.sp else 60.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.025).em
                )
                // タグライン（home_tagline）は 2026-12-14 のユーザー指示で削除
            }

            Spacer(Modifier.height(64.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 主ボタン「一覧を見る」（h-80px、rounded-full、グラデーション 135deg、max-w-340px）。
                val (mainIs, mainMod) = rememberPressScale()
                Box(
                    modifier = mainMod
                        .fillMaxWidth()
                        .widthIn(max = 340.dp)
                        .height(80.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Primary, PrimaryContainer)))
                        .shadow(
                            6.dp,
                            CircleShape,
                            ambientColor = Primary.copy(alpha = 0.1f),
                            spotColor = Primary.copy(alpha = 0.1f)
                        )
                        .clickable(interactionSource = mainIs, indication = null) {
                            vm.goToList()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_visibility),
                            contentDescription = null,
                            tint = OnPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            stringResource(R.string.home_view_list),
                            color = OnPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 補助ボタン2つ（grid 2列、gap-5、h-72px、rounded-2xl、secondary-container）。
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 340.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    HomeAuxButton(
                        iconRes = R.drawable.ic_add_task,
                        label = stringResource(R.string.home_add_assignment),
                        modifier = Modifier.weight(1f),
                        onClick = { vm.openAdd(TaskType.ASSIGNMENT) }
                    )
                    HomeAuxButton(
                        iconRes = R.drawable.ic_quiz,
                        label = stringResource(R.string.home_add_quiz),
                        modifier = Modifier.weight(1f),
                        onClick = { vm.openAdd(TaskType.QUIZ) }
                    )
                }

                // 教科名管理への入口（移植側追加: 学年変更時にも教科を差し替えられるように）。
                HomeAuxButton(
                    iconRes = R.drawable.ic_book_5,
                    label = stringResource(R.string.home_manage_subjects),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 340.dp),
                    onClick = { vm.goToSubjects() }
                )
            }
        }

        // フッター（全画面共通、最下部）。
        Text(
            text = stringResource(R.string.footer_copyright),
            color = OnSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(vertical = 24.dp)
        )
    }
}

@Composable
private fun HomeAuxButton(
    iconRes: Int,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val (interactionSource, scaleModifier) = rememberPressScale()
    Box(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SecondaryContainer)
            .clickable(
                interactionSource = interactionSource, indication = null,
                onClick = onClick
            )
            .then(scaleModifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = OnSecondaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Text(
                label,
                color = OnSecondaryContainer,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** §6.1: 背景装飾 — ボカシ円2つ（右上 400px primary/5、左下 300px tertiary-container/20）。 */
@Composable
private fun BackgroundDecor() {
    val blurAllowed = Build.VERSION.SDK_INT >= 31
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 30.dp, y = (-30).dp)
                .size(400.dp)
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.05f))
                .then(if (blurAllowed) Modifier.blur(60.dp) else Modifier)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = 30.dp)
                .size(300.dp)
                .clip(CircleShape)
                .background(TertiaryContainer.copy(alpha = 0.2f))
                .then(if (blurAllowed) Modifier.blur(50.dp) else Modifier)
        )
    }
}