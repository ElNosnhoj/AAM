package com.automaker.app

import android.content.Context
import android.view.View
import androidx.core.widget.doAfterTextChanged
import com.automaker.app.databinding.AdvancedOptionsBinding
import com.automaker.app.engine.AdvancedOptions
import com.automaker.app.engine.LifecycleMode
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import rikka.shizuku.Shizuku

class AdvancedPanel(
    private val ui: AdvancedOptionsBinding,
    private val rename: android.widget.CompoundButton,
    private val gamepad: android.widget.CompoundButton,
) {
    private val context = ui.root.context
    private val prefs = context.getSharedPreferences("conversion-options", Context.MODE_PRIVATE)
    private val timeLabels = listOf("Immediately", "1.5 seconds", "30 seconds", "1 minute", "5 minutes", "10 minutes", "15 minutes", "30 minutes")
    private val presets = linkedMapOf(
        "Test Lab 4" to AdvancedOptions(),
        "Original" to AdvancedOptions(retentionMs = 1500, resume = false, keepAwake = false),
        "Balanced" to AdvancedOptions(chargingOnly = true),
        "Battery saver" to AdvancedOptions(retentionMs = 30_000, keepAwake = false),
    )
    private var duration = 600_000
    private var mode = LifecycleMode.AUTO
    private var key: String? = null

    init {
        ui.root.visibility = View.VISIBLE
        ui.expand.setOnClickListener { expand(ui.panel.visibility != View.VISIBLE) }
        ui.duration.setOnClickListener {
            choose("Retain session for", timeLabels.drop(1), AdvancedOptions.durations.indexOf(duration) - 1) {
                duration = AdvancedOptions.durations[it + 1]
                refresh()
            }
        }
        ui.lifecycleMode.setOnClickListener {
            choose("Lifecycle compatibility", listOf("Auto", "On when both libraries are bundled", "Off"), mode.ordinal) {
                mode = LifecycleMode.values()[it]
                refresh()
            }
        }
        ui.preset.setOnClickListener {
            choose("Session and power preset", presets.keys.toList(), presets.keys.indexOf(presetName())) {
                applySession(presets.values.elementAt(it))
            }
        }
        listOf(ui.awake, ui.charging, ui.dim, ui.preserve, ui.resume, ui.verbose).forEach {
            it.setOnCheckedChangeListener { _, _ -> refresh() }
        }
        ui.suffix.doAfterTextChanged { refresh() }
        ui.restore.setOnClickListener {
            key?.let { prefs.edit().remove(it).apply() }
            applyProfile(null)
        }
        applyProfile(null)
    }

    private fun expand(visible: Boolean) {
        ui.panel.visibility = if (visible) View.VISIBLE else View.GONE
        ui.expand.text = if (visible) "Advanced options  −" else "Advanced options  +"
        if (visible) refreshStatus()
    }

    fun refreshStatus() {
        ui.shizukuStatus.text = "Shizuku in AAM · " + runCatching {
            when {
                !Shizuku.pingBinder() -> "Not running"
                Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED -> "Authorized"
                else -> "Permission required"
            }
        }.getOrDefault("Unavailable")
    }

    private fun choose(title: String, labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
        MaterialAlertDialogBuilder(context).setTitle(title)
            .setSingleChoiceItems(labels.toTypedArray(), selected) { dialog, index ->
                dialog.dismiss()
                onPick(index)
            }.setNegativeButton(android.R.string.cancel, null).show()
    }

    fun sync(navigation: Boolean) {
        if (rename.isChecked && ui.suffixBox.visibility == View.GONE) expand(true)
        val visibility = if (navigation) View.VISIBLE else View.GONE
        ui.navigationOptions.visibility = visibility
        ui.diagnostics.visibility = visibility
        refresh()
    }

    private fun presetName(): String {
        val selected = read()
        return presets.entries.firstOrNull { (_, option) ->
            option.retentionMs == selected.retentionMs && option.resume == selected.resume &&
                option.keepAwake == selected.keepAwake && option.dim == selected.dim &&
                option.chargingOnly == selected.chargingOnly
        }?.key ?: "Custom"
    }

    private fun refresh() {
        ui.duration.isEnabled = ui.preserve.isChecked
        ui.duration.text = "Retain for · " + timeLabels[AdvancedOptions.durations.indexOf(duration)]
        ui.resume.isEnabled = ui.preserve.isChecked
        ui.dim.isEnabled = ui.awake.isChecked
        ui.charging.isEnabled = ui.awake.isChecked
        ui.suffixBox.visibility = if (rename.isChecked) View.VISIBLE else View.GONE
        val suffix = ui.suffix.text.toString().trim()
        rename.text = "Install beside original ($suffix)"
        val preview = key?.takeUnless { it.startsWith("file:") }?.plus(suffix)
            ?: "Example: .patchedv2"
        if (ui.suffixBox.helperText != preview) ui.suffixBox.helperText = preview
        ui.lifecycleMode.text = "Lifecycle fix · " + mode.name.lowercase().replaceFirstChar { it.uppercase() }
        ui.preset.text = "Preset · " + presetName()
        ui.lifecycleLog.isEnabled = !ui.verbose.isChecked
        ui.displayLog.isEnabled = !ui.verbose.isChecked
    }

    fun read() = AdvancedOptions(
        retentionMs = if (ui.preserve.isChecked) duration else 0,
        resume = ui.resume.isChecked && ui.preserve.isChecked,
        keepAwake = ui.awake.isChecked,
        dim = ui.dim.isChecked,
        chargingOnly = ui.charging.isChecked,
        lifecycle = mode,
        label = ui.label.text.toString().trim(),
        suffix = ui.suffix.text.toString().trim(),
        debug = ui.debug.isChecked,
        verbose = ui.verbose.isChecked,
        lifecycleLog = ui.lifecycleLog.isChecked,
        displayLog = ui.displayLog.isChecked,
    )

    private fun applySession(options: AdvancedOptions) {
        duration = options.retentionMs.takeIf { it > 0 } ?: 600_000
        ui.preserve.isChecked = options.retentionMs > 0
        ui.resume.isChecked = options.resume
        ui.awake.isChecked = options.keepAwake
        ui.dim.isChecked = options.dim
        ui.charging.isChecked = options.chargingOnly
        refresh()
    }

    private fun applyProfile(json: JSONObject?) {
        val options = json?.let { AdvancedOptions.from(it) } ?: AdvancedOptions()
        mode = options.lifecycle
        ui.label.setText(options.label)
        ui.suffix.setText(options.suffix)
        ui.debug.isChecked = options.debug
        ui.verbose.isChecked = options.verbose
        ui.lifecycleLog.isChecked = options.lifecycleLog
        ui.displayLog.isChecked = options.displayLog
        ui.remember.isChecked = json?.optBoolean("remember") == true
        rename.isChecked = json?.optBoolean("rename") == true
        gamepad.isChecked = json?.optBoolean("gamepad") == true
        applySession(options)
        ui.profile.text = when {
            key == null -> "Select an app to save settings."
            key!!.startsWith("file:") -> "Saved for this file when conversion starts."
            else -> "Saved for $key when conversion starts."
        }
        ui.remember.isEnabled = key != null
    }

    fun select(id: String?) {
        val previous = key
        key = id
        val json = id?.let { prefs.getString(it, null) }?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (json != null || previous != null || id == null) applyProfile(json)
        else {
            ui.remember.isEnabled = true
            ui.profile.text = if (id.startsWith("file:")) "Settings apply to this file." else "Settings apply to $id."
        }
        refresh()
        if (json != null) expand(true)
    }

    fun snapshot(): JSONObject = read().profile().put("rename", rename.isChecked)
        .put("gamepad", gamepad.isChecked).put("remember", ui.remember.isChecked)
        .put("expanded", ui.panel.visibility == View.VISIBLE)

    fun restore(id: String?, snapshot: JSONObject) {
        key = id
        applyProfile(snapshot)
        expand(snapshot.optBoolean("expanded"))
    }

    fun commit() {
        val id = key ?: return
        if (ui.remember.isChecked) prefs.edit().putString(id, snapshot().toString()).apply()
        else prefs.edit().remove(id).apply()
    }

    fun showError() { expand(true) }
}
