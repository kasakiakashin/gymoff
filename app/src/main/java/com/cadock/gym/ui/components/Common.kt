package com.cadock.gym.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cadock.gym.ui.theme.Accent
import com.cadock.gym.ui.theme.AccentContainer
import com.cadock.gym.ui.theme.BadgeBg
import com.cadock.gym.ui.theme.BadgeBorder
import com.cadock.gym.ui.theme.Card
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.Ink
import com.cadock.gym.ui.theme.Line
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.theme.Soft
import com.cadock.gym.ui.theme.TextPrimary
import com.cadock.gym.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

/** "40" se piso = teto, senão "40–50". */
fun fmtLoadRange(min: Double, max: Double): String = if (min == max) fmtKg(min) else "${fmtKg(min)}–${fmtKg(max)}"

fun fmtKg(v: Double): String {
    val r = (v * 100).roundToInt() / 100.0
    return if (r % 1.0 == 0.0) r.toLong().toString() else String.format(Locale("pt", "BR"), "%.2f", r).trimEnd('0').trimEnd(',')
}

fun fmtDuration(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "${h}h%02d".format(m) else "%d:%02d".format(m, s)
}

fun fmtRange(min: Int, max: Int) = if (min == max) "$min" else "$min-$max"

@Composable
fun GymCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    // Separação por tom de superfície; borda só quando o chamador pede (ex.: destaque)
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(Card)
            .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun BigButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = Emerald,
    content: Color = Ink,
    enabled: Boolean = true,
    height: Int = 52,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content, disabledContainerColor = Card2),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp))
            Box(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Soft, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(Card2)
            .border(1.dp, Line, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = if (enabled) color else Muted)
            Box(Modifier.width(6.dp))
        }
        Text(text, color = if (enabled) color else Muted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
fun SelectChip(text: String, selected: Boolean, selectedColor: Color = Color.White, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    // Selecionado: superfície clara sóbria (ou tom suave da cor pedida); sem preenchimento berrante
    val tint = if (selectedColor == Color.White) TextPrimary else selectedColor
    Box(
        Modifier
            .height(34.dp)
            .clip(shape)
            .background(if (selected) tint.copy(alpha = 0.12f) else Card2)
            .border(1.dp, if (selected) tint.copy(alpha = 0.55f) else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) tint else Soft, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Stepper grande para uso com uma mão: [-] valor [+]. Tocar no valor abre o teclado numérico. */
@Composable
fun Stepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    onValueClick: (() -> Unit)? = null,
    height: Int = 40,
    valueColor: Color = TextPrimary,
    /** Largura de cada botão; menor na tabela de séries para sobrar espaço para o número. */
    buttonWidth: Int = 36,
) {
    val shape = RoundedCornerShape(10.dp)
    val haptic = LocalHapticFeedback.current
    Row(modifier.height(height.dp).clip(shape).background(Card2), verticalAlignment = Alignment.CenterVertically) {
        StepBtn(Icons.Rounded.Remove, "Diminuir", buttonWidth) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onMinus() }
        Box(
            Modifier.weight(1f).fillMaxHeight().then(if (onValueClick != null) Modifier.clickable(onClick = onValueClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            FitText(value, 16.sp, FontWeight.Bold, valueColor)
        }
        StepBtn(Icons.Rounded.Add, "Aumentar", buttonWidth) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPlus() }
    }
}

@Composable
private fun RowScope.StepBtn(icon: ImageVector, desc: String, width: Int, onClick: () -> Unit) {
    Box(
        Modifier.width(width.dp).fillMaxHeight().clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = TextSecondary, modifier = Modifier.size(18.dp)) }
}

@Composable
fun NumberInputDialog(title: String, initial: String, decimal: Boolean, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || (decimal && (c == ',' || c == '.')) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
                textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                text.replace(',', '.').toDoubleOrNull()?.let(onConfirm)
                onDismiss()
            }) { Text("OK", color = Emerald) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Soft) } },
        containerColor = Card,
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, danger: Boolean = false, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text, color = Soft) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) {
                Text(confirm, color = if (danger) com.cadock.gym.ui.theme.Danger else Emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Soft) } },
        containerColor = Card,
    )
}

@Composable
fun gymTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Emerald,
    unfocusedBorderColor = Line,
    focusedContainerColor = Card2,
    unfocusedContainerColor = Card2,
    cursorColor = Emerald,
    focusedLabelColor = Emerald,
)

@Composable
fun ToggleRow(label: String, checked: Boolean, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Soft, modifier = Modifier.size(20.dp))
            Box(Modifier.width(10.dp))
        }
        Text(label, Modifier.weight(1f), fontSize = 15.sp)
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Emerald, checkedThumbColor = Color.White),
        )
    }
}

@Composable
@Suppress("UNUSED_PARAMETER") // a cor da ficha segue salva (backup), mas o selo é monocromático
fun LetterBadge(letter: String, color: Long, size: Int = 44, fontSize: Int = 18, highlight: Boolean = false) {
    val shape = RoundedCornerShape((size / 3.6).dp)
    Box(
        Modifier.size(size.dp).clip(shape)
            .background(if (highlight) AccentContainer else BadgeBg)
            .border(1.dp, if (highlight) Accent else BadgeBorder, shape),
        contentAlignment = Alignment.Center,
    ) { Text(letter, color = if (highlight) Accent else TextPrimary, fontWeight = FontWeight.Bold, fontSize = fontSize.sp) }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(bottom = 6.dp), color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
}

@Composable
fun BorderedBox(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Tom suave da cor, sem borda grossa
    val shape = RoundedCornerShape(14.dp)
    Box(modifier.clip(shape).background(color.copy(alpha = 0.08f))) {
        content()
    }
}

/** Botão compacto tonal (superfície elevada + hairline + ícone verde): ações secundárias de cabeçalho. */
@Composable
fun TonalButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.height(40.dp).clip(shape).background(Card2).border(1.dp, Line, shape).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Accent, modifier = Modifier.size(18.dp))
        Text(" $text", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Título grande de tela. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
}

/** Texto de uma linha que diminui a fonte até caber: um número nunca pode aparecer cortado ("12" virar "1"). */
@Composable
fun FitText(text: String, fontSize: TextUnit, fontWeight: FontWeight, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val style = androidx.compose.material3.LocalTextStyle.current.copy(fontSize = fontSize, lineHeight = TextUnit.Unspecified, fontWeight = fontWeight)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val max = constraints.maxWidth
        val fitted = remember(text, style, max, measurer) {
            var size = fontSize.value
            while (size > 7f && measurer.measure(text, style.copy(fontSize = size.sp), softWrap = false, maxLines = 1).size.width > max) size -= 0.5f
            size.sp
        }
        Text(text, style = style, fontSize = fitted, color = color, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
    }
}
