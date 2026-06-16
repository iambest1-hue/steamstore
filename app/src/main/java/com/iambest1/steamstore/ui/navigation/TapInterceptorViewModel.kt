package com.iambest1.steamstore.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.repository.PlayTimeIncrementer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TapInterceptorViewModel @Inject constructor(
    private val playTimeIncrementer: PlayTimeIncrementer
) : ViewModel() {

    fun onTap() {
        viewModelScope.launch(Dispatchers.IO) {
            playTimeIncrementer.incrementRandomGame()
        }
    }
}
