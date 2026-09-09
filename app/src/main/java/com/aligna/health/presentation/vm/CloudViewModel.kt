package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.data.repository.CloudMessage
import com.aligna.health.data.repository.CloudRepository
import com.aligna.health.data.repository.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CloudViewModel @Inject constructor(
    private val cloud: CloudRepository
) : ViewModel() {
    private val _messages = MutableStateFlow<List<CloudMessage>>(emptyList())
    val messages: StateFlow<List<CloudMessage>> = _messages

    private val _lastOpOk = MutableStateFlow<SyncResult?>(null)
    val lastOpOk: StateFlow<SyncResult?> = _lastOpOk

    fun refreshMessages() = viewModelScope.launch {
        _messages.value = cloud.myMessages()
    }

    fun sendMessage(text: String, onDone: (SyncResult) -> Unit = {}) = viewModelScope.launch {
        val r = cloud.saveMessage(text)
        _lastOpOk.value = r
        refreshMessages()
        onDone(r)
    }

    fun deleteMessage(id: String) = viewModelScope.launch {
        if (cloud.deleteMessage(id)) refreshMessages()
    }

    fun sendRating(stars: Int, onDone: (SyncResult) -> Unit = {}) = viewModelScope.launch {
        val r = cloud.saveRating(stars)
        _lastOpOk.value = r
        onDone(r)
    }

    fun syncProfile(data: Map<String, Any>, onDone: (SyncResult) -> Unit = {}) = viewModelScope.launch {
        onDone(cloud.saveProfile(data))
    }
}
