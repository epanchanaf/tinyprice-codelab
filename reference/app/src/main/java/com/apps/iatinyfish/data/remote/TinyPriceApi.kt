package com.apps.iatinyfish.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Contrato entre Android y el runtime local de Supabase.
 *
 * La app solo conoce este endpoint. La clave de TinyFish permanece del lado del runtime.
 */
interface TinyPriceApi {
    @POST("search-products")
    suspend fun searchProducts(
        @Body request: SearchProductsRequest,
    ): Response<SearchProductsResponse>
}
