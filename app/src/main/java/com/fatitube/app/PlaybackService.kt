package com.fatitube.app

import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/** Pemutar berjalan di service agar audio tetap terdengar di latar belakang. */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true) // hormati fokus audio
            .setHandleAudioBecomingNoisy(true) // jeda saat headset dicabut
            .build()
        session = MediaSession.Builder(this, player).setCallback(object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                Downloads.load(applicationContext)
                // Hanya berkas unduhan sendiri yang boleh diputar.
                val resolved = mediaItems.mapNotNull { requested ->
                    Downloads.find(requested.mediaId)?.let {
                        requested.buildUpon()
                            .setUri(Uri.fromFile(Downloads.file(applicationContext, it))).build()
                    }
                }.toMutableList()
                return Futures.immediateFuture(resolved)
            }
        }).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
