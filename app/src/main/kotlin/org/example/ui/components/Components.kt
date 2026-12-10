package org.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Скругление «пилюля» (999 в макете). */
val Pill = RoundedCornerShape(percent = 50)

// ---------------------------------------------------------------------------
// Чипы, кнопки, бейджи
// ---------------------------------------------------------------------------

/** Чип-переключатель: активный — заливка primary, неактивный — обводка. */
@Composable
fun FixChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Fix.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(Pill)
            .background(if (selected) c.primary else c.surface)
            .then(if (selected) Modifier else Modifier.border(1.dp, c.border, Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = FixType.bodyMedium,
            color = if (selected) c.onPrimary else c.text,
            maxLines = 1,
        )
    }
}

enum class FixButtonStyle { Primary, Secondary, Outline }

/**
 * Кнопка-пилюля. [large] — 48 dp (16/24 SemiBold), иначе компактная 40 dp (14/20).
 */
@Composable
fun FixButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FixButtonStyle = FixButtonStyle.Primary,
    large: Boolean = true,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = Fix.colors
    val (bg, fg) = when (style) {
        FixButtonStyle.Primary -> c.primary to c.onPrimary
        FixButtonStyle.Secondary -> c.surfaceMuted to c.text
        FixButtonStyle.Outline -> Color.Transparent to c.text
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = if (large) 48.dp else 40.dp)
            .clip(Pill)
            .background(bg)
            .then(if (style == FixButtonStyle.Outline) Modifier.border(1.5.dp, c.border, Pill) else Modifier)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(
                horizontal = if (large) 24.dp else 20.dp,
                vertical = if (large) 12.dp else 10.dp,
            ),
    ) {
        if (loading) {
            CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(
                text = text,
                style = if (large) FixType.subtitle else FixType.buttonSmall,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

enum class BadgeTone { Danger, Warning, Neutral, Info, Success }

@Composable
fun FixBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val c = Fix.colors
    val (bg, fg) = when (tone) {
        BadgeTone.Danger -> c.dangerContainer to c.danger
        BadgeTone.Warning -> c.warningContainer to c.warning
        BadgeTone.Neutral -> c.surfaceMuted to c.textSecondary
        BadgeTone.Info -> c.primaryContainer to c.link
        BadgeTone.Success -> c.successContainer to c.success
    }
    Text(
        text = text,
        style = FixType.captionMedium,
        color = fg,
        maxLines = 1,
        modifier = modifier
            .clip(Pill)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Переключатель 48×28 из макета. */
@Composable
fun FixToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Fix.colors
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(Pill)
            .background(if (checked) c.primary else c.border)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

// ---------------------------------------------------------------------------
// Текст с разделителями вместо «·»
// ---------------------------------------------------------------------------

/**
 * Строка из частей, разделённых тонкой вертикальной линией (вместо «·»).
 * Линия: 1 dp, высота ~0.9 от кегля, цвет текста с прозрачностью 40 %.
 */
@Composable
fun MetaRow(
    parts: List<String>,
    modifier: Modifier = Modifier,
    style: TextStyle = FixType.caption,
    color: Color = Fix.colors.textSecondary,
) {
    val items = parts.filter { it.isNotBlank() }
    val dividerHeight = if (style.fontSize.value >= 14f) 13.dp else 11.dp
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, part ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(dividerHeight)
                        .background(color.copy(alpha = 0.4f)),
                )
            }
            Text(
                text = part,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Поля ввода
// ---------------------------------------------------------------------------

/** Поле ввода: подпись 12/16 сверху и рамка 48 dp со скруглением 8. */
@Composable
fun FixInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val c = Fix.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = FixType.caption, color = c.textSecondary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = FixType.body.copy(color = c.text),
            cursorBrush = SolidColor(c.primary),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                InputFrame(focused = focused) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(placeholder, style = FixType.body, color = c.textTertiary, maxLines = 1)
                        }
                        inner()
                    }
                }
            },
        )
    }
}

