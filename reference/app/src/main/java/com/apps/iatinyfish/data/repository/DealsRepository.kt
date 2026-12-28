package com.apps.iatinyfish.data.repository

import com.apps.iatinyfish.data.model.Money
import com.apps.iatinyfish.data.model.ProductAvailability
import com.apps.iatinyfish.data.model.ProductOffer
import com.apps.iatinyfish.data.model.ProductRating
import java.math.BigDecimal

interface DealsRepository {
    val isPreviewData: Boolean

    suspend fun search(query: String): List<ProductOffer>
}

/** Temporary local data. The local Supabase runtime and TinyFish replace this source when enabled. */
object PreviewDealsRepository : DealsRepository {
    override val isPreviewData: Boolean = true
    private val offers = listOf(
        ProductOffer(
            id = "pixel-store",
            store = "Pixel Store",
            productName = "Nintendo Switch OLED · Blanca",
            price = Money(BigDecimal("329"), "USD"),
            originalPrice = Money(BigDecimal("349"), "USD"),
            shippingCost = Money(BigDecimal.ZERO, "USD"),
            shippingDescription = "Envío gratis",
            deliveryEstimate = "Llega en 2–4 días",
            availability = ProductAvailability.IN_STOCK,
            rating = ProductRating(4.8, 5.0),
            sourceUrl = "tienda.ejemplo.com/switch-oled",
            summary = "El precio más bajo de la búsqueda. Incluye consola, Joy-Con blancos y base OLED.",
            tags = listOf("Mejor precio", "Verificada hoy"),
            isBestValue = true,
        ),
        ProductOffer(
            id = "game-hub",
            store = "Game Hub",
            productName = "Nintendo Switch OLED · Neon",
            price = Money(BigDecimal("339"), "USD"),
            shippingCost = Money(BigDecimal.ZERO, "USD"),
            shippingDescription = "Envío gratis",
            deliveryEstimate = "Disponible hoy",
            availability = ProductAvailability.IN_STOCK,
            rating = ProductRating(4.7, 5.0),
            sourceUrl = "gamehub.ejemplo.com/switch-oled",
            summary = "Disponible para entrega rápida. El paquete incluye una tarjeta de regalo de \$10.",
            tags = listOf("Entrega rápida", "Bonus incluido"),
        ),
        ProductOffer(
            id = "tech-mart",
            store = "Tech Mart",
            productName = "Nintendo Switch OLED + Mario Kart 8",
            price = Money(BigDecimal("379"), "USD"),
            originalPrice = Money(BigDecimal("409"), "USD"),
            shippingCost = Money(BigDecimal("5.99"), "USD"),
            shippingDescription = "Envío estándar",
            deliveryEstimate = "Llega en 3–5 días",
            availability = ProductAvailability.IN_STOCK,
            rating = ProductRating(4.9, 5.0),
            sourceUrl = "techmart.ejemplo.com/bundle-switch",
            summary = "Bundle con consola OLED y Mario Kart 8 Deluxe. Conviene si también buscabas el juego.",
            tags = listOf("Bundle", "Mayor valoración"),
        ),
    )

    override suspend fun search(query: String): List<ProductOffer> {
        if (query.isBlank()) return offers
        val terms = query.lowercase().split(" ").filter { it.isNotBlank() }
        return offers.filter { offer ->
            val searchableText = "${offer.store} ${offer.productName} ${offer.summary} ${offer.tags.joinToString()}".lowercase()
            terms.any(searchableText::contains)
        }
    }
}
