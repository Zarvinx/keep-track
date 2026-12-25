package com.zarvinx.keep_track

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.SoftwareKeyboardController
import com.zarvinx.keep_track.ui.ShowsViewModel

@Stable
class MainScreenState {
    var isSearching by mutableStateOf(false)
    val search = TextFieldState()

    fun startSearch() {
        isSearching = true
    }

    @OptIn(ExperimentalComposeUiApi::class)
    fun closeSearch(keyboardController: SoftwareKeyboardController?) {
        isSearching = false
        search.clearText()
        keyboardController?.hide()
    }
}

@Composable
fun rememberMainScreenState(viewModel: ShowsViewModel): MainScreenState {
    val state = remember(viewModel) { MainScreenState() }
    LaunchedEffect(state) {
        snapshotFlow { state.search.text.toString() }.collect(viewModel::setSearchQuery)
    }
    return state
}
