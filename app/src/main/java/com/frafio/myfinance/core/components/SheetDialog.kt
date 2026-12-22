package com.frafio.myfinance.core.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.theme.MyFinanceTheme

@Composable
fun SheetDialog(
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    title: String,
    label: String,
    labelFirst: Boolean = true,
    endContent: String? = null,
    content: @Composable () -> Unit
) {
    SheetDialog(
        modifier = modifier,
        avatar = icon?.let { iconRes ->
            {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        title = title,
        label = label,
        labelFirst = labelFirst,
        endContent = endContent,
        content = { content() }
    )
}

/** [avatar] is drawn inside the header's circle; without it the circle shows the first letter of the [title]. */
@Composable
fun SheetDialog(
    modifier: Modifier = Modifier,
    avatar: (@Composable () -> Unit)?,
    title: String,
    label: String,
    labelFirst: Boolean = true,
    endContent: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(vertical = 24.dp)
    ) {
        SheetHeader(
            avatar = avatar,
            title = title,
            label = label,
            labelFirst = labelFirst,
            endContent = endContent
        )
        content()
    }
}

@Composable
private fun SheetHeader(
    modifier: Modifier = Modifier,
    avatar: (@Composable () -> Unit)?,
    title: String,
    label: String,
    labelFirst: Boolean = true,
    endContent: String? = null
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avatar != null) {
                AvatarCircle(size = 48.dp) { avatar() }
            } else {
                LetterAvatar(text = title, size = 48.dp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                val labelComposable = @Composable {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val titleComposable = @Composable {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (labelFirst) {
                    labelComposable()
                    titleComposable()
                } else {
                    titleComposable()
                    labelComposable()
                }
            }
            if (endContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = endContent,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    HorizontalDivider(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp, horizontal = 16.dp),
        thickness = 1.dp
    )
}

@Preview(showBackground = true)
@Composable
fun SheetDialogPreview() {
    MyFinanceTheme {
        SheetDialog(
            icon = R.drawable.ic_person_filled,
            title = stringResource(id = R.string.edit),
            label = stringResource(id = R.string.your_profile),
            modifier = Modifier
                .background(color = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Text(
                text = "This is the content",
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ExpenseSheetDialogPreview() {
    MyFinanceTheme {
        SheetDialog(
            icon = R.drawable.ic_home_filled,
            title = stringResource(id = R.string.expense),
            label = "01/01/1970",
            labelFirst = false,
            endContent = "€ 0.00",
            modifier = Modifier
                .background(color = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Text(
                text = "This is the content",
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun IncomeSheetDialogPreview() {
    MyFinanceTheme {
        SheetDialog(
            title = stringResource(id = R.string.income),
            label = "01/01/1970",
            labelFirst = false,
            endContent = "€ 0.00",
            modifier = Modifier
                .background(color = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Text(
                text = "This is the content",
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}
