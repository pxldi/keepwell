package app.keepwell.core

/**
 * One themed update, as its What's new card shows it. [code] is the app's versionCode that brings
 * it, [version] its name ("0.11"). The card has a [title], the update's theme, and a few short
 * [lines] that point at what is new without naming every part of it.
 */
data class Release(val code: Int, val version: String, val title: String, val lines: List<String>)

/**
 * The What's new card: on the first open after an update, an owner with an older save reads one
 * card about it, once. A new install and a replayed tour start with the current version marked
 * seen ([GameState.newsSeen]), so only an update shows it.
 */
object WhatsNew {
    /** Every themed update with a card, oldest first. A release without one adds nothing here. */
    val RELEASES: List<Release> = listOf(
        Release(
            14, "0.11", "The forest comes in",
            listOf(
                "On each kept day something wild grows into the village: berries, a fallen log, mushrooms, now and then more.",
                "Tap one to clear it. What it gives goes straight to your store.",
                "Hares and robins have moved in. They are shy.",
            ),
        ),
        Release(
            15, "0.12", "A new village",
            listOf(
                "Your habits are on the home screen now. Hold one to keep it.",
                "A day with every habit kept brings a gift. Some gifts bring an animal that stays.",
                "The village, the maps and every screen are drawn new. Everything you built is still there.",
            ),
        ),
    )

    /**
     * The card to show to an owner on [code], or null. After several updates at once only the newest
     * card shows. A release newer than the app is never shown.
     */
    fun due(s: GameState, code: Int, releases: List<Release> = RELEASES): Release? =
        releases.lastOrNull { it.code in (s.newsSeen + 1)..code }

    /** Every card up to [code] counts as read. */
    fun seen(s: GameState, code: Int): GameState = if (s.newsSeen >= code) s else s.copy(newsSeen = code)
}
