package com.themarto.chessclock.donations

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams

import android.util.Log

class DonationsViewModel(application: Application) : AndroidViewModel(application), PurchasesUpdatedListener {

    companion object {
        private const val TAG = "DonationsViewModel"
        const val SKU_CANDIDATE_MASTER = "donation_candidate_master"
        const val SKU_INTERNATIONAL_MASTER = "donation_international_master"
        const val SKU_GRANDMASTER = "donation_grandmaster"
    }

    private val _productDetailsMap = MutableLiveData<Map<String, ProductDetails>>()
    val productDetailsMap: LiveData<Map<String, ProductDetails>> get() = _productDetailsMap

    private val _purchaseSuccessEvent = MutableLiveData<String?>()
    val purchaseSuccessEvent: LiveData<String?> get() = _purchaseSuccessEvent

    private val _errorEvent = MutableLiveData<String?>()
    val errorEvent: LiveData<String?> get() = _errorEvent

    private var billingClient: BillingClient = BillingClient.newBuilder(application)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    init {
        startBillingConnection()
    }

    private fun startBillingConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d(TAG, "Billing setup finished successfully")
                    queryProductDetails()
                } else {
                    Log.e(TAG, "Billing setup failed with response code: ${billingResult.responseCode}, message: ${billingResult.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.w(TAG, "Billing service disconnected")
            }
        })
    }

    private fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SKU_CANDIDATE_MASTER)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SKU_INTERNATIONAL_MASTER)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SKU_GRANDMASTER)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val productDetailsList = queryProductDetailsResult.productDetailsList
                Log.d(TAG, "Queried product details successfully: ${productDetailsList.size} products found")
                val map = mutableMapOf<String, ProductDetails>()
                for (productDetails in productDetailsList) {
                    map[productDetails.productId] = productDetails
                }
                _productDetailsMap.postValue(map)
            } else {
                Log.e(TAG, "queryProductDetailsAsync failed: code=${billingResult.responseCode}, msg=${billingResult.debugMessage}")
            }
        }
    }

    fun launchDonationFlow(activity: Activity, productId: String) {
        val details = _productDetailsMap.value?.get(productId)
        if (details != null) {
            val productDetailsParamsList = listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                    .build()
            )
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build()

            billingClient.launchBillingFlow(activity, flowParams)
        } else {
            Log.w(TAG, "Product details null for $productId. Billing client ready=${billingClient.isReady}")
            if (!billingClient.isReady) {
                startBillingConnection()
            }
            _errorEvent.postValue("Product details not available. Please ensure products are configured in Google Play Console and tested with a Play Store account.")
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
            _errorEvent.postValue(billingResult.debugMessage)
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()

            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _purchaseSuccessEvent.postValue(purchase.products.firstOrNull() ?: "")
                }
            }
        }
    }

    fun clearEvents() {
        _purchaseSuccessEvent.value = null
        _errorEvent.value = null
    }

    override fun onCleared() {
        super.onCleared()
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
