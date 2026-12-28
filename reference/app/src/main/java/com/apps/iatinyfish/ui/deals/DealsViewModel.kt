package com.apps.iatinyfish.ui.deals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apps.iatinyfish.data.model.ProductOffer
import com.apps.iatinyfish.data.repository.DealsRepository
import com.apps.iatinyfish.data.repository.DealsRepositoryProvider
import com.apps.iatinyfish.data.repository.RemoteSearchException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DealsUiState(
    val query: String = "",
    val searchState: DealsSearchState = DealsSearchState.Idle,
    val isPreviewData: Boolean = true,
    val selectedOffer: ProductOffer? = null,
)

sealed interface DealsSearchState {
    data object Idle : DealsSearchState
    data class Loading(val query: String) : DealsSearchState
    data class Success(val query: String, val offers: List<ProductOffer>) : DealsSearchState
    data class Empty(val query: String) : DealsSearchState
    data class Error(
        val query: String,
        val message: String,
        val canRetry: Boolean = true,
    ) : DealsSearchState
}

sealed interface DealsEvent {
    data class QueryChanged(val value: String) : DealsEvent
    data object SubmitSearch : DealsEvent
    data class UseSuggestion(val value: String) : DealsEvent
    data class OpenOffer(val offer: ProductOffer) : DealsEvent
    data object Back : DealsEvent
    data object BackToHome : DealsEvent
}

class DealsViewModel(
    private val repository: DealsRepository = DealsRepositoryProvider.create(),
) : ViewModel() {
    private var searchJob: Job? = null
    private var searchVersion = 0L
    private val _state = MutableStateFlow(DealsUiState(isPreviewData = repository.isPreviewData))
    val state: StateFlow<DealsUiState> = _state.asStateFlow()

    fun onEvent(event: DealsEvent) {
        when (event) {
            is DealsEvent.QueryChanged -> onQueryChanged(event.value)
            DealsEvent.SubmitSearch -> search(_state.value.query)
            is DealsEvent.UseSuggestion -> {
                cancelActiveSearch()
                _state.update {
                    it.copy(
                        query = event.value,
                        searchState = DealsSearchState.Idle,
                        selectedOffer = null,
                    )
                }
                search(event.value)
            }
            is DealsEvent.OpenOffer -> _state.update { it.copy(selectedOffer = event.offer) }
            DealsEvent.Back -> _state.update { it.copy(selectedOffer = null) }
            DealsEvent.BackToHome -> {
                cancelActiveSearch()
                _state.update { it.copy(searchState = DealsSearchState.Idle, selectedOffer = null) }
            }
        }
    }

    private fun onQueryChanged(query: String) {
        cancelActiveSearch()
        _state.update {
            it.copy(
                query = query,
                searchState = DealsSearchState.Idle,
                selectedOffer = null,
            )
        }
    }

    private fun search(rawQuery: String) {
        val query = rawQuery.trim()
        cancelActiveSearch()

        if (query.isEmpty()) {
            _state.update {
                it.copy(
                    query = query,
                    searchState = DealsSearchState.Error(
                        query = query,
                        message = "Escribe un producto para iniciar la búsqueda.",
                        canRetry = false,
                    ),
                    selectedOffer = null,
                )
            }
            return
        }

        val requestVersion = searchVersion
        searchJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    query = query,
                    searchState = DealsSearchState.Loading(query),
                    selectedOffer = null,
                )
            }
            try {
                val offers = repository.search(query)
                ensureActive()
                if (requestVersion != searchVersion) return@launch

                val result = if (offers.isEmpty()) {
                    DealsSearchState.Empty(query)
                } else {
                    DealsSearchState.Success(query, offers)
                }
                _state.update { it.copy(searchState = result) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: RemoteSearchException) {
                if (requestVersion == searchVersion) {
                    _state.update {
                        it.copy(
                            searchState = DealsSearchState.Error(
                                query = query,
                                message = exception.message
                                    ?: "No fue posible completar la búsqueda.",
                            ),
                        )
                    }
                }
            } catch (_: Exception) {
                if (requestVersion == searchVersion) {
                    _state.update {
                        it.copy(
                            searchState = DealsSearchState.Error(
                                query = query,
                                message = "Ocurrió un error inesperado. Inténtalo de nuevo.",
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun cancelActiveSearch() {
        searchVersion += 1
        searchJob?.cancel()
        searchJob = null
    }
}
