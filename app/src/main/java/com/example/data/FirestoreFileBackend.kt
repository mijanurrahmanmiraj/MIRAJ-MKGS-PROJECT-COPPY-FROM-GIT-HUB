package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList

internal object FirestorePayloadCodec {

    fun cleanDocId(raw: String, prefix: String = "doc"): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return if (cleaned.isNotBlank()) cleaned else "${prefix}_default"
    }

    fun pathToDocIdAndType(relativePath: String): Pair<String, String> {
        val clean = relativePath.trimStart('/').replace("..", "")
        return when {
            clean == "schools_index.json" -> "schools_index" to "schools_index"
            clean == MultiSchoolFileStore.HUB_FILE_PATH -> "hub_manifest" to "hub_manifest"
            clean.startsWith("schools/") && clean.endsWith(".json") -> {
                val stem = clean.removePrefix("schools/").removeSuffix(".json")
                cleanDocId(stem, "school") to "school_workspace"
            }
            clean.startsWith("migrations/") -> {
                val stem = clean.removePrefix("migrations/").removeSuffix(".flag")
                cleanDocId("flag_$stem", "flag") to "migration_flag"
            }
            else -> cleanDocId("doc_$clean", "doc") to "school_workspace"
        }
    }

    fun encodeToFirestorePayload(docType: String, content: String): Map<String, Any> {
        if (docType == "migration_flag") {
            return mapOf("flagValue" to content.trim().take(120).ifBlank { "seeded" })
        }
        val parsed = SimpleJson.parseObject(content)
        return sanitizeMap(parsed)
    }

    fun decodeFromFirestorePayload(docType: String, payload: Map<*, *>): String {
        if (docType == "migration_flag") {
            return (payload["flagValue"] as? String)?.trim().orEmpty().ifBlank { "seeded" }
        }
        return stringifyMap(payload)
    }

    private fun sanitizeMap(source: Map<*, *>): Map<String, Any> {
        val out = linkedMapOf<String, Any>()
        for ((k, v) in source) {
            val key = k as? String ?: continue
            val cleanVal = sanitizeValue(v) ?: continue
            out[key] = cleanVal
        }
        return out
    }

    private fun sanitizeList(source: List<*>): List<Any> {
        val out = ArrayList<Any>(source.size)
        for (item in source) {
            val clean = sanitizeValue(item) ?: continue
            out.add(clean)
        }
        return out
    }

    private fun sanitizeValue(value: Any?): Any? = when (value) {
        null -> null
        is Map<*, *> -> sanitizeMap(value)
        is List<*> -> sanitizeList(value)
        is String, is Boolean, is Long, is Double -> value
        is Int -> value.toLong()
        is Float -> value.toDouble()
        is Number -> value.toDouble()
        else -> value.toString()
    }

    fun stringifyMap(map: Map<*, *>): String {
        val sb = StringBuilder()
        appendMap(sb, map)
        return sb.toString()
    }

    private fun appendValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Map<*, *> -> appendMap(sb, value)
            is List<*> -> appendList(sb, value)
            is Boolean -> sb.append(value)
            is Number -> sb.append(value.toString())
            else -> appendJsonString(sb, value.toString())
        }
    }

    private fun appendMap(sb: StringBuilder, map: Map<*, *>) {
        sb.append('{')
        var first = true
        for ((k, v) in map) {
            val key = k as? String ?: continue
            if (!first) sb.append(',')
            first = false
            appendJsonString(sb, key)
            sb.append(':')
            appendValue(sb, v)
        }
        sb.append('}')
    }

    private fun appendList(sb: StringBuilder, list: List<*>) {
        sb.append('[')
        list.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            appendValue(sb, item)
        }
        sb.append(']')
    }

    private fun appendJsonString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }
}

/**
 * Cloud Firestore backend for [MultiSchoolFileStore].
 * Stores structured native Firestore Maps and Lists under `users/{userId}/workspace_docs/{docId}`
 * and keeps the in-memory snapshot synchronized in real time via Firestore snapshot listeners.
 */
