package com.example

import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.ui.viewmodel.captainFirst
import org.junit.Assert.assertEquals
import org.junit.Test

class TeamSquadTest {
    @Test
    fun onlyNewNamesCountAsAdded() {
        val before = RosterSerializer.serialize(listOf("Ravi", "Amit"))
        assertEquals(emptyList<String>(), RosterSerializer.added(before, RosterSerializer.serialize(listOf("amit", "RAVI"))))
        assertEquals(listOf("Sam"), RosterSerializer.added(before, RosterSerializer.serialize(listOf("Ravi", "Sam", "sam"))))
    }

    @Test
    fun savedCaptainLeadsTheSquad() {
        val team = SavedTeamEntity(
            name = "Lions",
            captainName = "sam",
            playersSerialized = RosterSerializer.serialize(listOf("Ravi", "Amit", "Sam"))
        )
        assertEquals(listOf("Sam", "Ravi", "Amit"), captainFirst(team))
    }
}
