package com.yannickpulver.gridline.data.api

import co.touchlab.kermit.Logger
import com.yannickpulver.gridline.data.prefs.AppPrefs
import com.yannickpulver.gridline.data.prefs.PinnedPost
import kotlinx.coroutines.CancellationException

/** The pinned posts in Supabase. */
interface PinnedPostRemote {
    /** Null when no device saved any yet. */
    suspend fun fetchPinnedPosts(userId: String): List<PinnedPost>?
    suspend fun savePinnedPosts(userId: String, posts: List<PinnedPost>)
}

/**
 * The pinned posts on this device, shared with the account's other devices through Supabase.
 * Supabase is right unless they were changed here and couldn't be sent yet.
 */
class PinnedPostStore(
    private val remote: PinnedPostRemote,
    private val prefs: AppPrefs,
    private val beforeSync: suspend () -> Unit = {},
) {
    fun set(posts: List<PinnedPost>) {
        prefs.setPinnedPosts(posts)
        prefs.setPinnedPostsPending(true)
    }

    /** Without a connection the posts stay as they are until the next sync. */
    suspend fun sync() {
        try {
            beforeSync()
            // Without the link Supabase would look as if no device had saved any
            val signIn = prefs.getLinkedSignIn() ?: return
            val userId = prefs.getUserId() ?: return
            val mine = prefs.getPinnedPosts()
            val saved = if (prefs.arePinnedPostsPending()) null else remote.fetchPinnedPosts(userId)
            // Logged out or edited meanwhile
            if (prefs.getLinkedSignIn() != signIn || prefs.getPinnedPosts() != mine) return
            when {
                saved != null -> prefs.setPinnedPosts(saved)
                // Also brings along the posts pinned before they were synced
                mine.isNotEmpty() || prefs.arePinnedPostsPending() -> {
                    remote.savePinnedPosts(userId, mine)
                    if (prefs.getLinkedSignIn() == signIn && prefs.getPinnedPosts() == mine) prefs.setPinnedPostsPending(false)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "Syncing the pinned posts failed, retrying on the next refresh" }
        }
    }
}
