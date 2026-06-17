package com.iambest1.steamstore.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.donation.DonationConfig
import com.iambest1.steamstore.data.local.PlayTimeConfig
import com.iambest1.steamstore.data.local.PlayTimeConfigManager
import com.iambest1.steamstore.data.local.UserEntity
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val playTimeConfigManager: PlayTimeConfigManager
) : ViewModel() {

    val user: StateFlow<UserEntity?> = userRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val playTimeConfig: StateFlow<PlayTimeConfig> = playTimeConfigManager.config
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayTimeConfig())

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage

    private val _donationResult = MutableSharedFlow<String>()
    val donationResult: SharedFlow<String> = _donationResult

    init {
        viewModelScope.launch { userRepository.checkAndApplyTopUp() }
    }

    fun setAvatar(url: String) {
        viewModelScope.launch {
            val userId = user.value?.id ?: return@launch
            userRepository.setAvatar(userId, url)
        }
    }

    fun updateTopUpSettings(amount: Double, frequency: String) {
        viewModelScope.launch {
            val userId = user.value?.id ?: return@launch
            userRepository.updateTopUpSettings(userId, amount, frequency)
            _toastMessage.emit("设置已保存")
        }
    }

    fun updatePlayTimeConfig(max: Int) {
        viewModelScope.launch {
            playTimeConfigManager.updateConfig(max)
        }
    }

    fun donate(context: Context, amount: Double, method: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                when (method) {
                    "alipay" -> {
                        if (DonationConfig.ALIPAY_QR_URL.isNotBlank()) {
                            Intent(Intent.ACTION_VIEW, Uri.parse(DonationConfig.ALIPAY_QR_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(this)
                            }
                        } else {
                            throw IllegalArgumentException("URL not configured")
                        }
                    }
                    "wechat" -> {
                        if (DonationConfig.WECHAT_PAY_URL.isNotBlank()) {
                            Intent(Intent.ACTION_VIEW, Uri.parse(DonationConfig.WECHAT_PAY_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(this)
                            }
                        } else {
                            throw IllegalArgumentException("URL not configured")
                        }
                    }
                }
            } catch (_: ActivityNotFoundException) {
                _donationResult.emit("感谢支持！\n你慷慨解囊了 ¥%.2f".format(amount))
            } catch (_: Exception) {
                _donationResult.emit("感谢支持！\n你慷慨解囊了 ¥%.2f".format(amount))
            }
        }
    }

    fun logout() {
        viewModelScope.launch { userRepository.logout() }
    }
}
