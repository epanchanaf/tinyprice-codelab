package com.apps.iatinyfish.ui.deals

import com.apps.iatinyfish.data.model.Money
import com.apps.iatinyfish.data.model.ProductOffer
import com.apps.iatinyfish.data.repository.DealsRepository
import com.apps.iatinyfish.data.repository.RemoteSearchException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class DealsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun blankQueryShowsValidationWithoutCallingRepository() = runTest {
        val repository = FakeDealsRepository()
        val viewModel = DealsViewModel(repository)

        viewModel.onEvent(DealsEvent.SubmitSearch)

        val result = viewModel.state.value.searchState
        assertTrue(result is DealsSearchState.Error)
        assertFalse((result as DealsSearchState.Error).canRetry)
        assertEquals(0, repository.calls)
    }

    @Test
    fun validQueryPublishesResultsForSubmittedQuery() = runTest {
        val offer = sampleOffer("switch")
        val viewModel = DealsViewModel(FakeDealsRepository(result = listOf(offer)))

        viewModel.onEvent(DealsEvent.QueryChanged("  Switch OLED  "))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        advanceUntilIdle()

        val result = viewModel.state.value.searchState as DealsSearchState.Success
        assertEquals("Switch OLED", result.query)
        assertEquals(listOf(offer), result.offers)
        assertEquals("Switch OLED", viewModel.state.value.query)
    }

    @Test
    fun emptyRepositoryResultPublishesEmptyState() = runTest {
        val viewModel = DealsViewModel(FakeDealsRepository())

        viewModel.onEvent(DealsEvent.QueryChanged("Laptop"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        advanceUntilIdle()

        assertEquals(DealsSearchState.Empty("Laptop"), viewModel.state.value.searchState)
    }

    @Test
    fun remoteFailurePublishesReadableError() = runTest {
        val viewModel = DealsViewModel(
            FakeDealsRepository(error = RemoteSearchException("Sin servicio")),
        )

        viewModel.onEvent(DealsEvent.QueryChanged("Laptop"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        advanceUntilIdle()

        val result = viewModel.state.value.searchState as DealsSearchState.Error
        assertEquals("Laptop", result.query)
        assertEquals("Sin servicio", result.message)
        assertTrue(result.canRetry)
    }

    @Test
    fun backToHomeClearsResultsAndKeepsQuery() = runTest {
        val viewModel = DealsViewModel(FakeDealsRepository(result = listOf(sampleOffer("switch"))))
        viewModel.onEvent(DealsEvent.QueryChanged("Switch"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        advanceUntilIdle()

        viewModel.onEvent(DealsEvent.BackToHome)

        assertEquals(DealsSearchState.Idle, viewModel.state.value.searchState)
        assertEquals("Switch", viewModel.state.value.query)
    }

    @Test
    fun editingQueryCancelsSearchAndClearsPreviousScreenState() = runTest {
        val repository = ControlledDealsRepository()
        val viewModel = DealsViewModel(repository)

        viewModel.onEvent(DealsEvent.QueryChanged("Primera"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        runCurrent()

        viewModel.onEvent(DealsEvent.QueryChanged("Segunda"))
        repository.requests.single().result.complete(listOf(sampleOffer("old")))
        advanceUntilIdle()

        assertEquals("Segunda", viewModel.state.value.query)
        assertEquals(DealsSearchState.Idle, viewModel.state.value.searchState)
    }

    @Test
    fun latestSearchWinsWhenRequestsOverlap() = runTest {
        val repository = ControlledDealsRepository()
        val viewModel = DealsViewModel(repository)

        viewModel.onEvent(DealsEvent.QueryChanged("Primera"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        runCurrent()

        viewModel.onEvent(DealsEvent.QueryChanged("Segunda"))
        viewModel.onEvent(DealsEvent.SubmitSearch)
        runCurrent()

        repository.requests[0].result.complete(listOf(sampleOffer("old")))
        repository.requests[1].result.complete(listOf(sampleOffer("new")))
        advanceUntilIdle()

        val result = viewModel.state.value.searchState as DealsSearchState.Success
        assertEquals("Segunda", result.query)
        assertEquals("new", result.offers.single().id)
    }
}

private class FakeDealsRepository(
    private val result: List<ProductOffer> = emptyList(),
    private val error: RemoteSearchException? = null,
) : DealsRepository {
    override val isPreviewData = false
    var calls = 0

    override suspend fun search(query: String): List<ProductOffer> {
        calls += 1
        error?.let { throw it }
        return result
    }
}

private class ControlledDealsRepository : DealsRepository {
    data class Request(
        val query: String,
        val result: CompletableDeferred<List<ProductOffer>>,
    )

    override val isPreviewData = false
    val requests = mutableListOf<Request>()

    override suspend fun search(query: String): List<ProductOffer> {
        val result = CompletableDeferred<List<ProductOffer>>()
        requests += Request(query, result)
        return result.await()
    }
}

private fun sampleOffer(id: String) = ProductOffer(
    id = id,
    store = "Tienda",
    productName = "Producto",
    price = Money(BigDecimal("100"), "USD"),
    shippingCost = Money(BigDecimal.ZERO, "USD"),
    shippingDescription = "Gratis",
    deliveryEstimate = "Mañana",
    sourceUrl = "https://example.com/$id",
    summary = "Oferta de prueba",
    tags = listOf("Prueba"),
)
