package com.securevote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securevote.app.BuildConfig
import com.securevote.app.flow.FoundationTransportRunner
import com.securevote.app.flow.TransportRunResult
import com.securevote.app.network.BackendApiClient
import com.securevote.app.network.SampleElection
import com.securevote.app.transport.CardTransport
import com.securevote.app.transport.SimulatorTransport
import com.securevote.app.transport.mock.MockCardTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DebugUiState(
    val bridgeUrl: String = BuildConfig.DEFAULT_BRIDGE_URL,
    val backendUrl: String = BuildConfig.DEFAULT_BACKEND_URL,
    val cardRef: String = BuildConfig.DEFAULT_CARD_REF,
    val useMockTransport: Boolean = false,
    val isRunning: Boolean = false,
    val bridgeHealth: String = "Chưa kiểm tra",
    val backendHealth: String = "Chưa kiểm tra",
    val lastResult: TransportRunResult? = null,
    val errorMessage: String? = null,
    val logs: List<String> = emptyList(),
    val sampleElections: List<SampleElection> = emptyList(),
    val electionsNote: String? = null
)

class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DebugUiState())
    val uiState: StateFlow<DebugUiState> = _uiState.asStateFlow()

    fun updateBridgeUrl(url: String) {
        _uiState.update { it.copy(bridgeUrl = url) }
    }

    fun updateBackendUrl(url: String) {
        _uiState.update { it.copy(backendUrl = url) }
    }

    fun updateCardRef(cardRef: String) {
        _uiState.update { it.copy(cardRef = cardRef) }
    }

    fun setUseMockTransport(useMock: Boolean) {
        _uiState.update { it.copy(useMockTransport = useMock) }
    }

    private fun createTransport(state: DebugUiState): CardTransport {
        return if (state.useMockTransport) {
            MockCardTransport()
        } else {
            SimulatorTransport(state.bridgeUrl)
        }
    }

    fun checkServicesHealth() {
        val state = _uiState.value
        if (state.isRunning) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    errorMessage = null,
                    bridgeHealth = "Đang kiểm tra...",
                    backendHealth = "Đang kiểm tra..."
                )
            }

            val transport = createTransport(state)
            val backend = BackendApiClient(state.backendUrl)

            val bridgeRes = transport.checkHealth()
            val backendRes = backend.checkHealth()

            _uiState.update { current ->
                current.copy(
                    isRunning = false,
                    bridgeHealth = bridgeRes.fold(
                        onSuccess = { msg -> "OK: $msg" },
                        onFailure = { err -> "LỖI: ${err.message}" }
                    ),
                    backendHealth = backendRes.fold(
                        onSuccess = { msg -> "OK: $msg" },
                        onFailure = { err -> "LỖI: ${err.message}" }
                    )
                )
            }
        }
    }

    fun runTransportFlow() {
        val state = _uiState.value
        if (state.isRunning) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunning = true,
                    errorMessage = null,
                    lastResult = null,
                    logs = emptyList()
                )
            }

            val transport = createTransport(state)
            val backend = BackendApiClient(state.backendUrl)
            val runner = FoundationTransportRunner(transport, backend)

            try {
                val result = runner.runEndToEnd(
                    cardRef = state.cardRef.trim().ifEmpty { BuildConfig.DEFAULT_CARD_REF },
                    onLog = { line ->
                        _uiState.update { cur -> cur.copy(logs = cur.logs + line) }
                    }
                )
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        lastResult = result
                    )
                }
            } catch (e: Throwable) {
                _uiState.update { cur ->
                    cur.copy(
                        isRunning = false,
                        errorMessage = e.message ?: "Lỗi không xác định",
                        logs = cur.logs + "LỖI: ${e.message}"
                    )
                }
            }
        }
    }

    fun fetchSampleElections() {
        val state = _uiState.value
        if (state.isRunning) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true, electionsNote = "Đang tải...") }
            val backend = BackendApiClient(state.backendUrl)
            val res = backend.getSampleElections()
            _uiState.update { cur ->
                res.fold(
                    onSuccess = { list ->
                        cur.copy(
                            isRunning = false,
                            sampleElections = list,
                            electionsNote = if (list.isEmpty()) "Danh sách mẫu trống" else "Đã tải ${list.size} cuộc bầu chọn mẫu (DEV)"
                        )
                    },
                    onFailure = { err ->
                        cur.copy(
                            isRunning = false,
                            sampleElections = emptyList(),
                            electionsNote = "Không tải được election mẫu: ${err.message}"
                        )
                    }
                )
            }
        }
    }
}
