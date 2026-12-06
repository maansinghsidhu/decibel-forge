package io.appfactory.decibelforge.ui.screens.logs

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.R
import io.appfactory.decibelforge.data.export.AcousticPdfReportWriter
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import io.appfactory.decibelforge.domain.engine.AcousticReportExporter
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    CSV("csv", "text/csv", "CSV"),
    JSON("json", "application/json", "JSON"),
    PDF("pdf", "application/pdf", "PDF"),
}

data class ExportedArtifact(
    val format: ExportFormat,
    val fileName: String,
    val sha256Signature: String,
    val shareUri: Uri,
)

data class LogsUiState(
    val sessions: List<AcousticSession> = emptyList(),
    val selectedDetail: AcousticSessionDetail? = null,
    val tier: AppTier = AppTier.FREE,
    val lastExport: ExportedArtifact? = null,
    val showProExportPrompt: Boolean = false,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LogsViewModel(
    private val appContext: Context,
    private val sessionRepository: AcousticSessionRepository,
    private val entitlementRepository: EntitlementRepository,
) : ViewModel() {
    private val selectedSessionId = MutableStateFlow<String?>(null)
    private val lastExport = MutableStateFlow<ExportedArtifact?>(null)
    private val showProExportPrompt = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val selectedDetailFlow =
        combine(
            sessionRepository.observeSessions(),
            selectedSessionId,
        ) { list, requestedId ->
            requestedId?.takeIf { id -> list.any { it.id == id } } ?: list.firstOrNull()?.id
        }.flatMapLatest { id ->
            if (id == null) flowOf(null) else sessionRepository.observeSessionDetail(id)
        }

    val uiState: StateFlow<LogsUiState> =
        combine(
            sessionRepository.observeSessions(),
            selectedDetailFlow,
            entitlementRepository.tier,
            lastExport,
            combine(showProExportPrompt, statusMessage) { prompt, msg -> prompt to msg },
        ) { sessions, detail, tier, export, extra ->
            LogsUiState(
                sessions = sessions,
                selectedDetail = detail,
                tier = tier,
                lastExport = export,
                showProExportPrompt = extra.first,
                statusMessage = extra.second,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogsUiState(tier = entitlementRepository.tier.value),
        )

    init {
        viewModelScope.launch { sessionRepository.ensureSeeded() }
    }

    fun selectSession(sessionId: String) {
        if (selectedSessionId.value != sessionId) {
            selectedSessionId.value = sessionId
            lastExport.value = null
            statusMessage.value = null
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            sessionRepository.deleteSession(sessionId)
            if (selectedSessionId.value == sessionId) {
                selectedSessionId.value = null
            }
            lastExport.value = null
            statusMessage.value = appContext.getString(R.string.logs_status_deleted)
        }
    }

    fun exportSelectedSession(format: ExportFormat) {
        if (entitlementRepository.tier.value != AppTier.PRO) {
            showProExportPrompt.value = true
            return
        }
        val detail = uiState.value.selectedDetail ?: return
        viewModelScope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    runCatching { writeReportFile(detail, format) }
                }
            result.onSuccess { artifact ->
                lastExport.value = artifact
                statusMessage.value = appContext.getString(R.string.logs_status_exported, artifact.fileName)
            }.onFailure { err ->
                statusMessage.value =
                    appContext.getString(R.string.logs_status_export_failed, err.message.orEmpty())
            }
        }
    }

    fun dismissPrompts() {
        showProExportPrompt.value = false
        statusMessage.value = null
    }

    private fun writeReportFile(detail: AcousticSessionDetail, format: ExportFormat): ExportedArtifact {
        val exportDir = File(appContext.filesDir, "exports").apply { mkdirs() }
        val safeId =
            detail.session.id
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .take(MAX_EXPORT_ID_LENGTH)
                .ifEmpty { "session" }
        val fileName = "decibelforge_$safeId.${format.extension}"
        val outFile = File(exportDir, fileName)

        val sha256 =
            when (format) {
                ExportFormat.CSV -> {
                    val csv = AcousticReportExporter.toCsvReport(detail)
                    outFile.writeText(csv)
                    csv.substringAfterLast("# SHA256:", "").trim()
                }
                ExportFormat.JSON -> {
                    val json = AcousticReportExporter.toJsonReport(detail)
                    outFile.writeText(json)
                    AcousticReportExporter.fromJsonReport(json).sha256Signature
                }
                ExportFormat.PDF -> {
                    outFile.outputStream().use { stream ->
                        AcousticPdfReportWriter.writePdf(detail, stream)
                    }
                }
            }

        val uri =
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                outFile,
            )
        return ExportedArtifact(
            format = format,
            fileName = fileName,
            sha256Signature = sha256,
            shareUri = uri,
        )
    }

    companion object {
        private const val MAX_EXPORT_ID_LENGTH = 64

        fun factory(context: Context, container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = LogsViewModel(
                    appContext = context.applicationContext,
                    sessionRepository = container.sessionRepository,
                    entitlementRepository = container.entitlementRepository,
                ) as T
            }
    }
}
