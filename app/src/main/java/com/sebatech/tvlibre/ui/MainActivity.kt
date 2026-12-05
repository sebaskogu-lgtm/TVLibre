package com.sebatech.tvlibre.ui

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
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
 * Si es un celular/tablet, muestra una lista con scroll vertical y un menú
 * para filtrar por país, pensada para tocar con el dedo.
 */
class MainActivity : FragmentActivity() {

    companion object {
        private const val OTHER_CATEGORY = "Otros"
        private const val FILTER_ALL = "Todos"
    }

    private lateinit var loadingSpinner: ProgressBar
    private val repository = ChannelRepository()

    private var allSections: List<PhoneSection> = emptyList()
    private var selectedCountry: String = FILTER_ALL
    private lateinit var sectionsAdapterRecycler: RecyclerView
    private lateinit var countryFilterContainer: LinearLayout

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
        sectionsAdapterRecycler = findViewById(R.id.sections_recycler)
        sectionsAdapterRecycler.layoutManager = LinearLayoutManager(this)
        countryFilterContainer = findViewById(R.id.country_filter_container)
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
                        sections.add(PhoneSection(row.countryName, "${row.countryName} · $icon $category", channels))
                    }
                }
                allSections = sections

                buildCountryFilter(rows.map { it.countryName })
                renderSections()
            }.onFailure {
                Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildCountryFilter(countryNames: List<String>) {
        countryFilterContainer.removeAllViews()
        val options = listOf(FILTER_ALL) + countryNames

        options.forEach { optionName ->
            val chip = LayoutInflater.from(this)
                .inflate(R.layout.item_country_filter, countryFilterContainer, false) as TextView
            chip.text = optionName
            chip.isSelected = optionName == selectedCountry
            chip.setOnClickListener {
                selectedCountry = optionName
                refreshFilterSelection()
                renderSections()
            }
            countryFilterContainer.addView(chip)
        }
    }

    private fun refreshFilterSelection() {
        for (i in 0 until countryFilterContainer.childCount) {
            val chip = countryFilterContainer.getChildAt(i) as TextView
            chip.isSelected = chip.text.toString() == selectedCountry
        }
    }

    private fun renderSections() {
        val filtered = if (selectedCountry == FILTER_ALL) {
            allSections
        } else {
            allSections.filter { it.countryName == selectedCountry }
        }
        sectionsAdapterRecycler.adapter = PhoneSectionAdapter(filtered) { channels, index ->
            openPlayback(channels, index)
        }
    }

    private fun openPlayback(channels: List<Channel>, index: Int) {
        val intent = Intent(this, PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_CHANNEL_LIST, ArrayList(channels))
            putExtra(PlaybackActivity.EXTRA_CHANNEL_INDEX, index)
        }
        startActivity(intent)
    }
}
