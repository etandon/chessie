package com.chessie.app.data

data class ProgressSnapshot(
    val completed: Map<String, Int> = emptyMap(),
    val stars: Int = 0,
    val sound: Boolean = true,
    val voice: Boolean = true,
    val reducedMotion: Boolean = false,
    val lastPackId: String? = null,
    val introSeen: Set<String> = emptySet(),
)

interface ProgressStore {
    fun snapshot(): ProgressSnapshot

    /** Records a solve, keeping the best star result. Returns the new snapshot. */
    fun recordSolve(puzzleId: String, stars: Int): ProgressSnapshot

    fun setSound(enabled: Boolean): ProgressSnapshot

    fun setVoice(enabled: Boolean): ProgressSnapshot

    fun setReducedMotion(enabled: Boolean): ProgressSnapshot

    fun setLastPack(packId: String): ProgressSnapshot

    fun markIntroSeen(packId: String): ProgressSnapshot

    fun reset(): ProgressSnapshot
}

class InMemoryProgressStore(initial: ProgressSnapshot = ProgressSnapshot()) : ProgressStore {
    private var state = initial

    override fun snapshot(): ProgressSnapshot = state

    override fun recordSolve(puzzleId: String, stars: Int): ProgressSnapshot {
        val existing = state.completed[puzzleId] ?: 0
        val best = maxOf(existing, stars.coerceIn(1, 3))
        val completed = state.completed + (puzzleId to best)
        state = state.copy(completed = completed, stars = completed.values.sum())
        return state
    }

    override fun setSound(enabled: Boolean): ProgressSnapshot {
        state = state.copy(sound = enabled)
        return state
    }

    override fun setVoice(enabled: Boolean): ProgressSnapshot {
        state = state.copy(voice = enabled)
        return state
    }

    override fun setReducedMotion(enabled: Boolean): ProgressSnapshot {
        state = state.copy(reducedMotion = enabled)
        return state
    }

    override fun setLastPack(packId: String): ProgressSnapshot {
        state = state.copy(lastPackId = packId)
        return state
    }

    override fun markIntroSeen(packId: String): ProgressSnapshot {
        state = state.copy(introSeen = state.introSeen + packId)
        return state
    }

    override fun reset(): ProgressSnapshot {
        state = ProgressSnapshot(
            sound = state.sound,
            voice = state.voice,
            reducedMotion = state.reducedMotion,
        )
        return state
    }
}

class SharedPrefsProgressStore(context: android.content.Context) : ProgressStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("chessie_progress", android.content.Context.MODE_PRIVATE)

    override fun snapshot(): ProgressSnapshot {
        val raw = prefs.getString(KEY_PROGRESS, null) ?: return ProgressSnapshot()
        return parse(raw)
    }

    override fun recordSolve(puzzleId: String, stars: Int): ProgressSnapshot {
        val current = snapshot()
        val existing = current.completed[puzzleId] ?: 0
        val best = maxOf(existing, stars.coerceIn(1, 3))
        val completed = current.completed + (puzzleId to best)
        val next = current.copy(completed = completed, stars = completed.values.sum())
        save(next)
        return next
    }

    override fun setSound(enabled: Boolean): ProgressSnapshot {
        val next = snapshot().copy(sound = enabled)
        save(next)
        return next
    }

    override fun setVoice(enabled: Boolean): ProgressSnapshot {
        val next = snapshot().copy(voice = enabled)
        save(next)
        return next
    }

    override fun setReducedMotion(enabled: Boolean): ProgressSnapshot {
        val next = snapshot().copy(reducedMotion = enabled)
        save(next)
        return next
    }

    override fun setLastPack(packId: String): ProgressSnapshot {
        val next = snapshot().copy(lastPackId = packId)
        save(next)
        return next
    }

    override fun markIntroSeen(packId: String): ProgressSnapshot {
        val current = snapshot()
        val next = current.copy(introSeen = current.introSeen + packId)
        save(next)
        return next
    }

    override fun reset(): ProgressSnapshot {
        val current = snapshot()
        val next = ProgressSnapshot(
            sound = current.sound,
            voice = current.voice,
            reducedMotion = current.reducedMotion,
        )
        save(next)
        return next
    }

    private fun save(snapshot: ProgressSnapshot) {
        prefs.edit().putString(KEY_PROGRESS, toJson(snapshot)).commit()
    }

    private fun toJson(snapshot: ProgressSnapshot): String {
        val completed = org.json.JSONObject()
        for ((id, stars) in snapshot.completed) completed.put(id, stars)
        return org.json.JSONObject()
            .put("completed", completed)
            .put("stars", snapshot.stars)
            .put("streak", 0)
            .put("lastDaily", org.json.JSONObject.NULL)
            .put("stickers", org.json.JSONArray())
            .put("settings", org.json.JSONObject().put("sound", snapshot.sound).put("voice", snapshot.voice))
            .put("lastPack", snapshot.lastPackId ?: "")
            .put("reducedMotion", snapshot.reducedMotion)
            .put("introSeen", org.json.JSONArray(snapshot.introSeen.toList()))
            .toString()
    }

    private fun parse(raw: String): ProgressSnapshot = runCatching {
        val root = org.json.JSONObject(raw)
        val completed = LinkedHashMap<String, Int>()
        root.optJSONObject("completed")?.let { objectJson ->
            val keys = objectJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = objectJson.optInt(key, 0).coerceIn(0, 3)
                if (value > 0) completed[key] = value
            }
        }
        val settings = root.optJSONObject("settings")
        val sound = settings?.optBoolean("sound", true) ?: true
        val voice = settings?.optBoolean("voice", true) ?: true
        val reducedMotion = root.optBoolean("reducedMotion", false)
        val lastPack = root.optString("lastPack").takeIf { it.isNotBlank() }
        val introSeen = LinkedHashSet<String>()
        root.optJSONArray("introSeen")?.let { array ->
            for (i in 0 until array.length()) {
                array.optString(i).takeIf { it.isNotBlank() }?.let { introSeen.add(it) }
            }
        }
        ProgressSnapshot(
            completed = completed,
            stars = completed.values.sum(),
            sound = sound,
            voice = voice,
            reducedMotion = reducedMotion,
            lastPackId = lastPack,
            introSeen = introSeen,
        )
    }.getOrDefault(ProgressSnapshot())

    private companion object {
        const val KEY_PROGRESS = "progress_v1"
    }
}
