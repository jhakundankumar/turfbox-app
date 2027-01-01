package com.example

import com.example.data.live.FollowRules
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Same cases as test/follow.test.mjs in the web app. */
@RunWith(RobolectricTestRunner::class) // real org.json
@Config(sdk = [36])
class FollowRulesTest {
    @Test
    fun readsTheLink() {
        assertEquals("15e499e6a1ba", FollowRules.pageIn("Watch my matches https://turfbox-live.vercel.app/l/15E499e6a1ba"))
        listOf("https://turfbox-live.vercel.app/m/AB12CD34", "https://x/l/15e499e6a1baff", "15e499", "").forEach { assertNull(FollowRules.pageIn(it)) }
    }

    @Test
    fun liveMatchesComeFirst() {
        val list = FollowRules.read(
            JSONArray(
                """[{"id":"won1","over":true,"on":9},{"id":"left","old":true,"on":8},{"id":"later","soon":true,"on":7},
                {"id":"next","soon":true,"on":6},{"id":"live","on":1,"innings":[{"team":"A","runs":5,"wickets":1,"overs":"1.0"}]},{"id":"../x"}]"""
            )
        )
        val sorted = list.sortedWith(FollowRules.order)
        assertEquals(listOf("live", "next", "later", "won1", "left"), sorted.map { it.id })
        assertEquals(listOf("Live", "Last score"), listOf(sorted[0].state(true), sorted[0].state(false)))
        assertEquals(list, FollowRules.read(FollowRules.write(list)))
    }
}
