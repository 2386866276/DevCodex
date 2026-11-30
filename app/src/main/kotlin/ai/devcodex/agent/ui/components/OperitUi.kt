package ai.devcodex.agent.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Operit 风格统一外壳组件。
 * 配色全部取自当前 MaterialTheme，布局与结构对齐 Operit：
 * 顶部彩色栏 + 副栏（头像/环形进度）+ 全宽内容 + 悬浮滚动条/回到底部。
 */

@Composable
fun OperitTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) navigationIcon()
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) subtitle()
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

@Composable
fun OperitChatSubHeader(
    name: String,
    progress: Int,
    onHistory: () -> Unit,
    avatar: @Composable () -> Unit,
    onNameClick: (() -> Unit)? = null,
    contextUsed: Long = 0L,
    contextMax: Long = 0L,
    inputTokens: Long = 0L,
    outputTokens: Long = 0L,
) {
    var showStats by remember { mutableStateOf(false) }
    val ringColor = when {
        progress > 90 -> MaterialTheme.colorScheme.error
        progress > 75 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onHistory) {
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = "历史会话",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                avatar()
                Spacer(Modifier.width(8.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = onNameClick != null) { onNameClick?.invoke() }
                        .padding(vertical = 6.dp),
                )
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { showStats = !showStats },
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            progress = { progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxSize().padding(3.dp),
                            strokeWidth = 3.dp,
                            color = ringColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        )
                        Text(
                            progress.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = ringColor,
                        )
                    }
                    DropdownMenu(
                        expanded = showStats,
                        onDismissRequest = { showStats = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("上下文窗口：${fmtTok(contextUsed)} / ${fmtTok(contextMax)}") },
                            onClick = {}, enabled = false,
                        )
                        DropdownMenuItem(
                            text = { Text("输入：${fmtTok(inputTokens)} tokens") },
                            onClick = {}, enabled = false,
                        )
                        DropdownMenuItem(
                            text = { Text("输出：${fmtTok(outputTokens)} tokens") },
                            onClick = {}, enabled = false,
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "总计：${fmtTok(inputTokens + outputTokens)} tokens",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            },
                            onClick = {}, enabled = false,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        }
    }
}

private fun fmtTok(n: Long): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 1_000 -> "%.1fk".format(n / 1_000.0)
    else -> n.toString()
}

/** Operit 右侧细滚动条（纯展示，跟随 LazyListState）。 */
@Composable
fun OperitScrollRail(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val total = state.layoutInfo.totalItemsCount
    if (total <= 0) return
    val visible = state.layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return
    val first = visible.first().index
    val last = visible.last().index
    val visibleCount = (last - first + 1).coerceIn(1, total)
    val rawProgress = first.toFloat() / (total - visibleCount).coerceAtLeast(1).toFloat()
    val progress = rawProgress.coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    Canvas(
        modifier
            .width(12.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp),
    ) {
        val trackWidth = 3.dp.toPx()
        val left = size.width - trackWidth
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(left, 0f),
            size = Size(trackWidth, size.height),
            cornerRadius = CornerRadius(trackWidth / 2f),
        )
        val thumbHeight = (size.height * visibleCount / total).coerceAtLeast(28.dp.toPx())
        val maxTop = (size.height - thumbHeight).coerceAtLeast(0f)
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(left, maxTop * progress),
            size = Size(trackWidth, thumbHeight),
            cornerRadius = CornerRadius(trackWidth / 2f),
        )
    }
}

@Composable
fun OperitJumpToBottomButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(40.dp),
    ) {
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "回到底部", Modifier.size(22.dp))
    }
}

/** Operit 风格分组卡片，供设置/提供商/插件等页面统一使用。 */
@Composable
fun OperitSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            content = content,
        )
    }
}

/** Operit 风格页内分区标题。 */
@Composable
fun OperitSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp),
    )
}

/** 备用颜色，避免暗色主题下纯白/纯黑硬编码。 */
@Composable
internal fun operitDividerColor(): Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
