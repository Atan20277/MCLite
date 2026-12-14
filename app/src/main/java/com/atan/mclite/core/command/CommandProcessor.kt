package com.atan.mclite.core.command

import com.atan.mclite.core.model.AppSection

enum class CommandActionType {
    NONE,
    CLEAR_CONSOLE,
    OPEN_SECTION,
    SELECT_INSTANCE,
    REFRESH_STATUS
}

data class CommandAction(
    val type: CommandActionType = CommandActionType.NONE,
    val section: AppSection? = null,
    val target: String? = null
)

data class CommandResult(
    val ok: Boolean,
    val lines: List<String>,
    val action: CommandAction = CommandAction()
)

class CommandProcessor(
    private val appVersion: String,
    private val appId: String
) {
    fun execute(raw: String, knownInstanceNames: List<String>): CommandResult {
        val input = raw.trim()
        if (input.isEmpty()) {
            return CommandResult(false, listOf("Empty command. Type 'help' for available commands."))
        }

        val parts = input.split(Regex("\\s+"))
        val cmd = parts.first().lowercase()
        val args = parts.drop(1)

        return when (cmd) {
            "help" -> CommandResult(
                ok = true,
                lines = listOf(
                    "Available commands:",
                    "help                 - show this help",
                    "version              - show app version",
                    "status               - refresh/show status summary",
                    "clear                - clear command output",
                    "echo <text>          - print text",
                    "open <section>       - open section (home/instances/graphics/controls/extensions/diagnostics/settings/about)",
                    "select <item>        - select known instance by name",
                    "launch               - NOT IMPLEMENTED (disabled by policy)"
                )
            )

            "version" -> CommandResult(
                ok = true,
                lines = listOf("MCLite $appVersion ($appId)")
            )

            "status" -> CommandResult(
                ok = true,
                lines = listOf("Status refreshed. See Dashboard for current values and sources."),
                action = CommandAction(CommandActionType.REFRESH_STATUS)
            )

            "clear" -> CommandResult(
                ok = true,
                lines = emptyList(),
                action = CommandAction(CommandActionType.CLEAR_CONSOLE)
            )

            "echo" -> {
                val text = args.joinToString(" ")
                if (text.isBlank()) {
                    CommandResult(false, listOf("Usage: echo <text>"))
                } else {
                    CommandResult(true, listOf(text))
                }
            }

            "open" -> {
                val target = args.firstOrNull()?.lowercase()
                val section = target?.let { AppSection.fromKey(it) }
                if (section == null) {
                    CommandResult(
                        false,
                        listOf(
                            "Usage: open <section>",
                            "Sections: ${AppSection.entries.joinToString(", ") { it.key }}"
                        )
                    )
                } else {
                    CommandResult(
                        true,
                        lines = listOf("Opened section: ${section.label}"),
                        action = CommandAction(CommandActionType.OPEN_SECTION, section = section)
                    )
                }
            }

            "select" -> {
                val target = args.joinToString(" ").trim()
                if (target.isEmpty()) {
                    CommandResult(false, listOf("Usage: select <item>"))
                } else {
                    val match = knownInstanceNames.firstOrNull { it.equals(target, ignoreCase = true) }
                    if (match == null) {
                        CommandResult(
                            false,
                            listOf(
                                "Instance not found: '$target'",
                                if (knownInstanceNames.isEmpty()) "No instances available (empty state)." else "Known instances: ${knownInstanceNames.joinToString(", ")}"
                            )
                        )
                    } else {
                        CommandResult(
                            true,
                            lines = listOf("Selected instance: $match"),
                            action = CommandAction(CommandActionType.SELECT_INSTANCE, target = match)
                        )
                    }
                }
            }

            "launch" -> CommandResult(
                ok = false,
                lines = listOf("NOT IMPLEMENTED: game launch is disabled in M1 (no fake launch).")
            )

            else -> CommandResult(
                ok = false,
                lines = listOf("Unknown command: '$cmd'. Type 'help' for available commands.")
            )
        }
    }
}
