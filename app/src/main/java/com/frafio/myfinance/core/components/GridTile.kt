package com.frafio.myfinance.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A choice of a grid: its [icon] over its [text]. A null [selected] is for a grid that closes after the choice. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GridTile(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    icon: @Composable ColumnScope.() -> Unit
) {
    val isSelected = selected == true
    val colors = MaterialTheme.colorScheme
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val shownContainerColor by animateColorAsState(if (isSelected) colors.primary else containerColor, colorSpec)
    val shownContentColor by animateColorAsState(if (isSelected) colors.onPrimary else colors.onSurface, colorSpec)

    FilledTonalButton(
        modifier = if (selected == null) modifier else modifier.semantics {
            role = Role.RadioButton
            this.selected = selected
        },
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        enabled = enabled,
        colors = if (selected == false) {
            // So that the selected one still stands out when they are all disabled.
            ButtonDefaults.buttonColors(
                containerColor = shownContainerColor,
                contentColor = shownContentColor,
                disabledContainerColor = containerColor
            )
        } else {
            ButtonDefaults.buttonColors(containerColor = shownContainerColor, contentColor = shownContentColor)
        },
        shapes = ButtonDefaults.shapes(shape = RoundedCornerShape(if (isSelected) 24.dp else 16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
