package com.automaker.app.engine

import org.json.JSONObject

enum class LifecycleMode { AUTO, ON, OFF }

data class AdvancedOptions(
    val retentionMs: Int = 600_000,
    val resume: Boolean = true,
    val keepAwake: Boolean = true,
    val dim: Boolean = true,
    val chargingOnly: Boolean = false,
    val lifecycle: LifecycleMode = LifecycleMode.AUTO,
    val label: String = "",
    val suffix: String = PackageNames.SUFFIX,
    val debug: Boolean = false,
    val verbose: Boolean = false,
    val lifecycleLog: Boolean = false,
    val displayLog: Boolean = false,
) {
    fun validate(rename: Boolean) {
        require(retentionMs in durations) { "Choose a valid session timeout." }
        require(label.length <= 64 && label.none { it.isISOControl() }) { "Use an app name of up to 64 characters." }
        if (rename) require(suffix.length <= 48 && suffixPattern.matches(suffix)) {
            "Start each suffix segment with a dot and a letter, for example .patched2"
        }
    }

    fun runtime() = JSONObject()
        .put("retentionMs", retentionMs).put("resume", resume)
        .put("keepAwake", keepAwake).put("dim", dim).put("chargingOnly", chargingOnly)
        .put("verbose", verbose).put("lifecycleLog", lifecycleLog).put("displayLog", displayLog)

    fun profile() = runtime().put("label", label).put("suffix", suffix)
        .put("debug", debug).put("lifecycle", lifecycle.name)

    companion object {
        val durations = listOf(0, 1500, 30_000, 60_000, 300_000, 600_000, 900_000, 1_800_000)
        private val suffixPattern = Regex("""(\.[A-Za-z][A-Za-z0-9_]*)+""")
        fun from(json: JSONObject) = AdvancedOptions(
            json.optInt("retentionMs", 600_000).takeIf { it in durations } ?: 600_000,
            json.optBoolean("resume", true), json.optBoolean("keepAwake", true),
            json.optBoolean("dim", true), json.optBoolean("chargingOnly"),
            LifecycleMode.values().firstOrNull { it.name == json.optString("lifecycle") } ?: LifecycleMode.AUTO,
            json.optString("label", ""), json.optString("suffix", PackageNames.SUFFIX),
            json.optBoolean("debug"), json.optBoolean("verbose"),
            json.optBoolean("lifecycleLog"), json.optBoolean("displayLog"),
        )
    }
}
