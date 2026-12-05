package com.sebatech.tvlibre.ui

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.player.PlaybackActivity
import com.sebatech.tvlibre.ui.phone.PhoneSection
import com.sebatech.tvlibre.ui.phone.PhoneSectionAdapter
import kotlinx.coroutines.launch

/**
 * Punto de entrada único. Si el dispositivo es un Android TV / Google TV,
 * muestra la navegación con filas (Leanback, pensada para control remoto).
 * Si es un celular/tablet, muestra una lista con scroll vertical pensada
 * para tocar con el dedo.
 */
class MainActivity : FragmentActivity() {

    companion object {
        private const val OTHER_CATEGORY = "Otros"
    }

    private lateinit var loadingSpinner: ProgressBar
    private val repository = ChannelRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (isTelevision()) {
            setContentView(R.layout.activity_main_tv)
            loadingSpinner = findViewById(R.id.loading_spinner)
            if (savedInstanceState == null) {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.main_browse_fragment, MainFragment())
                    .commitNow()
            }
        } else {
            setContentView(R.layout.activity_main_phone)
            loadingSpinner = findViewById(R.id.loading_spinner)
            setupPhoneUi()
        }
    }

    private fun isTelevision(): Boolean {
        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }

    /** Usado por MainFragment (la UI de TV) para mostrar/ocultar el spinner. */
    fun setLoading(isLoading: Boolean) {
        loadingSpinner.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private fun setupPhoneUi() {
        val recycler = findViewById<RecyclerView>(R.id.sections_recycler)
        recycler.layoutManager = LinearLayoutManager(this)
        setLoading(true)

        lifecycleScope.launch {
            val result = runCatching { repository.loadAllCountries() }
            setLoading(false)

            result.onSuccess { rows ->
                if (rows.isEmpty()) {
                    Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
                    return@onSuccess
                }

                val sections = mutableListOf<PhoneSection>()
                rows.forEach { row ->
                    val byCategory = row.channels
                        .groupBy { it.group?.trim().takeUnless { g -> g.isNullOrBlank() } ?: OTHER_CATEGORY }
                        .toSortedMap(compareBy({ it == OTHER_CATEGORY }, { it }))

                    byCategory.forEach { (category, channels) ->
                        val icon = CategoryIcons.iconFor(category)
                        sections.add(PhoneSection("${row.countryName} · $icon $category", channels))
                    }
                }

                recycler.adapter = PhoneSectionAdapter(sections) { channel -> openPlayback(channel) }
            }.onFailure {
                Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPlayback(channel: Channel) {
        val intent = Intent(this, PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_STREAM_URL, channel.streamUrl)
            putExtra(PlaybackActivity.EXTRA_CHANNEL_NAME, channel.name)
        }
        startActivity(intent)
    }
}
