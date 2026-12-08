package app.nestbox.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** On-screen buttons over the guest display (from Wayondroid). */
@Serializable
enum class NavButtons(val label: String, val description: String) {
    Hidden("隐藏", "没有按键。返回手势在虚拟机内生效，三指点按可最小化。"),
    AutoHide("点按显示", "顶部有个小手柄，点它显示按键几秒钟。"),
    Always("始终显示", "三个按键一直显示在虚拟机画面下方。"),
}

/** How the guest screen fits the phone screen (from Wayondroid). */
@Serializable
enum class ScreenFit(val label: String, val description: String) {
    Fill("全屏填充", "虚拟机按手机屏幕形状显示，铺满整个屏幕。"),
    KeepAspect("保持 9:16", "虚拟机保持经典 9:16 比例，手机更长时上下留黑边。"),
}

/**
 * App-wide settings: Wayondroid's settings merged with Nestbox's own.
 * Per-machine options (root, preset, resolution, spoof) stay on each machine.
 */
@Serializable
data class AppSettings(
    val defaultPreset: String = "balanced",
    val keepScreenOn: Boolean = true,
    // Hidden: the guest gets the whole screen (VMOS-style). Three-finger tap minimizes.
    val navButtons: NavButtons = NavButtons.Hidden,
    val screenFit: ScreenFit = ScreenFit.Fill,
    val avoidCutout: Boolean = true,
    val guestInternet: Boolean = true,
    /** On by default: software rendering crashes on Snapdragon chips without SVE. */
    val gpuAcceleration: Boolean = true,
    val technicalInfo: Boolean = false,
    /** Copies guest logs and crash reports to /sdcard/Nestbox/logs when a boot fails. */
    val saveBootLogs: Boolean = true,
    /** Android Go settings, smaller app heaps and fewer cached apps in Modern guests. */
    val lowMemory: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _settings = MutableStateFlow(
        prefs.getString("app", null)?.let { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() }
            ?: AppSettings()
    )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(change: (AppSettings) -> AppSettings) {
        val n = change(_settings.value)
        _settings.value = n
        prefs.edit().putString("app", json.encodeToString(AppSettings.serializer(), n)).apply()
    }
}

/**
 * Xiaomi setup steps the phone cannot report (autostart on some builds, Lock in Recents)
 * plus the process limit, which the pairing flow sets after it verifies the change.
 */
class SetupStore(context: Context) {
    private val prefs = context.getSharedPreferences("setup", Context.MODE_PRIVATE)
    private val _done = MutableStateFlow(read())
    val done: StateFlow<Map<String, Boolean>> = _done.asStateFlow()

    private fun read() = KEYS.associateWith { prefs.getBoolean(it, false) }

    /** Re-reads flags written elsewhere (the pairing service). */
    fun refresh() {
        _done.value = read()
    }

    var finished: Boolean
        get() = prefs.getBoolean("finished", false)
        set(v) = prefs.edit().putBoolean("finished", v).apply()

    fun mark(key: String) = markAll(listOf(key))

    fun markAll(keys: List<String> = KEYS) {
        val e = prefs.edit()
        keys.forEach { e.putBoolean(it, true) }
        e.apply()
        _done.value = _done.value + keys.associateWith { true }
    }

    companion object {
        val KEYS = listOf("autostart", "battery", "recents", "popup", "processes")
    }
}
