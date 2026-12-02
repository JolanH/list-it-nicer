package app.listitnicer.ui.importer

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import app.listitnicer.R
import app.listitnicer.data.AppliedMerge
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** The Import Screen for one [link], wired to its ViewModel. */
@Composable
fun ImportRoute(
    link: String,
    viewModel: ImportViewModel,
    onCancel: () -> Unit,
    onMerged: (AppliedMerge) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val locale = LocalConfiguration.current.locales[0]
    val defaultName =
        stringResource(
            R.string.import_default_name,
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date()),
        )
    var newName by rememberSaveable(link) { mutableStateOf(defaultName) }
    LaunchedEffect(link) { viewModel.open(link) }

    fun cancel() {
        viewModel.close()
        onCancel()
    }
    BackHandler { cancel() }
    ImportContent(
        state = state,
        newName = newName,
        onNewNameChange = { newName = it },
        onSelect = viewModel::select,
        onMerge = {
            scope.launch {
                val applied = viewModel.merge(newName) ?: return@launch
                viewModel.close()
                onMerged(applied)
            }
        },
        onCancel = ::cancel,
    )
}
