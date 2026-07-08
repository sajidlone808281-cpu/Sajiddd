package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_state")
data class GameState(
    @PrimaryKey val id: Int = 1,
    val cash: Double = 10000.0,
    val gold: Int = 10,
    val diamonds: Int = 5,
    val lastActiveTime: Long = System.currentTimeMillis(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val isDarkMode: Boolean = true,
    val bankDeposit: Double = 0.0,
    val bankLoan: Double = 0.0,
    val luckyWheelLastSpinTime: Long = 0,
    val dailyRewardLastClaimTime: Long = 0,
    val profileName: String = "Tycoon",
    val profileAvatar: Int = 0,
    val totalTimePlayed: Long = 0, // in seconds
    val clickCount: Int = 0,
    val businessesOwnedCount: Int = 1
)

@Entity(tableName = "business_state")
data class BusinessState(
    @PrimaryKey val id: String,
    val name: String,
    val level: Int = 0,
    val isUnlocked: Boolean = false,
    val baseCost: Double,
    val costMultiplier: Double = 1.15,
    val baseIncome: Double,
    val incomeMultiplier: Double = 1.0,
    val managerUnlocked: Boolean = false,
    val managerCost: Double,
    val orderIndex: Int
)

@Entity(tableName = "investment_portfolio")
data class InvestmentPortfolio(
    @PrimaryKey val id: String, // Symbol like "BTC", "TSLA", or ID like "APARTMENT"
    val name: String,
    val type: String, // "STOCK", "CRYPTO", "REAL_ESTATE"
    val quantityOwned: Double = 0.0,
    val averageBuyPrice: Double = 0.0
)

@Entity(tableName = "luxury_item")
data class LuxuryItem(
    @PrimaryKey val id: String,
    val name: String,
    val cost: Double,
    val type: String, // "CAR", "MANSION", "YACHT", "JET"
    val isPurchased: Boolean = false
)

@Entity(tableName = "achievement")
data class Achievement(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val progress: Double = 0.0,
    val target: Double,
    val isUnlocked: Boolean = false,
    val rewardGold: Int = 0,
    val rewardDiamonds: Int = 0
)

@Entity(tableName = "mission")
data class Mission(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val progress: Double = 0.0,
    val target: Double,
    val isCompleted: Boolean = false,
    val isClaimed: Boolean = false,
    val rewardCash: Double = 0.0,
    val rewardGold: Int = 0
)
