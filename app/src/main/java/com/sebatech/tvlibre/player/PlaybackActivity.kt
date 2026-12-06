package com.sebatech.tvlibre.player

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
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
import com.sebatech.tvlibre.data.FailedChannelStore
import com.sebatech.tvlibre.ui.PlaceholderArt
import com.squareup.picasso.Callback
import com.squareup.picasso.Picasso

/**
 * Reproduce el stream de un canal de TV abierta / IPTV legal con ExoPlayer.
 *
 * Soporta "zapping" (canal anterior / siguiente) y, cuando un canal no
 * responde, muestra la pantalla "Temporalmente sin señal" con reintento
 * automático: si la señal vuelve, arranca sola.
 */
@OptIn(UnstableApi::class)
class PlaybackActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CHANNEL_LIST = "extra_channel_list"
        const val EXTRA_CHANNEL_INDEX = "extra_channel_index"
        private const val RETRY_MS = 20_000L
        private const val BUFFER_TIMEOUT_MS = 15_000L
    }

    private var player: ExoPlayer? = null
    private lateinit var channels: List<Channel>
    private var currentIndex: Int = 0

    private lateinit var nameLabel: TextView
    private lateinit var offlineOverlay: View
    private lateinit var offlineLogo: ImageView
    private lateinit var offlineChannelName: TextView
    private lateinit var btnPrev: Button
    private lateinit var btnNext: Button

    private val handler = Handler(Looper.getMainLooper())
    private var offline = false

    private val autoRetry = Runnable { retryCurrentChannel() }
    private val bufferTimeout = Runnable {
        if (!offline) showOffline()
    }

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
        offlineOverlay = findViewById(R.id.offline_overlay)
        offlineLogo = findViewById(R.id.offline_logo)
        offlineChannelName = findViewById(R.id.offline_channel_name)
        btnPrev = findViewById(R.id.btn_prev_channel)
        btnNext = findViewById(R.id.btn_next_channel)

        val playerView = findViewById<PlayerView>(R.id.player_view)
        val exoPlayer = ExoPlayer.Builder(this).build()
        player = exoPlayer
        playerView.player = exoPlayer

        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                showOffline()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        handler.removeCallbacks(bufferTimeout)
                        handler.postDelayed(bufferTimeout, BUFFER_TIMEOUT_MS)
                    }
                    Player.STATE_READY -> {
                        handler.removeCallbacks(bufferTimeout)
                        onChannelPlaying()
                    }
                    else -> handler.removeCallbacks(bufferTimeout)
                }
            }
        })

        btnPrev.setOnClickListener { previousChannel() }
        btnNext.setOnClickListener { nextChannel() }
        findViewById<Button>(R.id.btn_retry).setOnClickListener { retryCurrentChannel() }
        findViewById<Button>(R.id.btn_offline_next).setOnClickListener {
            hideOffline()
            nextChannel()
        }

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

    private fun onChannelPlaying() {
        if (offline) hideOffline()
        FailedChannelStore.markOk(channels[currentIndex].streamUrl)
    }

    private fun showOffline() {
        if (offline) {
            scheduleRetry()
            return
        }
        offline = true
        val channel = channels[currentIndex]
        FailedChannelStore.markFailed(channel.streamUrl)

        offlineChannelName.text = channel.name
        if (!channel.logoUrl.isNullOrBlank()) {
            Picasso.get()
                .load(channel.logoUrl)
                .into(offlineLogo, object : Callback {
                    override fun onSuccess() {}
                    override fun onError(e: Exception?) {
                        offlineLogo.setImageDrawable(
                            PlaceholderArt.drawable(channel.name, 360, 200)
                        )
                    }
                })
        } else {
            offlineLogo.setImageDrawable(PlaceholderArt.drawable(channel.name, 360, 200))
        }

        offlineOverlay.visibility = View.VISIBLE
        btnPrev.visibility = View.GONE
        btnNext.visibility = View.GONE
        scheduleRetry()
    }

    private fun hideOffline() {
        offline = false
        handler.removeCallbacks(autoRetry)
        offlineOverlay.visibility = View.GONE
        btnPrev.visibility = View.VISIBLE
        btnNext.visibility = View.VISIBLE
    }

    private fun scheduleRetry() {
        handler.removeCallbacks(autoRetry)
        handler.postDelayed(autoRetry, RETRY_MS)
    }

    private fun retryCurrentChannel() {
        if (!offline) return
        val exoPlayer = player ?: return
        exoPlayer.setMediaItem(MediaItem.fromUri(channels[currentIndex].streamUrl))
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
        scheduleRetry()
    }

    private fun nextChannel() {
        if (offline) hideOffline()
        playChannelAt((currentIndex + 1) % channels.size)
    }

    private fun previousChannel() {
        if (offline) hideOffline()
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

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
    }
}
