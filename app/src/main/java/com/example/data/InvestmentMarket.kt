package com.example.data

import kotlin.random.Random

data class MarketItem(
    val id: String, // "TSLA", "BTC", etc.
    val name: String,
    val type: String, // "STOCK" or "CRYPTO"
    val basePrice: Double,
    var currentPrice: Double,
    var changePercent: Double = 0.0,
    val priceHistory: List<Double> = emptyList(), // for drawing elegant chart lines
    val volatility: Double // percentage range of fluctuation
) {
    fun nextPrice(): MarketItem {
        val changeFactor = (Random.nextDouble() - 0.48) * 2.0 * volatility // slight upward bias
        val newPrice = (currentPrice * (1.0 + changeFactor)).coerceAtLeast(basePrice * 0.1)
        val newHistory = (priceHistory + newPrice).takeLast(10) // keep last 10 points
        val pctChange = ((newPrice - currentPrice) / currentPrice) * 100.0
        return this.copy(
            currentPrice = newPrice,
            changePercent = pctChange,
            priceHistory = newHistory
        )
    }
}

object InvestmentMarket {
    val initialStocks = listOf(
        MarketItem("TSLA", "Tesla Inc.", "STOCK", 220.0 * 80.0, 220.0 * 80.0, volatility = 0.05), // base ₹17,600
        MarketItem("AAPL", "Apple Inc.", "STOCK", 180.0 * 80.0, 180.0 * 80.0, volatility = 0.02), // base ₹14,400
        MarketItem("GOOG", "Alphabet Inc.", "STOCK", 150.0 * 80.0, 150.0 * 80.0, volatility = 0.03), // base ₹12,000
        MarketItem("MSFT", "Microsoft Corp.", "STOCK", 400.0 * 80.0, 400.0 * 80.0, volatility = 0.028) // base ₹32,000
    )

    val initialCryptos = listOf(
        MarketItem("BTC", "Bitcoin", "CRYPTO", 65000.0 * 80.0, 65000.0 * 80.0, volatility = 0.08), // base ₹5,200,000
        MarketItem("ETH", "Ethereum", "CRYPTO", 3500.0 * 80.0, 3500.0 * 80.0, volatility = 0.06), // base ₹280,000
        MarketItem("SOL", "Solana", "CRYPTO", 150.0 * 80.0, 150.0 * 80.0, volatility = 0.10), // base ₹12,000
        MarketItem("DOGE", "Dogecoin", "CRYPTO", 0.15 * 80.0, 0.15 * 80.0, volatility = 0.15) // base ₹12
    )

    val realEstateItems = listOf(
        RealEstateItem("apartment", "Luxury Downtown Apartment", 500000.0, 1200.0, "An elegant urban apartment earning solid rent."),
        RealEstateItem("plaza", "Commercial Office Plaza", 3500000.0, 10000.0, "Multi-tenant business plaza with high monthly yields."),
        RealEstateItem("resort", "Luxury Seaside Resort", 20000000.0, 75000.0, "Premium hotel destination drawing rich tourists."),
        RealEstateItem("island", "Private Caribbean Island", 120000000.0, 500000.0, "Ultimate privacy. Massive prestige and passive yields.")
    )
}

data class RealEstateItem(
    val id: String,
    val name: String,
    val cost: Double,
    val passiveIncome: Double, // cash per second
    val description: String
)
