package com.yannickpulver.gridline.data.api

import com.russhwolf.settings.MapSettings
import com.yannickpulver.gridline.data.prefs.AppPrefs
import com.yannickpulver.gridline.data.prefs.PinnedPost
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PinnedPostStoreTest {

    private val a = PinnedPost("A", "1")
    private val b = PinnedPost("B", "2")

    private val remote = object : PinnedPostRemote {
        var online = true
        var saved: List<PinnedPost>? = null

        override suspend fun fetchPinnedPosts(userId: String) = if (online) saved else error("offline")
        override suspend fun savePinnedPosts(userId: String, posts: List<PinnedPost>) {
            if (online) saved = posts else error("offline")
        }
    }
    private val prefs = AppPrefs(MapSettings()).apply { setLinkedSignIn("device-1", "grid-1") }
    private val store = PinnedPostStore(remote, prefs)

    @Test
    fun takesPostsFromOtherDevices() = runTest {
        remote.saved = listOf(b, a)
        store.sync()
        assertEquals(listOf(b, a), prefs.getPinnedPosts())

        remote.saved = emptyList()
        store.sync()
        assertEquals(emptyList(), prefs.getPinnedPosts())
    }

    @Test
    fun bringsAlongPostsPinnedBeforeTheySynced() = runTest {
        prefs.setPinnedPosts(listOf(a))
        store.sync()
        assertEquals(listOf(a), remote.saved)
    }

    @Test
    fun waitsUntilTheInstallIsLinked() = runTest {
        prefs.clearUserInfo()
        prefs.setPinnedPosts(listOf(a))
        store.sync()
        assertEquals(null, remote.saved)

        remote.saved = listOf(b)
        prefs.setLinkedSignIn("device-1", "grid-1")
        store.sync()
        assertEquals(listOf(b), prefs.getPinnedPosts())
    }

    @Test
    fun savesNothingWithoutPosts() = runTest {
        store.sync()
        assertEquals(null, remote.saved)
    }

    @Test
    fun changedOfflineIsSentOnceOnline() = runTest {
        remote.saved = listOf(a)
        store.sync()

        remote.online = false
        store.set(emptyList())
        store.sync()
        assertEquals(emptyList(), prefs.getPinnedPosts())

        remote.online = true
        store.sync()
        assertEquals(emptyList(), remote.saved)

        remote.saved = listOf(b)
        store.sync()
        assertEquals(listOf(b), prefs.getPinnedPosts())
    }

    @Test
    fun logoutForgetsUnsentChanges() = runTest {
        remote.online = false
        store.set(listOf(a))
        prefs.clearUserInfo()

        remote.online = true
        remote.saved = listOf(b)
        prefs.setLinkedSignIn("device-1", "grid-1")
        store.sync()
        assertEquals(listOf(b), prefs.getPinnedPosts())
    }
}
