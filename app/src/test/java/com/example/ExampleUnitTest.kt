package com.example

import com.example.data.backend.AuraBackendFunction
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testIsProductPriceQuery_macbookChallenge() {
        val query = "what are the recent price of MacBook Air M5 and if I want to buy it what is the cheapest source for me to safely buy"
        assertTrue(AuraBackendFunction.isProductPriceQuery(query))
    }

    @Test
    fun testIsProductPriceQuery_positiveTriggers() {
        val triggers = listOf(
            "current price",
            "recent price",
            "cheapest source",
            "where to buy",
            "safe buying source",
            "discounts",
            "deals",
            "availability",
            "product comparison",
            "laptop pricing",
            "phone price",
            "electronics prices",
            "how much is an iphone",
            "cost of macbook",
            "iphone purchase"
        )
        triggers.forEach { query ->
            assertTrue("Query should trigger product price mode: $query", AuraBackendFunction.isProductPriceQuery(query))
        }
    }

    @Test
    fun testIsProductPriceQuery_negativeQueries() {
        val nonTriggers = listOf(
            "tell me a joke",
            "what is the time in paris",
            "why is the sky blue",
            "write a recipe for chocolate cake",
            "cbse exam updates",
            "who is Aks Aditya"
        )
        nonTriggers.forEach { query ->
            assertFalse("Query should NOT trigger product price mode: $query", AuraBackendFunction.isProductPriceQuery(query))
        }
    }
}


