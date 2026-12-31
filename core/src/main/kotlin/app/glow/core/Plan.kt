package app.glow.core

enum class AgeBand { UNDER_18, ADULT }

/** What the free and paid plans allow. Change limits here and nowhere else. */
object Plan {
    const val FREE_APPS = 2
    const val FREE_WINDOWS = 1

    const val MONTHLY = "monthly_49"
    const val ANNUAL = "annual_299"
    const val LIFETIME = "lifetime_599"

    fun maxApps(isPro: Boolean): Int = if (isPro) Int.MAX_VALUE else FREE_APPS
    fun maxWindows(isPro: Boolean): Int = if (isPro) Int.MAX_VALUE else FREE_WINDOWS
    fun strictAvailable(isPro: Boolean): Boolean = isPro
    fun showsAds(isPro: Boolean): Boolean = !isPro
    /** Flip to true to make pay-to-break a Pro feature. Open to everyone for now (decision D-007). */
    const val PLEDGE_PRO_ONLY = false

    /** Paying to break a lock is for adults only. */
    fun pledgeAvailable(age: AgeBand, isPro: Boolean): Boolean =
        age == AgeBand.ADULT && (isPro || !PLEDGE_PRO_ONLY)

    /** After Pro lapses the first two apps stay protected; the rest are kept but switched off. */
    fun activeApps(chosen: List<String>, isPro: Boolean): Set<String> = chosen.take(maxApps(isPro)).toSet()
    fun activeWindows(all: List<FocusWindow>, isPro: Boolean): List<FocusWindow> =
        all.filter { it.enabled }.take(maxWindows(isPro))
}

sealed interface SettingChange {
    data class RemoveApp(val packageName: String) : SettingChange
    data class AddApp(val packageName: String) : SettingChange
    data class SetBudget(val from: Int, val to: Int) : SettingChange
    data class EditWindow(val wasActive: Boolean) : SettingChange
    data class AllowFeed(val key: String) : SettingChange
    data object StrictOff : SettingChange
}

/**
 * Strict mode refuses changes that would weaken a block while one is running. Making things
 * stricter is always allowed. It does not, and must not, stop anyone uninstalling the app or
 * changing Android settings.
 */
object StrictMode {
    fun allows(change: SettingChange, strictOn: Boolean, rule: BlockReason?): Boolean {
        val lock = rule == BlockReason.FOCUS_LOCK
        if (rule == null || rule == BlockReason.BUDGET_SPENT && !strictOn) return true
        if (!strictOn && !lock) return true
        return when (change) {
            is SettingChange.AddApp -> true
            is SettingChange.RemoveApp, is SettingChange.AllowFeed -> false
            is SettingChange.SetBudget -> change.to <= change.from
            is SettingChange.EditWindow -> !change.wasActive
            SettingChange.StrictOff -> false
        }
    }
}

/**
 * Makes sure a paid pass is never lost. If the app dies between Google taking the money and the
 * break starting, the purchase shows up as owed the next time the app looks.
 */
object PassLedger {
    data class Purchase(val transactionId: String, val productId: String)

    fun owed(purchases: List<Purchase>, redeemed: Set<String>): List<Purchase> =
        purchases.filter { Pledge.byProductId(it.productId) != null && it.transactionId !in redeemed }
            .distinctBy { it.transactionId }
}
