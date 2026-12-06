package com.sebatech.tvlibre.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.ChannelRepository
import com.sebatech.tvlibre.player.PlaybackActivity
import com.sebatech.tvlibre.ui.phone.ChannelGridAdapter
import kotlinx.coroutines.launch
import java.text.Normalizer

/**
 * Buscador de canales por nombre (TV y celular). Escribís con el teclado en
 * pantalla y la grilla se filtra al instante, sin distinguir acentos.
 */
class SearchActivity : AppCompatActivity() {

    private lateinit var searchInput: EditText
    private lateinit var resultsRecycler: RecyclerView
    private lateinit var emptyLabel: TextView

    private var allChannels: List<Channel> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        searchInput = findViewById(R.id.search_input)
        resultsRecycler = findViewById(R.id.search_results)
        emptyLabel = findViewById(R.id.search_empty)

        resultsRecycler.layoutManager = GridLayoutManager(this, 4)

        lifecycleScope.launch {
            val rows = runCatching { ChannelRepository().loadAllCountries() }.getOrDefault(emptyList())
            allChannels = rows.flatMap { it.channels }
            renderResults()
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                renderResults()
            }
        })
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .trim()
    }

    private fun renderResults() {
        val query = normalize(searchInput.text?.toString().orEmpty())
        val results = if (query.isEmpty()) {
            emptyList()
        } else {
            allChannels.filter { normalize(it.name).contains(query) }.take(60)
        }

        emptyLabel.visibility = if (query.isNotEmpty() && results.isEmpty() && allChannels.isNotEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }

        resultsRecycler.adapter = ChannelGridAdapter(results) { channels, index ->
            val intent = Intent(this, PlaybackActivity::class.java).apply {
                putExtra(PlaybackActivity.EXTRA_CHANNEL_LIST, ArrayList(channels))
                putExtra(PlaybackActivity.EXTRA_CHANNEL_INDEX, index)
            }
            startActivity(intent)
        }
    }
}
