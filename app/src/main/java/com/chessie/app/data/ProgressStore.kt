package com.chessie.app.data

data class ProgressSnapshot(
    val completed: Map<String, Int> = emptyMap(),
    val stars: Int = 0,
    val sound: Boolean = true,
    val voice: Boolean = true,
)

interface ProgressStore {
    fun snapshot(): ProgressSnapshot

    /** Records a solve, keeping the best star result. Returns the new snapshot. */
    fun recordSolve(puzzleId: String, stars: Int): ProgressSnapshot

    fun setSound(enabled: Boolean): ProgressSnapshot

    fun setVoice(enabled: Boolean): ProgressSnapshot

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

    override fun reset(): ProgressSnapshot {
        state = ProgressSnapshot()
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

    override fun reset(): ProgressSnapshot {
        val next = ProgressSnapshot()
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
        ProgressSnapshot(
            completed = completed,
            stars = completed.values.sum(),
            sound = sound,
            voice = voice,
        )
    }.getOrDefault(ProgressSnapshot())

    private companion object {
        const val KEY_PROGRESS = "progress_v1"
    }
}
