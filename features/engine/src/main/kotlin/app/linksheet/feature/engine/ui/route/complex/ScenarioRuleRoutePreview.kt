package app.linksheet.feature.engine.ui.route.complex

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import app.linksheet.compose.preview.PreviewTheme

@Preview(name = "Configured blocks")
@Composable
private fun ScenarioRuleRoutePreview() {
    PreviewTheme {
        ScenarioRuleScreen(
            name = "Example rule",
            blocks = listOf(
                createScenarioRulePreviewIfBlock(),
                ScenarioBlockType.Result(),
                ScenarioBlockType.SetState,
            ),
            onBackPressed = {},
            onAddBlock = {},
            onSave = {},
        )
    }
}

@Preview(name = "Stepped into body")
@Composable
private fun ScenarioRuleBodyPreview() {
    PreviewTheme {
        ScenarioRuleScreen(
            name = "Body",
            blocks = createScenarioRulePreviewIfBlock().body,
            onBackPressed = {},
            onAddBlock = {},
            onSave = {},
            breadcrumb = "Example rule > If block",
        )
    }
}

private class ScenarioRuleBlockListItemPreviewProvider : PreviewParameterProvider<ScenarioBlockType> {
    override val values: Sequence<ScenarioBlockType> = sequenceOf(
        createScenarioRulePreviewIfBlock(),
        ScenarioBlockType.Result(result = "Open URL"),
        ScenarioBlockType.SetState,
    )
}

@Preview(name = "Block list item", widthDp = 400, heightDp = 900)
@Composable
private fun ScenarioRuleBlockListItemPreview(
    @PreviewParameter(ScenarioRuleBlockListItemPreviewProvider::class) block: ScenarioBlockType,
) {
    PreviewTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            ScenarioRuleBlockListItem(block = block, padding = PaddingValues(0.dp))
        }
    }
}
