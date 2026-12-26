package com.thumbmiles.app.overlay

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import com.thumbmiles.app.R
import java.io.IOException

/** Held while they sound, because a player nobody holds can be cleaned up mid-note. */
private val playing = mutableSetOf<MediaPlayer>()

/**
 * One soft piano note at the media volume, so it's about as loud as the reels. Silent when the phone is
 * on silent or vibrate. It rings out by itself, even if the pop-up is answered first.
 */
fun playPianoNote(context: Context) {
    val audio = context.getSystemService(AudioManager::class.java)
    if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
    val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    fun finish(player: MediaPlayer) {
        player.release()
        playing -= player
    }
    val player = MediaPlayer().also { playing += it }
    player.setOnCompletionListener(::finish)
    player.setOnErrorListener { failed, _, _ ->
        finish(failed)
        true
    }
    // Loaded in the background, so the pop-up never waits for it.
    player.setOnPreparedListener { it.start() }
    try {
        player.setAudioAttributes(attributes)
        context.resources.openRawResourceFd(R.raw.piano_note).use(player::setDataSource)
        player.prepareAsync()
    } catch (_: IOException) {
        finish(player) // The pop-up works without it.
    }
}
