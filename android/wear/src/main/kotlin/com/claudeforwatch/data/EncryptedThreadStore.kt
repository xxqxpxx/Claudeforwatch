package com.claudeforwatch.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.claudeforwatch.core.store.ChatThread
import com.claudeforwatch.core.store.InMemoryThreadStore
import com.claudeforwatch.core.store.ThreadStore
import com.claudeforwatch.platform.EncryptedBlobStore
import com.claudeforwatch.platform.KeystoreCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The pre-1.0.1 plain store, kept only so existing chats can be migrated once. */
private val Context.legacyThreadsStore by preferencesDataStore(name = "threads")

/**
 * Chat threads encrypted at rest with a non-exportable Android Keystore AES-256-GCM key
 * (alias `cfw_data`, separate from the sign-in key). Decrypted once into memory; every change
 * re-encrypts the whole (small, bounded) list. On first use, chats from the old plain store
 * are copied in and the plain copy is deleted only after the encrypted write succeeded.
 */
class EncryptedThreadStore(
    context: Context,
    private val blobs: EncryptedBlobStore = EncryptedBlobStore(context, "threads.enc", KeystoreCipher(DATA_KEY_ALIAS)),
) : ThreadStore {
    private val legacy = context.applicationContext.legacyThreadsStore
    private val legacyKey = stringPreferencesKey("threads_json")
    private val mutex = Mutex()
    private val state = MutableStateFlow<List<ChatThread>?>(null)

    override val threads: Flow<List<ChatThread>> = flow {
        ensureLoaded()
        emitAll(state.filterNotNull())
    }

    override suspend fun get(id: String): ChatThread? = ensureLoaded().firstOrNull { it.id == id }

    override suspend fun upsert(thread: ChatThread) = mutate { list -> list.filterNot { it.id == thread.id } + thread }

    override suspend fun delete(id: String) = mutate { list -> list.filterNot { it.id == id } }

    override suspend fun clear() = mutate { emptyList() }

    private suspend fun ensureLoaded(): List<ChatThread> =
        state.value ?: mutex.withLock { state.value ?: load().also { state.value = it } }

    private suspend fun mutate(change: (List<ChatThread>) -> List<ChatThread>) = mutex.withLock {
        val next = InMemoryThreadStore.sorted(change(state.value ?: load()))
        if (next.isEmpty()) blobs.clear() else blobs.write(ChatThread.encodeAll(next).toByteArray(Charsets.UTF_8))
        state.value = next
    }

    /** Caller holds [mutex]. */
    private suspend fun load(): List<ChatThread> {
        blobs.read()?.let { return decode(it.toString(Charsets.UTF_8)) }
        val old = decode(legacy.data.first()[legacyKey])
        if (old.isEmpty()) return old
        try {
            blobs.write(ChatThread.encodeAll(old).toByteArray(Charsets.UTF_8))
        } catch (e: Exception) {
            // Keystore unavailable right now: keep the plain copy and retry the migration later.
            android.util.Log.w("CfwStore", "chat migration deferred: ${e.javaClass.simpleName}")
            return old
        }
        legacy.edit { it.remove(legacyKey) }
        return old
    }

    private fun decode(json: String?): List<ChatThread> =
        json?.let { runCatching { ChatThread.decodeAll(it) }.getOrNull() } ?: emptyList()

    companion object {
        const val DATA_KEY_ALIAS = "cfw_data"
    }
}
