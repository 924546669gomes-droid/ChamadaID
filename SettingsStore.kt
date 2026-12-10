package pt.chamadaid.app

import android.content.Context
import org.json.JSONObject

data class AppSettings(
    val announceEnabled: Boolean = true,
    val announceUnknown: Boolean = true,
    val language: String = "pt-PT",
    val voiceName: String = "",
    val volume: Int = 80,   // 0..100
    val speed: Int = 100,   // 50..150 (%)
    val template: String = "{nome} está a ligar"
)

/** Guarda as definições apenas no dispositivo (SharedPreferences privadas). */
class SettingsStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("chamada_id", Context.MODE_PRIVATE)
    private val defaults = AppSettings()

    fun load() = AppSettings(
        announceEnabled = prefs.getBoolean("announceEnabled", defaults.announceEnabled),
        announceUnknown = prefs.getBoolean("announceUnknown", defaults.announceUnknown),
        language = prefs.getString("language", defaults.language) ?: defaults.language,
        voiceName = prefs.getString("voiceName", defaults.voiceName) ?: "",
        volume = prefs.getInt("volume", defaults.volume),
        speed = prefs.getInt("speed", defaults.speed),
        template = prefs.getString("template", defaults.template) ?: defaults.template
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putBoolean("announceEnabled", s.announceEnabled)
            .putBoolean("announceUnknown", s.announceUnknown)
            .putString("language", s.language)
            .putString("voiceName", s.voiceName)
            .putInt("volume", s.volume)
            .putInt("speed", s.speed)
            .putString("template", s.template)
            .apply()
    }

    /** Valida e junta o JSON recebido da interface com as definições atuais. */
    fun parse(j: JSONObject): AppSettings {
        val c = load()
        val lang = j.optString("language", c.language).takeIf { it in LANGUAGES } ?: c.language
        val tpl = j.optString("template", c.template).trim().take(80)
            .takeIf { it.contains("{nome}") } ?: defaults.template
        return AppSettings(
            announceEnabled = j.optBoolean("announceEnabled", c.announceEnabled),
            announceUnknown = j.optBoolean("announceUnknown", c.announceUnknown),
            language = lang,
            voiceName = j.optString("voiceName", c.voiceName).take(120),
            volume = j.optInt("volume", c.volume).coerceIn(0, 100),
            speed = j.optInt("speed", c.speed).coerceIn(50, 150),
            template = tpl
        )
    }

    fun update(j: JSONObject) = save(parse(j))

    fun toJson(s: AppSettings = load()): JSONObject = JSONObject()
        .put("announceEnabled", s.announceEnabled)
        .put("announceUnknown", s.announceUnknown)
        .put("language", s.language)
        .put("voiceName", s.voiceName)
        .put("volume", s.volume)
        .put("speed", s.speed)
        .put("template", s.template)

    companion object {
        val LANGUAGES = setOf("pt-PT", "pt-BR")
    }
}
