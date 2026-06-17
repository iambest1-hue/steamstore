package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "game_group_cross_ref",
    primaryKeys = ["gameId", "groupId"],
    foreignKeys = [
        ForeignKey(
            entity = OwnedGameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GameGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["groupId"])
    ]
)
data class GameGroupCrossRef(
    val gameId: Long,
    val groupId: Long
)
