package com.sebatech.tvlibre.player

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Button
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
import com.sebatech.tvlibre.data.Channel

/**
 * Reproduce el stream de un canal de TV abierta / IPTV legal con ExoPlayer.
 *
 * Soporta "zapping": recibe la lista completa de canales de la fila/sección
 * desde la que se abrió, y permite pasar al anterior/siguiente con los
 * botones en pantalla o con las teclas de canal del control remoto.
 */
@OptIn(UnstableApi::class)
class PlaybackActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CHANNEL_LIST = "extra_channel_list"
        const val EXTRA_CHANNEL_INDEX = "extra_channel_index"
    }

    private var player: ExoPlayer? = null
    private lateinit var channels: List<Channel>
    private var currentIndex: Int = 0

    private lateinit var nameLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(R.layout.activity_playback)

        @Suppress("UNCHECKED_CAST")
        val list = intent.getSerializableExtra(EXTRA_CHANNEL_LIST) as? ArrayList<Channel>

        if (list.isNullOrEmpty()) {
            Toast.makeText(this, getString(R.string.error_playback), Toast.LENGTH_LONG).show()
            finish()
            return
        }
        channels = list
        currentIndex = intent.getIntExtra(EXTRA_CHANNEL_INDEX, 0).coerceIn(0, channels.size - 1)

        nameLabel = findViewById(R.id.channel_name_label)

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

        findViewById<Button>(R.id.btn_prev_channel).setOnClickListener { previousChannel() }
        findViewById<Button>(R.id.btn_next_channel).setOnClickListener { nextChannel() }

        playChannelAt(currentIndex)
    }

    private fun playChannelAt(index: Int) {
        currentIndex = index
        val channel = channels[currentIndex]
        nameLabel.text = channel.name

        val exoPlayer = player ?: return
        exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
    }

    private fun nextChannel() {
        playChannelAt((currentIndex + 1) % channels.size)
    }

    private fun previousChannel() {
        playChannelAt((currentIndex - 1 + channels.size) % channels.size)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_CHANNEL_UP -> {
                nextChannel(); true
            }
            KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                previousChannel(); true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}
