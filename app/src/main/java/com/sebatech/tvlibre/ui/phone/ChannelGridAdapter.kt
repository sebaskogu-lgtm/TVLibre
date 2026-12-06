package com.sebatech.tvlibre.ui.phone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.FailedChannelStore
import com.sebatech.tvlibre.ui.PlaceholderArt
import com.squareup.picasso.Callback
import com.squareup.picasso.Picasso

/**
 * Grilla de canales para los resultados de búsqueda. Mismo look que las
 * tarjetas de TV: logo completo sobre fondo neutro, placeholder sobrio y
 * atenuado con marca "Sin señal" cuando el canal falló recientemente.
 */
class ChannelGridAdapter(
    private val channels: List<Channel>,
    private val onClick: (channels: List<Channel>, index: Int) -> Unit
) : RecyclerView.Adapter<ChannelGridAdapter.GridViewHolder>() {

    inner class GridViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val logo: ImageView = view.findViewById(R.id.channel_logo)
        val name: TextView = view.findViewById(R.id.channel_name)
        val badge: TextView = view.findViewById(R.id.offline_badge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GridViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grid_channel, parent, false)
        return GridViewHolder(view)
    }

    override fun onBindViewHolder(holder: GridViewHolder, position: Int) {
        val channel = channels[position]
        holder.name.text = channel.name
        holder.itemView.setOnClickListener { onClick(channels, position) }

        val failed = FailedChannelStore.isFailed(channel.streamUrl)
        holder.itemView.alpha = if (failed) 0.45f else 1f
        holder.badge.visibility = if (failed) View.VISIBLE else View.GONE

        holder.logo.setImageDrawable(null)
        if (!channel.logoUrl.isNullOrBlank()) {
            Picasso.get()
                .load(channel.logoUrl)
                .into(holder.logo, object : Callback {
                    override fun onSuccess() {}
                    override fun onError(e: Exception?) {
                        holder.logo.setImageDrawable(
                            PlaceholderArt.drawable(channel.name, 450, 252)
                        )
                    }
                })
        } else {
            holder.logo.setImageDrawable(
                PlaceholderArt.drawable(channel.name, 450, 252)
            )
        }
    }

    override fun getItemCount(): Int = channels.size
}
