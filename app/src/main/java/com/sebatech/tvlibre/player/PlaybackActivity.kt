package com.sebatech.tvlibre.player

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.sebatech.tvlibre.R

/**
 * Reproduce el stream de un canal de TV abierta / IPTV legal con ExoPlayer,
 * usando los controles estándar (compatibles con el mando a distancia de Android TV).
 */
@OptIn(UnstableApi::class)
class PlaybackActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_STREAM_URL = "extra_stream_url"
        const val EXTRA_CHANNEL_NAME = "extra_channel_name"
    }

    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(R.layout.activity_playback)

        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL)
        val channelName = intent.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty()

        findViewById<TextView>(R.id.channel_name_label).text = channelName

        if (streamUrl.isNullOrBlank()) {
            Toast.makeText(this, getString(R.string.error_playback), Toast.LENGTH_LONG).show()
            finish()
            return
        }

        initPlayer(streamUrl)
    }

    private fun initPlayer(streamUrl: String) {
        val playerView = findViewById<PlayerView>(R.id.player_view)

        val exoPlayer = ExoPlayer.Builder(this).build()
        player = exoPlayer
        playerView.player = exoPlayer

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(
                    this@PlaybackActivity,
                    getString(R.string.error_playback),
                    Toast.LENGTH_LONG
                ).show()
            }
        })

        val mediaItem = MediaItem.fromUri(streamUrl)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}
