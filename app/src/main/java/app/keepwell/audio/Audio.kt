package app.keepwell.audio

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/** The owner's sound settings. Each level is a step from 0 to [STEPS]; [muted] silences everything. */
data class AudioSettings(val music: Int = 7, val effects: Int = 8, val ambience: Int = 6, val muted: Boolean = false) {
    fun music() = level(music)
    fun effects() = level(effects)
    fun ambience() = level(ambience)

    // Squared, so the steps sound even: half way is about 12 dB down.
    private fun level(step: Int) = if (muted) 0f else (step.coerceIn(0, STEPS) / STEPS.toFloat()).let { it * it }

    companion object {
        const val STEPS = 10
    }
}

/**
 * All of the game's sound, on Android's own players: a SoundPool for effects and MediaPlayers for
 * the music and the ambience beds. Everything is a no-op until [init], so screenshot tests and a
 * build without the music run silently. Sound stops while the app is in the background ([pause]).
 */
object Audio {
    private const val TAG = "KeepwellAudio"
    private const val FADE_MS = 900f
    private const val STEP_MS = 40L

    var settings by mutableStateOf(AudioSettings())
        private set

    private var ctx: Context? = null
    private var prefs: SharedPreferences? = null
    private var pool: SoundPool? = null
    private val loaded = HashMap<Sfx, Int>()
    private val ready = HashSet<Int>()
    private val lastStart = HashMap<Sfx, Long>()
    private val voices = Polyphony()
    private val random = Random.Default
    /** Each effect's length in ms, read once in the background; [Polyphony] needs it to know when a voice is free. */
    private val lengths = ConcurrentHashMap<Sfx, Long>()
    private val handler = Handler(Looper.getMainLooper())
    private var available: Set<String> = emptySet()
    private var focus: AudioFocusRequest? = null

    /** True while the activity is started; nothing plays outside it. */
    private var foreground = false

    private var mood: Mood? = null
    private var music: Fader? = null
    private val fading = ArrayList<Fader>()
    private var duckUntil = 0L
    private var duck = 1f
    private var beds: Set<Ambience> = emptySet()
    private val bedPlayers = HashMap<Ambience, Fader>()

    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

    /** A player fading towards [target] at the mixer's pace. */
    private class Fader(val player: MediaPlayer, val track: String, var target: Float, var vol: Float = 0f, var prepared: Boolean = false, var dying: Boolean = false)

