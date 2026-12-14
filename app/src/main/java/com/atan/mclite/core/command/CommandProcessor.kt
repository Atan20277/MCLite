package com.atan.mclite.core.command

import com.atan.mclite.core.content.ContentType
import com.atan.mclite.core.model.AppSection

enum class CommandActionType {
    NONE,
    CLEAR_CONSOLE,
    OPEN_SECTION,
    SELECT_INSTANCE,
    REFRESH_STATUS,
    PREFLIGHT_LAUNCH,
    INSTALL_VERSION,
    MANAGE_CONTENT
}

enum class CommandStatus(val label: String) {
    SUCCESS("OK"),
    ERROR("ERR"),
    BLOCKED("BLOCKED"),
    NOT_IMPLEMENTED("NOTIMPL")
}

data class CommandAction(
    val type: CommandActionType = CommandActionType.NONE,
    val section: AppSection? = null,
    val target: String? = null
)

data class CommandResult(
    val status: CommandStatus,
    val lines: List<String>,
    val action: CommandAction = CommandAction(),
    val normalizedCommand: String = "",
    val commandName: String = ""
) {
    val isSuccess: Boolean get() = status == CommandStatus.SUCCESS
}

class CommandProcessor(
    private val appVersion: String,
    private val appId: String
) {
    fun execute(raw: String, knownInstanceNames: List<String>): CommandResult {
        val input = raw.trim()
        if (input.isEmpty()) {
            return CommandResult(
                status = CommandStatus.ERROR,
                lines = listOf("Empty command. Type 'help' for available commands."),
                normalizedCommand = "",
                commandName = ""
            )
        }

        val parts = input.split(Regex("\\s+"))
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)

        return when (cmd) {
            "help" -> CommandResult(
                status = CommandStatus.SUCCESS,
                lines = listOf(
                    "Available commands:",
                    "help                 - show this help",
                    "version              - show app version",
                    "status               - refresh/show status summary",
                    "clear                - clear command output",
                    "echo <text>          - print text",
                    "open <section>       - open section (type 'open' alone for the list)",
                    "select <item>        - select known instance by name",
                    "install <version>    - download/verify game files for selected instance",
                    "content <type> <op> - manage mods/resourcepacks/shaderpacks (list/enable/disable/delete)",
                    "preflight            - show launch validation checks (no launch performed)",
                    "launch               - BLOCKED (not implemented; no fake launch)"
                ),
                normalizedCommand = input,
                commandName = cmd
            )

            "version" -> CommandResult(
                status = CommandStatus.SUCCESS,
                lines = listOf("MCLite $appVersion ($appId)"),
                normalizedCommand = input,
                commandName = cmd
            )

            "status" -> CommandResult(
                status = CommandStatus.SUCCESS,
                lines = listOf("Status refreshed. See Dashboard for current values and sources."),
                action = CommandAction(CommandActionType.REFRESH_STATUS),
                normalizedCommand = input,
                commandName = cmd
            )

            "clear" -> CommandResult(
                status = CommandStatus.SUCCESS,
                lines = emptyList(),
                action = CommandAction(CommandActionType.CLEAR_CONSOLE),
                normalizedCommand = input,
                commandName = cmd
            )

            "echo" -> {
                val text = args.joinToString(" ")
                if (text.isBlank()) {
                    CommandResult(CommandStatus.ERROR, listOf("Usage: echo <text>"), normalizedCommand = input, commandName = cmd)
                } else {
                    CommandResult(CommandStatus.SUCCESS, listOf(text), normalizedCommand = input, commandName = cmd)
                }
            }

            "open" -> {
                val target = args.firstOrNull()?.lowercase()
                val section = target?.let { AppSection.fromKey(it) }
                if (section == null) {
                    CommandResult(
                        status = CommandStatus.ERROR,
                        lines = listOf(
                            "Usage: open <section>",
                            "Sections: ${AppSection.entries.joinToString(", ") { it.key }}"
                        ),
                        normalizedCommand = input,
                        commandName = cmd
                    )
                } else {
                    CommandResult(
                        status = CommandStatus.SUCCESS,
                        lines = listOf("Opened section: ${section.label}"),
                        action = CommandAction(CommandActionType.OPEN_SECTION, section = section),
                        normalizedCommand = input,
                        commandName = cmd
                    )
                }
            }

            "select" -> {
                val target = args.joinToString(" ").trim()
                if (target.isEmpty()) {
                    CommandResult(CommandStatus.ERROR, listOf("Usage: select <item>"), normalizedCommand = input, commandName = cmd)
                } else {
                    val match = knownInstanceNames.firstOrNull { it.equals(target, ignoreCase = true) }
                    if (match == null) {
                        CommandResult(
                            status = CommandStatus.ERROR,
                            lines = listOf(
                                "Instance not found: '$target'",
                                if (knownInstanceNames.isEmpty()) "No instances available (empty state)." else "Known instances: ${knownInstanceNames.joinToString(", ")}"
                            ),
                            normalizedCommand = input,
                            commandName = cmd
                        )
                    } else {
                        CommandResult(
                            status = CommandStatus.SUCCESS,
                            lines = listOf("Selected instance: $match"),
                            action = CommandAction(CommandActionType.SELECT_INSTANCE, target = match),
                            normalizedCommand = input,
                            commandName = cmd
                        )
                    }
                }
            }

            "install" -> {
                val target = args.joinToString(" ").trim()
                if (target.isEmpty()) {
                    CommandResult(CommandStatus.ERROR, listOf("Usage: install <version-id>"), normalizedCommand = input, commandName = cmd)
                } else {
                    CommandResult(
                        status = CommandStatus.SUCCESS,
                        lines = listOf("Install requested for '$target'. Network download + SHA-1 verification started."),
                        action = CommandAction(CommandActionType.INSTALL_VERSION, target = target),
                        normalizedCommand = input,
                        commandName = cmd
                    )
                }
            }

            "content" -> {
                val typeKey = args.getOrNull(0)?.lowercase().orEmpty()
                val operation = args.getOrNull(1)?.lowercase().orEmpty()
                val name = args.drop(2).joinToString(" ").trim()
                val validType = ContentType.fromKey(typeKey) != null
                val validOperation = operation in setOf("list", "enable", "disable", "delete")
                val needsName = operation != "list" && name.isNotEmpty()
                if (!validType || !validOperation || (operation != "list" && !needsName)) {
                    CommandResult(
                        status = CommandStatus.ERROR,
                        lines = listOf(
                            "Usage: content <mods|resourcepacks|shaderpacks> <list|enable|disable|delete> [file]",
                            "Types: ${ContentType.entries.joinToString(", ") { it.key }}"
                        ),
                        normalizedCommand = input,
                        commandName = cmd
                    )
                } else {
                    CommandResult(
                        status = CommandStatus.SUCCESS,
                        lines = listOf("Content command queued: $typeKey $operation ${if (operation == "list") "" else name}".trim()),
                        action = CommandAction(CommandActionType.MANAGE_CONTENT, target = listOf(typeKey, operation, name).joinToString("|")),
                        normalizedCommand = input,
                        commandName = cmd
                    )
                }
            }

            "preflight" -> CommandResult(
                status = CommandStatus.NOT_IMPLEMENTED,
                lines = listOf("Launch preflight available in Diagnostics view. Real launch is NOT IMPLEMENTED."),
                action = CommandAction(CommandActionType.PREFLIGHT_LAUNCH),
                normalizedCommand = input,
                commandName = cmd
            )

            "launch" -> CommandResult(
                status = CommandStatus.BLOCKED,
                lines = listOf(
                    "BLOCKED/NOT IMPLEMENTED: game launch is disabled.",
                    "Reason: no verified Minecraft Java launch pipeline on Android in this milestone."
                ),
                normalizedCommand = input,
                commandName = cmd
            )

            else -> CommandResult(
                status = CommandStatus.ERROR,
                lines = listOf("Unknown command: '$cmd'. Type 'help' for available commands."),
                normalizedCommand = input,
                commandName = cmd
            )
        }
    }

    fun suggestions(raw: String, knownInstanceNames: List<String>): List<String> {
        val input = raw.trimStart()
        if (input.isEmpty()) return COMMANDS.take(4)
        val parts = input.split(Regex("\\s+"), limit = 2)
        val cmd = parts.first().lowercase()
        if (parts.size == 1 && !raw.endsWith(" ")) {
            return COMMANDS.filter { it.startsWith(cmd) }.take(5)
        }
        return when (cmd) {
            "open" -> {
                val arg = parts.getOrNull(1)?.lowercase().orEmpty()
                AppSection.entries.map { "open ${it.key}" }.filter { it.startsWith("open $arg") }.take(6)
            }
            "select" -> {
                val arg = parts.getOrNull(1).orEmpty()
                knownInstanceNames.map { "select $it" }.filter { it.lowercase().startsWith("select ${arg.lowercase()}") }.take(5)
            }
            "echo" -> if (parts.size == 1) listOf("echo ") else emptyList()
            else -> emptyList()
        }
    }

    companion object {
        val COMMANDS: List<String> = listOf("help", "version", "status", "clear", "echo", "open", "select", "install", "content", "preflight", "launch")
    }
}
