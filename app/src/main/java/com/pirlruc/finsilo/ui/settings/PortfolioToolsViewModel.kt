package com.pirlruc.finsilo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pirlruc.finsilo.AppContainer
import com.pirlruc.finsilo.R
import com.pirlruc.finsilo.data.RoomPortfolioRepository
import com.pirlruc.finsilo.data.security.AppLockRepository
import com.pirlruc.finsilo.data.sync.WebDavBackupUpload
import com.pirlruc.finsilo.domain.backup.LedgerBackupCodec
import com.pirlruc.finsilo.domain.backup.LedgerBackupResult
import com.pirlruc.finsilo.domain.usecase.GetRealizedGainsUseCase
import com.pirlruc.finsilo.domain.usecase.RealizedGainsCsv
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PortfolioToolsUiState(
    val year: String = LocalDate.now().year.toString(),
    val recovery: String = "",
    val status: String? = null,
    val error: String? = null,
    val busy: Boolean = false,
    val confirmRestore: Boolean = false,
    val pendingExport: ByteArray? = null,
    val pendingExportName: String? = null,
    val webDavConflict: Boolean = false,
)

class PortfolioToolsViewModel(
    private val repository: RoomPortfolioRepository,
    private val lock: AppLockRepository,
    private val gains: GetRealizedGainsUseCase = GetRealizedGainsUseCase(),
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val uploadBackup: (suspend (ByteArray) -> String?)? = null,
    private val overwriteBackup: (suspend (ByteArray) -> String?)? = null,
    private val downloadBackup: (suspend () -> ByteArray?)? = null,
    private val text: com.pirlruc.finsilo.ui.UiText = com.pirlruc.finsilo.ui.UiText(),
) : ViewModel() {
    private val _state = MutableStateFlow(PortfolioToolsUiState())
    val state: StateFlow<PortfolioToolsUiState> = _state.asStateFlow()
    private var pendingRestore: LedgerBackupResult.Restored? = null
    private var pendingConflict: ByteArray? = null

    fun keepLocalBackup() {
        val bytes = pendingConflict ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, webDavConflict = false, error = null) }
            val remote = overwriteBackup?.invoke(bytes)
            pendingConflict = null
            _state.update {
                it.copy(busy = false, status = remote ?: text.get(R.string.vm_webdav_kept, "Local backup kept on WebDAV."), error = remote)
            }
        }
    }

    fun downloadRemoteBackup() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val bytes = downloadBackup?.invoke()
            if (bytes == null) {
                _state.update {
                    it.copy(busy = false, webDavConflict = true, error = text.get(R.string.vm_webdav_download, "WebDAV download failed."))
                }
            } else {
                pendingConflict = null
                _state.update { it.copy(busy = false, webDavConflict = false) }
                restoreBackup(bytes)
            }
        }
    }

    fun setYear(value: String) = _state.update { it.copy(year = value.filter { ch -> ch.isDigit() }.take(4), error = null) }

    fun setRecovery(value: String) = _state.update { it.copy(recovery = value, error = null) }

    fun exportTaxCsv(write: (ByteArray) -> Unit) {
        exportTax(csv = true, write = write)
    }

    fun exportTaxPdf(write: (ByteArray) -> Unit) {
        exportTax(csv = false, write = write)
    }

    fun prepareBackupExport(fileName: String) {
        viewModelScope.launch {
            val recovery = _state.value.recovery
            _state.update { it.copy(busy = true, error = null, status = null, pendingExport = null, pendingExportName = null) }
            val accepted = withContext(cryptoDispatcher) { lock.verifyRecovery(recovery) }
            if (!accepted) {
                _state.update {
                    it.copy(
                        busy = false,
                        error = text.get(R.string.vm_recovery_encrypt, "Enter the current recovery code to encrypt the backup."),
                    )
                }
                return@launch
            }
            runCatching {
                withContext(cryptoDispatcher) {
                    val snapshot = repository.load()
                    val extras = repository.loadBackupExtras()
                    LedgerBackupCodec.encrypt(snapshot, recovery, extras)
                }
            }.onSuccess { bytes ->
                val remote = uploadBackup?.invoke(bytes)
                if (remote == WebDavBackupUpload.CONFLICT) {
                    pendingConflict = bytes
                    _state.update { it.copy(busy = false, webDavConflict = true, pendingExport = null, status = null) }
                } else {
                    _state.update { it.copy(busy = false, pendingExport = bytes, pendingExportName = fileName, status = remote) }
                }
            }.onFailure { error ->
                _state.update { it.copy(busy = false, error = error.message ?: text.get(R.string.vm_export_failed, "Export failed")) }
            }
        }
    }

    fun onExportConsumed(written: Boolean) {
        val status = if (written) "Encrypted backup written. Keep the recovery code." else null
        _state.update { it.copy(pendingExport = null, pendingExportName = null, status = status) }
    }

    fun onExportLaunchFailed(message: String) {
        _state.update {
            it.copy(pendingExport = null, pendingExportName = null, error = message, busy = false)
        }
    }

    fun restoreBackup(bytes: ByteArray) {
        viewModelScope.launch {
            val recovery = _state.value.recovery
            if (recovery.isBlank()) {
                _state.update { it.copy(error = text.get(R.string.vm_recovery_decrypt, "Enter the backup recovery code to decrypt.")) }
                return@launch
            }
            pendingRestore = null
            _state.update { it.copy(busy = true, error = null, status = null, confirmRestore = false) }
            val result = withContext(cryptoDispatcher) { LedgerBackupCodec.decrypt(bytes, recovery) }
            when (result) {
                is LedgerBackupResult.Refused ->
                    _state.update { it.copy(busy = false, error = result.reason) }
                is LedgerBackupResult.Restored -> {
                    pendingRestore = result
                    _state.update { it.copy(busy = false, confirmRestore = true) }
                }
            }
        }
    }

    fun confirmRestore() {
        val pending = pendingRestore
        if (pending == null) {
            _state.update { it.copy(confirmRestore = false, error = text.get(R.string.vm_choose_backup, "Choose a backup file first.")) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, status = null) }
            runCatching { repository.restoreBackup(pending.snapshot, pending.extras) }
                .onSuccess {
                    pendingRestore = null
                    _state.update {
                        it.copy(
                            busy = false,
                            confirmRestore = false,
                            status = text.get(R.string.vm_restored, "Ledger, watchlist, templates, and alerts restored."),
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(busy = false, error = error.message ?: text.get(R.string.vm_restore_failed, "Restore failed")) }
                }
        }
    }

    fun cancelRestore() {
        pendingRestore = null
        _state.update { it.copy(confirmRestore = false) }
    }

    private fun exportTax(csv: Boolean, write: (ByteArray) -> Unit) {
        viewModelScope.launch {
            val year = _state.value.year.toIntOrNull()
            if (year == null) {
                _state.update { it.copy(error = text.get(R.string.vm_year, "Enter a calendar year.")) }
                return@launch
            }
            _state.update { it.copy(busy = true, error = null, status = null) }
            runCatching {
                val report = gains(repository.load(), year)
                if (csv) {
                    RealizedGainsCsv.write(report).toByteArray(Charsets.UTF_8)
                } else {
                    RealizedGainsPdf.write(
                        report,
                        text.get(R.string.pdf_mais, "Mais-valias FIFO %1\$s", report.year),
                    )
                }
            }.onSuccess { bytes ->
                write(bytes)
                _state.update {
                    it.copy(
                        busy = false,
                        status = if (csv) text.get(R.string.vm_csv, "CSV written.") else text.get(R.string.vm_pdf, "PDF written."),
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(busy = false, error = error.message ?: text.get(R.string.vm_export_failed, "Export failed")) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PortfolioToolsViewModel(
                    container.repository,
                    container.lockStore,
                    uploadBackup = { bytes -> WebDavBackupUpload(container.keys).upload(bytes) },
                    overwriteBackup = { bytes -> WebDavBackupUpload(container.keys).upload(bytes, overwrite = true) },
                    downloadBackup = { WebDavBackupUpload(container.keys).download() },
                    text = com.pirlruc.finsilo.ui.UiText(container.application.resources),
                )
            }
        }
    }
}
