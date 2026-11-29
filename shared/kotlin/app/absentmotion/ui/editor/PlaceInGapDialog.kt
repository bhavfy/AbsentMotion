package app.absentmotion.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.R
import app.absentmotion.editor.EditorState
import app.absentmotion.editor.placeLayersInGap
import app.absentmotion.i18n.AppText
import app.absentmotion.model.nameResource
import app.absentmotion.model.shownName
import app.absentmotion.ui.home.DialogPill
import app.absentmotion.ui.theme.Am
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun PlaceInGapDialog(state: EditorState, gap: Pair<Int, Int>, onDismiss: () -> Unit) {
    val layers = state.scene.layers.filterNot { it.locked }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var startText by remember { mutableStateOf(String.format(Locale.US, "%.1f", gap.first / 1000f)) }
    val startMs = ((startText.toFloatOrNull() ?: gap.first / 1000f) * 1000).roundToInt().coerceIn(gap.first, gap.second)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.place_gap_title)) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.place_gap_info, formatGapTime(gap.first), formatGapTime(gap.second), formatGapTime(gap.second - gap.first)), fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.place_gap_start_at), Modifier.weight(1f), fontSize = 14.sp)
                    NumberField(startText, { startText = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.width(80.dp), decimal = true)
                    Text("s", fontSize = 14.sp)
                }
                Column(Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                    layers.forEach { layer ->
                        val checked = layer.id in selected
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = if (checked) selected - layer.id else selected + layer.id }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selected = if (it) selected + layer.id else selected - layer.id },
                                colors = CheckboxDefaults.colors(checkedColor = Am.Accent, uncheckedColor = Am.Caption, checkmarkColor = Am.OnAccent),
                            )
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(layer.shownName(), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(AppText.get(layer.nameResource()), fontSize = 12.sp, color = Am.OnDark.copy(alpha = 0.7f), maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogPill(stringResource(R.string.place_gap_place), enabled = selected.isNotEmpty()) {
                state.placeLayersInGap(selected.toList(), gap, startMs)
                onDismiss()
            }
        },
        dismissButton = { DialogPill(stringResource(R.string.cancel), primary = false, onClick = onDismiss) },
        containerColor = Am.Field, titleContentColor = Am.OnDark, textContentColor = Am.OnDark,
    )
}

private fun formatGapTime(ms: Int): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(Locale.US, s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(Locale.US, s / 60, s % 60)
}
