/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.winlator.cmod.MainActivity
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme

/**
 * "Hướng dẫn": simple how-to cards for players (add a game, play, graphics, on-screen keys, mouse, problems). Opened from the
 * library and from the menu of a running game, which rests behind it as behind any other screen.
 */
class AgvnGuideActivity : AppCompatActivity() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)) // AGVN: the app's language
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AgvnNight.start(this)
        AgvnOrientation.start(this, !intent.getBooleanExtra(EXTRA_LIBRARY, false))
        applyAppFullscreen(this)
        val topic = intent.getStringExtra(EXTRA_TOPIC)
        // the buttons open screens of the library: none over a game
        val onAction: ((AgvnGuideAction) -> Unit)? = if (intent.getBooleanExtra(EXTRA_LIBRARY, false)) ::leaveFor else null
        setContent { WinZTheme { AgvnGuideScreen(topic, onAction) { finish() } } }
    }

    private fun leaveFor(action: AgvnGuideAction) {
        pending = action
        finish()
    }

    companion object {
        const val EXTRA_TOPIC = "agvn_guide_topic"
        private const val EXTRA_LIBRARY = "agvn_guide_library"
        /** The button tapped, until the library is on screen again. */
        private var pending: AgvnGuideAction? = null

        /** Bump the suffix to show the guide once more after an update that changes it a lot. */
        const val PREF_SHOWN = "agvn_guide_shown_v1"

        /** Opens the guide the first time the library starts after install or update; later calls do nothing. */
        @JvmStatic
        fun openOnce(activity: android.app.Activity) {
            val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
            if (prefs.getBoolean(PREF_SHOWN, false)) return
            prefs.edit().putBoolean(PREF_SHOWN, true).apply()
            AgvnFirstPoints.firstStart(activity, prefs)
            open(activity)
        }

        /** Opens the guide, optionally with one topic (see [AgvnGuideContent]) already open. */
        @JvmStatic
        @JvmOverloads
        fun open(context: Context, topic: String? = null) {
            val intent = Intent(context, AgvnGuideActivity::class.java)
            if (topic != null) intent.putExtra(EXTRA_TOPIC, topic)
            // searched from a game's settings, those are open over the library
            intent.putExtra(EXTRA_LIBRARY, context is MainActivity && topic != AgvnGuideContent.SEARCH)
            if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }

        /** The library is on screen: opens what a button of the guide was tapped for. */
        @JvmStatic
        fun onResume(activity: MainActivity) {
            val action = pending ?: return
            pending = null
            if (!activity.isFinishing) action.open(activity)
        }
    }
}
