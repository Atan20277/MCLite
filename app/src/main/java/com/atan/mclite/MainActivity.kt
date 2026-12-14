package com.atan.mclite

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.atan.mclite.core.command.CommandActionType
import com.atan.mclite.core.content.ContentManager
import com.atan.mclite.core.content.ContentType
import com.atan.mclite.core.command.CommandProcessor
import com.atan.mclite.core.command.CommandStatus
import com.atan.mclite.core.dashboard.DashboardProvider
import com.atan.mclite.core.model.AppSection
import com.atan.mclite.core.model.ConsoleLine
import com.atan.mclite.core.auth.AuthManager
import com.atan.mclite.core.auth.AuthState
import com.atan.mclite.core.instance.InstanceRepository
import com.atan.mclite.core.launch.LaunchValidator
import com.atan.mclite.core.minecraft.MinecraftInstallService
import com.atan.mclite.core.minecraft.PlatformProfile
import com.atan.mclite.core.model.InstanceStatus
import com.atan.mclite.core.network.UrlConnectionFetcher
import com.atan.mclite.core.model.InstanceConfig
import com.atan.mclite.core.runtime.RuntimeManager
import com.atan.mclite.core.settings.AccentColor
import com.atan.mclite.core.settings.LauncherSettings
import com.atan.mclite.core.settings.SettingsRepository
import com.atan.mclite.databinding.ActivityMainBinding
import java.io.File
import java.io.IOException
import com.atan.mclite.ui.InstanceAdapter

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var settings: LauncherSettings
    private lateinit var dashboardProvider: DashboardProvider
    private lateinit var commandProcessor: CommandProcessor
    private lateinit var instanceAdapter: InstanceAdapter
    private lateinit var instanceRepo: InstanceRepository
    private lateinit var authManager: AuthManager
    private lateinit var runtimeManager: RuntimeManager
    private lateinit var launchValidator: LaunchValidator
    private lateinit var installService: MinecraftInstallService
    private lateinit var contentManager: ContentManager

    private var currentSection: AppSection = AppSection.HOME
    private val consoleLines = mutableListOf<ConsoleLine>()
    private val commandHistory = ArrayDeque<String>()
    private var historyIndex = -1
    private val navButtons = linkedMapOf<AppSection, Button>()

    private val instances = mutableListOf<InstanceConfig>()
    private var selectedInstanceName: String? = null
    private var installRunning = false
    private var installStatusText = "No install has been started."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsRepo = SettingsRepository(this)
        settings = settingsRepo.load()
        dashboardProvider = DashboardProvider()
        commandProcessor = CommandProcessor(BuildConfig.VERSION_NAME, BuildConfig.APPLICATION_ID)
        instanceRepo = InstanceRepository(this)
        authManager = AuthManager(this)
        runtimeManager = RuntimeManager(android.os.Build.SUPPORTED_ABIS.toList(), false)
        launchValidator = LaunchValidator()
        installService = MinecraftInstallService(
            UrlConnectionFetcher(),
            File(filesDir, "instances"),
            File(filesDir, "cache/version_manifest_v2.json")
        )
        contentManager = ContentManager(File(filesDir, "instances"))
        instances.addAll(instanceRepo.load())

        setupNav()
        setupInstances()
        setupConsoleInput()
        setupSettingsControls()
        applySettingsToUi()
        renderDashboard()
        openSection(AppSection.HOME, log = false)

        appendConsole("SYS", "MCLite ${BuildConfig.VERSION_NAME} ready. Type 'help'.")
        appendConsole("SYS", "Build/test verification: GitHub Actions only. No fake launch/renderer.")
        renderSuggestions("")
    }

    private fun setupNav() {
        AppSection.entries.forEach { section ->
            val button = Button(this).apply {
                text = section.label
                isAllCaps = false
                typeface = android.graphics.Typeface.MONOSPACE
                textSize = 11f
                minHeight = 0
                minimumHeight = 0
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    maybeHaptic(it)
                    openSection(section, log = true)
                }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            binding.navContainer.addView(button, lp)
            navButtons[section] = button
        }
        updateNavSelection()
    }

    private fun setupInstances() {
        instanceAdapter = InstanceAdapter { entry ->
            maybeHaptic(binding.instancesRecycler)
            selectInstance(entry.name, fromUser = true)
        }
        binding.instancesRecycler.layoutManager = LinearLayoutManager(this)
        binding.instancesRecycler.adapter = instanceAdapter
        binding.createInstanceButton.setOnClickListener {
            val name = "instance-${instances.size + 1}"
            val created = instanceRepo.create(name)
            instances.add(created)
            selectedInstanceName = created.name
            refreshInstancesUi()
            renderDashboard()
            appendConsole(CommandStatus.SUCCESS.label, "Created local instance: ${created.name} (no Minecraft files installed)")
        }
        binding.deleteInstanceButton.setOnClickListener {
            val selected = instances.firstOrNull { it.name == selectedInstanceName }
            if (selected == null) {
                appendConsole(CommandStatus.ERROR.label, "No instance selected.")
            } else {
                instanceRepo.delete(selected.id)
                instances.removeAll { it.id == selected.id }
                selectedInstanceName = null
                refreshInstancesUi()
                renderDashboard()
                appendConsole(CommandStatus.SUCCESS.label, "Deleted instance: ${selected.name}")
            }
        }
        binding.duplicateInstanceButton.setOnClickListener {
            val selected = instances.firstOrNull { it.name == selectedInstanceName }
            if (selected == null) {
                appendConsole(CommandStatus.ERROR.label, "No instance selected.")
            } else {
                val copy = instanceRepo.duplicate(selected.id)
                if (copy != null) {
                    instances.add(copy)
                    selectedInstanceName = copy.name
                    refreshInstancesUi()
                    renderDashboard()
                    appendConsole(CommandStatus.SUCCESS.label, "Duplicated instance: ${copy.name}")
                } else {
                    appendConsole(CommandStatus.ERROR.label, "Duplicate failed.")
                }
            }
        }
        refreshInstancesUi()
    }

    private fun setupConsoleInput() {
        binding.commandRunButton.setOnClickListener {
            maybeHaptic(it)
            runCommandFromInput()
        }
        binding.commandInput.setOnEditorActionListener { _, actionId, event ->
            val isEnter = actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isEnter) {
                runCommandFromInput()
                true
            } else {
                false
            }
        }
        binding.commandInput.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    recallHistory(-1); true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    recallHistory(1); true
                }
                KeyEvent.KEYCODE_TAB -> {
                    applyFirstSuggestion(); true
                }
                else -> false
            }
        }
        binding.commandInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderSuggestions(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupSettingsControls() {
        binding.fontSizeSeek.max = LauncherSettings.MAX_FONT_SP - LauncherSettings.MIN_FONT_SP
        binding.fontSizeSeek.progress = settings.terminalFontSizeSp - LauncherSettings.MIN_FONT_SP
        binding.fontSizeSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                settings = settings.copy(terminalFontSizeSp = LauncherSettings.MIN_FONT_SP + progress)
                persistAndApplySettings("Font size saved.")
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.accentGroup.setOnCheckedChangeListener { _, checkedId ->
            val accent = when (checkedId) {
                R.id.accentCyan -> AccentColor.CYAN
                R.id.accentAmber -> AccentColor.AMBER
                R.id.accentMono -> AccentColor.MONOCHROME
                else -> AccentColor.GREEN
            }
            if (accent != settings.accentColor) {
                settings = settings.copy(accentColor = accent)
                persistAndApplySettings("Accent color saved.")
            }
        }

        binding.hapticsSwitch.setOnCheckedChangeListener { view, isChecked ->
            if (settings.hapticFeedback != isChecked) {
                settings = settings.copy(hapticFeedback = isChecked)
                persistAndApplySettings("Haptic feedback setting saved.")
                if (isChecked) maybeHaptic(view)
            }
        }

        binding.animationsSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (settings.uiAnimationsEnabled != isChecked) {
                settings = settings.copy(uiAnimationsEnabled = isChecked)
                persistAndApplySettings("UI animation setting saved.")
                applyAnimationSetting()
            }
        }
    }

    private fun persistAndApplySettings(message: String) {
        settingsRepo.save(settings)
        applySettingsToUi()
        binding.settingsSavedText.text = "$message (stored in SharedPreferences)"
    }

    private fun applySettingsToUi() {
        val accent = settings.accentColor.argb.toInt()
        binding.logoText.setTextColor(accent)
        binding.sectionTitle.setTextColor(accent)
        binding.consoleTitle.setTextColor(accent)
        binding.commandInput.backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
        binding.commandRunButton.setTextColor(accent)

        val sp = settings.terminalFontSizeSp.toFloat()
        binding.statusText.textSize = sp
        binding.sectionBody.textSize = sp
        binding.consoleOutput.textSize = (sp - 1f).coerceAtLeast(10f)
        binding.commandInput.textSize = sp
        binding.instancesHint.textSize = (sp - 1f).coerceAtLeast(10f)
        binding.settingsSavedText.textSize = (sp - 2f).coerceAtLeast(10f)
        binding.commandHintText.textSize = (sp - 2f).coerceAtLeast(9f)

        when (settings.accentColor) {
            AccentColor.GREEN -> binding.accentGroup.check(R.id.accentGreen)
            AccentColor.CYAN -> binding.accentGroup.check(R.id.accentCyan)
            AccentColor.AMBER -> binding.accentGroup.check(R.id.accentAmber)
            AccentColor.MONOCHROME -> binding.accentGroup.check(R.id.accentMono)
        }
        if (binding.hapticsSwitch.isChecked != settings.hapticFeedback) binding.hapticsSwitch.isChecked = settings.hapticFeedback
        if (binding.animationsSwitch.isChecked != settings.uiAnimationsEnabled) binding.animationsSwitch.isChecked = settings.uiAnimationsEnabled
        binding.fontSizeValue.text = "${settings.terminalFontSizeSp} sp"
        val progress = settings.terminalFontSizeSp - LauncherSettings.MIN_FONT_SP
        if (binding.fontSizeSeek.progress != progress) binding.fontSizeSeek.progress = progress

        applyAnimationSetting()
        updateNavSelection()
        renderDashboard()
        renderSection()
        refreshInstancesUi()
        renderSuggestions(binding.commandInput.text?.toString().orEmpty())
    }

    private fun applyAnimationSetting() {
        val transition = if (settings.uiAnimationsEnabled) android.animation.LayoutTransition() else null
        binding.contentPanel.layoutTransition = transition
        binding.dashboardPanel.layoutTransition = if (settings.uiAnimationsEnabled) android.animation.LayoutTransition() else null
    }

    private fun renderDashboard() {
        val selected = instances.firstOrNull { it.name == selectedInstanceName }
        val lines = dashboardProvider.statusFields(selected).joinToString("\n") { field ->
            "- ${field.label}: ${field.value}\n  source: ${field.source}"
        }
        binding.statusText.text = lines
    }

    private fun openSection(section: AppSection, log: Boolean) {
        currentSection = section
        updateNavSelection()
        renderSection()
        if (log) appendConsole("NAV", "Opened ${section.label}")
    }

    private fun updateNavSelection() {
        val accent = settings.accentColor.argb.toInt()
        navButtons.forEach { (section, button) ->
            val selected = section == currentSection
            button.setTextColor(if (selected) accent else 0xFFD6D6D6.toInt())
            button.alpha = if (selected) 1f else 0.82f
            button.isSelected = selected
        }
    }

    private fun renderSection() {
        binding.sectionTitle.text = getString(R.string.section_title_format, currentSection.label)
        binding.genericScroll.isVisible = currentSection != AppSection.INSTANCES && currentSection != AppSection.SETTINGS
        binding.instancesPanel.isVisible = currentSection == AppSection.INSTANCES
        binding.settingsScroll.isVisible = currentSection == AppSection.SETTINGS

        when (currentSection) {
            AppSection.HOME -> binding.sectionBody.text = buildString {
                appendLine("MCLite Terminal Dashboard")
                appendLine()
                appendLine("Status: READY (UI shell)")
                appendLine("Source: local app state")
                appendLine()
                appendLine("Quick commands:")
                appendLine("- help")
                appendLine("- status")
                appendLine("- open instances")
                appendLine("- open settings")
                appendLine()
                appendLine("Notes:")
                appendLine("- No fake launch/renderer/runtime data.")
                appendLine("- Features not implemented are labeled clearly.")
            }
            AppSection.INSTANCES -> refreshInstancesUi()
            AppSection.VERSIONS -> {
                val cached = installService.cachedManifest()
                binding.sectionBody.text = buildString {
                    appendLine("Minecraft Versions / Installer")
                    appendLine()
                    appendLine("Manifest source: ${MinecraftInstallService.MANIFEST_URL}")
                    appendLine("Cached manifest: ${if (cached != null) "${cached.versions.size} versions (latest ${cached.latestRelease})" else "none yet"}")
                    appendLine("Status: $installStatusText")
                    appendLine()
                    appendLine("Command: install <version-id>")
                    appendLine("Requires a selected instance. Downloads client/libraries/assets into the shared game root with SHA-1 verification.")
                    appendLine("Launch after install: NOT IMPLEMENTED (no verified Android Java runtime/native pipeline).")
                }
            }
            AppSection.RUNTIME -> {
                val info = runtimeManager.detect()
                binding.sectionBody.text = buildString {
                    appendLine("Java Runtime Manager")
                    appendLine()
                    runtimeManager.statusFields(info).forEach { appendLine("- ${it.label}: ${it.value} (source: ${it.source})") }
                }
            }
            AppSection.GRAPHICS -> binding.sectionBody.text = devBlock(
                "Graphics / Renderer Manager",
                "NOT IMPLEMENTED",
                "Renderer API, compatibility checks, and install flow are planned for M4. No renderer is bundled or faked in M1.x."
            )
            AppSection.LOADERS -> binding.sectionBody.text = devBlock(
                "Mod Loaders",
                "NOT IMPLEMENTED",
                "Fabric/Forge/NeoForge/Quilt installers and compatibility checks are not implemented in M2."
            )
            AppSection.MODS -> renderContentSection(ContentType.MOD)
            AppSection.RESOURCEPACKS -> renderContentSection(ContentType.RESOURCE_PACK)
            AppSection.SHADERPACKS -> renderContentSection(ContentType.SHADER_PACK)
            AppSection.CONTROLS -> binding.sectionBody.text = devBlock(
                "Custom Controls",
                "NOT IMPLEMENTED",
                "Touch control editor/mapping is planned for M6."
            )
            AppSection.EXTENSIONS -> binding.sectionBody.text = devBlock(
                "Extensions",
                "NOT IMPLEMENTED",
                "Extension API/manager is planned for M5. No extension loading in M1.x."
            )
            AppSection.DIAGNOSTICS -> binding.sectionBody.text = buildString {
                appendLine("Diagnostics")
                appendLine()
                appendLine("Status: DEVELOPMENT")
                appendLine("Source: Android Runtime.getRuntime() (sampled on refresh/event)")
                appendLine()
                appendLine("App heap (current): ${dashboardProvider.heapSnapshot()}")
                appendLine("CPU usage: NOT AVAILABLE (no reliable app CPU% method enabled)")
                val auth = authManager.status()
                appendLine("Account: ${auth.state} (source: local AuthManager; ${auth.detail})")
                appendLine()
                append("Full diagnostics/export pipeline is not implemented yet.")
            }
            AppSection.SETTINGS -> {
                binding.settingsSavedText.text = "Settings are persisted locally (SharedPreferences)."
            }
            AppSection.ABOUT -> binding.sectionBody.text = buildString {
                appendLine("MCLite")
                appendLine("Version: ${BuildConfig.VERSION_NAME}")
                appendLine("Package: ${BuildConfig.APPLICATION_ID}")
                appendLine("Branch target: main (feature PR workflow)")
                appendLine("Build verification: GitHub Actions only")
                appendLine()
                appendLine("M2 scope: real instance repository, runtime/auth diagnostics, manifest parser; launch pipeline remains NOT IMPLEMENTED.")
                appendLine("NOT IMPLEMENTED: Minecraft launch, Java runtime provisioning, renderer install/use, extension loading.")
                appendLine()
                append(getString(R.string.about_note))
            }
        }
    }

    private fun devBlock(title: String, status: String, detail: String): String = buildString {
        appendLine(title)
        appendLine()
        appendLine("Status: $status")
        appendLine("Source: M1 UI state / roadmap")
        appendLine()
        append(detail)
    }

    private fun refreshInstancesUi() {
        val selected = instances.firstOrNull { it.name == selectedInstanceName }
        binding.instancesHint.text = if (instances.isEmpty()) {
            "${getString(R.string.no_instances)}\nSource: local instance repository (no fake entries shown)."
        } else {
            "Instances: ${instances.size}. Source: local instance repository (JSON)."
        }
        instanceAdapter.submit(instances.toList(), selected?.name, settings.accentColor.argb.toInt())
    }

    private fun selectInstance(name: String, fromUser: Boolean) {
        val match = instances.firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (match == null) {
            appendConsole(CommandStatus.ERROR.label, "Cannot select '$name': instance not found.")
            return
        }
        selectedInstanceName = match.name
        renderDashboard()
        refreshInstancesUi()
        if (fromUser) appendConsole(CommandStatus.SUCCESS.label, "Selected instance: ${match.name}")
    }

    private fun runCommandFromInput() {
        val raw = binding.commandInput.text?.toString().orEmpty()
        if (raw.isBlank()) {
            appendConsole(CommandStatus.ERROR.label, "Empty command. Type 'help'.")
            return
        }
        appendConsole("CMD", raw)
        binding.commandInput.setText("")

        val result = commandProcessor.execute(raw, instances.map { it.name })
        result.lines.forEach { line -> appendConsole(result.status.label, line) }

        if (result.isSuccess && result.normalizedCommand.isNotBlank()) {
            pushHistory(result.normalizedCommand)
        }
        historyIndex = commandHistory.size

        when (result.action.type) {
            CommandActionType.NONE -> Unit
            CommandActionType.CLEAR_CONSOLE -> clearConsole()
            CommandActionType.OPEN_SECTION -> result.action.section?.let { openSection(it, log = false) }
            CommandActionType.SELECT_INSTANCE -> result.action.target?.let { selectInstance(it, fromUser = false) }
            CommandActionType.REFRESH_STATUS -> {
                renderDashboard()
                if (currentSection == AppSection.HOME || currentSection == AppSection.DIAGNOSTICS) renderSection()
            }
            CommandActionType.PREFLIGHT_LAUNCH -> {
                val selected = instances.firstOrNull { it.name == selectedInstanceName }
                val validation = launchValidator.validate(selected, authManager.status(), runtimeManager.detect())
                validation.checks.forEach { check ->
                    appendConsole(if (check.state.name == "PASS") CommandStatus.SUCCESS.label else CommandStatus.BLOCKED.label,
                        "${check.name}: ${check.detail}")
                }
                appendConsole(CommandStatus.BLOCKED.label, "canLaunch=${validation.canLaunch}; no process started")
            }
            CommandActionType.INSTALL_VERSION -> result.action.target?.let { startInstall(it) }
            CommandActionType.MANAGE_CONTENT -> result.action.target?.let { applyContentCommand(it) }
        }
        renderSuggestions("")
    }

    private fun startInstall(versionId: String) {
        if (installRunning) {
            appendConsole(CommandStatus.ERROR.label, "An install is already running.")
            return
        }
        val selected = instances.firstOrNull { it.name == selectedInstanceName }
        if (selected == null) {
            appendConsole(CommandStatus.ERROR.label, "Select an instance before installing.")
            return
        }
        installRunning = true
        installStatusText = "Installing $versionId..."
        appendConsole(CommandStatus.SUCCESS.label, "Install requested for $versionId (network + SHA-1 verification).")

        Thread {
            var ok = false
            var finalMessage = "Install ended without a result."
            try {
                val manifest = installService.fetchManifest()
                val version = manifest.versions.firstOrNull { it.id.equals(versionId, ignoreCase = true) }
                    ?: throw IOException("Version '$versionId' not found in Mojang manifest (${manifest.versions.size} entries).")
                val metadata = installService.fetchVersionMetadata(version)
                val platform = PlatformProfile("linux", primaryAbi(), android.os.Build.VERSION.RELEASE)
                var completed = 0
                val report = installService.install(metadata, platform, onProgress = { task, bytes, total ->
                    completed++
                    if (completed % 50 == 0) {
                        runOnUiThread {
                            installStatusText = "Installing $versionId: $completed files checked, current ${task.relativePath} ($bytes/$total)"
                            if (currentSection == AppSection.VERSIONS) renderSection()
                        }
                    }
                })
                ok = report.success
                finalMessage = if (ok) {
                    "Install complete for ${version.id}: ${report.installed} files verified, ${report.skippedVerified} already verified."
                } else {
                    "Install incomplete for ${version.id}: ${report.failures.size} failure(s). First: ${report.failures.first().reason}"
                }
                if (ok) {
                    val updated = selected.copy(
                        minecraftVersion = version.id,
                        status = InstanceStatus.READY,
                        notes = "Game files installed from Mojang endpoints and SHA-1 verified. Launch still NOT IMPLEMENTED."
                    )
                    instanceRepo.update(updated)
                    val index = instances.indexOfFirst { it.id == selected.id }
                    if (index >= 0) instances[index] = updated
                    runOnUiThread {
                        refreshInstancesUi()
                        renderDashboard()
                    }
                }
            } catch (e: Exception) {
                finalMessage = "Install failed: ${e.message ?: e::class.java.simpleName}"
            } finally {
                runOnUiThread {
                    installRunning = false
                    installStatusText = finalMessage
                    appendConsole(if (ok) CommandStatus.SUCCESS.label else CommandStatus.ERROR.label, finalMessage)
                    if (currentSection == AppSection.VERSIONS) renderSection()
                }
            }
        }.apply { name = "mclite-install" }.start()
    }

    private fun renderContentSection(type: ContentType) {
        val selected = instances.firstOrNull { it.name == selectedInstanceName }
        binding.sectionBody.text = buildString {
            appendLine("${type.key.uppercase()} — ${selected?.name ?: "NO INSTANCE SELECTED"}")
            appendLine()
            if (selected == null) {
                appendLine("Select an instance first. No content list is shown.")
            } else {
                val entries = contentManager.list(selected.id, type)
                appendLine("Files: ${entries.size} (source: local instance directory)")
                entries.forEach { entry ->
                    val flag = if (entry.enabled) "[ON]" else "[OFF]"
                    appendLine("- $flag ${entry.displayName} (${entry.sizeBytes} bytes)")
                }
                if (entries.isEmpty()) appendLine("No supported files found in ${type.folder}/.")
            }
            appendLine()
            appendLine("Commands: content ${type.key} list")
            appendLine("          content ${type.key} enable <file> | disable <file> | delete <file>")
            appendLine("Storage import: NOT IMPLEMENTED (place files in the instance directory).")
        }
    }

    private fun applyContentCommand(encoded: String) {
        val parts = encoded.split("|", limit = 3)
        val type = ContentType.fromKey(parts.getOrNull(0))
        val operation = parts.getOrNull(1)
        val name = parts.getOrNull(2).orEmpty()
        val selected = instances.firstOrNull { it.name == selectedInstanceName }
        if (type == null || operation == null || selected == null) {
            appendConsole(CommandStatus.ERROR.label, "Content command failed: select an instance and use a valid type/operation.")
            return
        }
        when (operation) {
            "list" -> {
                val entries = contentManager.list(selected.id, type)
                val summary = entries.joinToString(", ") { entry ->
                    (if (entry.enabled) "ON:" else "OFF:") + entry.displayName
                }
                appendConsole(CommandStatus.SUCCESS.label, "$type: ${entries.size} file(s) - $summary")
            }
            "enable", "disable", "delete" -> {
                val changed = when (operation) {
                    "enable" -> contentManager.setEnabled(selected.id, type, name, true)
                    "disable" -> contentManager.setEnabled(selected.id, type, name, false)
                    else -> contentManager.delete(selected.id, type, name)
                }
                appendConsole(
                    if (changed) CommandStatus.SUCCESS.label else CommandStatus.ERROR.label,
                    if (changed) "$operation ${type.key}: $name" else "File not found or operation failed: $name"
                )
            }
        }
        val section = when (type) {
            ContentType.MOD -> AppSection.MODS
            ContentType.RESOURCE_PACK -> AppSection.RESOURCEPACKS
            ContentType.SHADER_PACK -> AppSection.SHADERPACKS
        }
        if (currentSection == section) renderSection()
    }

    private fun primaryAbi(): String = when (android.os.Build.SUPPORTED_ABIS.firstOrNull()) {
        "arm64-v8a" -> "aarch64"
        "armeabi-v7a" -> "arm"
        else -> android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
    }

    private fun pushHistory(command: String) {
        if (commandHistory.lastOrNull() == command) return
        commandHistory.addLast(command)
        while (commandHistory.size > MAX_HISTORY) {
            commandHistory.removeFirst()
        }
    }

    private fun recallHistory(delta: Int) {
        if (commandHistory.isEmpty()) return
        val maxIndex = commandHistory.size
        if (historyIndex < 0 || historyIndex > maxIndex) historyIndex = maxIndex
        historyIndex = (historyIndex + delta).coerceIn(0, maxIndex)
        val text = if (historyIndex == maxIndex) "" else commandHistory.elementAt(historyIndex)
        binding.commandInput.setText(text)
        binding.commandInput.setSelection(binding.commandInput.text?.length ?: 0)
    }

    private fun renderSuggestions(raw: String) {
        val suggestions = commandProcessor.suggestions(raw, instances.map { it.name })
        binding.suggestionContainer.removeAllViews()
        suggestions.forEach { suggestion ->
            val chip = TextView(this).apply {
                text = suggestion
                typeface = android.graphics.Typeface.MONOSPACE
                textSize = 10f
                setPadding(dp(8), dp(6), dp(8), dp(6))
                setTextColor(settings.accentColor.argb.toInt())
                setBackgroundResource(R.drawable.panel_bg)
                setOnClickListener {
                    maybeHaptic(it)
                    binding.commandInput.setText(suggestion + if (suggestion.endsWith(" ")) "" else " ")
                    binding.commandInput.setSelection(binding.commandInput.text?.length ?: 0)
                    binding.commandInput.requestFocus()
                }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            binding.suggestionContainer.addView(chip, lp)
        }
        binding.suggestionScroll.isVisible = suggestions.isNotEmpty()
    }

    private fun applyFirstSuggestion() {
        val first = commandProcessor.suggestions(binding.commandInput.text?.toString().orEmpty(), instances.map { it.name }).firstOrNull() ?: return
        binding.commandInput.setText(first + if (first.endsWith(" ")) "" else " ")
        binding.commandInput.setSelection(binding.commandInput.text?.length ?: 0)
    }

    private fun appendConsole(prefix: String, message: String) {
        consoleLines.add(ConsoleLine(prefix, message))
        if (consoleLines.size > MAX_CONSOLE_LINES) {
            repeat(consoleLines.size - MAX_CONSOLE_LINES) { consoleLines.removeAt(0) }
        }
        binding.consoleOutput.text = consoleLines.joinToString("\n") { "[${it.prefix}] ${it.message}" }
        binding.consoleScroll.post { binding.consoleScroll.fullScroll(android.view.View.FOCUS_DOWN) }
    }

    private fun clearConsole() {
        consoleLines.clear()
        binding.consoleOutput.text = ""
    }

    private fun maybeHaptic(view: android.view.View) {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val MAX_HISTORY = 50
        private const val MAX_CONSOLE_LINES = 300
    }
}
