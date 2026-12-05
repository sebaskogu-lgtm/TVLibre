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
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowPresenter
import androidx.lifecycle.lifecycleScope
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.player.PlaybackActivity
import kotlinx.coroutines.launch

/**
 * Pantalla principal: una fila por país, con los canales de TV abierta / IPTV
 * legal disponibles en cada una.
 */
class MainFragment : BrowseSupportFragment() {

    private val repository = ChannelRepository()
    private val rowsAdapter = ArrayObjectAdapter(ListRowPresenter())

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        title = getString(R.string.app_name)
        headersState = HEADERS_ENABLED
        isHeadersTransitionOnBackEnabled = true
        adapter = rowsAdapter

        onItemViewClickedListener = OnItemViewClickedListener { _, item, _, _ ->
            if (item is Channel) {
                openPlayback(item)
            }
        }

        loadChannels()
    }

    private fun loadChannels() {
        Toast.makeText(requireContext(), getString(R.string.loading), Toast.LENGTH_SHORT).show()

        viewLifecycleOwner.lifecycleScope.launch {
            val countryRows = runCatching { repository.loadAllCountries() }

            countryRows.onSuccess { rows ->
                if (rows.isEmpty()) {
                    Toast.makeText(requireContext(), getString(R.string.error_loading), Toast.LENGTH_LONG).show()
                    return@onSuccess
                }
                rowsAdapter.clear()
                val cardPresenter = ChannelCardPresenter()
                rows.forEach { row ->
                    val listRowAdapter = ArrayObjectAdapter(cardPresenter)
                    row.channels.forEach { listRowAdapter.add(it) }
                    val header = HeaderItem(row.countryCode.hashCode().toLong(), row.countryName)
                    rowsAdapter.add(ListRow(header, listRowAdapter))
                }
            }.onFailure {
                Toast.makeText(requireContext(), getString(R.string.error_loading), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPlayback(channel: Channel) {
        val intent = Intent(requireContext(), PlaybackActivity::class.java).apply {
            putExtra(PlaybackActivity.EXTRA_STREAM_URL, channel.streamUrl)
            putExtra(PlaybackActivity.EXTRA_CHANNEL_NAME, channel.name)
        }
        startActivity(intent)
    }
}
