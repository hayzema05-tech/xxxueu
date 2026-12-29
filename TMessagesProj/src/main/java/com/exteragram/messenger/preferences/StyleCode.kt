package com.exteragram.messenger.preferences

import android.content.Context
import org.json.JSONObject
import org.telegram.messenger.SharedConfig
import com.exteragram.messenger.removeMessageTail
import com.exteragram.messenger.config.getMode

/** Portable appearance only. Never serialize the global settings or account store. */
internal object StyleCode {
    private val bounds = mapOf("style" to 3, "accent" to 6, "corner" to 3, "density" to 2,
        "badge" to 3, "surface" to 3)

    fun encode(context: Context): String {
        val p = context.getSharedPreferences("xaviergram_interface_studio", Context.MODE_PRIVATE)
        val data = JSONObject().put("xavier", 1)
        for (key in bounds.keys) {
            val default = when (key) {
                "surface" -> 2
                "accent", "density", "corner" -> 1
                else -> 0
            }
            data.put(key, p.getInt(key, default))
        }
        return data.put("motion", p.getBoolean("animations", true)).put("nav", getMode())
            .put("bubble", SharedConfig.bubbleRadius).put("tails", !removeMessageTail).toString()
    }

    fun decode(input: String): StudioDraft? = runCatching {
        val data = JSONObject(input)
        require(data.getInt("xavier") == 1)
        for ((key, max) in bounds) require(data.getInt(key) in 0..max)
        require(data.getInt("nav") in 0..2)
        require(data.getInt("bubble") in 0..20)
        StudioDraft(data.getInt("style"), data.getInt("accent"), data.getInt("corner"), data.getInt("density"),
            data.getInt("badge"), data.getInt("surface"), data.getBoolean("motion"), data.getInt("bubble"),
            data.getInt("nav"), data.getBoolean("tails"))
    }.getOrNull()
}
