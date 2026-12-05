package com.sebatech.tvlibre.ui.phone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel

/** Lista vertical de secciones (país + categoría), cada una con su fila horizontal de canales. */
class PhoneSectionAdapter(
    private val sections: List<PhoneSection>,
    private val onChannelClick: (channels: List<Channel>, index: Int) -> Unit
) : RecyclerView.Adapter<PhoneSectionAdapter.SectionViewHolder>() {

    inner class SectionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.section_title)
        val recycler: RecyclerView = view.findViewById(R.id.section_channels_recycler)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_phone_section, parent, false)
        return SectionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) {
        val section = sections[position]
        holder.title.text = section.title
        holder.recycler.layoutManager = LinearLayoutManager(
            holder.itemView.context, LinearLayoutManager.HORIZONTAL, false
        )
        holder.recycler.adapter = ChannelRowAdapter(section.channels, onChannelClick)
    }

    override fun getItemCount(): Int = sections.size
}
