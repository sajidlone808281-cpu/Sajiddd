package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    // --- GAME STATE ---
    @Query("SELECT * FROM game_state WHERE id = 1 LIMIT 1")
    fun getGameStateFlow(): Flow<GameState?>

    @Query("SELECT * FROM game_state WHERE id = 1 LIMIT 1")
    suspend fun getGameState(): GameState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateGameState(gameState: GameState)

    // --- BUSINESS STATE ---
    @Query("SELECT * FROM business_state ORDER BY orderIndex ASC")
    fun getAllBusinessesFlow(): Flow<List<BusinessState>>

    @Query("SELECT * FROM business_state ORDER BY orderIndex ASC")
    suspend fun getAllBusinesses(): List<BusinessState>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusinesses(businesses: List<BusinessState>)

    @Update
    suspend fun updateBusiness(business: BusinessState)

    // --- INVESTMENT PORTFOLIO ---
    @Query("SELECT * FROM investment_portfolio")
    fun getInvestmentPortfolioFlow(): Flow<List<InvestmentPortfolio>>

    @Query("SELECT * FROM investment_portfolio")
    suspend fun getInvestmentPortfolio(): List<InvestmentPortfolio>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestment(portfolio: InvestmentPortfolio)

    @Update
    suspend fun updateInvestment(portfolio: InvestmentPortfolio)

    @Delete
    suspend fun deleteInvestment(portfolio: InvestmentPortfolio)

    // --- LUXURY ITEM ---
    @Query("SELECT * FROM luxury_item")
    fun getAllLuxuryItemsFlow(): Flow<List<LuxuryItem>>

    @Query("SELECT * FROM luxury_item")
    suspend fun getAllLuxuryItems(): List<LuxuryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLuxuryItems(items: List<LuxuryItem>)

    @Update
    suspend fun updateLuxuryItem(item: LuxuryItem)

    // --- ACHIEVEMENTS ---
    @Query("SELECT * FROM achievement")
    fun getAllAchievementsFlow(): Flow<List<Achievement>>

    @Query("SELECT * FROM achievement")
    suspend fun getAllAchievements(): List<Achievement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievements(achievements: List<Achievement>)

    @Update
    suspend fun updateAchievement(achievement: Achievement)

    // --- MISSIONS ---
    @Query("SELECT * FROM mission")
    fun getAllMissionsFlow(): Flow<List<Mission>>

    @Query("SELECT * FROM mission")
    suspend fun getAllMissions(): List<Mission>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissions(missions: List<Mission>)

    @Update
    suspend fun updateMission(mission: Mission)
}
