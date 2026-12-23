package app.keepwell.core

import kotlinx.serialization.Serializable

/**
 * The picture a habit wears on the home board. [words] are the beginnings of words in a habit's name
 * that suggest it, in English and German, since the owner writes names in their own language. The
 * entries are tried in order, so "No phone in bed" is about the phone. The names are part of the
 * save format.
 */
@Serializable
enum class HabitIcon(val label: String, val words: List<String>) {
    Phone("Phone", listOf("phone", "scroll", "doomscroll", "screen", "instagram", "tiktok", "youtube", "reddit", "social", "handy", "bildschirm")),
    Teeth("Teeth", listOf("teeth", "tooth", "floss", "zahn", "zähne")),
    Water("Water", listOf("water", "drink", "hydrat", "wasser", "trink")),
    Mind("Mind", listOf("meditat", "breath", "mindful", "calm", "pray", "atme", "atmen", "beten")),
    Stretch("Stretch", listOf("stretch", "yoga", "mobility", "posture", "dehn", "haltung")),
    Lift("Weights", listOf("gym", "lift", "weights", "workout", "work out", "strength", "push-up", "pushup", "pull-up", "squat", "train", "kraft", "hantel")),
    Run("Run", listOf("run", "running", "jog", "cardio", "sprint", "bike", "cycl", "swim", "sport", "lauf", "joggen", "schwimm", "radfahr")),
    Walk("Walk", listOf("walk", "steps", "hike", "outside", "spazier", "schritte", "wander")),
    Write("Write", listOf("write", "writing", "journal", "diary", "blog", "schreib", "tagebuch")),
    Read("Read", listOf("read", "book", "pages", "lesen", "buch", "seiten")),
    Code("Computer", listOf("code", "coding", "program", "deep work", "project", "programmier", "projekt")),
    Study("Study", listOf("study", "learn", "language", "duolingo", "vocab", "homework", "anki", "math", "lern", "sprache", "vokabel", "uni")),
    Music("Music", listOf("music", "guitar", "piano", "sing", "practice", "practise", "gitarre", "klavier", "musik")),
    Clean("Clean", listOf("clean", "tidy", "dishes", "laundry", "vacuum", "make the bed", "make my bed", "aufräum", "putz", "wäsche", "spül", "staubsaug")),
    Sleep("Sleep", listOf("sleep", "bed", "bedtime", "lights out", "nap", "schlaf", "bett")),
    Wake("Wake up", listOf("wake", "get up", "alarm", "morning", "aufsteh", "aufwach", "morgen")),
    Eat("Eat", listOf("eat", "cook", "fruit", "veg", "breakfast", "lunch", "dinner", "sugar", "protein", "ess", "koch", "obst", "gemüse", "frühstück", "zucker")),
    Save("Money", listOf("save", "money", "budget", "spend", "spar", "geld")),
    Care("Care", listOf("call", "family", "friend", "skin", "shower", "medicine", "vitamin", "pill", "love", "anruf", "familie", "freund", "dusch", "tablette")),
    Grow("Plants", listOf("plant", "garden", "pflanz", "garten")),
    Star("Star", emptyList()),
    ;

    companion object {
        /** The picture of [h]: the one the owner picked, or the one its name or goal suggests. */
        fun of(h: Habit): HabitIcon = h.icon ?: suggest(h.name) ?: when {
            h.quit -> Grow
            h.goal == Goal.Sleep -> Sleep
            h.goal == Goal.Exercise -> Run
            h.goal == Goal.Study -> Study
            else -> Star
        }

        /** What a habit called [name] suggests, or null when no word of it is known. */
        fun suggest(name: String): HabitIcon? {
            val text = " " + name.lowercase().map { if (it.isLetterOrDigit() || it == '-') it else ' ' }.joinToString("")
            return entries.firstOrNull { i -> i.words.any { " $it" in text } }
        }
    }
}