class FirestoreFileBackend(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth
) : FileStorageBackend {

    constructor(context: Context, userId: String) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userId = userId
    )

    private val cacheLock = Any()
    private val cache = linkedMapOf<String, String>()
    private val knownDocExists = hashSetOf<String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val activeWriteJobs = CopyOnWriteArrayList<Job>()
    private var listenerRegistration: ListenerRegistration? = null

    private val _cloudRevision = MutableSharedFlow<Long>(replay = 0, extraBufferCapacity = 32)
    val cloudRevision: Flow<Long> = _cloudRevision.asSharedFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    @Volatile
    private var closed = false

    private fun cleanPath(relativePath: String): String =
        relativePath.trimStart('/').replace("..", "")

    private fun requireActiveUid(): String {
        val current = auth.currentUser?.uid
        if (current.isNullOrBlank() || current != userId) {
            throw IllegalStateException("Google Sign-In session is required to access Firebase data.")
        }
        return current
    }

    private fun docsCollection(): CollectionReference =
        db.collection("users").document(userId).collection("workspace_docs")

    suspend fun hydrate(onNeedsInitialSeed: () -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        val colPath = "users/$userId/workspace_docs"
        try {
            requireActiveUid()
            val colRef = docsCollection()
            val snapshot = colRef.get().await()

            synchronized(cacheLock) {
                cache.clear()
                knownDocExists.clear()
                for (doc in snapshot.documents) {
                    val path = doc.getString("path")?.let(::cleanPath).orEmpty()
                    val docType = doc.getString("docType").orEmpty()
                    val payload = doc.get("payload") as? Map<*, *>
                    if (path.isNotBlank() && payload != null) {
                        cache[path] = FirestorePayloadCodec.decodeFromFirestorePayload(docType, payload)
                        knownDocExists.add(doc.id)
                    }
                }
            }

            onNeedsInitialSeed()
            awaitPendingWrites()
            attachRealtimeListener(colRef)
            _syncError.value = null
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == userId) {
                handleFirestoreError(e, OperationType.LIST, colPath)
            }
            _syncError.value = e.localizedMessage ?: "Failed to load data from Firebase."
            Result.failure(e)
        }
    }

    private suspend fun awaitPendingWrites() {
        while (true) {
            val snapshotJobs = activeWriteJobs.toList()
            if (snapshotJobs.isEmpty()) break
            snapshotJobs.joinAll()
            activeWriteJobs.removeAll { !it.isActive }
            if (activeWriteJobs.isEmpty()) break
        }
    }

    private fun attachRealtimeListener(colRef: CollectionReference) {
        if (closed) return
        listenerRegistration?.remove()
        listenerRegistration = colRef.addSnapshotListener { snap, error ->
            if (closed) return@addSnapshotListener
            if (error != null) {
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(error, OperationType.LIST, colRef.path)
                    _syncError.value = error.localizedMessage ?: "Firebase real-time sync error."
                }
                return@addSnapshotListener
            }
            if (snap == null || snap.metadata.hasPendingWrites()) return@addSnapshotListener

            var changed = false
            val nextCache = linkedMapOf<String, String>()
            val nextKnown = hashSetOf<String>()
            for (doc in snap.documents) {
                val path = doc.getString("path")?.let(::cleanPath).orEmpty()
                val docType = doc.getString("docType").orEmpty()
                val payload = doc.get("payload") as? Map<*, *>
                if (path.isNotBlank() && payload != null) {
                    nextCache[path] = FirestorePayloadCodec.decodeFromFirestorePayload(docType, payload)
                    nextKnown.add(doc.id)
                }
            }
            synchronized(cacheLock) {
                if (cache != nextCache) {
                    cache.clear()
                    cache.putAll(nextCache)
                    changed = true
                }
                knownDocExists.clear()
                knownDocExists.addAll(nextKnown)
            }
            if (changed) {
                _cloudRevision.tryEmit(System.currentTimeMillis())
            }
        }
    }

    override fun readText(relativePath: String): String? = synchronized(cacheLock) {
        cache[cleanPath(relativePath)]
    }

    override fun writeText(relativePath: String, content: String) {
        val clean = cleanPath(relativePath)
        synchronized(cacheLock) {
            cache[clean] = content
        }
        if (closed || auth.currentUser?.uid != userId) return

        val (docId, docType) = FirestorePayloadCodec.pathToDocIdAndType(clean)
        val payload = FirestorePayloadCodec.encodeToFirestorePayload(docType, content)
        val sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong()
        val docRef = docsCollection().document(docId)

        val job = ioScope.launch {
            writeMutex.withLock {
                if (closed || auth.currentUser?.uid != userId) return@withLock
                try {
                    val alreadyExists = synchronized(cacheLock) { knownDocExists.contains(docId) } ||
                        runCatching { docRef.get().await().exists() }.getOrDefault(false)

                    if (!alreadyExists) {
                        docRef.set(
                            mapOf(
                                "userId" to userId,
                                "docType" to docType,
                                "path" to clean,
                                "payload" to payload,
                                "sizeBytes" to sizeBytes,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        docRef.update(
                            mapOf(
                                "payload" to payload,
                                "sizeBytes" to sizeBytes,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    synchronized(cacheLock) {
                        knownDocExists.add(docId)
                    }
                    _syncError.value = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(e, OperationType.WRITE, docRef.path)
                        _syncError.value = e.localizedMessage ?: "Failed to save data to Firebase."
                    }
                }
            }
        }
        activeWriteJobs.add(job)
        job.invokeOnCompletion { activeWriteJobs.remove(job) }
    }

    override fun delete(relativePath: String): Boolean {
        val clean = cleanPath(relativePath)
        val existed = synchronized(cacheLock) {
            cache.remove(clean) != null
        }
        if (closed || auth.currentUser?.uid != userId) return existed

        val (docId, _) = FirestorePayloadCodec.pathToDocIdAndType(clean)
        val docRef = docsCollection().document(docId)
        val job = ioScope.launch {
            writeMutex.withLock {
                if (closed || auth.currentUser?.uid != userId) return@withLock
                try {
                    docRef.delete().await()
                    synchronized(cacheLock) {
                        knownDocExists.remove(docId)
                    }
                    _syncError.value = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(e, OperationType.DELETE, docRef.path)
                        _syncError.value = e.localizedMessage ?: "Failed to delete document in Firebase."
                    }
                }
            }
        }
        activeWriteJobs.add(job)
        job.invokeOnCompletion { activeWriteJobs.remove(job) }
        return existed
    }

    override fun exists(relativePath: String): Boolean = synchronized(cacheLock) {
        cache.containsKey(cleanPath(relativePath))
    }

    override fun fileSize(relativePath: String): Long = synchronized(cacheLock) {
        cache[cleanPath(relativePath)]?.toByteArray(Charsets.UTF_8)?.size?.toLong() ?: 0L
    }

    fun isSyncAttached(): Boolean = listenerRegistration != null && !closed

    fun pauseSync() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun close() {
        closed = true
        listenerRegistration?.remove()
        listenerRegistration = null
        ioScope.cancel()
    }
}
