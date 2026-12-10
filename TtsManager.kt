package pt.chamadaid.app

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Voz do sistema (Android TextToSpeech) em português. */
class TtsManager(context: Context) {

    @Volatile var ready = false
        private set

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            ready = true
        }
    }

    /** {"ready":bool,"voices":[{name,label}]} – vozes do idioma pedido (ex.: pt-PT). */
    fun voicesJson(languageTag: String): String {
        val out = JSONObject().put("ready", ready)
        val list = JSONArray()
        if (ready) {
            val wanted = Locale.forLanguageTag(languageTag)
            tts?.voices
                ?.filter { it.locale.language == wanted.language && it.locale.country == wanted.country }
                ?.sortedBy { it.name }
                ?.forEachIndexed { i, v ->
                    val online = if (v.isNetworkConnectionRequired) " · online" else ""
                    list.put(JSONObject().put("name", v.name).put("label", "Voz ${i + 1}$online"))
                }
        }
        return out.put("voices", list).toString()
    }

    /** Devolve "ok", "not_ready" ou "lang_missing". */
    fun speak(text: String, s: AppSettings): String {
        val t = tts
        if (t == null || !ready) return "not_ready"
        val locale = Locale.forLanguageTag(s.language)
        val r = t.setLanguage(locale)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return "lang_missing"
        if (s.voiceName.isNotEmpty()) {
            t.voices?.firstOrNull {
                it.name == s.voiceName && it.locale.language == locale.language && it.locale.country == locale.country
            }?.let { t.voice = it }
        }
        t.setSpeechRate(s.speed / 100f)
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, s.volume / 100f) }
        t.speak(text, TextToSpeech.QUEUE_FLUSH, params, "chamada_id")
        return "ok"
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
