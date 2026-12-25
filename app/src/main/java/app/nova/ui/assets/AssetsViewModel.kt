package app.nova.ui.assets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.assets.AssetManager
import app.nova.core.assets.AssetType
import app.nova.core.assets.AssetUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssetsUiState(
    val assets: List<AssetUiModel> = emptyList(),
    val selectedType: AssetType? = null,
    val isLoading: Boolean = false,
    val message: String? = null
)

class AssetsViewModel(
    private val assetManager: AssetManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AssetsUiState())
    val uiState: StateFlow<AssetsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            assetManager.refresh()
            assetManager.assets.collect { list ->
                _uiState.update { state ->
                    state.copy(
                        assets = filter(list, state.selectedType),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun filterByType(type: AssetType?) {
        _uiState.update { state ->
            state.copy(
                selectedType = type,
                assets = filter(assetManager.assets.value, type)
            )
        }
    }

    fun download(assetId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(message = null) }
            assetManager.download(assetId)
        }
    }

    fun cancel(assetId: String) {
        assetManager.cancel(assetId)
        _uiState.update { it.copy(message = "Отмена…") }
    }

    fun delete(assetId: String) {
        viewModelScope.launch {
            assetManager.delete(assetId)
            _uiState.update { it.copy(message = "Ассет удалён") }
        }
    }

    fun setActive(assetId: String) {
        viewModelScope.launch {
            assetManager.setActive(assetId)
            _uiState.update { it.copy(message = "Выбрано как активное") }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun filter(list: List<AssetUiModel>, type: AssetType?): List<AssetUiModel> {
        return if (type == null) list else list.filter { it.manifest.type == type }
    }
}
