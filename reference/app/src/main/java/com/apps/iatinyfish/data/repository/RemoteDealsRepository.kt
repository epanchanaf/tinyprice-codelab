package com.apps.iatinyfish.data.repository

import com.apps.iatinyfish.BuildConfig
import com.apps.iatinyfish.data.model.ProductOffer
import com.apps.iatinyfish.data.remote.ApiErrorResponse
import com.apps.iatinyfish.data.remote.SearchProductsRequest
import com.apps.iatinyfish.data.remote.TinyPriceApi
import com.apps.iatinyfish.data.remote.TinyPriceApiFactory
import com.apps.iatinyfish.data.remote.toProductOffer
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.net.ConnectException
import java.net.UnknownHostException

/**
 * Fuente de ofertas en vivo.
 *
 * Retrofit envía la consulta a Supabase; Supabase, y no Android, usa la clave privada
 * para consultar TinyFish.
 */
class RemoteDealsRepository(
    private val api: TinyPriceApi = TinyPriceApiFactory.create(),
    private val gson: Gson = Gson(),
) : DealsRepository {
    override val isPreviewData: Boolean = false

    override suspend fun search(query: String): List<ProductOffer> = withContext(Dispatchers.IO) {
        try {
            val response = api.searchProducts(SearchProductsRequest(query = query))
            if (!response.isSuccessful) {
                throw RemoteSearchException(response.errorMessage())
            }

            response.body()?.offers.orEmpty().mapNotNull { it.toProductOffer() }
        } catch (exception: RemoteSearchException) {
            throw exception
        } catch (_: ConnectException) {
            throw RemoteSearchException(
                "El servicio de búsqueda local no está disponible. Inicia el runtime y verifica la dirección configurada para este dispositivo.",
            )
        } catch (_: UnknownHostException) {
            throw RemoteSearchException("No se encuentra el servidor de búsqueda configurado.")
        } catch (_: Exception) {
            throw RemoteSearchException("No se pudo completar la búsqueda en vivo. Inténtalo de nuevo.")
        }
    }

    private fun Response<*>.errorMessage(): String = runCatching {
        errorBody()?.charStream()?.use { reader ->
            gson.fromJson(reader, ApiErrorResponse::class.java)?.error
        }
    }.getOrNull().orEmpty().ifBlank {
        "No fue posible hacer la búsqueda en vivo. Inténtalo de nuevo."
    }
}

class RemoteSearchException(message: String) : Exception(message)

object DealsRepositoryProvider {
    fun create(): DealsRepository = if (BuildConfig.USE_REMOTE_DEALS) {
        RemoteDealsRepository()
    } else {
        PreviewDealsRepository
    }
}
