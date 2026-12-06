package app.keepwell.core

/**
 * The colours of a battle field's grass, earth, tufts and trees, picked to fit the camp being
 * raided. [key] is the palette's name in godot/main.gd GROUND_PALETTES. The village always draws
 * as [Meadow].
 */
enum class Terrain(val key: String) {
    /** The green of the village and the open vale. */
    Meadow("meadow"),
    /** Deep blue-green grass and moss under dark trees, round the wolf den. */
    Forest("forest"),
    /** Dry golden grass and bare earth on the high ground towards the blight. */
    Heath("heath"),
    /** Dark olive grass, mud and murky water on the Drowned Marsh. */
    Marsh("marsh"),
    /** Sick grey-violet grass and ash where the blight has taken the land. */
    Blight("blight"),
}
