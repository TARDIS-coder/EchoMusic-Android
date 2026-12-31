package com.echomusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.echomusic.android.ui.theme.glassBackground

/**
 * 2.2.0：全应用统一的玻璃按钮 / 玻璃输入框。
 *
 * 仍复用 Material3 的 Button / OutlinedTextField 语义（点击、无障碍、禁用态、键盘行为不变），
 * 只把它们的实心容器替换成 [glassBackground]：磨砂玻璃下走自绘玻璃，液态模式下实时采样背景并折射。
 */

/** 主操作按钮：主题色玻璃胶囊（比普通玻璃更实一点，保证按钮足够醒目）。 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier
            .glassBackground(shape, strong = true, elevation = 8.dp)
            .background(colors.primary.copy(alpha = if (enabled) 0.58f else 0.16f), shape),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = colors.onPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
        ),
        elevation = null,
        contentPadding = contentPadding,
        content = content,
    )
}

/** 次操作按钮：浅色玻璃胶囊 + 一层很淡的主题色。 */
@Composable
fun GlassTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .glassBackground(shape, light = true, elevation = 6.dp)
            .background(colors.primary.copy(alpha = if (enabled) 0.10f else 0.03f), shape),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.onSecondaryContainer,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
        ),
        elevation = null,
        contentPadding = contentPadding,
        content = content,
    )
}

/** 轻量操作按钮：只有浅色玻璃壳与主题色文字。 */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.glassBackground(shape, light = true, elevation = 6.dp),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.primary,
            disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
        ),
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * 玻璃输入框：把 OutlinedTextField 的容器与描边透明化，外框交给 [glassBackground]。
 * [useGlass] = false 用于本身已经坐在玻璃条里的输入框（避免玻璃叠玻璃），
 * 此时只移除 Material 的实心底色与边框，让外层玻璃透出来。
 */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    shape: Shape = RoundedCornerShape(22.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    useGlass: Boolean = true,
) {
    val colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        disabledBorderColor = Color.Transparent,
        cursorColor = MaterialTheme.colorScheme.primary,
    )
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = if (useGlass) {
            modifier.glassBackground(shape, light = true, elevation = 6.dp)
        } else {
            modifier
        },
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        colors = colors,
    )
}
