package com.iambest1.steamstore.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.iambest1.steamstore.data.local.AchievementDao
import com.iambest1.steamstore.data.local.GameGroupDao
import com.iambest1.steamstore.data.local.GameGroupEntity
import com.iambest1.steamstore.data.local.GameGroupCrossRef
import com.iambest1.steamstore.data.local.AppDatabase
import com.iambest1.steamstore.data.local.PlayTimeLogDao
import com.iambest1.steamstore.data.local.CartDao
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.TransactionDao
import com.iambest1.steamstore.data.local.UserDao
import com.iambest1.steamstore.data.local.WishlistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS play_time_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                userId INTEGER NOT NULL,
                appId INTEGER NOT NULL,
                addedMinutes INTEGER NOT NULL,
                totalMinutes INTEGER NOT NULL,
                timestamp INTEGER NOT NULL
            )
        """)
    }
}

private val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS `game_groups` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `userId` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
        """)
        database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_game_groups_userId_name` ON `game_groups` (`userId`, `name`)")
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS `game_group_cross_ref` (
                `gameId` INTEGER NOT NULL,
                `groupId` INTEGER NOT NULL,
                PRIMARY KEY(`gameId`, `groupId`),
                FOREIGN KEY(`gameId`) REFERENCES `owned_games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`groupId`) REFERENCES `game_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_game_group_cross_ref_groupId` ON `game_group_cross_ref` (`groupId`)")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "steam_store.db"
        ).addMigrations(MIGRATION_11_12, MIGRATION_12_13).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideUserDao(database: AppDatabase): UserDao {
        return database.userDao()
    }

    @Provides
    fun provideOwnedGameDao(database: AppDatabase): OwnedGameDao {
        return database.ownedGameDao()
    }

    @Provides
    fun provideCartDao(database: AppDatabase): CartDao {
        return database.cartDao()
    }

    @Provides
    fun provideWishlistDao(database: AppDatabase): WishlistDao {
        return database.wishlistDao()
    }

    @Provides
    fun provideTransactionDao(database: AppDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    fun provideAchievementDao(database: AppDatabase): AchievementDao {
        return database.achievementDao()
    }

    @Provides
    fun providePlayTimeLogDao(database: AppDatabase): PlayTimeLogDao {
        return database.playTimeLogDao()
    }

    @Provides
    fun provideGameGroupDao(database: AppDatabase): GameGroupDao {
        return database.gameGroupDao()
    }
}
