package com.sebatech.tvlibre.ui

import android.graphics.Color
import android.view.ViewGroup
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.sebatech.tvlibre.data.Channel
import com.squareup.picasso.Picasso

/**
 * Presenter de Leanback que dibuja cada canal como una tarjeta con logo y nombre.
 */
class ChannelCardPresenter : Presenter() {

    companion object {
        private const val CARD_WIDTH = 320
        private const val CARD_HEIGHT = 180
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val cardView = object : ImageCardView(parent.context) {
            override fun setSelected(selected: Boolean) {
                super.setSelected(selected)
            }
        }
        cardView.isFocusable = true
        cardView.isFocusableInTouchMode = true
        cardView.setBackgroundColor(Color.parseColor("#161B22"))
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
                .into(cardView.mainImageView)
        } else {
            cardView.mainImage = null
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val cardView = viewHolder.view as ImageCardView
        cardView.mainImage = null
    }
}
