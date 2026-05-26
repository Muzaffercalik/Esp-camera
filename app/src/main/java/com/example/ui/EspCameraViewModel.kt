package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EspUiState(
    val detectedObjects: List<EspObject> = emptyList(),
    val lockedObject: EspObject? = null,
    val isScanning: Boolean = false,
    val selectedScenarioId: String = "sports_car",
    val errorMessage: String? = null,
    val useLiveCamera: Boolean = false,
    val autonomousLockMode: Boolean = true,    // True: Auto lock high confidence target
    val trackingLoopEnabled: Boolean = false,   // True: Continuous 4s scan cycle
    val activeTab: Int = 0,                     // 0: ESP HUD, 1: Preset Seçici, 2: Aktivite Günlüğü
    val apiKeyWarning: Boolean = false,
    val simulationMode: Boolean = true,          // Initial true if API KEY is default
    val scanCounter: Int = 0
)

class EspCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HistoryDatabase.getDatabase(application)
    private val historyDao = database.historyDao
    private val repository = GeminiRepository()

    private val _uiState = MutableStateFlow(EspUiState())
    val uiState: StateFlow<EspUiState> = _uiState.asStateFlow()

    val historyLogs = historyDao.getAllHistory()

    private var trackingJob: Job? = null

    init {
        // Evaluate API key to set initial simulationMode
        val key = BuildConfig.GEMINI_API_KEY
        val hasNoKey = key.isEmpty() || key == "MY_GEMINI_API_KEY"
        _uiState.update {
            it.copy(
                simulationMode = hasNoKey,
                apiKeyWarning = hasNoKey
            )
        }
        // Load initial scenario sample
        selectScenario("sports_car")
    }

    fun selectScenario(id: String) {
        val scenario = PresetScenarios.list.firstOrNull { it.id == id } ?: return
        _uiState.update {
            it.copy(
                selectedScenarioId = id,
                detectedObjects = emptyList(),
                lockedObject = null,
                errorMessage = null
            )
        }
        
        // If simulation is active, auto-populate simulated detections
        if (_uiState.value.simulationMode) {
            simulateDetections(scenario.sampleObjects)
        }
    }

    fun setSimulationMode(enabled: Boolean) {
        _uiState.update { it.copy(simulationMode = enabled) }
        val scenario = PresetScenarios.list.firstOrNull { it.id == _uiState.value.selectedScenarioId }
        if (enabled && scenario != null) {
            simulateDetections(scenario.sampleObjects)
        } else if (!enabled) {
            _uiState.update { it.copy(detectedObjects = emptyList(), lockedObject = null) }
        }
    }

    private fun simulateDetections(samples: List<EspObject>) {
        _uiState.update {
            it.copy(
                detectedObjects = samples,
                lockedObject = if (it.autonomousLockMode) samples.firstOrNull() else null,
                isScanning = false
            )
        }
        // Save to Database History
        viewModelScope.launch {
            samples.forEach { obj ->
                historyDao.insertHistory(
                    HistoryEntity(
                        timestamp = System.currentTimeMillis() - (Math.random() * 50000).toLong(),
                        label = obj.label,
                        category = obj.category,
                        details = obj.details,
                        distance = obj.estimated_distance ?: "0.0m",
                        gender = obj.gender ?: "belirsiz",
                        confidence = 0.94f
                    )
                )
            }
        }
    }

    fun triggerScan(bitmap: Bitmap?) {
        if (_uiState.value.isScanning) return

        _uiState.update { it.copy(isScanning = true, errorMessage = null) }

        viewModelScope.launch {
            if (_uiState.value.simulationMode || bitmap == null) {
                // Perform quick simulated feedback scanning animation
                delay(1800)
                val scenId = _uiState.value.selectedScenarioId
                val scenario = PresetScenarios.list.firstOrNull { it.id == scenId }
                if (scenario != null) {
                    simulateDetections(scenario.sampleObjects)
                } else {
                    _uiState.update { it.copy(isScanning = false) }
                }
                _uiState.update { it.copy(scanCounter = it.scanCounter + 1) }
            } else {
                // Real Gemini vision scan using repository
                try {
                    val result = repository.analyzeImage(bitmap)
                    _uiState.update {
                        it.copy(
                            detectedObjects = result.objects,
                            lockedObject = if (it.autonomousLockMode) result.objects.firstOrNull() else null,
                            isScanning = false,
                            errorMessage = null,
                            scanCounter = it.scanCounter + 1
                        )
                    }

                    // Save real results to history log DB
                    result.objects.forEach { obj ->
                        historyDao.insertHistory(
                            HistoryEntity(
                                timestamp = System.currentTimeMillis(),
                                label = obj.label,
                                category = obj.category,
                                details = obj.details,
                                distance = obj.estimated_distance ?: "Açık",
                                gender = obj.gender ?: "belirsiz",
                                confidence = 0.98f
                            )
                        )
                    }

                } catch (e: Exception) {
                    Log.e("EspCameraViewModel", "Gemini scan failed", e)
                    _uiState.update {
                        it.copy(
                            isScanning = false,
                            errorMessage = e.localizedMessage ?: "Gemini tespiti sırasında hata oluştu."
                        )
                    }
                }
            }
        }
    }

    fun lockObject(obj: EspObject?) {
        _uiState.update { it.copy(lockedObject = obj) }
    }

    fun setAutonomousLockMode(enabled: Boolean) {
        _uiState.update {
            val nextLock = if (enabled) it.detectedObjects.firstOrNull() else it.lockedObject
            it.copy(autonomousLockMode = enabled, lockedObject = nextLock)
        }
    }

    fun toggleTrackingLoop(enabled: Boolean, activeBitmapProvider: () -> Bitmap?) {
        _uiState.update { it.copy(trackingLoopEnabled = enabled) }
        trackingJob?.cancel()

        if (enabled) {
            trackingJob = viewModelScope.launch {
                while (true) {
                    delay(5000) // Scan every 5 seconds for simulation
                    val currentBitmap = activeBitmapProvider()
                    triggerScan(currentBitmap)
                }
            }
        }
    }

    fun setUseLiveCamera(enabled: Boolean) {
        _uiState.update { it.copy(useLiveCamera = enabled, errorMessage = null) }
    }

    fun setTab(index: Int) {
        _uiState.update { it.copy(activeTab = index) }
    }

    fun clearLogHistory() {
        viewModelScope.launch {
            historyDao.clearAll()
        }
    }

    override fun onCleared() {
        super.onCleared()
        trackingJob?.cancel()
    }
}
