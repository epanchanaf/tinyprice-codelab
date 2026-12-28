package com.apps.iatinyfish.data.remote

import com.apps.iatinyfish.data.model.ProductAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class SearchProductsDtoTest {
    @Test
    fun validDtoMapsTypedCommerceData() {
        val offer = ProductOfferDto(
            id = "offer-1",
            store = "Tienda",
            productName = "Nintendo Switch OLED",
            price = MoneyDto(BigDecimal("329.99"), "usd"),
            originalPrice = MoneyDto(BigDecimal("349.99"), "USD"),
            shipping = ShippingDto(
                cost = MoneyDto(BigDecimal.ZERO, "USD"),
                description = "Envío gratis",
            ),
            deliveryEstimate = "2 a 4 días",
            availability = "in_stock",
            rating = RatingDto(value = 4.8, maximum = 5.0, reviewCount = 120),
            sourceUrl = "https://example.com/product",
            summary = "Precio visible en la página.",
            tags = listOf("Precio verificado", "Disponible"),
            verifiedAt = "2026-10-15T12:00:00.000Z",
        ).toProductOffer()

        requireNotNull(offer)
        assertEquals(BigDecimal("329.99"), offer.price.amount)
        assertEquals("USD", offer.price.currency)
        assertEquals(BigDecimal("349.99"), offer.originalPrice?.amount)
        assertEquals(BigDecimal.ZERO, offer.shippingCost?.amount)
        assertEquals(ProductAvailability.IN_STOCK, offer.availability)
        assertEquals(4.8, offer.rating?.value ?: 0.0, 0.0)
        assertEquals(120L, offer.rating?.reviewCount)
    }

    @Test
    fun missingVerifiedPriceIsRejected() {
        val offer = ProductOfferDto(
            productName = "Producto",
            price = null,
            sourceUrl = "https://example.com/product",
        ).toProductOffer()

        assertNull(offer)
    }

    @Test
    fun unsafeSourceUrlIsRejected() {
        val offer = ProductOfferDto(
            productName = "Producto",
            price = MoneyDto(BigDecimal("10"), "USD"),
            sourceUrl = "javascript:alert(1)",
        ).toProductOffer()

        assertNull(offer)
    }

    @Test
    fun inconsistentOptionalValuesAreDiscarded() {
        val offer = ProductOfferDto(
            productName = "Producto",
            price = MoneyDto(BigDecimal("100"), "USD"),
            originalPrice = MoneyDto(BigDecimal("90"), "USD"),
            rating = RatingDto(value = 7.0, maximum = 5.0),
            sourceUrl = "https://example.com/product",
        ).toProductOffer()

        requireNotNull(offer)
        assertNull(offer.originalPrice)
        assertNull(offer.rating)
    }
}
