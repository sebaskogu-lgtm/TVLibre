package com.sebatech.tvlibre.ui.phone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.ui.PlaceholderArt
import com.squareup.picasso.Callback
import com.squareup.picasso.Picasso

/** Fila horizontal de canales (dentro de una sección) para la UI de celular. */
class ChannelRowAdapter(
    private val channels: List<Channel>,
    private val onClick: (channels: List<Channel>, index: Int) -> Unit
) : RecyclerView.Adapter<ChannelRowAdapter.ChannelViewHolder>() {

    companion object {
        private const val LOGO_WIDTH_PX = 450
        private const val LOGO_HEIGHT_PX = 252
    }

    inner class ChannelViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val logo: ImageView = view.findViewById(R.id.channel_logo)
        val name: TextView = view.findViewById(R.id.channel_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChannelViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_phone_channel, parent, false)
        return ChannelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChannelViewHolder, position: Int) {
        val channel = channels[position]
        holder.name.text = channel.name
        holder.itemView.setOnClickListener { onClick(channels, position) }

        if (!channel.logoUrl.isNullOrBlank()) {
            Picasso.get()
                .load(channel.logoUrl)
                .centerCrop()
                .resize(LOGO_WIDTH_PX, LOGO_HEIGHT_PX)
                .into(holder.logo, object : Callback {
                    override fun onSuccess() {}
                    override fun onError(e: Exception?) {
                        holder.logo.setImageDrawable(
                            PlaceholderArt.drawable(channel.name, LOGO_WIDTH_PX, LOGO_HEIGHT_PX)
                        )
                    }
                })
        } else {
            holder.logo.setImageDrawable(
                PlaceholderArt.drawable(channel.name, LOGO_WIDTH_PX, LOGO_HEIGHT_PX)
            )
        }
    }

    override fun getItemCount(): Int = channels.size
}
