package app.glow.money

import android.app.Activity
import android.app.Application
import android.util.Log
import app.glow.BuildConfig
import app.glow.core.PassLedger
import app.glow.core.Plan
import app.glow.core.Pledge
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.ProductType
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.getCustomerInfoWith
import com.revenuecat.purchases.getProductsWith
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.models.StoreProduct
import com.revenuecat.purchases.purchaseWith
import com.revenuecat.purchases.restorePurchasesWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface BuyResult {
    data object Done : BuyResult
    data object Cancelled : BuyResult
    data class Failed(val message: String) : BuyResult
}

/** The only door to the store. The rest of the app never sees RevenueCat. */
interface Billing {
    /** Product id to the price Google Play shows, e.g. "₹49.00". Empty until loaded. */
    val prices: StateFlow<Map<String, String>>
    /** Paid break passes known to the store, for [PassLedger]. */
    val passes: StateFlow<List<PassLedger.Purchase>>
    val available: Boolean
    /** True when purchases are pretend. The paywall says so. */
    val simulated: Boolean
    fun buy(activity: Activity, productId: String, result: (BuyResult) -> Unit)
    fun restore(result: (BuyResult) -> Unit)
}

fun createBilling(app: Application, scope: CoroutineScope, onPro: (Boolean) -> Unit): Billing = when {
    BuildConfig.REVENUECAT_KEY.isNotEmpty() -> RevenueCatBilling(app, onPro)
    BuildConfig.DEBUG -> SimulatedBilling(scope, onPro)
    else -> NoBilling
}

private val PRO_IDS = listOf(Plan.MONTHLY, Plan.ANNUAL, Plan.LIFETIME)

/**
 * RevenueCat setup this expects: entitlement "pro" holding the monthly, annual and lifetime
 * products; lifetime set as non-consumable; the pass_* products as consumables with no entitlement.
 */
class RevenueCatBilling(app: Application, private val onPro: (Boolean) -> Unit) : Billing {
    override val prices = MutableStateFlow<Map<String, String>>(emptyMap())
    override val passes = MutableStateFlow<List<PassLedger.Purchase>>(emptyList())
    override val available = true
    override val simulated = false
    private val products = HashMap<String, StoreProduct>()
    private val sdk: Purchases

    init {
        Purchases.configure(PurchasesConfiguration.Builder(app, BuildConfig.REVENUECAT_KEY).build())
        sdk = Purchases.sharedInstance
        sdk.updatedCustomerInfoListener = UpdatedCustomerInfoListener { read(it) }
        sdk.getCustomerInfoWith(onError = { Log.w(TAG, it.message) }) { read(it) }
        load()
    }

    private fun load() {
        val keep: (List<StoreProduct>) -> Unit = { list ->
            // Subscription ids arrive as "product:baseplan"
            list.forEach { products[it.id.substringBefore(':')] = it }
            prices.value = products.mapValues { it.value.price.formatted }
        }
        sdk.getProductsWith(listOf(Plan.MONTHLY, Plan.ANNUAL), ProductType.SUBS, { Log.w(TAG, it.message) }, keep)
        sdk.getProductsWith(listOf(Plan.LIFETIME) + Pledge.entries.map { it.productId }, ProductType.INAPP, { Log.w(TAG, it.message) }, keep)
    }

    private fun read(info: CustomerInfo) {
        onPro(info.entitlements["pro"]?.isActive == true)
        passes.value = info.nonSubscriptionTransactions
            .filter { Pledge.byProductId(it.productIdentifier) != null }
            .map { PassLedger.Purchase(it.transactionIdentifier, it.productIdentifier) }
    }

    override fun buy(activity: Activity, productId: String, result: (BuyResult) -> Unit) {
        val product = products[productId]
        if (product == null) {
            load()
            return result(BuyResult.Failed("Prices have not loaded yet. Check your internet and try again."))
        }
        sdk.purchaseWith(
            PurchaseParams.Builder(activity, product).build(),
            onError = { error, cancelled -> result(if (cancelled) BuyResult.Cancelled else BuyResult.Failed(error.message)) },
            onSuccess = { _, info -> read(info); result(BuyResult.Done) },
        )
    }

    override fun restore(result: (BuyResult) -> Unit) =
        sdk.restorePurchasesWith(onError = { result(BuyResult.Failed(it.message)) }) { read(it); result(BuyResult.Done) }

    private companion object { const val TAG = "Billing" }
}

/** Debug builds without a key: every purchase succeeds after a moment and no money moves. */
class SimulatedBilling(private val scope: CoroutineScope, private val onPro: (Boolean) -> Unit) : Billing {
    override val prices: StateFlow<Map<String, String>> = MutableStateFlow(
        mapOf(Plan.MONTHLY to "₹49", Plan.ANNUAL to "₹299", Plan.LIFETIME to "₹599") + Pledge.entries.associate { it.productId to "₹${it.rupees}" },
    )
    override val passes = MutableStateFlow<List<PassLedger.Purchase>>(emptyList())
    override val available = true
    override val simulated = true

    override fun buy(activity: Activity, productId: String, result: (BuyResult) -> Unit) {
        scope.launch {
            delay(700)
            if (productId in PRO_IDS) onPro(true) else passes.value += PassLedger.Purchase("test-${System.currentTimeMillis()}", productId)
            result(BuyResult.Done)
        }
    }

    override fun restore(result: (BuyResult) -> Unit) = result(BuyResult.Done)
}

/** A release build without a key sells nothing and says so. */
object NoBilling : Billing {
    override val prices: StateFlow<Map<String, String>> = MutableStateFlow(emptyMap())
    override val passes: StateFlow<List<PassLedger.Purchase>> = MutableStateFlow(emptyList())
    override val available = false
    override val simulated = false
    override fun buy(activity: Activity, productId: String, result: (BuyResult) -> Unit) = result(BuyResult.Failed("Purchases are not set up in this version."))
    override fun restore(result: (BuyResult) -> Unit) = result(BuyResult.Failed("Purchases are not set up in this version."))
}
