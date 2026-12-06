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
import com.sebatech.tvlibre.data.CategoryMapper
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.data.CountryRow
import com.sebatech.tvlibre.player.PlaybackActivity
import com.sebatech.tvlibre.ui.phone.PhoneSection
import com.sebatech.tvlibre.ui.phone.PhoneSectionAdapter
import kotlinx.coroutines.launch

/**
 * Punto de entrada único. Si el dispositivo es un Android TV / Google TV,
 * muestra la navegación con filas (Leanback, pensada para control remoto)
 * con barra de categorías arriba. Si es un celular/tablet, lista vertical
 * con filtros combinables de país y categoría.
 */
class MainActivity : FragmentActivity() {

    companion object {
        private const val FILTER_ALL = "__all__"
    }

    private lateinit var loadingSpinner: ProgressBar
    private val repository = ChannelRepository()

    // Estado TV
    private var mainFragment: MainFragment? = null
    private var tvChipsContainer: LinearLayout? = null
    private var tvSelectedMacro: String? = null

    // Estado celular
    private var countryRows: List<CountryRow> = emptyList()
    private var selectedCountry: String = FILTER_ALL
    private var selectedMacro: String? = null
    private var countryNames: List<String> = emptyList()
    private var macroOptions: List<Pair<String, String>> = emptyList()
    private lateinit var sectionsRecycler: RecyclerView
    private lateinit var countryFilterContainer: LinearLayout
    private lateinit var macroFilterContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (isTelevision()) {
            setContentView(R.layout.activity_main_tv)
            loadingSpinner = findViewById(R.id.loading_spinner)
            tvChipsContainer = findViewById(R.id.tv_chips_container)
            if (savedInstanceState == null) {
                val fragment = MainFragment()
                mainFragment = fragment
                supportFragmentManager.beginTransaction()
                    .replace(R.id.main_browse_fragment, fragment)
                    .commitNow()
            } else {
                mainFragment = supportFragmentManager
                    .findFragmentById(R.id.main_browse_fragment) as? MainFragment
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

    // ---------- TV ----------

    /** Lo llama MainFragment cuando terminó de cargar los canales. */
    fun onTvMacrosReady(macros: List<Pair<String, String>>) {
        val container = tvChipsContainer ?: return
        container.removeAllViews()

        val options = mutableListOf<Pair<String, String?>>()
        options.add(getString(R.string.todas) to null)
        macros.forEach { (key, name) -> options.add(name to key) }

        options.forEach { (label, key) ->
            val chip = LayoutInflater.from(this)
                .inflate(R.layout.item_country_filter, container, false) as TextView
            chip.text = label
            chip.isSelected = key == tvSelectedMacro
            chip.setOnClickListener {
                tvSelectedMacro = key
                refreshTvChipSelection(container, options)
                mainFragment?.setMacroFilter(key)
            }
            container.addView(chip)
        }
    }

    private fun refreshTvChipSelection(
        container: LinearLayout,
        options: List<Pair<String, String?>>
    ) {
        for (i in 0 until container.childCount) {
            val chip = container.getChildAt(i) as? TextView ?: continue
            chip.isSelected = options.getOrNull(i)?.second == tvSelectedMacro
        }
    }

    // ---------- Celular ----------

    private fun setupPhoneUi() {
        sectionsRecycler = findViewById(R.id.sections_recycler)
        sectionsRecycler.layoutManager = LinearLayoutManager(this)
        countryFilterContainer = findViewById(R.id.country_filter_container)
        macroFilterContainer = findViewById(R.id.macro_filter_container)

        findViewById<TextView>(R.id.search_button).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        setLoading(true)

        lifecycleScope.launch {
            val result = runCatching { repository.loadAllCountries() }
            setLoading(false)

            result.onSuccess { rows ->
                if (rows.isEmpty()) {
                    Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
                    return@onSuccess
                }
                countryRows = rows
                countryNames = rows.map { it.countryName }

                val macroKeys = mutableSetOf<String>()
                rows.forEach { row ->
                    row.channels.forEach { channel ->
                        CategoryMapper.mapGroup(channel.group).forEach { macroKeys.add(it.macroKey) }
                    }
                }
                macroOptions = CategoryMapper.orderedMacros(macroKeys)

                buildFilterChips()
                renderSections()
            }.onFailure {
                Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildFilterChips() {
        // País
        countryFilterContainer.removeAllViews()
        val countryOptions = listOf(getString(R.string.todos)) + countryNames
        countryOptions.forEach { name ->
            val chip = LayoutInflater.from(this)
                .inflate(R.layout.item_country_filter, countryFilterContainer, false) as TextView
            chip.text = name
            val key = if (name == getString(R.string.todos)) FILTER_ALL else name
            chip.isSelected = key == selectedCountry
            chip.setOnClickListener {
                selectedCountry = key
                refreshChips(countryFilterContainer, countryOptions.size) { i ->
                    (if (i == 0) FILTER_ALL else countryOptions[i]) == selectedCountry
                }
                renderSections()
            }
            countryFilterContainer.addView(chip)
        }

        // Categoría
        macroFilterContainer.removeAllViews()
        val todas = getString(R.string.todas)
        val macroLabels = listOf(todas) + macroOptions.map { it.second }
        macroLabels.forEachIndexed { index, label ->
            val chip = LayoutInflater.from(this)
                .inflate(R.layout.item_country_filter, macroFilterContainer, false) as TextView
            chip.text = label
            val key: String? = if (index == 0) null else macroOptions[index - 1].first
            chip.isSelected = key == selectedMacro
            chip.setOnClickListener {
                selectedMacro = key
                for (i in 0 until macroFilterContainer.childCount) {
                    val c = macroFilterContainer.getChildAt(i) as? TextView ?: continue
                    val k: String? = if (i == 0) null else macroOptions[i - 1].first
                    c.isSelected = k == selectedMacro
                }
                renderSections()
            }
            macroFilterContainer.addView(chip)
        }
    }

    private fun refreshChips(container: LinearLayout, count: Int, isSel: (Int) -> Boolean) {
        for (i in 0 until minOf(count, container.childCount)) {
            (container.getChildAt(i) as? TextView)?.isSelected = isSel(i)
        }
    }

    private fun renderSections() {
        val rows = if (selectedCountry == FILTER_ALL) {
            countryRows
        } else {
            countryRows.filter { it.countryName == selectedCountry }
        }

        val sections = mutableListOf<PhoneSection>()
        rows.forEach { row ->
            if (selectedMacro == null) {
                // Vista general: secciones país + macrocategoría
                val byMacro = linkedMapOf<String, Pair<String, MutableList<Channel>>>()
                row.channels.forEach { channel ->
                    CategoryMapper.mapGroup(channel.group).forEach { mapped ->
                        val entry = byMacro.getOrPut(mapped.macroKey) {
                            mapped.macroName to mutableListOf()
                        }
                        if (entry.second.none { it.streamUrl == channel.streamUrl }) {
                            entry.second.add(channel)
                        }
                    }
                }
                CategoryMapper.orderedMacros(byMacro.keys).forEach { (key, name) ->
                    sections.add(
                        PhoneSection(row.countryName, "${row.countryName} · $name", byMacro.getValue(key).second)
                    )
                }
            } else {
                // Categoría elegida: secciones país + subcategoría
                val bySub = linkedMapOf<String, Pair<String, MutableList<Channel>>>()
                row.channels.forEach { channel ->
                    CategoryMapper.mapGroup(channel.group)
                        .filter { it.macroKey == selectedMacro }
                        .forEach { mapped ->
                            val entry = bySub.getOrPut(mapped.subKey) {
                                mapped.subName to mutableListOf()
                            }
                            if (entry.second.none { it.streamUrl == channel.streamUrl }) {
                                entry.second.add(channel)
                            }
                        }
                }
                bySub.entries.sortedBy { it.value.first }.forEach { (_, entry) ->
                    sections.add(
                        PhoneSection(row.countryName, "${row.countryName} · ${entry.first}", entry.second)
                    )
                }
            }
        }

        sectionsRecycler.adapter = PhoneSectionAdapter(sections) { channels, index ->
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
