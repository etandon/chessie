package com.chessie.app.data

import com.chessie.app.audio.ChessieVoice

data class ProgressSnapshot(
    val completed: Map<String, Int> = emptyMap(),
    val stars: Int = 0,
    val sound: Boolean = true,
    val voice: Boolean = true,
    val voiceId: String = ChessieVoice.DEFAULT.id,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val lastPackId: String? = null,
    val introSeen: Set<String> = emptySet(),
    val streak: Int = 0,
    val lastDaily: String? = null,
    val dailyDates: Set<String> = emptySet(),
    val stickers: Set<String> = emptySet(),
    val lastMoves: Map<String, String> = emptyMap(),
    val lastFens: Map<String, String> = emptyMap(),
)

interface ProgressStore {
    fun snapshot(): ProgressSnapshot

    /** Records a solve, keeping the best star result. Returns the new snapshot. */
    fun recordSolve(
        puzzleId: String,
        stars: Int,
        lastMove: String? = null,
        finalFen: String? = null,
    ): ProgressSnapshot

    fun setSound(enabled: Boolean): ProgressSnapshot

    fun setVoice(enabled: Boolean): ProgressSnapshot

    fun setVoiceId(voiceId: String): ProgressSnapshot

    fun setReducedMotion(enabled: Boolean): ProgressSnapshot

    fun setHighContrast(enabled: Boolean): ProgressSnapshot

    fun recordDailySolve(date: String): ProgressSnapshot

    fun setLastPack(packId: String): ProgressSnapshot

    fun markIntroSeen(packId: String): ProgressSnapshot

    fun reset(): ProgressSnapshot
}

class InMemoryProgressStore(initial: ProgressSnapshot = ProgressSnapshot()) : ProgressStore {
    private var state = initial

    override fun snapshot(): ProgressSnapshot = state

