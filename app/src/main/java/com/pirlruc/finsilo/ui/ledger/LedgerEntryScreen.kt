package com.pirlruc.finsilo.ui.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pirlruc.finsilo.R
import com.pirlruc.finsilo.domain.model.TransactionType
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun LedgerEntryRoute(viewModel: LedgerEntryViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = LedgerFormActions(
        nav = LedgerNavActions(
            onClose = onClose,
            onSave = { viewModel.save(onClose) },
            onApplyTemplate = viewModel::applyTemplate,
            onSaveTemplate = viewModel::saveTemplate,
            onManualClose = viewModel::setManualClose,
            onSaveManualClose = viewModel::saveManualClose,
        ),
        amounts = LedgerAmountActions(
            onType = viewModel::setType,
            onDate = viewModel::setDate,
            onQuantity = viewModel::setQuantity,
            onPrice = viewModel::setUnitPrice,
            onFees = viewModel::setFees,
            onFx = viewModel::setEurPerUsd,
        ),
        instrument = LedgerInstrumentActions(
            onNewInstrument = viewModel::setNewInstrument,
            onExistingAsset = viewModel::setExistingAsset,
            onSymbol = viewModel::setSymbol,
            onName = viewModel::setName,
            onAssetType = viewModel::setAssetType,
            onCurrency = viewModel::setCurrency,
            onIsin = viewModel::setIsin,
            onQuoteSymbol = viewModel::setQuoteSymbol,
        ),
    )
    LedgerEntryScreen(state = state, actions = actions)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LedgerEntryScreen(state: LedgerUiState, actions: LedgerFormActions) {
    val cashLike = state.type == TransactionType.DEPOSIT_CASH || state.type == TransactionType.WITHDRAWAL
    var showDate by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ledger_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.nav.onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.ledger_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LedgerTypeChips(state.type, actions.amounts.onType)
            LedgerTemplateSection(state.templates, state.type, actions.nav.onApplyTemplate, actions.nav.onSaveTemplate)
            OutlinedTextField(
                value = state.date,
                onValueChange = actions.amounts.onDate,
                label = { Text(stringResource(R.string.ledger_date)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { showDate = true }) { Text(stringResource(R.string.ledger_pick_date)) }
            if (showDate) {
                val picker = rememberDatePickerState()
                DatePickerDialog(
                    onDismissRequest = { showDate = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                picker.selectedDateMillis?.let { millis ->
                                    val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                    actions.amounts.onDate(date.toString())
                                }
                                showDate = false
                            },
                        ) { Text(stringResource(R.string.action_ok)) }
                    },
                ) {
                    DatePicker(state = picker)
                }
            }
            if (cashLike) {
                CashMovementFields(state, actions.amounts.onQuantity)
            } else {
                LedgerInstrumentSection(state, actions.instrument, actions.amounts)
            }
            ManualCloseFields(
                visible = !state.newInstrument && LedgerFormMapper.isLocallyValuedSelection(state),
                value = state.manualClose,
                onValue = actions.nav.onManualClose,
                onSave = actions.nav.onSaveManualClose,
            )
            LedgerSaveFooter(state, actions.nav.onSave)
        }
    }
}

@Composable
private fun LedgerSaveFooter(state: LedgerUiState, onSave: () -> Unit) {
    if (state.loading || state.saving) {
        CircularProgressIndicator()
        Text(stringResource(R.string.ledger_loading))
    }
    if (!state.loading && state.templates.isEmpty()) {
        Text(stringResource(R.string.ledger_empty))
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    state.status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    Button(onClick = onSave, enabled = !state.saving && !state.loading, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.ledger_save))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LedgerTypeChips(selected: TransactionType, onType: (TransactionType) -> Unit) {
    Text(stringResource(R.string.ledger_type), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TransactionType.entries.forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onType(type) },
                label = { Text(type.label()) },
            )
        }
    }
}
