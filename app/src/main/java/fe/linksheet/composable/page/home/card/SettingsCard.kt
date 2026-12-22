package fe.linksheet.composable.page.home.card

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fe.android.compose.extension.atElevation
import fe.android.compose.icon.iconPainter
import fe.composekit.component.card.AlertCardDefaults
import fe.composekit.component.icon.FilledIcon
import fe.composekit.component.shape.CustomShapeDefaults
import fe.linksheet.R
import fe.linksheet.composable.ui.PreviewTheme

private val SettingsCardPadding = PaddingValues(horizontal = AlertCardDefaults.Padding, vertical = 11.dp)

@Composable
fun SettingsCard(expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "Arrow rotation")
    val colors = CardDefaults.cardColors()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CustomShapeDefaults.SingleShape)
            .clickable(role = Role.Button, onClick = { onExpandedChange(!expanded) })
            .semantics {
                // Lets screen readers announce the expanded/collapsed state
                if (expanded) {
                    collapse { onExpandedChange(false); true }
                } else {
                    expand { onExpandedChange(true); true }
                }
            },
        colors = colors
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SettingsCardPadding),
            horizontalArrangement = AlertCardDefaults.HorizontalArrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val containerColor = colors.containerColor.atElevation(MaterialTheme.colorScheme.surfaceTint, 6.dp)

            FilledIcon(
                containerModifier = Modifier,
                icon = Icons.Outlined.Settings.iconPainter,
                iconSize = AlertCardDefaults.IconSize,
                containerSize = AlertCardDefaults.IconContainerSize,
                contentDescription = null,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColorFor(backgroundColor = containerColor)
                )
            )

            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(id = R.string.settings),
                style = MaterialTheme.typography.titleMedium
            )

            Icon(
                modifier = Modifier.rotate(rotation),
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null
            )
        }
    }
}

@Preview
@Composable
private fun SettingsCardCollapsedPreview() {
    PreviewTheme {
        SettingsCard(expanded = false, onExpandedChange = {})
    }
}

@Preview
@Composable
private fun SettingsCardExpandedPreview() {
    PreviewTheme {
        SettingsCard(expanded = true, onExpandedChange = {})
    }
}