    fun init(context: Context) {
        if (ctx != null) return
        val app = context.applicationContext
        ctx = app
        prefs = app.getSharedPreferences("audio", Context.MODE_PRIVATE).also { p ->
            settings = AudioSettings(p.getInt("music", 7), p.getInt("effects", 8), p.getInt("ambience", 6), p.getBoolean("muted", false))
        }
        available = runCatching { app.assets.list("music").orEmpty().map { it.removeSuffix(".ogg") }.toSet() }.getOrDefault(emptySet())
        Log.i(TAG, "music tracks in this build: ${available.size}")
        // A busy battle stacks launches, flights and impacts; Sfx.voices keeps each sound's share of these.
        val sp = SoundPool.Builder().setMaxStreams(24)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        sp.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id else Log.w(TAG, "effect $id failed to load: $status") }
        for (s in Sfx.entries) runCatching { app.assets.openFd(s.path).use { loaded[s] = sp.load(it, 1) } }
            .onFailure { Log.w(TAG, "no effect ${s.path}") }
        pool = sp
        Thread {
            for (s in Sfx.entries) runCatching {
                app.assets.openFd(s.path).use { fd ->
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                        r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { lengths[s] = it }
                    } finally {
                        r.release()
                    }
                }
            }
        }.start()
    }

    fun update(next: AudioSettings) {
        settings = next
        prefs?.edit()?.putInt("music", next.music)?.putInt("effects", next.effects)?.putInt("ambience", next.ambience)?.putBoolean("muted", next.muted)?.apply()
        retarget()
    }

    /**
     * Plays an effect at [rate] (pitch and speed, 0.5 to 2), leaning to [pan] (-1 left to 1 right),
     * unless the phone is on silent or vibrate, the app is in the background, it just played, or
     * all of its [Sfx.voices] are taken by louder ones. A sound that [Sfx.varies] shifts its pitch
     * and volume a little each time.
     */
    fun play(s: Sfx, volume: Float = 1f, rate: Float = 1f, pan: Float = 0f) {
        val sp = pool ?: return
        if (!foreground) return
        val (vr, vv) = vary(s, random)
        val v = settings.effects() * s.volume * volume * vv
        if (v <= 0f || silent()) return
        val now = SystemClock.uptimeMillis()
        if (now - (lastStart[s] ?: 0L) < s.gapMs) return
        val id = loaded[s] ?: return
        if (id !in ready) return
        when (val taken = voices.admit(s, v, now)) {
            Polyphony.SKIP -> return
            Polyphony.PLAY -> {}
            else -> sp.stop(taken)
        }
        lastStart[s] = now
        val r = (rate * vr).coerceIn(0.5f, 2f)
        val at = Heard(1f, pan)
        val stream = sp.play(id, at.left(v), at.right(v), if (s.stinger) 2 else 1, 0, r)
        if (stream != 0) voices.started(s, stream, v, now, ((lengths[s] ?: DEFAULT_LENGTH_MS) / r).toLong())
        if (s.stinger) duckFor(STINGER_MS)
        Log.d(TAG, "sfx ${s.file}")
    }

    fun play(v: Voice) = play(v.sfx, v.volume, v.rate)

    /** Plays [v] on the battlefield, as heard from where the camera is ([Ear]). */
    fun play(v: Voice, heard: Heard) = play(v.sfx, v.volume * heard.gain * db(BATTLE_DB), v.rate, heard.pan)

    /** Plays [s] after [delayMs], for an effect that follows another. */
    fun playLater(s: Sfx, delayMs: Long, volume: Float = 1f, rate: Float = 1f) {
        if (pool == null) return
        handler.postDelayed({ play(s, volume, rate) }, delayMs)
    }

    fun playLater(v: Voice, delayMs: Long) = playLater(v.sfx, delayMs, v.volume, v.rate)

    /** The music for what is on screen. The same mood again keeps the track that plays. */
    fun mood(next: Mood?) {
        if (ctx == null || next == mood) return
        mood = next
        music?.let { it.dying = true; it.target = 0f; fading += it }
        music = null
        // A new mood starts its music at once; a rest belongs to the mood it was in.
        handler.removeCallbacks(rested)
        restUntil = 0L
        if (next != null && foreground) startMusic(next)
        tick()
    }

    /** The ambience beds that should play; the others fade out. */
    fun ambience(next: Set<Ambience>) {
        if (ctx == null || next == beds) return
        beds = next
        if (foreground) syncBeds()
        tick()
    }

    /** The activity started: music and beds come back. */
    fun resume() {
        if (ctx == null || foreground) return
        foreground = true
        pool?.autoResume()
        // Effects mix with other apps' sound; only music asks them to stop, so a muted game never cuts off a podcast.
        if (settings.music() > 0f) requestFocus()
        mood?.let { m ->
            when {
                music != null -> music?.player?.takeIf { music?.prepared == true }?.start()
                SystemClock.uptimeMillis() < restUntil -> { handler.removeCallbacks(rested); handler.postAtTime(rested, restUntil) }
                else -> startMusic(m)
            }
        }
        for (f in bedPlayers.values) if (f.prepared) f.player.start()
        syncBeds()
        tick()
    }

    /** The activity stopped: everything goes quiet at once and stays paused until [resume]. */
    fun pause() {
        if (ctx == null || !foreground) return
        foreground = false
        pool?.autoPause()
        music?.let { if (it.prepared && it.player.isPlaying) it.player.pause() }
        for (f in fading) release(f)
        fading.clear()
        for (f in bedPlayers.values) if (f.prepared && f.player.isPlaying) f.player.pause()
        focus?.let { r -> ctx?.getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(r) }
    }

    private fun silent(): Boolean =
        ctx?.getSystemService(AudioManager::class.java)?.ringerMode?.let { it != AudioManager.RINGER_MODE_NORMAL } ?: false

    private fun requestFocus() {
        val am = ctx?.getSystemService(AudioManager::class.java) ?: return
        val r = focus ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener({ change ->
                // Another app took the speaker for good, such as a podcast: the game falls quiet until it is started again.
                if (change == AudioManager.AUDIOFOCUS_LOSS) pause()
            }, handler)
            .build().also { focus = it }
        am.requestAudioFocus(r)
    }

    private var turn = 0

    /** While the music rests between tracks: the uptime at which the next one starts. */
    private var restUntil = 0L

    private val rested = Runnable {
        val m = mood
        if (m != null && foreground && music == null) { restUntil = 0L; startMusic(m); tick() }
    }

    private fun startMusic(m: Mood) {
        val track = Music.pick(m, available, turn) ?: return
        // A pool rotates: each start of the mood takes the next track, and a track in a pool plays
        // once and hands over to the next. A mood that rests plays each track once and then falls
        // quiet for a while, so the beds carry the village between tracks.
        val rotates = (Music.pools[m]?.size ?: 0) > 1
        val rest = Music.restMs(m, turn)
        turn++
        val f = open(Music.path(track), track, looping = !rotates && rest == 0L) ?: return
        f.target = Music.volume(track, m, settings.music()) * duck
        if (rotates || rest > 0L) f.player.setOnCompletionListener {
            if (music === f && mood == m) {
                release(f)
                music = null
                if (rest > 0L) {
                    restUntil = SystemClock.uptimeMillis() + rest
                    handler.postAtTime(rested, restUntil)
                } else startMusic(m)
                tick()
            }
        }
        music = f
        Log.i(TAG, "music $track for $m")
    }

    private fun syncBeds() {
        for (a in Ambience.entries) {
            val on = a in beds
            val f = bedPlayers[a]
            if (on && f == null) open(a.path, a.file, looping = true)?.let { it.target = a.volume * settings.ambience(); bedPlayers[a] = it }
            if (!on && f != null) { bedPlayers.remove(a); f.dying = true; f.target = 0f; fading += f }
        }
    }

    private fun open(path: String, name: String, looping: Boolean): Fader? {
        val c = ctx ?: return null
        return runCatching {
            val p = MediaPlayer()
            c.assets.openFd(path).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setAudioAttributes(attributes)
            p.isLooping = looping
            p.setVolume(0f, 0f)
            val f = Fader(p, name, 0f)
            p.setOnPreparedListener { f.prepared = true; if (foreground && !f.dying) { it.start(); tick() } }
            p.prepareAsync()
            f
        }.onFailure { Log.w(TAG, "cannot play $path: ${it.message}") }.getOrNull()
    }

    private fun release(f: Fader) {
        runCatching { f.player.stop() }
        f.player.release()
    }

    private fun retarget() {
        val now = SystemClock.uptimeMillis()
        if (now >= duckUntil) duck = 1f
        music?.let { f -> mood?.let { m -> f.target = Music.volume(f.track, m, settings.music()) * duck } }
        for ((a, f) in bedPlayers) f.target = a.volume * settings.ambience()
        tick()
    }

    private fun duckFor(ms: Long) {
        duck = DUCK
        duckUntil = SystemClock.uptimeMillis() + ms
        retarget()
        handler.postDelayed({ retarget() }, ms + 10)
    }

    private val stepper = Runnable { step() }

    private fun tick() {
        handler.removeCallbacks(stepper)
        handler.post(stepper)
    }

    /** Moves every player's volume one step towards its target; releases the ones that faded out. */
    private fun step() {
        val delta = STEP_MS / FADE_MS
        var moving = false
        val all = listOfNotNull(music) + bedPlayers.values + fading
        for (f in all) {
            if (!f.prepared) { moving = moving || !f.dying; continue }
            val d = f.target - f.vol
            f.vol = if (kotlin.math.abs(d) <= delta) f.target else f.vol + delta * kotlin.math.sign(d)
            runCatching { f.player.setVolume(f.vol, f.vol) }
            if (f.vol != f.target) moving = true
        }
        fading.removeAll { f -> (f.vol <= 0f || !f.prepared).also { gone -> if (gone) release(f) } }
        if (moving && foreground) handler.postDelayed(stepper, STEP_MS)
    }

    /** How far music drops under a stinger, and for how long. */
    private const val DUCK = 0.3f
    private const val STINGER_MS = 4500L

    /** A voice counts as busy this long until its file's length is known. */
    private const val DEFAULT_LENGTH_MS = 1500L
}
