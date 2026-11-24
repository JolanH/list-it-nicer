package app.listitnicer.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun MainScreen(viewModel: MainViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Add opens the add-item screen (T11); Import from clipboard is wired in T20.
    MainContent(state = state, onToggle = viewModel::toggle, onAdd = {}, onImportFromClipboard = {})
}
