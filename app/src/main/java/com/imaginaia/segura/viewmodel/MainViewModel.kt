package com.imaginaia.segura.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imaginaia.segura.data.ArtStyle
import com.imaginaia.segura.data.AspectRatioOption
import com.imaginaia.segura.data.GalleryRepository
import com.imaginaia.segura.data.GenerationProgress
import com.imaginaia.segura.data.ImageGeneratorService
import com.imaginaia.segura.data.ImageProvider
import com.imaginaia.segura.data.SafeHordeModels
import com.imaginaia.segura.data.SafetyBlockedException
import com.imaginaia.segura.data.SavedImageRecord
import com.imaginaia.segura.data.SettingsRepository
import com.imaginaia.segura.safety.SafetyFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { CREATE, GALLERY, SETTINGS }

data class MainUiState(
    val currentTab: AppTab = AppTab.CREATE,
    val prompt: String = "",
    val selectedStyle: ArtStyle = ArtStyle.REALISTIC,
    val selectedRatio: AspectRatioOption = AspectRatioOption.SQUARE,
    val selectedProvider: ImageProvider = ImageProvider.AI_HORDE,
    val selectedHordeModelId: String = SafeHordeModels.AUTO_FAST_ID,
    val aiHordeApiKey: String = "",
    val pollinationsApiKey: String = "",
    val isGenerating: Boolean = false,
    val progress: GenerationProgress? = null,
    val currentResult: SavedImageRecord? = null,
    val errorMessage: String? = null,
    val isSafetyError: Boolean = false,
    val canSuggestSwitchToHorde: Boolean = false,
    val statusMessage: String? = null,
    val gallery: List<SavedImageRecord> = emptyList(),
    val viewerRecord: SavedImageRecord? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = SettingsRepository(application)
    val galleryRepo = GalleryRepository(application)
    private val generatorService = ImageGeneratorService()

    private val _uiState = MutableStateFlow(
        MainUiState(
            selectedProvider = settings.selectedProvider,
            selectedHordeModelId = settings.selectedHordeModelId,
            aiHordeApiKey = settings.aiHordeApiKey,
            pollinationsApiKey = settings.pollinationsApiKey
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = galleryRepo.loadRecords()
            _uiState.update { it.copy(gallery = loaded) }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updatePrompt(value: String) {
        _uiState.update {
            it.copy(
                prompt = value.take(500),
                errorMessage = null,
                isSafetyError = false,
                canSuggestSwitchToHorde = false
            )
        }
    }

    fun applySuggestion(suggestion: String) {
        _uiState.update {
            it.copy(
                prompt = suggestion,
                errorMessage = null,
                isSafetyError = false,
                canSuggestSwitchToHorde = false
            )
        }
    }

    fun selectStyle(style: ArtStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(selectedRatio = ratio) }
    }

    fun selectProvider(provider: ImageProvider) {
        settings.selectedProvider = provider
        _uiState.update {
            it.copy(
                selectedProvider = provider,
                errorMessage = null,
                canSuggestSwitchToHorde = false
            )
        }
    }

    fun selectHordeModel(modelId: String) {
        settings.selectedHordeModelId = modelId
        _uiState.update { it.copy(selectedHordeModelId = modelId) }
    }

    fun updateAiHordeApiKey(key: String) {
        settings.aiHordeApiKey = key
        _uiState.update { it.copy(aiHordeApiKey = key.trim()) }
    }

    fun updatePollinationsApiKey(key: String) {
        settings.pollinationsApiKey = key
        _uiState.update { it.copy(pollinationsApiKey = key.trim()) }
    }

    fun openViewer(record: SavedImageRecord?) {
        _uiState.update { it.copy(viewerRecord = record) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun reusePrompt(record: SavedImageRecord) {
        _uiState.update {
            it.copy(
                prompt = record.prompt,
                currentTab = AppTab.CREATE,
                viewerRecord = null,
                errorMessage = null,
                isSafetyError = false
            )
        }
    }

    fun generateImage() {
        val state = _uiState.value
        if (state.isGenerating) return

        val filterResult = SafetyFilter.checkPrompt(state.prompt)
        if (!filterResult.isAllowed) {
            _uiState.update {
                it.copy(
                    errorMessage = filterResult.reason ?: "Prompt bloqueado por seguridad.",
                    isSafetyError = true,
                    canSuggestSwitchToHorde = false
                )
            }
            return
        }

        val modelOption = SafeHordeModels.byId(state.selectedHordeModelId)
        val promptSnapshot = state.prompt.trim()

        _uiState.update {
            it.copy(
                isGenerating = true,
                errorMessage = null,
                isSafetyError = false,
                canSuggestSwitchToHorde = false,
                progress = GenerationProgress("Preparando solicitud segura...")
            )
        }

        generationJob = viewModelScope.launch {
            try {
                val data = generatorService.generate(
                    provider = state.selectedProvider,
                    userPrompt = promptSnapshot,
                    style = state.selectedStyle,
                    aspectRatio = state.selectedRatio,
                    hordeModelOption = modelOption,
                    aiHordeApiKey = state.aiHordeApiKey,
                    pollinationsApiKey = state.pollinationsApiKey,
                    onProgress = { progress ->
                        _uiState.update { it.copy(progress = progress) }
                    }
                )

                val saved = galleryRepo.saveGeneratedImage(
                    bytes = data.bytes,
                    prompt = promptSnapshot,
                    styleName = state.selectedStyle.displayName,
                    providerName = state.selectedProvider.displayName,
                    modelName = data.modelUsed,
                    width = data.width,
                    height = data.height
                )

                val updatedGallery = galleryRepo.loadRecords()
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        progress = null,
                        currentResult = saved,
                        gallery = updatedGallery,
                        statusMessage = "¡Imagen creada y guardada en tu historial!"
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        progress = null,
                        statusMessage = "Generación cancelada."
                    )
                }
            } catch (e: SafetyBlockedException) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        progress = null,
                        errorMessage = e.message ?: "Contenido bloqueado por el filtro de seguridad.",
                        isSafetyError = true,
                        canSuggestSwitchToHorde = false
                    )
                }
            } catch (e: Exception) {
                val suggestHorde = state.selectedProvider == ImageProvider.POLLINATIONS
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        progress = null,
                        errorMessage = e.localizedMessage
                            ?: "Ocurrió un error al conectar con el servidor gratuito.",
                        isSafetyError = false,
                        canSuggestSwitchToHorde = suggestHorde
                    )
                }
            }
        }
    }

    fun cancelGeneration() {
        val activeJobId = _uiState.value.progress?.activeJobId
        val key = _uiState.value.aiHordeApiKey
        generationJob?.cancel()
        generationJob = null
        if (!activeJobId.isNullOrBlank()) {
            viewModelScope.launch {
                generatorService.cancelAiHordeJob(activeJobId, key)
            }
        }
    }

    fun exportToGallery(record: SavedImageRecord) {
        viewModelScope.launch {
            val result = galleryRepo.exportToDeviceGallery(record)
            _uiState.update {
                it.copy(
                    statusMessage = result.getOrElse { err ->
                        err.localizedMessage ?: "No se pudo guardar en la galería del dispositivo."
                    }
                )
            }
        }
    }

    fun deleteRecord(record: SavedImageRecord) {
        viewModelScope.launch {
            val updated = galleryRepo.deleteRecord(record.id)
            _uiState.update {
                it.copy(
                    gallery = updated,
                    currentResult = if (it.currentResult?.id == record.id) null else it.currentResult,
                    viewerRecord = if (it.viewerRecord?.id == record.id) null else it.viewerRecord,
                    statusMessage = "Imagen eliminada del historial."
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val updated = galleryRepo.clearAll()
            _uiState.update {
                it.copy(
                    gallery = updated,
                    currentResult = null,
                    viewerRecord = null,
                    statusMessage = "Historial local eliminado."
                )
            }
        }
    }
}
