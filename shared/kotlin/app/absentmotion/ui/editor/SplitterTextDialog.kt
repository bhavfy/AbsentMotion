package app.absentmotion.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.R
import app.absentmotion.editor.EditorState
import app.absentmotion.editor.splitTextPieces
import app.absentmotion.fonts.FontLibrary
import app.absentmotion.fonts.FontName
import app.absentmotion.model.Layer
import app.absentmotion.model.SplitMode
import app.absentmotion.model.SplitOrder
import app.absentmotion.model.SplitOriginal
import app.absentmotion.model.SplitPivot
import app.absentmotion.model.content
import app.absentmotion.model.font
import app.absentmotion.model.fontWeight
import app.absentmotion.model.splitTextPieces
import app.absentmotion.model.textAlign
import app.absentmotion.model.textSize
import app.absentmotion.model.textSpacing
import app.absentmotion.model.wrapWidth
import app.absentmotion.ui.home.DialogPill
import app.absentmotion.ui.theme.Am
import kotlin.math.roundToInt

@Composable
internal fun SplitterTextDialog(state: EditorState, layer: Layer, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val library = remember { state.engine.fonts ?: FontLibrary(context) }
    val family = rememberFontFamily(library, layer.font)
    var mode by remember { mutableStateOf(SplitMode.Word) }
    var pivot by remember { mutableStateOf(SplitPivot.PieceCenter) }
    var order by remember { mutableStateOf(SplitOrder.FirstOnBottom) }
    var original by remember { mutableStateOf(SplitOriginal.Hide) }
    var staggerText by remember { mutableStateOf("0") }
    val stagger = staggerText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val style = remember(layer, family) {
        TextStyle(
            fontFamily = family ?: FontFamily.Default,
            fontSize = (layer.textSize * 3f).sp,
            fontWeight = FontWeight((layer.fontWeight?.roundToInt() ?: FontName.parse(layer.font).weight).coerceIn(100, 900)),
            letterSpacing = (layer.textSpacing("letterspacing", 0f) * layer.textSize * 3f).sp,
        )
    }
    val lineHeight = remember(style, layer) {
        measurer.measure("Ag", style).size.height / density.density * layer.textSpacing("linespacing", 1f)
    }
    val pieces = remember(layer, mode, style, lineHeight) {
        splitTextPieces(layer.content, mode, layer.wrapWidth, layer.textAlign, { text -> measurer.measure(text, style).size.width / density.density }, lineHeight)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.splitter_title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogSection(stringResource(R.string.splitter_split_by)) {
                    OptionSegment(listOf(R.string.splitter_character, R.string.splitter_word, R.string.splitter_line), mode.ordinal) { mode = SplitMode.entries[it] }
                }
                DialogSection(stringResource(R.string.splitter_pivot)) {
                    OptionSegment(listOf(R.string.splitter_piece_center, R.string.splitter_original), pivot.ordinal) { pivot = SplitPivot.entries[it] }
                }
                DialogSection(stringResource(R.string.splitter_layer_order)) {
                    OptionSegment(listOf(R.string.splitter_first_top, R.string.splitter_first_bottom), order.ordinal) { order = SplitOrder.entries[it] }
                }
                DialogSection(stringResource(R.string.splitter_original_layer)) {
                    OptionSegment(listOf(R.string.splitter_hide, R.string.splitter_delete), original.ordinal) { original = SplitOriginal.entries[it] }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.splitter_stagger), Modifier.weight(1f), fontSize = 14.sp)
                    NumberField(staggerText, { staggerText = it.filter { c -> c.isDigit() } }, Modifier.width(80.dp))
                }
            }
        },
        confirmButton = {
            DialogPill(stringResource(R.string.splitter_split), enabled = pieces.size >= 2) {
                state.splitTextPieces(pieces, pivot, order, original, stagger)
                onDismiss()
            }
        },
        dismissButton = { DialogPill(stringResource(R.string.cancel), primary = false, onClick = onDismiss) },
        containerColor = Am.Field, titleContentColor = Am.OnDark, textContentColor = Am.OnDark,
    )
}

@Composable
internal fun DialogSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 13.sp, color = Am.OnDark.copy(alpha = 0.7f))
        content()
    }
}

@Composable
internal fun OptionSegment(options: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { index, res ->
            val isSelected = index == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) Am.Accent else Am.FieldHi)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(res), color = if (isSelected) Am.OnAccent else Am.OnDark, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun NumberField(value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, decimal: Boolean = false) {
    val focus = LocalFocusManager.current
    BasicTextField(
        value, onValue,
        modifier.clip(RoundedCornerShape(8.dp)).background(Am.Card).padding(horizontal = 10.dp, vertical = 8.dp),
        textStyle = TextStyle(color = Am.Navy, fontSize = 15.sp, textAlign = TextAlign.Center),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        cursorBrush = SolidColor(Am.Navy),
    )
}
