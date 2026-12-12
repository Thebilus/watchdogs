package com.dedsec.lab.feature.command

import androidx.lifecycle.ViewModel
import com.dedsec.lab.core.auth.MissionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class MissionViewModel @Inject constructor(
    private val missions: MissionRepository
) : ViewModel() {
    private val _completed = MutableStateFlow(load())
    val completed: StateFlow<Set<String>> = _completed

    private fun load(): Set<String> =
        listOf("ed25519", "hibp", "sni", "oui", "onvif").filter { missions.isComplete(it) }.toSet()

    fun refresh() {
        _completed.value = load()
    }

    fun reset() {
        missions.reset()
        _completed.value = emptySet()
    }
}
