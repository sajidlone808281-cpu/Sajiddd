package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GameDatabase.getDatabase(application, viewModelScope)
    private val repository = GameRepository(db.gameDao())

    // --- Core UI Observables (From DB) ---
    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private val _businesses = MutableStateFlow<List<BusinessState>>(emptyList())
    val businesses: StateFlow<List<BusinessState>> = _businesses.asStateFlow()

    private val _portfolio = MutableStateFlow<List<InvestmentPortfolio>>(emptyList())
    val portfolio: StateFlow<List<InvestmentPortfolio>> = _portfolio.asStateFlow()

    private val _luxuryItems = MutableStateFlow<List<LuxuryItem>>(emptyList())
    val luxuryItems: StateFlow<List<LuxuryItem>> = _luxuryItems.asStateFlow()

    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    val achievements: StateFlow<List<Achievement>> = _achievements.asStateFlow()

    private val _missions = MutableStateFlow<List<Mission>>(emptyList())
    val missions: StateFlow<List<Mission>> = _missions.asStateFlow()

    // --- Dynamic Market Prices (InMemory Fluctuating States) ---
    val stockMarket = mutableStateListOf<MarketItem>()
    val cryptoMarket = mutableStateListOf<MarketItem>()

    // --- Dynamic UI Popup States ---
    val offlineEarnings = mutableStateOf<Double?>(null)
    val offlineEarningsDuration = mutableStateOf<Long>(0)
    val spinResult = mutableStateOf<String?>(null)
    val isSpinning = mutableStateOf(false)
    val gameMessage = mutableStateOf<String?>(null)

    // --- Stats Tracking (Lifetime cached) ---
    val lifetimeEarnings = mutableStateOf(10000.0)

    // --- Timers & Coroutines Jobs ---
    private var gameLoopJob: Job? = null
    private var marketLoopJob: Job? = null

    init {
        // Load initial market prices
        stockMarket.addAll(InvestmentMarket.initialStocks)
        cryptoMarket.addAll(InvestmentMarket.initialCryptos)

        // Observe flows from DB
        viewModelScope.launch {
            repository.gameState.collectLatest { state ->
                if (state != null) {
                    _gameState.value = state
                    // Calculate lifetime earnings approx: current cash + bank deposit + current investments value + spend on assets
                }
            }
        }

        viewModelScope.launch {
            repository.allBusinesses.collectLatest { list ->
                _businesses.value = list
            }
        }

        viewModelScope.launch {
            repository.investmentPortfolio.collectLatest { list ->
                _portfolio.value = list
            }
        }

        viewModelScope.launch {
            repository.allLuxuryItems.collectLatest { list ->
                _luxuryItems.value = list
            }
        }

        viewModelScope.launch {
            repository.allAchievements.collectLatest { list ->
                _achievements.value = list
            }
        }

        viewModelScope.launch {
            repository.allMissions.collectLatest { list ->
                _missions.value = list
            }
        }

        // Initialize game loops
        startGameLoops()
    }

    private fun startGameLoops() {
        // Cancel if already running
        gameLoopJob?.cancel()
        marketLoopJob?.cancel()

        // 1. Main Game Tick Loop (Runs every 1 second)
        gameLoopJob = viewModelScope.launch(Dispatchers.Default) {
            // Wait for DB to load
            while (_gameState.value == null || _businesses.value.isEmpty()) {
                delay(200)
            }

            // Perform Offline Income calculation on first load
            calculateOfflineIncome()

            var autoSaveCounter = 0
            while (true) {
                delay(1000)
                autoSaveCounter++
                val state = _gameState.value ?: continue
                val bizList = _businesses.value

                // A. Calculate passive income from automated businesses
                var passiveIncomePerSecond = 0.0
                bizList.forEach { biz ->
                    if (biz.isUnlocked && biz.level > 0 && biz.managerUnlocked) {
                        passiveIncomePerSecond += biz.baseIncome * biz.level * biz.incomeMultiplier
                    }
                }

                // B. Add passive income from Real Estate investments
                val portfolioList = _portfolio.value
                portfolioList.forEach { inv ->
                    if (inv.type == "REAL_ESTATE") {
                        val realEstate = InvestmentMarket.realEstateItems.find { it.id == inv.id }
                        if (realEstate != null) {
                            passiveIncomePerSecond += realEstate.passiveIncome * inv.quantityOwned
                        }
                    }
                }

                // C. Interest calculation (0.05% per second on Bank Deposit)
                var interestEarned = 0.0
                if (state.bankDeposit > 0) {
                    interestEarned = state.bankDeposit * 0.0005
                }

                // D. Loan interest (0.1% per second outstanding debt)
                var loanCost = 0.0
                if (state.bankLoan > 0) {
                    loanCost = state.bankLoan * 0.001
                }

                // E. Net change
                val netIncome = passiveIncomePerSecond + interestEarned - loanCost
                val newCash = (state.cash + netIncome).coerceAtLeast(0.0)
                val newDeposit = state.bankDeposit + interestEarned
                val newLoan = (state.bankLoan + loanCost).coerceAtLeast(0.0)

                lifetimeEarnings.value += passiveIncomePerSecond + interestEarned

                // Update Achievements & Missions based on new cash
                checkProgress(newCash, bizList)

                // Update GameState in Flow memory
                val updatedState = state.copy(
                    cash = newCash,
                    bankLoan = newLoan,
                    totalTimePlayed = state.totalTimePlayed + 1,
                    lastActiveTime = System.currentTimeMillis()
                )
                _gameState.value = updatedState

                // Save to Database every 10 seconds (or immediately if autoSaveCounter >= 10)
                if (autoSaveCounter >= 10) {
                    autoSaveCounter = 0
                    repository.updateGameState(updatedState)
                }
            }
        }

        // 2. Financial Market Fluctuations Loop (Every 5 seconds)
        marketLoopJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                delay(5000)
                // Mutate stock market items
                for (i in stockMarket.indices) {
                    stockMarket[i] = stockMarket[i].nextPrice()
                }
                // Mutate crypto market items
                for (i in cryptoMarket.indices) {
                    cryptoMarket[i] = cryptoMarket[i].nextPrice()
                }
            }
        }
    }

    // --- Passive Offline Earnings ---
    private suspend fun calculateOfflineIncome() {
        val state = _gameState.value ?: return
        val bizList = _businesses.value
        val portfolioList = _portfolio.value

        val lastTime = state.lastActiveTime
        val currentTime = System.currentTimeMillis()
        if (lastTime == 0L || currentTime <= lastTime) return

        val elapsedSeconds = (currentTime - lastTime) / 1000
        if (elapsedSeconds < 10) return // Ignore tiny absences

        // Caps offline duration to 12 hours
        val cappedSeconds = elapsedSeconds.coerceAtMost(43200)

        // Calculate passive income per second
        var passiveIncomePerSecond = 0.0
        bizList.forEach { biz ->
            if (biz.isUnlocked && biz.level > 0 && biz.managerUnlocked) {
                passiveIncomePerSecond += biz.baseIncome * biz.level * biz.incomeMultiplier
            }
        }
        portfolioList.forEach { inv ->
            if (inv.type == "REAL_ESTATE") {
                val realEstate = InvestmentMarket.realEstateItems.find { it.id == inv.id }
                if (realEstate != null) {
                    passiveIncomePerSecond += realEstate.passiveIncome * inv.quantityOwned
                }
            }
        }

        val bankInterest = state.bankDeposit * 0.0005 * cappedSeconds
        val totalEarned = (passiveIncomePerSecond * cappedSeconds) + bankInterest

        if (totalEarned > 0) {
            val updatedState = state.copy(
                cash = state.cash + totalEarned,
                lastActiveTime = currentTime
            )
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            // Trigger visual overlay popup for offline earnings summary
            offlineEarnings.value = totalEarned
            offlineEarningsDuration.value = elapsedSeconds
        }
    }

    fun dismissOfflineEarnings() {
        offlineEarnings.value = null
    }

    // --- Active Tapping mechanic ---
    fun clickCoin() {
        val state = _gameState.value ?: return
        triggerVibration()

        // Base tap value scaled with businesses owned + level multipliers
        val empireMultiplier = 1.0 + (_businesses.value.count { it.isUnlocked } * 0.5)
        val clickCash = 50.0 * empireMultiplier

        val updatedState = state.copy(
            cash = state.cash + clickCash,
            clickCount = state.clickCount + 1,
            lastActiveTime = System.currentTimeMillis()
        )
        _gameState.value = updatedState
        lifetimeEarnings.value += clickCash

        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGameState(updatedState)
            updateMissionProgress("tap_50", 1.0)
            checkProgress(updatedState.cash, _businesses.value)
        }
    }

    // --- Business Actions ---
    fun buyOrUpgradeBusiness(bizId: String) {
        val state = _gameState.value ?: return
        val biz = _businesses.value.find { it.id == bizId } ?: return

        val cost = if (!biz.isUnlocked) biz.baseCost else biz.baseCost * biz.costMultiplier.pow(biz.level)

        if (state.cash >= cost) {
            triggerVibration()
            viewModelScope.launch(Dispatchers.IO) {
                val updatedBiz = if (!biz.isUnlocked) {
                    biz.copy(isUnlocked = true, level = 1)
                } else {
                    biz.copy(level = biz.level + 1)
                }

                val updatedState = state.copy(
                    cash = state.cash - cost,
                    businessesOwnedCount = if (!biz.isUnlocked) state.businessesOwnedCount + 1 else state.businessesOwnedCount
                )

                _gameState.value = updatedState
                repository.updateBusiness(updatedBiz)
                repository.updateGameState(updatedState)

                // Update Achievements & Missions
                updateAchievementProgress("own_5_biz", if (!biz.isUnlocked) 1.0 else 0.0)
                updateMissionProgress("unlock_tea", if (bizId == "tea" && !biz.isUnlocked) 1.0 else 0.0)

                // Calculate cumulative level levels
                val allBiz = repository.getAllBusinesses()
                val totalLvl = allBiz.sumOf { it.level }.toDouble()
                updateAchievementProgress("reach_lvl_100", totalLvl)

                if (bizId == "space") {
                    updateAchievementProgress("space_tycoon", 1.0)
                }

                showToast("Upgraded ${biz.name} to Level ${updatedBiz.level}!")
            }
        } else {
            showToast("Insufficient Cash! Need ₹${formatAmount(cost)}")
        }
    }

    fun hireManager(bizId: String) {
        val state = _gameState.value ?: return
        val biz = _businesses.value.find { it.id == bizId } ?: return

        if (biz.managerUnlocked) {
            showToast("Manager already hired!")
            return
        }

        if (state.cash >= biz.managerCost) {
            triggerVibration()
            viewModelScope.launch(Dispatchers.IO) {
                val updatedBiz = biz.copy(managerUnlocked = true)
                val updatedState = state.copy(cash = state.cash - biz.managerCost)

                _gameState.value = updatedState
                repository.updateBusiness(updatedBiz)
                repository.updateGameState(updatedState)

                showToast("Manager hired for ${biz.name}! Earnings automated.")
            }
        } else {
            showToast("Need ₹${formatAmount(biz.managerCost)} to hire manager.")
        }
    }

    // --- Bank System ---
    fun depositBank(amount: Double) {
        val state = _gameState.value ?: return
        if (amount <= 0 || state.cash < amount) {
            showToast("Invalid amount or insufficient cash.")
            return
        }

        triggerVibration()
        val updatedState = state.copy(
            cash = state.cash - amount,
            bankDeposit = state.bankDeposit + amount
        )
        _gameState.value = updatedState

        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGameState(updatedState)
            updateAchievementProgress("deposit_100k", updatedState.bankDeposit)
            updateMissionProgress("bank_deposit_10k", amount)
        }
        showToast("Deposited ₹${formatAmount(amount)} into bank.")
    }

    fun withdrawBank(amount: Double) {
        val state = _gameState.value ?: return
        if (amount <= 0 || state.bankDeposit < amount) {
            showToast("Invalid amount or insufficient deposit.")
            return
        }

        triggerVibration()
        val updatedState = state.copy(
            cash = state.cash + amount,
            bankDeposit = state.bankDeposit - amount
        )
        _gameState.value = updatedState

        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGameState(updatedState)
        }
        showToast("Withdrew ₹${formatAmount(amount)} from bank.")
    }

    fun takeLoan(amount: Double) {
        val state = _gameState.value ?: return
        if (amount <= 0) return

        // Check if loan exceeds limit: max total loan = 50% of lifetime earnings or total assets
        val maxLoan = (lifetimeEarnings.value * 0.5).coerceAtLeast(50000.0)
        if (state.bankLoan + amount > maxLoan) {
            showToast("Loan denied. Max credit limit reached: ₹${formatAmount(maxLoan)}")
            return
        }

        triggerVibration()
        val updatedState = state.copy(
            cash = state.cash + amount,
            bankLoan = state.bankLoan + amount
        )
        _gameState.value = updatedState

        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGameState(updatedState)
        }
        showToast("Loan of ₹${formatAmount(amount)} approved!")
    }

    fun payLoan(amount: Double) {
        val state = _gameState.value ?: return
        if (amount <= 0 || state.cash < amount) {
            showToast("Invalid amount or insufficient cash.")
            return
        }

        val payAmount = amount.coerceAtMost(state.bankLoan)
        triggerVibration()
        val updatedState = state.copy(
            cash = state.cash - payAmount,
            bankLoan = state.bankLoan - payAmount
        )
        _gameState.value = updatedState

        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGameState(updatedState)
        }
        showToast("Repaid ₹${formatAmount(payAmount)} of bank loan.")
    }

    // --- Investments System (Stocks & Crypto) ---
    fun buyAsset(assetId: String, qty: Double, price: Double, type: String) {
        val state = _gameState.value ?: return
        val totalCost = qty * price

        if (state.cash < totalCost) {
            showToast("Insufficient Cash!")
            return
        }

        triggerVibration()
        val portfolioItem = _portfolio.value.find { it.id == assetId }

        viewModelScope.launch(Dispatchers.IO) {
            if (portfolioItem == null) {
                repository.insertInvestment(
                    InvestmentPortfolio(
                        id = assetId,
                        name = if (type == "STOCK") stockMarket.find { it.id == assetId }?.name ?: assetId else cryptoMarket.find { it.id == assetId }?.name ?: assetId,
                        type = type,
                        quantityOwned = qty,
                        averageBuyPrice = price
                    )
                )
            } else {
                val newQty = portfolioItem.quantityOwned + qty
                val newAvgPrice = ((portfolioItem.averageBuyPrice * portfolioItem.quantityOwned) + totalCost) / newQty
                repository.updateInvestment(
                    portfolioItem.copy(
                        quantityOwned = newQty,
                        averageBuyPrice = newAvgPrice
                    )
                )
            }

            val updatedState = state.copy(cash = state.cash - totalCost)
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            // Trigger Mission
            updateMissionProgress("invest_stock", 1.0)

            showToast("Successfully purchased $qty $assetId for ₹${formatAmount(totalCost)}.")
        }
    }

    fun sellAsset(assetId: String, qty: Double, price: Double) {
        val state = _gameState.value ?: return
        val portfolioItem = _portfolio.value.find { it.id == assetId } ?: return

        if (portfolioItem.quantityOwned < qty) {
            showToast("Not enough assets to sell!")
            return
        }

        triggerVibration()
        val revenue = qty * price

        viewModelScope.launch(Dispatchers.IO) {
            val remainingQty = portfolioItem.quantityOwned - qty
            if (remainingQty <= 0.0001) {
                repository.deleteInvestment(portfolioItem)
            } else {
                repository.updateInvestment(portfolioItem.copy(quantityOwned = remainingQty))
            }

            val updatedState = state.copy(cash = state.cash + revenue)
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            showToast("Successfully sold $qty $assetId for ₹${formatAmount(revenue)}.")
        }
    }

    // --- Real Estate (Purchasable Property for Passive Cash Yields) ---
    fun buyRealEstate(propertyId: String) {
        val state = _gameState.value ?: return
        val property = InvestmentMarket.realEstateItems.find { it.id == propertyId } ?: return

        if (state.cash < property.cost) {
            showToast("Insufficient Cash to purchase property!")
            return
        }

        triggerVibration()
        val portfolioItem = _portfolio.value.find { it.id == propertyId }

        viewModelScope.launch(Dispatchers.IO) {
            if (portfolioItem == null) {
                repository.insertInvestment(
                    InvestmentPortfolio(
                        id = propertyId,
                        name = property.name,
                        type = "REAL_ESTATE",
                        quantityOwned = 1.0,
                        averageBuyPrice = property.cost
                    )
                )
            } else {
                repository.updateInvestment(
                    portfolioItem.copy(
                        quantityOwned = portfolioItem.quantityOwned + 1
                    )
                )
            }

            val updatedState = state.copy(cash = state.cash - property.cost)
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            showToast("Purchased ${property.name}! Passive Yields increased.")
        }
    }

    // --- Luxury Items ---
    fun buyLuxuryItem(luxuryId: String) {
        val state = _gameState.value ?: return
        val item = _luxuryItems.value.find { it.id == luxuryId } ?: return

        if (item.isPurchased) {
            showToast("Already purchased!")
            return
        }

        if (state.cash < item.cost) {
            showToast("Insufficient Cash to buy this luxury item!")
            return
        }

        triggerVibration()
        viewModelScope.launch(Dispatchers.IO) {
            val updatedItem = item.copy(isPurchased = true)
            val updatedState = state.copy(cash = state.cash - item.cost)

            _gameState.value = updatedState
            repository.updateLuxuryItem(updatedItem)
            repository.updateGameState(updatedState)

            // Trigger Achievement
            updateAchievementProgress("buy_luxury", 1.0)

            showToast("Purchased ${item.name}! You are showing off major style!")
        }
    }

    // --- Lucky Wheel Spin ---
    fun spinLuckyWheel() {
        val state = _gameState.value ?: return
        if (isSpinning.value) return

        // 1 day cooldown or costs 10 Gold
        val currentTime = System.currentTimeMillis()
        val timeDiff = currentTime - state.luckyWheelLastSpinTime
        val oneDayMs = 24 * 60 * 60 * 1000L

        val usesGold = timeDiff < oneDayMs
        if (usesGold && state.gold < 10) {
            showToast("Lucky spin on cooldown! Wait or spend 10 Gold.")
            return
        }

        triggerVibration()
        isSpinning.value = true

        viewModelScope.launch {
            // Simulated spinning delay
            delay(1500)

            val prizes = listOf("₹50K Cash", "5 Gold", "2 Diamonds", "₹100K Cash", "15 Gold", "5 Diamonds", "₹500K Cash", "3 Diamonds")
            val prizeIndex = Random.nextInt(prizes.size)
            val selectedPrize = prizes[prizeIndex]

            var newCash = state.cash
            var newGold = state.gold
            var newDiamonds = state.diamonds

            when (prizeIndex) {
                0 -> newCash += 50000.0
                1 -> newGold += 5
                2 -> newDiamonds += 2
                3 -> newCash += 100000.0
                4 -> newGold += 15
                5 -> newDiamonds += 5
                6 -> newCash += 500000.0
                7 -> newDiamonds += 3
            }

            if (usesGold) {
                newGold -= 10
            }

            val updatedState = state.copy(
                cash = newCash,
                gold = newGold,
                diamonds = newDiamonds,
                luckyWheelLastSpinTime = currentTime
            )
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            spinResult.value = selectedPrize
            isSpinning.value = false
            triggerVibration()
            showToast("Wheel Spin Reward: $selectedPrize!")
        }
    }

    fun dismissSpinResult() {
        spinResult.value = null
    }

    // --- Daily Reward ---
    fun claimDailyReward() {
        val state = _gameState.value ?: return
        val currentTime = System.currentTimeMillis()
        val timeDiff = currentTime - state.dailyRewardLastClaimTime
        val cooldownMs = 24 * 60 * 60 * 1000L // 24 hours

        if (timeDiff < cooldownMs) {
            val remainingHours = ((cooldownMs - timeDiff) / (1000 * 60 * 60)) + 1
            showToast("Daily reward on cooldown! Come back in $remainingHours hours.")
            return
        }

        triggerVibration()
        viewModelScope.launch(Dispatchers.IO) {
            val updatedState = state.copy(
                cash = state.cash + 25000.0,
                gold = state.gold + 5,
                diamonds = state.diamonds + 2,
                dailyRewardLastClaimTime = currentTime
            )
            _gameState.value = updatedState
            repository.updateGameState(updatedState)

            showToast("Daily Reward Claimed! +₹25K, +5 Gold, +2 Diamonds")
        }
    }

    // --- Mission Claim Reward ---
    fun claimMissionReward(missionId: String) {
        val state = _gameState.value ?: return
        val mission = _missions.value.find { it.id == missionId } ?: return

        if (!mission.isCompleted || mission.isClaimed) return

        triggerVibration()
        viewModelScope.launch(Dispatchers.IO) {
            val updatedMission = mission.copy(isClaimed = true)
            val updatedState = state.copy(
                cash = state.cash + mission.rewardCash,
                gold = state.gold + mission.rewardGold
            )
            _gameState.value = updatedState
            repository.updateMission(updatedMission)
            repository.updateGameState(updatedState)

            showToast("Mission Reward Claimed! Received ₹${formatAmount(mission.rewardCash)} & ${mission.rewardGold} Gold.")
        }
    }

    // --- Settings & Profile Customizations ---
    fun toggleSound() {
        val state = _gameState.value ?: return
        val updated = state.copy(soundEnabled = !state.soundEnabled)
        _gameState.value = updated
        viewModelScope.launch(Dispatchers.IO) { repository.updateGameState(updated) }
    }

    fun toggleVibration() {
        val state = _gameState.value ?: return
        val updated = state.copy(vibrationEnabled = !state.vibrationEnabled)
        _gameState.value = updated
        viewModelScope.launch(Dispatchers.IO) { repository.updateGameState(updated) }
    }

    fun toggleDarkMode() {
        val state = _gameState.value ?: return
        val updated = state.copy(isDarkMode = !state.isDarkMode)
        _gameState.value = updated
        viewModelScope.launch(Dispatchers.IO) { repository.updateGameState(updated) }
    }

    fun updateProfile(name: String, avatarIndex: Int) {
        val state = _gameState.value ?: return
        val updated = state.copy(profileName = name.trim().take(15), profileAvatar = avatarIndex)
        _gameState.value = updated
        viewModelScope.launch(Dispatchers.IO) { repository.updateGameState(updated) }
    }

    fun newGame() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetGame()
            _gameState.value = repository.getGameState()
            lifetimeEarnings.value = 10000.0
            showToast("New Game Started!")
        }
    }

    // --- Core Progression Helpers ---
    private fun checkProgress(currentCash: Double, bizList: List<BusinessState>) {
        viewModelScope.launch(Dispatchers.IO) {
            // Lifetime or active cash achievement check
            updateAchievementProgress("earn_50k", lifetimeEarnings.value)

            // Update stats
            val countUnlocked = bizList.count { it.isUnlocked }.toDouble()
            updateAchievementProgress("own_5_biz", countUnlocked)
        }
    }

    private suspend fun updateAchievementProgress(id: String, currentProgress: Double) {
        val achievement = _achievements.value.find { it.id == id } ?: return
        if (achievement.isUnlocked) return

        val newProgress = currentProgress.coerceAtMost(achievement.target)
        val isUnlocked = newProgress >= achievement.target

        val updated = achievement.copy(progress = newProgress, isUnlocked = isUnlocked)
        repository.updateAchievement(updated)

        if (isUnlocked) {
            // Award player
            val state = _gameState.value
            if (state != null) {
                val updatedState = state.copy(
                    gold = state.gold + achievement.rewardGold,
                    diamonds = state.diamonds + achievement.rewardDiamonds
                )
                _gameState.value = updatedState
                repository.updateGameState(updatedState)
                showToast("Achievement Unlocked: ${achievement.title}! Reward added.")
            }
        }
    }

    private suspend fun updateMissionProgress(id: String, increment: Double) {
        val mission = _missions.value.find { it.id == id } ?: return
        if (mission.isCompleted) return

        val newProgress = (mission.progress + increment).coerceAtMost(mission.target)
        val isCompleted = newProgress >= mission.target

        val updated = mission.copy(progress = newProgress, isCompleted = isCompleted)
        repository.updateMission(updated)

        if (isCompleted) {
            showToast("Mission Completed: ${mission.title}! Claim your rewards.")
        }
    }

    // --- Helper Utilities ---
    fun formatAmount(amount: Double): String {
        return when {
            amount >= 1_000_000_000_000.0 -> String.format("%.2f T", amount / 1_000_000_000_000.0)
            amount >= 1_000_000_000.0 -> String.format("%.2f B", amount / 1_000_000_000.0)
            amount >= 1_000_000.0 -> String.format("%.2f M", amount / 1_000_000.0)
            amount >= 1_000.0 -> String.format("%.1f K", amount / 1_000.0)
            else -> String.format("%.2f", amount)
        }
    }

    private fun showToast(msg: String) {
        gameMessage.value = msg
    }

    fun clearGameMessage() {
        gameMessage.value = null
    }

    // Simulated / physical vibrations
    private fun triggerVibration() {
        val state = _gameState.value ?: return
        if (!state.vibrationEnabled) return

        try {
            val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(45)
                }
            }
        } catch (e: Exception) {
            Log.d("Vibe", "Vibration failed: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Save state immediately on clear
        _gameState.value?.let { state ->
            viewModelScope.launch(Dispatchers.IO) {
                repository.updateGameState(state)
            }
        }
        gameLoopJob?.cancel()
        marketLoopJob?.cancel()
    }
}
