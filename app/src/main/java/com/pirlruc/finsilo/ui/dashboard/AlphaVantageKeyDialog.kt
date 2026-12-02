package com.pirlruc.finsilo.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pirlruc.finsilo.R

@Composable
internal fun AlphaVantageKeyDialog(hasKey: Boolean, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chrome_key)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.pirlruc.finsilo.ui.lock.SecureFlagPolicy.SecureOn()
                Text(alphaVantageDialogCopy(hasKey), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(stringResource(R.string.t212_key)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) { Text(stringResource(R.string.ledger_save)) }
        },
        dismissButton = {
            Row {
                if (hasKey) {
                    TextButton(onClick = { onSave("") }) { Text(stringResource(R.string.action_clear)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        },
    )
}

internal fun alphaVantageDialogCopy(hasKey: Boolean): String {
    val stored = if (hasKey) "A key is stored on-device. " else "Optional. "
    return stored +
        "Free tier is about 25 calls/day. USD quotes (US listings, CoinGecko, commodities) convert with Frankfurter FX. " +
        "EU prices still come from Stooq without a key."
}
