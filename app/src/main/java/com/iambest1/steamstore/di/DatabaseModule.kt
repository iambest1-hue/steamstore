package com.iambest1.steamstore.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.iambest1.steamstore.data.local.AchievementDao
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
        ).addMigrations(MIGRATION_11_12).fallbackToDestructiveMigration().build()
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
}
