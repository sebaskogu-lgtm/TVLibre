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
import com.sebatech.tvlibre.data.ChannelFilter
import androidx.recyclerview.widget.GridLayoutManager
import android.widget.HorizontalScrollView
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.data.CountryRow
import com.sebatech.tvlibre.player.PlaybackActivity
import com.sebatech.tvlibre.ui.phone.ChannelGridAdapter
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
    private var tvMacroContainer: LinearLayout? = null
    private var tvCountryContainer: LinearLayout? = null
    private var tvSubContainer: LinearLayout? = null
    private var tvSubScroll: View? = null
    private var tvCountries: List<String> = emptyList()
    private var tvMacros: List<Pair<String, String>> = emptyList()

    // Estado de filtros (compartido por TV y celular): null = sin filtrar
    private var fCountry: String? = null
    private var fMacro: String? = null
    private var fSub: String? = null

    // Estado celular
    private var countryRows: List<CountryRow> = emptyList()
    private var macroOptions: List<Pair<String, String>> = emptyList()
    private lateinit var sectionsRecycler: RecyclerView
    private lateinit var gridRecycler: RecyclerView
    private lateinit var resultsTitle: TextView
    private lateinit var countryFilterContainer: LinearLayout
    private lateinit var macroFilterContainer: LinearLayout
    private lateinit var subFilterContainer: LinearLayout
    private lateinit var subFilterScroll: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (isTelevision()) {
            setContentView(R.layout.activity_main_tv)
            loadingSpinner = findViewById(R.id.loading_spinner)
            tvMacroContainer = findViewById(R.id.tv_chips_container)
            tvCountryContainer = findViewById(R.id.tv_country_container)
            tvSubContainer = findViewById(R.id.tv_sub_container)
            tvSubScroll = findViewById(R.id.tv_sub_scroll)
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

    /** Llena una fila de chips. Primera opción = "todos" (clave null). */
    private fun fillChips(
        container: LinearLayout,
        options: List<Pair<String?, String>>,
        selected: String?,
        layoutRes: Int = R.layout.item_country_filter,
        onSelect: (String?) -> Unit
    ) {
        container.removeAllViews()
        options.forEach { (key, label) ->
            val chip = LayoutInflater.from(this)
                .inflate(layoutRes, container, false) as TextView
            chip.text = label
            chip.isSelected = key == selected
            chip.setOnClickListener {
                onSelect(key)
            }
            container.addView(chip)
        }
    }

    // ---------- TV ----------

    /** Lo llama MainFragment cuando terminó de cargar los canales. */
    fun onTvDataReady(countries: List<String>, macros: List<Pair<String, String>>) {
        tvCountries = countries
        tvMacros = macros
        refreshTvChips()
    }

    private fun applyTvFilters() {
        refreshTvChips()
        mainFragment?.setFilters(fCountry, fMacro, fSub)
    }

    private fun refreshTvChips() {
        val cc = tvCountryContainer ?: return
        val mc = tvMacroContainer ?: return
        val sc = tvSubContainer ?: return
        fillChips(
            cc,
            listOf<Pair<String?, String>>(null to getString(R.string.todos)) + tvCountries.map { it to it },
            fCountry
        ) { fCountry = it; fSub = null; applyTvFilters() }
        fillChips(
            mc,
            listOf<Pair<String?, String>>(null to getString(R.string.todas)) + tvMacros.map { it.first to it.second },
            fMacro,
            R.layout.item_filter_macro
        ) { fMacro = it; fSub = null; applyTvFilters() }
        val subs = mainFragment?.availableSubs(fCountry, fMacro).orEmpty()
        if (fMacro == null || subs.isEmpty()) {
            tvSubScroll?.visibility = View.GONE
        } else {
            tvSubScroll?.visibility = View.VISIBLE
            fillChips(
                sc,
                listOf<Pair<String?, String>>(null to getString(R.string.todas_sub)) + subs.map { it.first to it.second },
                fSub,
                R.layout.item_filter_sub
            ) { fSub = it; applyTvFilters() }
        }
    }

    // ---------- Celular ----------

    private fun setupPhoneUi() {
        sectionsRecycler = findViewById(R.id.sections_recycler)
        sectionsRecycler.layoutManager = LinearLayoutManager(this)
        gridRecycler = findViewById(R.id.grid_recycler)
        gridRecycler.layoutManager = GridLayoutManager(this, 3)
        resultsTitle = findViewById(R.id.results_title)
        countryFilterContainer = findViewById(R.id.country_filter_container)
        macroFilterContainer = findViewById(R.id.macro_filter_container)
        subFilterContainer = findViewById(R.id.sub_filter_container)
        subFilterScroll = findViewById(R.id.sub_filter_scroll)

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
                val macroKeys = mutableSetOf<String>()
                rows.forEach { row ->
                    row.channels.forEach { channel ->
                        CategoryMapper.mapGroup(channel.group).forEach { macroKeys.add(it.macroKey) }
                    }
                }
                macroOptions = CategoryMapper.orderedMacros(macroKeys)
                applyPhoneFilters()
            }.onFailure {
                Toast.makeText(this@MainActivity, getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun applyPhoneFilters() {
        fillChips(
            countryFilterContainer,
            listOf<Pair<String?, String>>(null to getString(R.string.todos)) + countryRows.map { it.countryName to it.countryName },
            fCountry
        ) { fCountry = it; fSub = null; applyPhoneFilters() }
        fillChips(
            macroFilterContainer,
            listOf<Pair<String?, String>>(null to getString(R.string.todas)) + macroOptions.map { it.first to it.second },
            fMacro,
            R.layout.item_filter_macro
        ) { fMacro = it; fSub = null; applyPhoneFilters() }
        val subs = ChannelFilter.subs(countryRows, fCountry, fMacro)
        if (fMacro == null || subs.isEmpty()) {
            subFilterScroll.visibility = View.GONE
        } else {
            subFilterScroll.visibility = View.VISIBLE
            fillChips(
                subFilterContainer,
                listOf<Pair<String?, String>>(null to getString(R.string.todas_sub)) + subs.map { it.first to it.second },
                fSub,
                R.layout.item_filter_sub
            ) { fSub = it; applyPhoneFilters() }
        }
        renderResults()
    }

    private fun renderResults() {
        if (fCountry == null && fMacro == null) {
            // Sin filtros: vista general por secciones
            gridRecycler.visibility = View.GONE
            resultsTitle.visibility = View.GONE
            sectionsRecycler.visibility = View.VISIBLE
            renderSections()
            return
        }
        // Con filtros: grilla con solo lo que coincide (ej. Argentina + Deportes)
        val channels = ChannelFilter.channels(countryRows, fCountry, fMacro, fSub)
        val parts = mutableListOf<String>()
        fCountry?.let { parts.add(it) }
        fMacro?.let { k -> macroOptions.firstOrNull { it.first == k }?.let { parts.add(it.second) } }
        fSub?.let { k ->
            ChannelFilter.subs(countryRows, fCountry, fMacro).firstOrNull { it.first == k }?.let { parts.add(it.second) }
        }
        resultsTitle.text = parts.distinct().joinToString(" · ") + " · " + channels.size + " canales"
        resultsTitle.visibility = View.VISIBLE
        sectionsRecycler.visibility = View.GONE
        gridRecycler.visibility = View.VISIBLE
        gridRecycler.adapter = ChannelGridAdapter(channels) { list, index -> openPlayback(list, index) }
        gridRecycler.scrollToPosition(0)
    }

    private fun renderSections() {
        val sections = mutableListOf<PhoneSection>()
        countryRows.forEach { row ->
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