    override fun recordSolve(
        puzzleId: String,
        stars: Int,
        lastMove: String?,
        finalFen: String?,
    ): ProgressSnapshot {
        val existing = state.completed[puzzleId] ?: 0
        val best = maxOf(existing, stars.coerceIn(1, 3))
        val completed = state.completed + (puzzleId to best)
        val lastMoves = if (lastMove != null) state.lastMoves + (puzzleId to lastMove) else state.lastMoves
        val lastFens = if (finalFen != null) state.lastFens + (puzzleId to finalFen) else state.lastFens
        state = state.copy(
            completed = completed,
            stars = completed.values.sum(),
            lastMoves = lastMoves,
            lastFens = lastFens,
        )
        state = state.copy(stickers = state.stickers + Stickers.unlockedFor(state.completed, state.streak))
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

    override fun setVoiceId(voiceId: String): ProgressSnapshot {
        state = state.copy(voiceId = ChessieVoice.fromId(voiceId).id)
        return state
    }

    override fun setReducedMotion(enabled: Boolean): ProgressSnapshot {
        state = state.copy(reducedMotion = enabled)
        return state
    }

    override fun setHighContrast(enabled: Boolean): ProgressSnapshot {
        state = state.copy(highContrast = enabled)
        return state
    }

    override fun recordDailySolve(date: String): ProgressSnapshot {
        if (state.lastDaily == date) return state
        val yesterday = runCatching { java.time.LocalDate.parse(date).minusDays(1).toString() }.getOrNull()
        val streak = if (state.lastDaily != null && state.lastDaily == yesterday) state.streak + 1 else 1
        state = state.copy(
            streak = streak,
            lastDaily = date,
            dailyDates = (state.dailyDates + date).toList().sorted().takeLast(30).toSet(),
        )
        state = state.copy(stickers = state.stickers + Stickers.unlockedFor(state.completed, state.streak))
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
            voiceId = state.voiceId,
            reducedMotion = state.reducedMotion,
            highContrast = state.highContrast,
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

    override fun recordSolve(
        puzzleId: String,
        stars: Int,
        lastMove: String?,
        finalFen: String?,
    ): ProgressSnapshot {
        val current = snapshot()
        val existing = current.completed[puzzleId] ?: 0
        val best = maxOf(existing, stars.coerceIn(1, 3))
        val completed = current.completed + (puzzleId to best)
        val lastMoves = if (lastMove != null) current.lastMoves + (puzzleId to lastMove) else current.lastMoves
        val lastFens = if (finalFen != null) current.lastFens + (puzzleId to finalFen) else current.lastFens
        var next = current.copy(
            completed = completed,
            stars = completed.values.sum(),
            lastMoves = lastMoves,
            lastFens = lastFens,
        )
        next = next.copy(stickers = next.stickers + Stickers.unlockedFor(next.completed, next.streak))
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

    override fun setVoiceId(voiceId: String): ProgressSnapshot {
        val next = snapshot().copy(voiceId = ChessieVoice.fromId(voiceId).id)
        save(next)
        return next
    }

    override fun setReducedMotion(enabled: Boolean): ProgressSnapshot {
        val next = snapshot().copy(reducedMotion = enabled)
        save(next)
        return next
    }

    override fun setHighContrast(enabled: Boolean): ProgressSnapshot {
        val next = snapshot().copy(highContrast = enabled)
        save(next)
        return next
    }

    override fun recordDailySolve(date: String): ProgressSnapshot {
        val current = snapshot()
        if (current.lastDaily == date) return current
        val yesterday = runCatching { java.time.LocalDate.parse(date).minusDays(1).toString() }.getOrNull()
        val streak = if (current.lastDaily != null && current.lastDaily == yesterday) current.streak + 1 else 1
        var next = current.copy(
            streak = streak,
            lastDaily = date,
            dailyDates = (current.dailyDates + date).toList().sorted().takeLast(30).toSet(),
        )
        next = next.copy(stickers = next.stickers + Stickers.unlockedFor(next.completed, next.streak))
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
            voiceId = current.voiceId,
            reducedMotion = current.reducedMotion,
            highContrast = current.highContrast,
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
        val lastMoves = org.json.JSONObject()
        for ((id, move) in snapshot.lastMoves) lastMoves.put(id, move)
        val lastFens = org.json.JSONObject()
        for ((id, fen) in snapshot.lastFens) lastFens.put(id, fen)
        return org.json.JSONObject()
            .put("completed", completed)
            .put("stars", snapshot.stars)
            .put("stickers", org.json.JSONArray(snapshot.stickers.toList()))
            .put("settings", org.json.JSONObject().put("sound", snapshot.sound).put("voice", snapshot.voice).put("voiceId", snapshot.voiceId))
            .put("lastPack", snapshot.lastPackId ?: "")
            .put("reducedMotion", snapshot.reducedMotion)
            .put("highContrast", snapshot.highContrast)
            .put("introSeen", org.json.JSONArray(snapshot.introSeen.toList()))
            .put("streak", snapshot.streak)
            .put("lastDaily", snapshot.lastDaily ?: "")
            .put("dailyDates", org.json.JSONArray(snapshot.dailyDates.toList()))
            .put("lastMoves", lastMoves)
            .put("lastFens", lastFens)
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
        val voiceId = ChessieVoice.fromId(settings?.optString("voiceId")).id
        val reducedMotion = root.optBoolean("reducedMotion", false)
        val highContrast = root.optBoolean("highContrast", false)
        val streak = root.optInt("streak", 0)
        val lastDaily = root.optString("lastDaily").takeIf { it.isNotBlank() }
        val dailyDates = LinkedHashSet<String>()
        root.optJSONArray("dailyDates")?.let { array ->
            for (i in 0 until array.length()) array.optString(i).takeIf { it.isNotBlank() }?.let { dailyDates.add(it) }
        }
        val stickers = LinkedHashSet<String>()
        root.optJSONArray("stickers")?.let { array ->
            for (i in 0 until array.length()) array.optString(i).takeIf { it.isNotBlank() }?.let { stickers.add(it) }
        }
        val lastMoves = LinkedHashMap<String, String>()
        root.optJSONObject("lastMoves")?.let { objectJson ->
            val keys = objectJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = objectJson.optString(key)
                if (value.isNotBlank()) lastMoves[key] = value
            }
        }
        val lastFens = LinkedHashMap<String, String>()
        root.optJSONObject("lastFens")?.let { objectJson ->
            val keys = objectJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = objectJson.optString(key)
                if (value.isNotBlank()) lastFens[key] = value
            }
        }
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
            voiceId = voiceId,
            reducedMotion = reducedMotion,
            highContrast = highContrast,
            lastPackId = lastPack,
            introSeen = introSeen,
            streak = streak,
            lastDaily = lastDaily,
            dailyDates = dailyDates,
            stickers = stickers,
            lastMoves = lastMoves,
            lastFens = lastFens,
        )
    }.getOrDefault(ProgressSnapshot())

    private companion object {
        const val KEY_PROGRESS = "progress_v1"
    }
}
