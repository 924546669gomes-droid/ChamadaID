package pt.chamadaid.app

import android.Manifest
import android.content.pm.PackageManager
import android.webkit.JavascriptInterface
import androidx.core.content.ContextCompat
import org.json.JSONObject

/** Ponte JavaScript ⇄ Android. Disponível na página como `window.Android`. */
class WebBridge(
    private val activity: MainActivity,
    private val store: SettingsStore,
    private val tts: TtsManager
) {
    @JavascriptInterface
    fun getSettings(): String = store.toJson().toString()

    @JavascriptInterface
    fun saveSettings(json: String): Boolean = try {
        store.update(JSONObject(json)); true
    } catch (e: Exception) { false }

    @JavascriptInterface
    fun getVoices(language: String): String = tts.voicesJson(language)

    @JavascriptInterface
    fun testVoice(text: String, settingsJson: String): String = try {
        tts.speak(text.take(120), store.parse(JSONObject(settingsJson)))
    } catch (e: Exception) { "error" }

    @JavascriptInterface
    fun getPermissions(): String = JSONObject()
        .put("phone", granted(Manifest.permission.READ_PHONE_STATE))
        .put("contacts", granted(Manifest.permission.READ_CONTACTS))
        .toString()

    @JavascriptInterface
    fun requestPermissions() = activity.runOnUiThread { activity.askMissingPermissions() }

    @JavascriptInterface
    fun openAppSettings() = activity.runOnUiThread { activity.openSystemSettings() }

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(activity, p) == PackageManager.PERMISSION_GRANTED
}
