package com.pirlruc.finsilo.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pirlruc.finsilo.R
import com.pirlruc.finsilo.data.ClearSelection

@Composable
internal fun ClearSelectionDialog(
    flags: ClearSelection,
    onLedger: (Boolean) -> Unit,
    onWatchlist: (Boolean) -> Unit,
    onTemplates: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.clear_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                com.pirlruc.finsilo.ui.lock.SecureFlagPolicy.SecureOn()
                Text(
                    stringResource(R.string.clear_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ClearChoice(
                    checked = flags.ledger,
                    onChecked = onLedger,
                    title = stringResource(R.string.clear_ledger),
                    caption = stringResource(R.string.clear_ledger_cap),
                )
                ClearChoice(
                    checked = flags.watchlist,
                    onChecked = onWatchlist,
                    title = stringResource(R.string.chrome_watchlist),
                    caption = stringResource(R.string.clear_watch_cap),
                )
                ClearChoice(
                    checked = flags.templates,
                    onChecked = onTemplates,
                    title = stringResource(R.string.clear_templates),
                    caption = stringResource(R.string.clear_templates_cap),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = flags.any) {
                Text(
                    stringResource(
                        if (flags.ledger && flags.watchlist && flags.templates) {
                            R.string.clear_all
                        } else {
                            R.string.clear_selected
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun ClearChoice(checked: Boolean, onChecked: (Boolean) -> Unit, title: String, caption: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
