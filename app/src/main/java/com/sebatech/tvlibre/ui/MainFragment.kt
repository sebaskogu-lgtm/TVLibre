package com.sebatech.tvlibre.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.CategoryMapper
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelFilter
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.data.CountryRow
import com.sebatech.tvlibre.player.PlaybackActivity
import kotlinx.coroutines.launch

/**
 * Pantalla principal para TV: filas de canales agrupadas por país y categoría
 * (en español, estilo limpio). Con el filtro en "Todos" las filas son
 * país + macrocategoría ("Argentina · Deportes"); al elegir una categoría en
 * la barra de chips, las filas bajan un nivel: país + subcategoría
 * ("Argentina · Animación").
 */
class MainFragment : BrowseSupportFragment() {

    private val repository = ChannelRepository()
    private val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())

    private var countryRows: List<CountryRow> = emptyList()
    private var macroFilter: String? = null
    private var countryFilter: String? = null
    private var subFilter: String? = null

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        headersState = HEADERS_ENABLED
        isHeadersTransitionOnBackEnabled = true
        adapter = rowsAdapter

        setOnSearchClickedListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
        setSearchAffordanceColor(ContextCompat.getColor(requireContext(), R.color.accent))

        onItemViewClickedListener = OnItemViewClickedListener { _, item, _, row ->
            val listRow = row as? ListRow
            if (item is Channel && listRow != null) {
                val rowAdapter = listRow.adapter
                val channelsInRow = (0 until rowAdapter.size()).map { rowAdapter.get(it) as Channel }
                val index = channelsInRow.indexOf(item).coerceAtLeast(0)
                openPlayback(channelsInRow, index)
            }
        }

        loadChannels()
    }

    private fun setLoading(isLoading: Boolean) {
        (activity as? MainActivity)?.setLoading(isLoading)
    }

    private fun loadChannels() {
        setLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = runCatching { repository.loadAllCountries() }
            setLoading(false)

            result.onSuccess { rows ->
                if (rows.isEmpty()) {
                    Toast.makeText(requireContext(), getString(R.string.error_loading), Toast.LENGTH_LONG).show()
                    return@onSuccess
                }
                countryRows = rows
                renderRows()
                (activity as? MainActivity)?.onTvDataReady(countryNames(), availableMacros())
            }.onFailure {
                Toast.makeText(requireContext(), getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Macrocategorías presentes en los canales cargados, en orden fijo. */
    fun availableMacros(): List<Pair<String, String>> {
        val keys = mutableSetOf<String>()
        countryRows.forEach { row ->
            row.channels.forEach { channel ->
                CategoryMapper.mapGroup(channel.group).forEach { keys.add(it.macroKey) }
            }
        }
        return CategoryMapper.orderedMacros(keys)
    }

    fun countryNames(): List<String> = countryRows.map { it.countryName }

    fun availableSubs(country: String?, macro: String?) = ChannelFilter.subs(countryRows, country, macro)

    /** Llamado desde las barras de chips. null = sin filtro. */
    fun setFilters(country: String?, macro: String?, sub: String?) {
        if (countryFilter == country && macroFilter == macro && subFilter == sub) return
        countryFilter = country
        macroFilter = macro
        subFilter = sub
        renderRows()
    }

    private fun renderRows() {
        if (countryRows.isEmpty()) return
        rowsAdapter.clear()
        val cardPresenter = ChannelCardPresenter()
        var headerId = 0L

        val rows = if (countryFilter == null) countryRows else countryRows.filter { it.countryName == countryFilter }
        rows.forEach { row ->
            if (macroFilter == null) {
                // Vista general: una fila por país + macrocategoría.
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
                CategoryMapper.orderedMacros(byMacro.keys).forEach { (macroKey, macroName) ->
                    val channels = byMacro.getValue(macroKey).second
                    addRow(cardPresenter, headerId++, "${row.countryName} · $macroName", channels)
                }
            } else {
                // Categoría elegida: filas por país + subcategoría (o solo la subcategoría elegida).
                val bySub = linkedMapOf<String, Pair<String, MutableList<Channel>>>()
                row.channels.forEach { channel ->
                    CategoryMapper.mapGroup(channel.group)
                        .filter { it.macroKey == macroFilter && (subFilter == null || it.subKey == subFilter) }
                        .forEach { mapped ->
                            val entry = bySub.getOrPut(mapped.subKey) {
                                ChannelFilter.label(mapped) to mutableListOf()
                            }
                            if (entry.second.none { it.streamUrl == channel.streamUrl }) {
                                entry.second.add(channel)
                            }
                        }
                }
                bySub.entries.sortedBy { it.value.first }.forEach { (_, subEntry) ->
                    addRow(cardPresenter, headerId++, "${row.countryName} · ${subEntry.first}", subEntry.second)
                }
            }
        }
    }

    private fun addRow(
        cardPresenter: ChannelCardPresenter,
        id: Long,
        title: String,
        channels: List<Channel>
    ) {
        if (channels.isEmpty()) return
        val listRowAdapter = ArrayObjectAdapter(cardPresenter)
        channels.forEach { listRowAdapter.add(it) }
        rowsAdapter.add(ListRow(HeaderItem(id, title), listRowAdapter))
    }

    private fun openPlayback(channels: List<Channel>, index: Int) {
        val intent = Intent(requireContext(), PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_CHANNEL_LIST, ArrayList(channels))
            putExtra(PlaybackActivity.EXTRA_CHANNEL_INDEX, index)
        }
        startActivity(intent)
    }
}
