package com.example.billing

import com.example.data.CoinPackage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Clean, zero-dependency Myket In-App Billing integration layer for MARSTAN.
 *
 * SECURITY & HONESTY POLICY:
 * - Guarded by [ENABLE_MYKET_BILLING] = false until Myket developer console product IDs,
 *   public RSA key, and backend verification token (`MYKET_ACCESS_TOKEN`) are configured.
 * - NEVER simulates or fakes successful payments or grants unpaid coins.
 * - Always verifies completed purchase tokens server-side via POST /api/verify-purchase
 *   before crediting the player's coin balance.
 */
sealed interface PurchaseState {
    data object Disabled : PurchaseState
    data object Idle : PurchaseState
    data class Connecting(val productId: String) : PurchaseState
    data class Pending(val productId: String) : PurchaseState
    data class VerifiedSuccess(val orderId: String, val coinsAdded: Int) : PurchaseState
    data class Canceled(val productId: String) : PurchaseState
    data class Failed(val messageFa: String) : PurchaseState
}

class MyketBillingManager(
    private val serverVerifyEndpoint: () -> String?
) {
    private val _purchaseState = MutableStateFlow<PurchaseState>(
        if (ENABLE_MYKET_BILLING) PurchaseState.Idle else PurchaseState.Disabled
    )
    val purchaseState: StateFlow<PurchaseState> = _purchaseState.asStateFlow()

    // In-memory processed order ID cache to prevent double-processing within a session
    private val processedOrderIds = HashSet<String>()

    val isEnabled: Boolean get() = ENABLE_MYKET_BILLING

    fun startCoinPurchase(
        pack: CoinPackage,
        onVerifiedCredit: (orderId: String, coins: Int, priceToman: Int) -> Unit
    ) {
        if (!ENABLE_MYKET_BILLING) {
            _purchaseState.value = PurchaseState.Disabled
            return
        }

        val verifyUrl = serverVerifyEndpoint()
        if (verifyUrl.isNullOrBlank()) {
            _purchaseState.value = PurchaseState.Failed(
                "سرور تأیید پرداخت تنظیم نشده است. لطفاً آدرس سرور را در بخش بازی آنلاین وارد کنید."
            )
            return
        }

        _purchaseState.value = PurchaseState.Connecting(pack.productId)

        // Integration hook for official Myket IAB SDK (ir.myket.billingclient:billing-client):
        // 1. Launch Myket purchase flow for `pack.productId` using configured developer payload.
        // 2. Receive `(orderId, purchaseToken)` from Myket callback.
        // 3. Guard duplicates: if (!processedOrderIds.add(orderId)) return
        // 4. POST `{ productId, purchaseToken, orderId }` to `$verifyUrl/api/verify-purchase`.
        // 5. Only on HTTP 200 `{ verified: true, coins }` call `onVerifiedCredit(...)` and consume token.
        _purchaseState.value = PurchaseState.Failed(
            "کلید عمومی مایکت و SDK در این نسخه پیکربندی نشده است."
        )
    }

    fun markOrderProcessed(orderId: String): Boolean {
        if (orderId.isBlank()) return false
        return processedOrderIds.add(orderId)
    }

    fun resetToIdle() {
        _purchaseState.value = if (ENABLE_MYKET_BILLING) PurchaseState.Idle else PurchaseState.Disabled
    }

    companion object {
        /**
         * Flip to `true` ONLY after:
         * 1. Adding the official Myket Billing SDK dependency to Gradle.
         * 2. Creating the 4 SKU product IDs in Myket Developer Console.
         * 3. Setting `MYKET_ACCESS_TOKEN` on your backend server for `/api/verify-purchase`.
         */
        const val ENABLE_MYKET_BILLING: Boolean = false

        // Configurable SKU product IDs matching Myket Developer Console & server /api/shop-config
        const val SKU_COINS_1000 = "marstan_coins_1000"
        const val SKU_COINS_3000 = "marstan_coins_3000"
        const val SKU_COINS_7000 = "marstan_coins_7000"
        const val SKU_COINS_15000 = "marstan_coins_15000"
    }
}
