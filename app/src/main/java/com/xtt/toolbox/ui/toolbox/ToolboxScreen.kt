package com.xtt.toolbox.ui.toolbox

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.R
import com.xtt.toolbox.ui.components.ConstructionIcon
import com.xtt.toolbox.ui.editorial.EditorialToolboxContent
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

@Composable
fun ToolboxScreen(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        EditorialToolboxContent(
            onShowMessage = onShowMessage,
            modifier = modifier,
        )
        return
    }

    // CLASSIC 保持原有居中图标与说明布局。
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ConstructionIcon(
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.toolbox_under_construction_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.toolbox_under_construction_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
