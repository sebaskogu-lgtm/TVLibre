package com.sebatech.tvlibre.ui

import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.sebatech.tvlibre.R
import com.sebatech.tvlibre.data.Channel
import com.squareup.picasso.Callback
import com.squareup.picasso.Picasso

/**
 * Presenter de Leanback que dibuja cada canal como una tarjeta con logo y nombre.
 * Cuando el canal no trae logo (muy común en IPTV), usa un placeholder prolijo
 * (ver PlaceholderArt) en vez de dejar la tarjeta vacía.
 */
class ChannelCardPresenter : Presenter() {

    companion object {
        private const val CARD_WIDTH = 320
        private const val CARD_HEIGHT = 180
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val cardView = ImageCardView(parent.context)
        cardView.isFocusable = true
        cardView.isFocusableInTouchMode = true
        cardView.setBackgroundColor(ContextCompat.getColor(parent.context, R.color.surface))
        cardView.setInfoAreaBackgroundColor(ContextCompat.getColor(parent.context, R.color.card_info_bg))
        cardView.setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
        return ViewHolder(cardView)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        val channel = item as Channel
        val cardView = viewHolder.view as ImageCardView
        cardView.titleText = channel.name
        cardView.contentText = channel.group ?: channel.countryCode
        cardView.setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)

        if (!channel.logoUrl.isNullOrBlank()) {
            Picasso.get()
                .load(channel.logoUrl)
                .resize(CARD_WIDTH, CARD_HEIGHT)
                .centerInside()
                .into(cardView.mainImageView, object : Callback {
                    override fun onSuccess() {}
                    override fun onError(e: Exception?) {
                        cardView.mainImage = PlaceholderArt.drawable(channel.name, CARD_WIDTH, CARD_HEIGHT)
                    }
                })
        } else {
            cardView.mainImage = PlaceholderArt.drawable(channel.name, CARD_WIDTH, CARD_HEIGHT)
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val cardView = viewHolder.view as ImageCardView
        cardView.mainImage = null
    }
}
