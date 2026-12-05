package app.keepwell.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalTime

/** Days are stored as ISO dates ("2026-12-04"), readable in the file and stable across zones. */
object DaySerializer : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("Day", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

/** Times of day are stored as "08:30". */
object TimeSerializer : KSerializer<LocalTime> {
    override val descriptor = PrimitiveSerialDescriptor("Time", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalTime) = encoder.encodeString("%02d:%02d".format(value.hour, value.minute))
    override fun deserialize(decoder: Decoder): LocalTime = LocalTime.parse(decoder.decodeString())
}

/**
 * The whole game as one versioned JSON document. A later version that changes a field's meaning
 * bumps [CURRENT] and migrates in [decode]; fields that are only added need no migration because
 * missing keys take their defaults.
 */
object Save {
    const val CURRENT = 5

    /** The first version in which army camps hold the army; older files get camps for their houses. */
    const val CAMPS = 5

    /** How far an older file's tiles move to stay centred: villages were 16 tiles across in version 1 and 24 in versions 2 and 3. */
    private fun shift(version: Int) = (Village.SIZE - if (version < 2) 16 else 24) / 2

    /**
     * Version 3 dropped the Wonder. A Wonder or a Wonder site in an older file is taken away and its
     * whole cost paid back, relics included, so nothing the owner spent is lost.
     */
    val WONDER_REFUND = Stock(food = 400, timber = 400, stone = 500, lore = 400, iron = 100, relics = 2, work = 120)

    @Serializable
    private data class File(val version: Int, val state: GameState)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(state: GameState): String = json.encodeToString(File.serializer(), File(CURRENT, state))

    /**
     * Throws on a file from a newer app version rather than silently dropping what it cannot read.
     * Older files are migrated as JSON first, because a kind that no longer exists cannot be decoded.
     */
    fun decode(text: String): GameState {
        val root = json.parseToJsonElement(text).jsonObject
        val version = root.getValue("version").jsonPrimitive.int
        require(version <= CURRENT) { "Save file version $version is newer than this app ($CURRENT)" }
        var state = root["state"]?.jsonObject ?: JsonObject(emptyMap())
        var wonders = 0
        if (version < 3) {
            for (key in listOf("buildings", "sites")) {
                val list = state[key]?.jsonArray ?: continue
                val kept = list.filter { it.jsonObject["kind"]?.jsonPrimitive?.content != "Wonder" }
                wonders += list.size - kept.size
                state = JsonObject(state + (key to JsonArray(kept)))
            }
        }
        var s = json.decodeFromJsonElement(GameState.serializer(), state)
        if (version < 4) {
            val d = shift(version)
            s = s.copy(
                buildings = s.buildings.map { it.copy(x = it.x + d, z = it.z + d) },
                sites = s.sites.map { it.copy(x = it.x + d, z = it.z + d) },
                walls = s.walls.map { it.copy(x = it.x + d, z = it.z + d) },
            )
        }
        repeat(wonders) { s = s.copy(store = s.store + WONDER_REFUND) }
        if (version < CAMPS) s = Camps.grant(s)
        return s
    }
}
