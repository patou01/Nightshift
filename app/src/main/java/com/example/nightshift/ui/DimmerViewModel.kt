package com.example.nightshift.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nightshift.data.DimmerConfig
import com.example.nightshift.data.DimmerRepository
import com.example.nightshift.service.ScreenDimmerService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel exposing state flows and control functions for the Screen Dimmer UI.
 */
class DimmerViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: DimmerRepository = DimmerRepository.getInstance(application),
) : AndroidViewModel(application) {

    /**
     * Observable state flow of the current dimmer configuration.
     */
    val uiState: StateFlow<DimmerConfig> = repository.configState

    fun updateIntensity(intensity: Float) {
        viewModelScope.launch {
            repository.updateIntensity(intensity)
        }
    }

    fun updateRgb(red: Int, green: Int, blue: Int) {
        viewModelScope.launch {
            repository.updateRgb(red, green, blue)
        }
    }

    fun setServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setServiceEnabled(enabled)
            val context = getApplication<Application>()
            if (enabled) {
                ScreenDimmerService.startService(context)
            } else {
                ScreenDimmerService.stopService(context)
            }
        }
    }

    fun setAutoNightModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoNightModeEnabled(enabled)
        }
    }

    fun updateNightModeMultiplier(multiplier: Float) {
        viewModelScope.launch {
            repository.updateNightModeMultiplier(multiplier)
        }
    }

    fun updateConfig(config: DimmerConfig) {
        viewModelScope.launch {
            repository.updateConfig(config)
        }
    }
}
