package com.capstonebangkit.voishy.ui.screen.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.Settings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val settings: Settings) : ViewModel() {
    private val _done = MutableStateFlow<Boolean?>(null)

    /** Null until the settings are read. */
    val done: StateFlow<Boolean?> = _done

    init {
        viewModelScope.launch { _done.value = settings.onboarded() }
    }

    fun leave() {
        _done.value = true
        viewModelScope.launch { settings.saveOnboarded() }
    }
}
