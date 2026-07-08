package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {

    val gameState: Flow<GameState?> = gameDao.getGameStateFlow()
    val allBusinesses: Flow<List<BusinessState>> = gameDao.getAllBusinessesFlow()
    val investmentPortfolio: Flow<List<InvestmentPortfolio>> = gameDao.getInvestmentPortfolioFlow()
    val allLuxuryItems: Flow<List<LuxuryItem>> = gameDao.getAllLuxuryItemsFlow()
    val allAchievements: Flow<List<Achievement>> = gameDao.getAllAchievementsFlow()
    val allMissions: Flow<List<Mission>> = gameDao.getAllMissionsFlow()

    suspend fun getGameState(): GameState? = gameDao.getGameState()
    suspend fun getAllBusinesses(): List<BusinessState> = gameDao.getAllBusinesses()
    suspend fun getInvestmentPortfolio(): List<InvestmentPortfolio> = gameDao.getInvestmentPortfolio()
    suspend fun getAllLuxuryItems(): List<LuxuryItem> = gameDao.getAllLuxuryItems()
    suspend fun getAllAchievements(): List<Achievement> = gameDao.getAllAchievements()
    suspend fun getAllMissions(): List<Mission> = gameDao.getAllMissions()

    suspend fun updateGameState(state: GameState) = gameDao.updateGameState(state)
    suspend fun updateBusiness(business: BusinessState) = gameDao.updateBusiness(business)
    suspend fun insertInvestment(portfolio: InvestmentPortfolio) = gameDao.insertInvestment(portfolio)
    suspend fun updateInvestment(portfolio: InvestmentPortfolio) = gameDao.updateInvestment(portfolio)
    suspend fun deleteInvestment(portfolio: InvestmentPortfolio) = gameDao.deleteInvestment(portfolio)
    suspend fun updateLuxuryItem(item: LuxuryItem) = gameDao.updateLuxuryItem(item)
    suspend fun updateAchievement(achievement: Achievement) = gameDao.updateAchievement(achievement)
    suspend fun updateMission(mission: Mission) = gameDao.updateMission(mission)

    suspend fun resetGame() {
        // Reset state
        updateGameState(
            GameState(
                id = 1,
                cash = 10000.0,
                gold = 10,
                diamonds = 5,
                lastActiveTime = System.currentTimeMillis(),
                bankDeposit = 0.0,
                bankLoan = 0.0,
                luckyWheelLastSpinTime = 0,
                dailyRewardLastClaimTime = 0,
                profileName = "Tycoon",
                profileAvatar = 0,
                totalTimePlayed = 0,
                clickCount = 0,
                businessesOwnedCount = 1
            )
        )

        // Reset Businesses
        val businesses = listOf(
            BusinessState("lemonade", "Lemonade Stand", level = 1, isUnlocked = true, baseCost = 100.0, costMultiplier = 1.15, baseIncome = 1.5, managerCost = 1000.0, orderIndex = 0),
            BusinessState("tea", "Tea Stall", level = 0, isUnlocked = false, baseCost = 800.0, costMultiplier = 1.15, baseIncome = 8.0, managerCost = 5000.0, orderIndex = 1),
            BusinessState("grocery", "Grocery Shop", level = 0, isUnlocked = false, baseCost = 5000.0, costMultiplier = 1.15, baseIncome = 45.0, managerCost = 25000.0, orderIndex = 2),
            BusinessState("restaurant", "Restaurant", level = 0, isUnlocked = false, baseCost = 30000.0, costMultiplier = 1.15, baseIncome = 250.0, managerCost = 120000.0, orderIndex = 3),
            BusinessState("clothing", "Clothing Store", level = 0, isUnlocked = false, baseCost = 180000.0, costMultiplier = 1.15, baseIncome = 1400.0, managerCost = 600000.0, orderIndex = 4),
            BusinessState("electronics", "Electronics Shop", level = 0, isUnlocked = false, baseCost = 1000000.0, costMultiplier = 1.15, baseIncome = 7500.0, managerCost = 3500000.0, orderIndex = 5),
            BusinessState("hotel", "Hotel Resort", level = 0, isUnlocked = false, baseCost = 6000000.0, costMultiplier = 1.15, baseIncome = 40000.0, managerCost = 20000000.0, orderIndex = 6),
            BusinessState("factory", "Mega Factory", level = 0, isUnlocked = false, baseCost = 35000000.0, costMultiplier = 1.15, baseIncome = 220000.0, managerCost = 100000000.0, orderIndex = 7),
            BusinessState("airline", "Global Airline", level = 0, isUnlocked = false, baseCost = 200000000.0, costMultiplier = 1.15, baseIncome = 1200000.0, managerCost = 500000000.0, orderIndex = 8),
            BusinessState("tech", "Tech Syndicate", level = 0, isUnlocked = false, baseCost = 1200000000.0, costMultiplier = 1.15, baseIncome = 7000000.0, managerCost = 3000000000.0, orderIndex = 9),
            BusinessState("space", "Space Venture", level = 0, isUnlocked = false, baseCost = 8000000000.0, costMultiplier = 1.15, baseIncome = 45000000.0, managerCost = 20000000000.0, orderIndex = 10)
        )
        gameDao.insertBusinesses(businesses)

        // Reset Luxury Items
        val luxuries = gameDao.getAllLuxuryItems().map { it.copy(isPurchased = false) }
        gameDao.insertLuxuryItems(luxuries)

        // Reset Achievements
        val achievements = gameDao.getAllAchievements().map { it.copy(progress = 0.0, isUnlocked = false) }
        gameDao.insertAchievements(achievements)

        // Reset Missions
        val missions = gameDao.getAllMissions().map { it.copy(progress = 0.0, isCompleted = false, isClaimed = false) }
        gameDao.insertMissions(missions)

        // Reset Investment Portfolio (Delete all items)
        val portfolio = gameDao.getInvestmentPortfolio()
        portfolio.forEach { gameDao.deleteInvestment(it) }
    }
}
