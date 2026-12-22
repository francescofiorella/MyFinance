package com.frafio.myfinance.core.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.theme.MyFinanceTheme

@Composable
fun SearchBar(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    // Null leaves the filter button out.
    onFilterClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val collapse = {
        focusManager.clearFocus()
        onExpandedChange(false)
    }

    BackHandler(enabled = expanded, onBack = collapse)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(40.dp),
        color = containerColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            TextField(
                state = state,
                modifier = Modifier
                    .testTag("search_field")
                    .weight(1f)
                    .onFocusChanged { if (it.isFocused && !expanded) onExpandedChange(true) },
                placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = {
                    if (expanded) {
                        IconButton(
                            onClick = collapse,
                            modifier = Modifier.testTag("search_back_button")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_keyboard_arrow_left_filled),
                                contentDescription = stringResource(R.string.navigate_up)
                            )
                        }
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_filled),
                            contentDescription = null
                        )
                    }
                },
                trailingIcon = if (state.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { state.clearText() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close_filled),
                                contentDescription = stringResource(R.string.clear_search)
                            )
                        }
                    }
                } else null,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            if (onFilterClick != null) {
                IconButton(
                    onClick = onFilterClick,
                    modifier = Modifier
                        .testTag("search_filter_button")
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_filter_list_filled),
                        contentDescription = stringResource(R.string.filter)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchBarPreview() {
    MyFinanceTheme {
        SearchBar(
            state = rememberTextFieldState("Pizza"),
            onFilterClick = {},
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
    }
}
