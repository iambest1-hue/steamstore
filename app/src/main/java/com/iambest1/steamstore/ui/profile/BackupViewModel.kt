package com.iambest1.steamstore.ui.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.iambest1.steamstore.data.local.*
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userRepository: UserRepository,
    private val userDao: UserDao,
    private val ownedGameDao: OwnedGameDao,
    private val wishlistDao: WishlistDao,
    private val transactionDao: TransactionDao,
    private val achievementDao: AchievementDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    private val _exportUri = MutableSharedFlow<Uri>()
    val exportUri: SharedFlow<Uri> = _exportUri

    private val _importedUserName = MutableSharedFlow<String?>()
    val importedUserName: SharedFlow<String?> = _importedUserName

    fun exportData() {
        viewModelScope.launch {
            try {
                val userId = userRepository.currentUserId.first() ?: return@launch
                val user = userDao.getUserByIdOnce(userId)
                val libraryGames = ownedGameDao.getGamesByUserOnce(userId)
                val wishlist = wishlistDao.getWishlistOnce(userId)
                val transactions = transactionDao.getTransactionsOnce(userId)

                val allAchievements = mutableListOf<AchievementEntity>()
                libraryGames.forEach { game ->
                    allAchievements.addAll(achievementDao.getAllAchievements(userId, game.appId))
                }

                val backup = BackupData(
                    user = user?.let {
                        UserBackup(it.userName, it.avatarUrl, it.balance,
                            it.autoTopUpAmount, it.autoTopUpFrequency,
                            it.lastTopUpTime, it.createdAt)
                    },
                    library = libraryGames.map {
                        GameBackup(it.appId, it.packageId, it.name, it.headerImage,
                            it.pricePaid, it.purchaseDate, it.playTimeMinutes)
                    },
                    wishlist = wishlist.map {
                        WishlistBackup(it.appId, it.name, it.headerImage, it.price,
                            it.originalPrice, it.discountPercent, it.addedDate)
                    },
                    transactions = transactions.map {
                        TransactionBackup(it.appId, it.gameName, it.type, it.amount, it.timestamp)
                    },
                    achievements = allAchievements.map {
                        AchievementBackup(it.appId, it.name, it.displayName, it.description,
                            it.iconUrl, it.globalPercent, it.unlocked, it.unlockTime)
                    }
                )

                val json = Gson().toJson(backup)
                val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
                val file = File(context.cacheDir, "steam_backup_$date.json")
                file.writeText(json)

                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                _exportUri.emit(uri)
                _message.emit("导出成功")
            } catch (e: Exception) {
                _message.emit("导出失败：${e.message}")
            }
        }
    }

    fun importData(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                if (json.isBlank()) { _message.emit("文件为空"); return@launch }
                val backup = Gson().fromJson(json, BackupData::class.java)
                    ?: kotlin.run { _message.emit("文件格式错误"); return@launch }

                // Get or create user for import
                var userId = userRepository.currentUserId.firstOrNull() ?: kotlin.run {
                    val userName = backup.user?.userName ?: "导入用户"
                    val existing = userDao.getUserByName(userName)
                    val newId = existing?.id ?: userDao.insert(UserEntity(userName = userName))
                    sessionManager.setCurrentUser(newId)
                    newId
                }

                backup.user?.let { u ->
                    userDao.updateAvatar(userId, u.avatarUrl)
                    userDao.updateBalance(userId, u.balance)
                    userDao.updateTopUpSettings(userId, u.autoTopUpAmount, u.autoTopUpFrequency)
                }

                backup.library.forEach { g ->
                    if (!ownedGameDao.isOwned(userId, g.appId)) {
                        ownedGameDao.insert(OwnedGameEntity(
                            userId = userId, appId = g.appId, packageId = g.packageId,
                            name = g.name, headerImage = g.headerImage, pricePaid = g.pricePaid,
                            purchaseDate = g.purchaseDate, playTimeMinutes = g.playTimeMinutes
                        ))
                    }
                }

                backup.wishlist.forEach { w ->
                    wishlistDao.insert(WishlistEntity(
                        userId = userId, appId = w.appId, name = w.name,
                        headerImage = w.headerImage, price = w.price,
                        originalPrice = w.originalPrice, discountPercent = w.discountPercent,
                        addedDate = w.addedDate
                    ))
                }

                backup.transactions.forEach { t ->
                    transactionDao.insert(TransactionEntity(
                        userId = userId, appId = t.appId, gameName = t.gameName,
                        type = t.type, amount = t.amount, timestamp = t.timestamp
                    ))
                }

                backup.achievements.forEach { a ->
                    achievementDao.insertAll(listOf(AchievementEntity(
                        userId = userId, appId = a.appId, name = a.name,
                        displayName = a.displayName, description = a.description,
                        iconUrl = a.iconUrl, globalPercent = a.globalPercent,
                        unlocked = a.unlocked, unlockTime = a.unlockTime
                    )))
                }

                _message.emit("导入成功")
                _importedUserName.emit(backup.user?.userName)
            } catch (e: Exception) {
                _message.emit("导入失败：${e.message}")
            }
        }
    }
}