package com.ochedarts.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ochedarts.app.domain.model.*

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarColorHex: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
) {
    fun toDomain() = Player(
        id = id,
        name = name,
        avatarColorHex = avatarColorHex,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "matches",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player1Id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player2Id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("player1Id"), Index("player2Id"), Index("startedAt")]
)
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val inRule: String,
    val outRule: String,
    val format: String,
    val setsCount: Int,
    val legsCount: Int,
    val player1Id: Long,
    val player2Id: Long,
    val startingPlayerIndex: Int,
    val player1Sets: Int = 0,
    val player2Sets: Int = 0,
    val player1Legs: Int = 0,
    val player2Legs: Int = 0,
    val winnerPlayerId: Long? = null,
    val isCompleted: Boolean = false,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null
) {
    fun toGameConfig() = GameConfig(
        gameType = GameType.valueOf(gameType),
        inRule = InRule.valueOf(inRule),
        outRule = OutRule.valueOf(outRule),
        format = MatchFormat.valueOf(format),
        setsCount = setsCount,
        legsCount = legsCount
    )
}

@Entity(
    tableName = "visits",
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId"), Index("playerId")]
)
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: Long,
    val visitIndex: Int,
    val playerIndex: Int,
    val playerId: Long,
    val setNumber: Int,
    val legNumber: Int,
    val score: Int,
    val enteredScore: Int,
    val remainingBefore: Int,
    val remainingAfter: Int,
    val dartsThrown: Int,
    val dartsAtDouble: Int,
    val isBust: Boolean,
    val isCheckout: Boolean,
    val dartsSerialized: String?,
    val timestamp: Long
) {
    fun toDomain() = Visit(
        visitIndex = visitIndex,
        playerIndex = playerIndex,
        playerId = playerId,
        setNumber = setNumber,
        legNumber = legNumber,
        score = score,
        enteredScore = enteredScore,
        remainingBefore = remainingBefore,
        remainingAfter = remainingAfter,
        dartsThrown = dartsThrown,
        dartsAtDouble = dartsAtDouble,
        isBust = isBust,
        isCheckout = isCheckout,
        darts = Dart.parseList(dartsSerialized),
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(matchId: Long, visit: Visit) = VisitEntity(
            matchId = matchId,
            visitIndex = visit.visitIndex,
            playerIndex = visit.playerIndex,
            playerId = visit.playerId,
            setNumber = visit.setNumber,
            legNumber = visit.legNumber,
            score = visit.score,
            enteredScore = visit.enteredScore,
            remainingBefore = visit.remainingBefore,
            remainingAfter = visit.remainingAfter,
            dartsThrown = visit.dartsThrown,
            dartsAtDouble = visit.dartsAtDouble,
            isBust = visit.isBust,
            isCheckout = visit.isCheckout,
            dartsSerialized = Dart.serializeList(visit.darts),
            timestamp = visit.timestamp
        )
    }
}
