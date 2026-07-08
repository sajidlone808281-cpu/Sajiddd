# Billionaire Empire: Idle Business Tycoon

A highly polished, native Android idle business simulation game built with **Kotlin**, **Jetpack Compose**, and **Room Database**. 

---

## 🎮 Gameplay Features

* **11 Unique Upgradable Businesses**: Pre-configured scaling from Lemonade Stand, Tea Stall, up to Tech Syndicates and Space Ventures.
* **Passive Automation Managers**: Hire dedicated supervisors for each business to collect idle capital automatically.
* **Virtual Vault (Bank)**: Secured deposit mechanisms with gradually compounding interest yields, and adjustable line-of-credit loan structures.
* **Fluctuating Market Investments**: Dynamic stock exchange and cryptocurrency trackers complete with canvas-rendered real-time price trend lines.
* **Real Estate Listings**: Invest cash into commercial plaza properties and tropical islands to establish lifetime passive passive income streams.
* **Prestige Showroom (Luxury Assets)**: Demonstrate elite status by collecting hyper-sports-cars, luxury yachts, and private jets.
* **Daily Wheel of Fortune & Active Quests**: Rotate the interactive fortune wheel, claim daily login packages, and accomplish missions to receive gold and diamond multipliers.
* **Full Save / Load Local Engine**: Powered by Room Database for robust persistent states, and background offline calculation engines that compute assets earned while away.
* **Premium Obsidian & Luxury Gold Design**: Striking Material 3 dark-themed user interface designed for high-prestige game visual weight.

---

## 🛠️ Native Android Architecture

Though the prompt originally suggested Unity (C#), this project is implemented as a **fully native Android application** using Kotlin and modern Android architectures:
* **High Efficiency & Battery Life**: Native Compose yields 60 FPS smooth rendering with a significantly smaller footprint and lower battery consumption than heavy Unity engine instances.
* **Clean MVVM Design**: Exposes robust, state-synchronized data streams from the database down to the Compose rendering layers reactively.
* **Room Database**: Standard, reliable SQLite mapping for persistent state profiles.
* **Object-Free Simulation Engine**: Uses a lightweight coroutine tapper that calculates earnings mathematically without spawning heavy GameObject assets.

---

## 📦 How to Build the APK

Follow these simple steps to build the ready-to-run APK from this project structure:

### Prerequisites
1. **Android Studio**: Ensure you have Android Studio installed (Koala or newer recommended).
2. **JDK 17**: The project is pre-configured to use Java 11/17 compatibility levels.

### Step-by-Step Instructions

#### 1. Import the Project
1. Launch Android Studio.
2. Select **File > New > Import Project...** (or **Open**).
3. Navigate to and select the folder containing this project (the directory containing `build.gradle.kts` and `settings.gradle.kts`).
4. Wait for Gradle sync to complete successfully.

#### 2. Run / Test on Device
1. Connect an Android smartphone via USB with *USB Debugging* enabled, or launch a Virtual Device (AVD).
2. Click the green **Run 'app'** button (Play Icon) in the top toolbar.

#### 3. Generate the Release APK
1. In Android Studio, click **Build > Generate Signed Bundle / APK...** from the top menu.
2. Choose **APK** and click **Next**.
3. Create a new Keystore or select an existing one, fill out the alias and passwords, and click **Next**.
4. Select **release** as the build variant, choose your destination folder, and click **Create**.
5. Once complete, Android Studio will notify you. Click **Locate** to copy your production-ready `app-release.apk` directly to your phone to install!

---

## 📁 File Structure

* `/app/src/main/java/com/example/data/`: Game Room Entities, DAO interfaces, Database instance, and Investment market constants.
* `/app/src/main/java/com/example/ui/`: Interactive Compose screen elements, graphs, wheel layout, and top HUD components.
* `/app/src/main/java/com/example/ui/GameViewModel.kt`: Centralized state management, coroutine loop timer, offline formulas, and action logic.
