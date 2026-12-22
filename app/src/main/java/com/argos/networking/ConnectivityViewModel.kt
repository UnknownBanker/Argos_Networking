package com.argos.networking

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.debounce

class ConnectivityViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val observer = ConnectivityObserver(
        application.applicationContext
    )

    val internetStatus: StateFlow<InternetStatus?> =
        observer.observe()
    .debounce(1000)
    .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
}
