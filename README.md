# Expentrak — On-Device AI Expense Tracker (Android 10+)

**Expentrak** is a native Kotlin + Jetpack Compose expense tracking app designed with an **iOS 27-inspired Liquid Glass** interface, spring/bounce physics, floating controls, adaptive phone layouts, **100% on-device AI**, and **UPI / Bank alert integration** — all with **zero `INTERNET` permission** so your financial data never leaves your phone.

## Key Features

### 1. Three Floating-Nav Tabs
- **History**
  - Shows total amount spent for the selected period.
  - 4 filter options: **Today**, **This week**, **This month**, **Overall**.
  - Instant search across merchant, category, and payment source.
  - Tap any expense to re-categorize (which also teaches your on-device AI) or delete.
- **Home**
  - Hero amount input with quick-amount pills (`₹50`–`₹1000`).
  - Adaptive category grid (`3` columns on compact phones, `4` on wider phones) with bouncy Liquid Glass cards.
  - **On-device AI quick bar** for natural-language entry (e.g., `"250 Starbucks coffee"` or `"Swiggy 480 dinner"`).
  - Live AI category suggestion chip as you type.
  - Floating **Save Expense** button and quick **UPI** launch button.
- **Analysis**
  - Prominent **Budget Left** hero card with animated liquid-gradient ring chart and editable monthly budget.
  - Monthly & overall total spent cards.
  - Animated **Category Breakdown** donut chart and **Last 7 Days** bar chart.
  - **On-Device AI Insights**: spending velocity/forecast, top category share, outlier detection, and auto-organization stats.

### 2. 100% On-Device AI Engine
- Runs purely locally in Kotlin (`LocalAiCategorizer`, `NaturalLanguageParser`, `LocalAiInsightsEngine`).
- Learns your personal merchant/note corrections in Room (`learned_patterns` table).
- Zero cloud APIs, zero tracking, zero `INTERNET` permission.

### 3. GPay / UPI & Bank Integration (Privacy-First)
Tap the **Link** icon in the top-right corner of **Home** to access:
- **GPay / PhonePe / Paytm / BHIM Auto-Capture** via `UpiNotificationListenerService` (opt-in Android Notification Access). Parses debit alerts locally and deduplicates via SHA-256 hash.
- **Quick Launch UPI App** (`upi://pay` intent) with optional prefilled amount and note.
- **Bank Debit SMS Scanner** (opt-in `READ_SMS` permission) scans the last 30 days of debit alerts on-device.
- **Paste a Bank / GPay Alert** — zero permissions needed.
- **Direct Bank Account Linking note**: True live bank API access requires a regulated RBI Account Aggregator (e.g., Setu, Finvu, OneMoney) consent server. Expentrak intentionally avoids external servers to keep all data 100% local on your phone.

### 4. Design & Compatibility
- **Android 10+** (`minSdk = 29`, `targetSdk = 35`).
- **Dark Obsidian** & **Frosted Pearl** Liquid Glass themes (toggle in the top-right of Home).
- Responsive layout using `BoxWithConstraints`, `WindowInsets` (`statusBars`, `navigationBars`, `ime`), and max-width centering so alignment adapts automatically to every mobile phone.

## How to Open & Build
1. Open this folder in **Android Studio** (Ladybug / Meerkat or newer).
2. Let Gradle sync (`local.properties` is already pointed to `C:\Users\Mukesh\AppData\Local\Android\Sdk`).
   - Note: If Android Studio prompts to download Android SDK Platform 35, accept it (or update `compileSdk` in `app/build.gradle.kts` to match your installed SDK platform).
3. Ensure Gradle JDK is set to **JDK 17 or 21** in Android Studio (`Settings → Build, Execution, Deployment → Build Tools → Gradle`).
4. Run on any Android 10+ emulator or physical phone.
