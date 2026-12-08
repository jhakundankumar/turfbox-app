package com.example

import com.example.data.live.CloudLivePublisher
import com.example.data.live.HostBroadcastState
import org.junit.Assert.assertEquals
import org.junit.Test

class CloudLiveUrlTest {
    @Test
    fun internetLinkIsSharedFirst() {
        val cloud = CloudLivePublisher("AB12CD34").viewerUrl
        assertEquals("https://turfbox-live.vercel.app/m/AB12CD34", cloud)

        val state = HostBroadcastState(port = 48916, cloudUrl = cloud, hostAddresses = listOf("192.168.1.5"))
        assertEquals(listOf(cloud, "http://192.168.1.5:48916"), state.liveUrls)
        assertEquals(cloud, state.primaryUrl)
    }
}
