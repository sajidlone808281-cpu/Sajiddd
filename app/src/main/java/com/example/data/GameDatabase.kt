package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        GameState::class,
        BusinessState::class,
        InvestmentPortfolio::class,
        LuxuryItem::class,
        Achievement::class,
        Mission::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {

    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "billionaire_empire_db"
                )
                    .addCallback(GameDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class GameDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    val dao = database.gameDao()

                    // 1. Initial Game State
                    dao.updateGameState(
                        GameState(
                            id = 1,
                            cash = 10000.0,
                            gold = 10,
                            diamonds = 5,
                            lastActiveTime = System.currentTimeMillis()
                        )
                    )

                    // 2. Initial Businesses
                    val initialBusinesses = listOf(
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
                    dao.insertBusinesses(initialBusinesses)

                    // 3. Initial Luxury Items
                    val initialLuxuryItems = listOf(
                        LuxuryItem("luxury_car", "Luxury Sedan", 150000.0, "CAR", false),
                        LuxuryItem("sports_car", "Super Sports Car", 750000.0, "CAR", false),
                        LuxuryItem("suburban_mansion", "Suburban Mansion", 4000000.0, "MANSION", false),
                        LuxuryItem("island_villa", "Tropical Island Villa", 25000000.0, "MANSION", false),
                        LuxuryItem("mega_yacht", "Mega Yacht 'Imperator'", 150000000.0, "YACHT", false),
                        LuxuryItem("private_jet", "Gulfstream Private Jet", 950000000.0, "JET", false)
                    )
                    dao.insertLuxuryItems(initialLuxuryItems)

                    // 4. Initial Achievements
                    val initialAchievements = listOf(
                        Achievement("earn_50k", "Tycoon Apprentice", "Earn ₹50,000 lifetime cash", 0.0, 50000.0, false, 5, 2),
                        Achievement("own_5_biz", "Empire Builder", "Unlock 5 different businesses", 1.0, 5.0, false, 10, 5),
                        Achievement("reach_lvl_100", "Master Optimizer", "Reach level 100 across all businesses", 1.0, 100.0, false, 15, 8),
                        Achievement("deposit_100k", "Smart Saver", "Deposit ₹100,000 or more in the bank", 0.0, 100000.0, false, 10, 5),
                        Achievement("buy_luxury", "Elite Taste", "Purchase your first luxury item", 0.0, 1.0, false, 25, 10),
                        Achievement("space_tycoon", "Cosmic Billionaire", "Unlock the Space Venture business", 0.0, 1.0, false, 50, 25)
                    )
                    dao.insertAchievements(initialAchievements)

                    // 5. Initial Missions
                    val initialMissions = listOf(
                        Mission("tap_50", "Manual Clicker", "Tap the clicker 50 times", 0.0, 50.0, false, false, 5000.0, 2),
                        Mission("unlock_tea", "Chai Empire", "Unlock the Tea Stall business", 0.0, 1.0, false, false, 15000.0, 5),
                        Mission("invest_stock", "Wall Street Starter", "Buy stock or crypto for the first time", 0.0, 1.0, false, false, 25000.0, 3),
                        Mission("bank_deposit_10k", "Stash Cash", "Deposit ₹10,000 into your Bank Account", 0.0, 10000.0, false, false, 10000.0, 2)
                    )
                    dao.insertMissions(initialMissions)
                }
            }
        }
    }
}
