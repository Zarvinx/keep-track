package com.zarvinx.keep_track

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

data class FilterMenuItem(val labelResId: Int, val filterValue: Int)

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun MainTopBar(
    state: MainScreenState,
    focusRequester: FocusRequester,
    keyboardController: SoftwareKeyboardController?
) {
    // Android consumes Back while the keyboard is visible. Wait until it has
    // actually opened so a hardware keyboard or delayed IME doesn't close search.
    val keyboardVisible = WindowInsets.isImeVisible
    var closeOnHide by remember { mutableStateOf(false) }
    LaunchedEffect(keyboardVisible) {
        if (keyboardVisible) closeOnHide = true
        else if (closeOnHide) state.closeSearch(null)
    }

    ShowSearchBar(
        state = state.search,
        hint = stringResource(R.string.menu_search_library_hint),
        focusRequester = focusRequester,
        onSearch = {
            // The keyboard's Search action should leave the filtered results visible.
            closeOnHide = false
            keyboardController?.hide()
        }
    )
}

@Composable
fun ShowSearchBar(
    state: TextFieldState,
    hint: String,
    focusRequester: FocusRequester,
    onNavigateBack: (() -> Unit)? = null,
    onSearch: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surface, shadowElevation = 4.dp) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceVariant.copy(alpha = 0.75f)
        ) {
            Row(
                modifier = Modifier.height(48.dp).padding(start = if (onNavigateBack == null) 14.dp else 0.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (onNavigateBack == null) 10.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack == null) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = colors.onSurfaceVariant)
                } else {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.content_desc_back))
                    }
                }
                BasicTextField(
                    state = state,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSearch() },
                    decorator = { innerTextField ->
                        if (state.text.isEmpty()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                )
                if (state.text.isNotEmpty()) {
                    IconButton(onClick = { state.clearText() }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.menu_close_search))
                    }
                }
                if (onNavigateBack != null) {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, stringResource(R.string.bottom_search), tint = colors.primary)
                    }
                }
            }
        }
    }
}
