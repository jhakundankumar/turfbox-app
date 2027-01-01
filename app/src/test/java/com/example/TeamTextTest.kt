package com.example

import com.example.data.engine.MateStatus
import com.example.data.engine.TeamText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The same messages as in the web app's test/engine.test.mjs. */
class TeamTextTest {
    private fun read(text: String) = TeamText.read(text).teams.map { "${it.name}|${it.captain}|${it.players.joinToString(",")}" }
    private fun list(n: String) = "Team $n\n\n1. Mrunal$n (captain)\n2. Kundan\n3. Mohit"

    @Test
    fun teamsAreReadFromAMessage() {
        val want = listOf("Team A|true|MrunalA,Kundan,Mohit", "Team B|true|MrunalB,Kundan,Mohit")
        assertEquals(want, read("${list("A")}\n\n${list("B")}\n"))
        assertEquals(want, read("Good morning all\nSunday 8 pm, ABC Turf\n6 overs\n\n${list("A")}\n${list("B")}\nVenue: ABC turf\nSee you at 7.30 pm"))
        assertEquals(listOf("Venue: ABC turf", "7.30 pm"), TeamText.read("${list("A")}\n${list("B")}\nVenue: ABC turf\n7.30 pm").skipped)
        assertEquals(
            listOf("Lions|true|Amit,Sam Roy,Jo", "Bears|true|Ted,Bo,Al"),
            read("[12/01/27, 8:15:02 PM] Ravi: *Lions* 🦁\n1️⃣ Amit 👑\n2️⃣ @~Sam Roy\n🔟 Jo\n\n12/01/27, 8:16 pm - Ravi: _Bears_\n1) Ted (C)\n2) Bo (wk)\n3)\n4- Al")
        )
        assertEquals(
            listOf("Lions XI|true|Sam,Amit,Jo", "Bears XI|true|Ted,Bo"),
            read("Lions XI (3)\n- Amit (wk, vc)\n- Sam - captain\n- Jo\nBears XI - 2 players\n• Ted ©\n• Bo")
        )
        assertEquals(listOf("Team A|true|Amit,Sam,Jo", "Team B|false|Ted,Bo"), read("Team A: Amit (c), Sam, Jo\nTeam B - Ted, Bo"))
        assertEquals(listOf("Team A|true|Sam,Amit", "Team B|false|Ted,Bo"), read("Team A\nAmit\nSam\nCaptain: Sam\n\nTeam B\nTed\nBo"))
        assertEquals(listOf("|false|Amit,Sam", "|false|Ted,Bo"), read("Amit\nSam\n\nTed\nBo"))
        assertEquals(
            listOf("Team A|false|Amit,Bo", "Team B|false|Ted,Sam"),
            read("Team A\n1. Amit\n2. Sam\nTeam B\n1. Ted\n2. Bo\n\nTeam A\n1. Amit\n2. Bo\nTeam B\n1. Ted\n2. Sam")
        )
        assertEquals(
            listOf("Team A|false|Amit,Sam", "Team B|false|Ted,Bo (Jr)"),
            read("Players list:\n1. Amit\n2. Ted\n\nTeam A\n1. Amit - late\n2. Sam (paid)\nTeam B\n1. Ted\n2. Bo (Jr)\n\nReserve:\n1. Al")
        )
        assertTrue(read("").isEmpty())
    }

    @Test
    fun savedPlayersAreReusedAndSimilarOnesAreAsked() {
        val saved = listOf("Krushna", "Kundan Jha", "Mohit")
        val teams = TeamText.read("Team A\n1. mohit\n2. Krushan\nTeam B\n1. Sandip\n2. KJ\n3. Pinal").teams
        val list = TeamText.match(teams, saved) { if (it == "KJ") "Kundan Jha" else null }
        assertEquals(listOf("Mohit", "Krushan", "Sandip", "Kundan Jha", "Pinal"), list.flatMap { t -> t.mates.map { it.name } })
        assertEquals(
            listOf(MateStatus.SAVED, MateStatus.CHECK, MateStatus.NEW, MateStatus.SAVED, MateStatus.NEW),
            list.flatMap { t -> t.mates.map { it.status } }
        )
        assertEquals(listOf("Krushna"), list[0].mates[1].maybe)
        assertEquals("Teams are not equal: Team A has 2, Team B has 3.", TeamText.notes(list)[0])
        assertNull(TeamText.problem(list))

        val moved = TeamText.makeCaptain(TeamText.move(list, 1, 2), 0, 2)
        assertEquals(listOf("Pinal", "Mohit", "Krushan"), moved[0].mates.map { it.name })
        assertEquals(2, moved[1].mates.size)
        assertEquals("Team B needs at least 2 players", TeamText.problem(TeamText.drop(moved, 1, 0)))
    }

    @Test
    fun captainNoteInATypedList() {
        assertEquals(listOf("Sam", "Amit", "Bo (Jr)"), TeamText.withCaptain(listOf("Amit", "Sam (c)", "Bo (Jr)")))
        assertEquals(listOf("Amit", "Sam"), TeamText.withCaptain(listOf("Amit (Captain)", "Sam")))
        assertEquals(listOf("Amit", "Sam"), TeamText.withCaptain(listOf("Amit", "Sam")))
    }
}
