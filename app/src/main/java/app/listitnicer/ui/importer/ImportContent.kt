package app.listitnicer.ui.importer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.listitnicer.R

/** The Import Screen (FR-17). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportContent(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.import_title)) }) },
    ) { padding ->
        TextButton(onClick = onCancel, modifier = Modifier.padding(padding).padding(16.dp)) {
            Text(stringResource(R.string.import_cancel))
        }
    }
}
