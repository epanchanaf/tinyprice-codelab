package com.apps.iatinyfish.data.remote

import com.apps.iatinyfish.data.model.Money
import com.apps.iatinyfish.data.model.ProductAvailability
import com.apps.iatinyfish.data.model.ProductOffer
import com.apps.iatinyfish.data.model.ProductRating
import java.math.BigDecimal
import java.util.Locale

data class SearchProductsRequest(
    val query: String,
)

data class SearchProductsResponse(
    val offers: List<ProductOfferDto> = emptyList(),
)

data class ProductOfferDto(
    val id: String = "",
    val store: String = "Fuente web",
    val productName: String = "",
    val price: MoneyDto? = null,
    val originalPrice: MoneyDto? = null,
    val shipping: ShippingDto? = null,
    val deliveryEstimate: String? = null,
    val availability: String = "UNKNOWN",
    val rating: RatingDto? = null,
    val sourceUrl: String = "",
    val summary: String = "Resultado encontrado en la web.",
    val tags: List<String> = listOf("Resultado web"),
    val isBestValue: Boolean = false,
    val verifiedAt: String? = null,
)

data class MoneyDto(
    val amount: BigDecimal? = null,
    val currency: String = "",
)

data class ShippingDto(
    val cost: MoneyDto? = null,
    val description: String? = null,
)

data class RatingDto(
    val value: Double? = null,
    val maximum: Double? = null,
    val reviewCount: Long? = null,
)

data class ApiErrorResponse(
    val error: String? = null,
)

fun ProductOfferDto.toProductOffer(): ProductOffer? {
    val verifiedPrice = price.toMoney() ?: return null
    val verifiedUrl = sourceUrl.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        ?: return null
    val verifiedName = productName.trim().takeIf(String::isNotEmpty) ?: return null

    return ProductOffer(
        id = id.ifBlank { verifiedUrl },
        store = store.trim().ifBlank { "Fuente web" },
        productName = verifiedName,
        price = verifiedPrice,
        originalPrice = originalPrice.toMoney()?.takeIf {
            it.currency == verifiedPrice.currency && it.amount > verifiedPrice.amount
        },
        shippingCost = shipping?.cost.toMoney(),
        shippingDescription = shipping?.description?.trim()?.takeIf(String::isNotEmpty),
        deliveryEstimate = deliveryEstimate?.trim()?.takeIf(String::isNotEmpty),
        availability = availability.toAvailability(),
        rating = rating.toProductRating(),
        sourceUrl = verifiedUrl,
        summary = summary.trim().ifBlank { "Precio verificado en la fuente web." },
        tags = tags.map(String::trim).filter(String::isNotEmpty).distinct().take(4),
        isBestValue = isBestValue,
        verifiedAt = verifiedAt,
    )
}

private fun MoneyDto?.toMoney(): Money? {
    val amount = this?.amount?.takeIf { it >= BigDecimal.ZERO } ?: return null
    val currency = currency.trim().uppercase(Locale.US)
        .takeIf { it.matches(Regex("[A-Z]{3}")) }
        ?: return null
    return Money(amount = amount, currency = currency)
}

private fun String.toAvailability(): ProductAvailability = runCatching {
    ProductAvailability.valueOf(trim().uppercase(Locale.US))
}.getOrDefault(ProductAvailability.UNKNOWN)

private fun RatingDto?.toProductRating(): ProductRating? {
    val value = this?.value ?: return null
    val maximum = maximum?.takeIf { it > 0.0 } ?: 5.0
    if (!value.isFinite() || value < 0.0 || value > maximum) return null
    return ProductRating(value = value, maximum = maximum, reviewCount = reviewCount?.takeIf { it >= 0 })
}
