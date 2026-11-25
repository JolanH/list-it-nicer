package app.listitnicer.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.listitnicer.R
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState

private val MinRowHeight = 56.dp

/** Lists Panel (FR-2): the Active List highlighted and pinned on top, then the others in Panel Order. */
@Composable
fun ListsPanelContent(
    panel: PanelState,
    onSelect: (Long) -> Unit,
    onNewList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(vertical = 16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            panel.active?.let { active -> item(key = active.id) { ListRow(active, selected = true, onSelect) } }
            items(panel.others, key = { it.id }) { list -> ListRow(list, selected = false, onSelect) }
        }
        FilledTonalButton(onClick = onNewList, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(R.string.panel_new_list))
        }
    }
}

@Composable
private fun ListRow(
    list: ListSummary,
    selected: Boolean,
    onSelect: (Long) -> Unit,
) {
    val background = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinRowHeight)
                .background(background)
                .clickable(role = Role.Button) { onSelect(list.id) }
                .semantics { this.selected = selected }
                .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(
            text = list.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}
