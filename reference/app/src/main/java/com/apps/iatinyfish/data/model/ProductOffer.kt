package com.apps.iatinyfish.data.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

@Immutable
data class Money(
    val amount: BigDecimal,
    val currency: String,
)

@Immutable
data class ProductRating(
    val value: Double,
    val maximum: Double,
    val reviewCount: Long? = null,
)

enum class ProductAvailability {
    IN_STOCK,
    OUT_OF_STOCK,
    PREORDER,
    UNKNOWN,
}

@Immutable
data class ProductOffer(
    val id: String,
    val store: String,
    val productName: String,
    val price: Money,
    val originalPrice: Money? = null,
    val shippingCost: Money? = null,
    val shippingDescription: String? = null,
    val deliveryEstimate: String? = null,
    val availability: ProductAvailability = ProductAvailability.UNKNOWN,
    val rating: ProductRating? = null,
    val sourceUrl: String,
    val summary: String,
    val tags: List<String>,
    val isBestValue: Boolean = false,
    val verifiedAt: String? = null,
)
