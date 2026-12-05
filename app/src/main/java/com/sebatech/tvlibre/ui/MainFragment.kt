package com.sebatech.tvlibre.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.leanback.app.BrowseSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.player.PlaybackActivity
import kotlinx.coroutines.launch

/**
 * Pantalla principal para TV: una fila por cada combinación país + categoría
 * (ej: "🇦🇷 Argentina · ⚽ Sports", "🇲🇽 México · 📰 News"), con los canales de
 * TV abierta / IPTV legal disponibles en cada una.
 */
class MainFragment : BrowseSupportFragment() {

    companion object {
        private const val OTHER_CATEGORY = "Otros"
    }

    private val repository = ChannelRepository()
    private val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        title = getString(R.string.app_name)
        headersState = HEADERS_ENABLED
        isHeadersTransitionOnBackEnabled = true
        adapter = rowsAdapter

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
                rowsAdapter.clear()
                val cardPresenter = ChannelCardPresenter()
                var headerId = 0L

                rows.forEach { row ->
                    // Agrupa los canales del país por categoría (group-title del M3U).
                    val byCategory = row.channels
                        .groupBy { it.group?.trim().takeUnless { g -> g.isNullOrBlank() } ?: OTHER_CATEGORY }
                        .toSortedMap(compareBy({ it == OTHER_CATEGORY }, { it }))

                    byCategory.forEach { (category, channels) ->
                        val listRowAdapter = ArrayObjectAdapter(cardPresenter)
                        channels.forEach { listRowAdapter.add(it) }
                        val icon = CategoryIcons.iconFor(category)
                        val header = HeaderItem(headerId++, "${row.countryName} · $icon $category")
                        rowsAdapter.add(ListRow(header, listRowAdapter))
                    }
                }
            }.onFailure {
                Toast.makeText(requireContext(), getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPlayback(channels: List<Channel>, index: Int) {
        val intent = Intent(requireContext(), PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_CHANNEL_LIST, ArrayList(channels))
            putExtra(PlaybackActivity.EXTRA_CHANNEL_INDEX, index)
        }
        startActivity(intent)
    }
}
