package com.sebatech.tvlibre.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.leanback.widget.Presenter
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.sebatech.tvlibre.data.FailedChannelStore
import com.squareup.picasso.Callback
import com.squareup.picasso.Picasso

/**
 * Presenter de Leanback que dibuja cada canal como una tarjeta estilo tvOS:
 * esquinas redondeadas, logo completo (sin recorte), título debajo y una
 * animación de foco clara (la tarjeta crece y flota sobre las demás).
 * Si el canal falló recientemente, se muestra atenuado con la marca "Sin señal".
 */
class ChannelCardPresenter : Presenter() {

    companion object {
        private const val FOCUS_SCALE = 1.07f
        private const val FOCUS_ELEVATION_DP = 10f
        private const val ANIM_MS = 150L
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_channel_card, parent, false)
        view.isFocusable = true
        view.isFocusableInTouchMode = true

        val cardView = view.findViewById<View>(R.id.card_view)
        val title = view.findViewById<TextView>(R.id.channel_title)
        val density = parent.resources.displayMetrics.density

        view.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            cardView.animate()
                .scaleX(if (hasFocus) FOCUS_SCALE else 1f)
                .scaleY(if (hasFocus) FOCUS_SCALE else 1f)
                .translationZ(if (hasFocus) FOCUS_ELEVATION_DP * density else 0f)
                .setDuration(ANIM_MS)
                .start()
            title.animate().alpha(if (hasFocus) 1f else 0.85f).setDuration(ANIM_MS).start()
        }
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val channel = item as Channel
        val view = viewHolder.view
        val logo = view.findViewById<ImageView>(R.id.channel_logo)
        val title = view.findViewById<TextView>(R.id.channel_title)
        val subtitle = view.findViewById<TextView>(R.id.channel_subtitle)
        val badge = view.findViewById<TextView>(R.id.offline_badge)

        title.text = channel.name
        subtitle.text = channel.countryCode.uppercase()

        val failed = FailedChannelStore.isFailed(channel.streamUrl)
        view.alpha = if (failed) 0.45f else 1f
        badge.visibility = if (failed) View.VISIBLE else View.GONE

        logo.setImageDrawable(null)
        if (!channel.logoUrl.isNullOrBlank()) {
            Picasso.get()
                .load(channel.logoUrl)
                .into(logo, object : Callback {
                    override fun onSuccess() {}
                    override fun onError(e: Exception?) {
                        logo.setImageDrawable(PlaceholderArt.drawable(channel.name, 528, 296))
                    }
                })
        } else {
            logo.setImageDrawable(PlaceholderArt.drawable(channel.name, 528, 296))
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val view = viewHolder.view
        view.findViewById<ImageView>(R.id.channel_logo).setImageDrawable(null)
        view.animate().cancel()
        view.findViewById<View>(R.id.card_view).apply {
            scaleX = 1f
            scaleY = 1f
            translationZ = 0f
        }
        view.alpha = 1f
    }
}
