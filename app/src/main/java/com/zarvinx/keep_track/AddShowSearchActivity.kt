/*
 * Copyright (C) 2012 Jamie Nicol <jamie@thenicols.net>
 * Copyright (C) 2026 Zarvinx (Kotlin/Compose conversion)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.zarvinx.keep_track

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.zarvinx.keep_track.ui.AddShowPreviewArgs
import com.zarvinx.keep_track.ui.AddShowSearchScreen
import com.zarvinx.keep_track.ui.AddShowSearchViewModel

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddShowSearchScaffold(
    query: String,
    onNavigateBack: () -> Unit,
    onShowClick: (AddShowPreviewArgs) -> Unit
) {
    val viewModel: AddShowSearchViewModel = hiltViewModel()

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(query) {
        viewModel.initialize(query)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Scaffold(
        topBar = {
            ShowSearchBar(
                state = viewModel.query,
                hint = stringResource(R.string.add_show_search_hint),
                focusRequester = focusRequester,
                onNavigateBack = onNavigateBack,
                onSearch = {
                    viewModel.searchShows()
                    keyboardController?.hide()
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AddShowSearchScreen(
                onShowClick = onShowClick,
                viewModel = viewModel
            )
        }
    }
}
