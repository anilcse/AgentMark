package ai.gruha.app.data

import ai.gruha.app.data.remote.PaintBrandMatch
import org.json.JSONArray
import org.json.JSONObject

object DesignJson {
    fun imageUrlsFromJson(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                add(arr.getString(i))
            }
        }
    }

    fun imageUrlsToJson(urls: List<String>): String =
        JSONArray().apply { urls.forEach { put(it) } }.toString()

    fun paletteFromJson(json: String): List<ColorPaletteEntry> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val matchesArr = o.optJSONArray("matches") ?: JSONArray()
                val matches =
                    buildList {
                        for (j in 0 until matchesArr.length()) {
                            val m = matchesArr.getJSONObject(j)
                            add(
                                PaintBrandMatch(
                                    brand = m.optString("brand"),
                                    name = m.optString("name"),
                                    code = m.optString("code"),
                                    hex = m.optString("hex"),
                                ),
                            )
                        }
                    }
                add(
                    ColorPaletteEntry(
                        displayName = o.optString("displayName"),
                        hex = o.optString("hex"),
                        matches = matches,
                    ),
                )
            }
        }
    }

    fun paletteToJson(entries: List<ColorPaletteEntry>): String =
        JSONArray().apply {
            entries.forEach { e ->
                put(
                    JSONObject().apply {
                        put("displayName", e.displayName)
                        put("hex", e.hex)
                        put(
                            "matches",
                            JSONArray().apply {
                                e.matches.forEach { m ->
                                    put(
                                        JSONObject().apply {
                                            put("brand", m.brand)
                                            put("name", m.name)
                                            put("code", m.code)
                                            put("hex", m.hex)
                                        },
                                    )
                                }
                            },
                        )
                    },
                )
            }
        }.toString()
}

data class ColorPaletteEntry(
    val displayName: String,
    val hex: String,
    val matches: List<PaintBrandMatch> = emptyList(),
)
