package app.keepwell.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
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
    const val CURRENT = 2

    /** Version 1 villages were 16 tiles across; version 2 centres them on the bigger plot. */
    private const val V1_SHIFT = (Village.SIZE - 16) / 2

    @Serializable
    private data class File(val version: Int, val state: GameState)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(state: GameState): String = json.encodeToString(File.serializer(), File(CURRENT, state))

    /** Throws on a file from a newer app version rather than silently dropping what it cannot read. */
    fun decode(text: String): GameState {
        val file = json.decodeFromString(File.serializer(), text)
        require(file.version <= CURRENT) { "Save file version ${file.version} is newer than this app ($CURRENT)" }
        if (file.version >= 2) return file.state
        val s = file.state
        return s.copy(
            buildings = s.buildings.map { it.copy(x = it.x + V1_SHIFT, z = it.z + V1_SHIFT) },
            sites = s.sites.map { it.copy(x = it.x + V1_SHIFT, z = it.z + V1_SHIFT) },
        )
    }
}
