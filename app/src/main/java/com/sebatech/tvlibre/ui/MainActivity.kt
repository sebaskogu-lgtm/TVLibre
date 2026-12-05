package com.sebatech.tvlibre.ui

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.sebatech.tvlibre.R

class MainActivity : FragmentActivity(R.layout.activity_main) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.main_browse_fragment, MainFragment())
                .commitNow()
        }
    }
}
