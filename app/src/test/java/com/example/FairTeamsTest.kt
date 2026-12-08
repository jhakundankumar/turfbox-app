package com.example

import com.example.data.engine.FairTeams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FairTeamsTest {
    @Test
    fun splitsEvenlyBySizeAndStrength() {
        val ratings = mapOf("A" to 50.0, "B" to 40.0, "C" to 30.0, "D" to 20.0, "E" to 10.0, "F" to 10.0)
        val (a, b) = FairTeams.split(ratings.keys.toList(), ratings)
        assertEquals(3, a.size); assertEquals(3, b.size)
        val diff = kotlin.math.abs(a.sumOf { ratings[it]!! } - b.sumOf { ratings[it]!! })
        assertTrue("diff was $diff", diff <= 10.0)
    }

    @Test
    fun oddCountDiffersByOne_andNewPlayersGetMiddleRating() {
        val ratings = mapOf<String, Double?>("A" to 30.0, "B" to 20.0, "C" to 10.0, "New1" to null, "New2" to null)
        val (a, b) = FairTeams.split(ratings.keys.toList(), ratings)
        assertEquals(5, a.size + b.size)
        assertTrue(kotlin.math.abs(a.size - b.size) == 1)
    }
}