/** Поле-выбор (только чтение): выглядит как [FixInput], по нажатию открывает список. */
@Composable
fun FixSelectField(
    label: String,
    value: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = FixType.caption,
) {
    val c = Fix.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, style = labelStyle, color = c.textSecondary)
        InputFrame(modifier = Modifier.clickable(onClick = onClick)) {
            Text(
                text = value ?: placeholder,
                style = FixType.body,
                color = if (value != null) c.text else c.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(FixIcons.Chev, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun InputFrame(
    modifier: Modifier = Modifier,
    focused: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val c = Fix.colors
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(c.surface)
            .border(if (focused) 2.dp else 1.dp, if (focused) c.primary else c.border, shape)
            .then(modifier)
            .padding(horizontal = 16.dp),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Заголовки, круглые кнопки, секции
// ---------------------------------------------------------------------------

/** Круглая серая кнопка 40 dp с иконкой (Поиск, Назад). */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = Fix.colors.surfaceMuted,
    tint: Color = Fix.colors.text,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Шапка подэкрана: круглая «Назад» + заголовок 20/28. */
@Composable
fun BackHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(FixIcons.Back, contentDescription = "Назад", onClick = onBack)
        Text(title, style = FixType.heading, color = Fix.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Подпись секции («Общие», «Критичность»): 12/16 Medium, вторичный цвет. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = FixType.captionMedium, color = Fix.colors.textSecondary, modifier = modifier)
}

/** Карточка с обводкой (инцидент, оповещение). */
@Composable
fun OutlinedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Fix.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Серая плашка (строка настроек, профиль, прогресс). */
@Composable
fun MutedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Fix.colors.surfaceMuted)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Круглый аватар с первой буквой имени. */
@Composable
fun Avatar(name: String?, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val c = Fix.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).clip(CircleShape).background(c.primary),
    ) {
        Text(
            text = name?.trim()?.firstOrNull()?.uppercase() ?: "?",
            style = if (size >= 44.dp) FixType.subtitle else FixType.captionMedium,
            color = c.onPrimary,
        )
    }
}

/** Заглушка состояния (загрузка / ошибка / пусто). */
@Composable
fun StateMessage(
    text: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    loading: Boolean = false,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = Fix.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (loading) CircularProgressIndicator(color = c.primary)
        Text(
            text = text,
            style = FixType.body,
            color = if (isError) c.danger else c.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            FixButton(actionText, onAction, style = FixButtonStyle.Outline, large = false)
        }
    }
}

// ---------------------------------------------------------------------------
// Нижняя панель вкладок
// ---------------------------------------------------------------------------

enum class MainTab(val label: String) { Cells("Ячейки"), Camera("Камера"), Incidents("Инциденты"), Alerts("Алерты"), Settings("Настройки") }

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.Cells -> FixIcons.Grid
    MainTab.Camera -> FixIcons.Camera
    MainTab.Incidents -> FixIcons.Alert
    MainTab.Alerts -> FixIcons.Bell
    MainTab.Settings -> FixIcons.Settings
}

/** Tab Bar из макета: 84 dp, верхняя граница, активная вкладка — ссылочный цвет.
 *  `availableTabs` ограничивает показываемые вкладки (зависит от роли пользователя). */
@Composable
fun FixTabBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    availableTabs: List<MainTab> = MainTab.entries.toList(),
    modifier: Modifier = Modifier,
) {
    val c = Fix.colors
    val tabs = if (availableTabs.isEmpty()) MainTab.entries.toList() else availableTabs
    // Если выбранная вкладка не в списке доступных — переключаемся на первую доступную.
    val effectiveSelected = if (tabs.contains(selected)) selected else tabs.first()
    Column(modifier = modifier.fillMaxWidth().background(c.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEach { tab ->
                val active = tab == effectiveSelected
                // Иконка активной вкладки — primary, подпись — link (как в макете).
                val iconTint = if (active) c.primary else c.textTertiary
                val labelColor = if (active) c.link else c.textTertiary
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(tab) },
                ) {
                    Icon(tab.icon(), contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                    Text(tab.label, style = FixType.captionMedium, color = labelColor, maxLines = 1)
                }
            }
        }
    }
}
