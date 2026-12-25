package com.example.data.agent

data class AgentProfile(
    val documentId: String,
    val fileName: String,
    val name: String,
    val description: String,
    val instructions: String,
    val sizeBytes: Long,
)

sealed class AgentLoadOutcome {
    data class Loaded(
        val agents: List<AgentProfile>,
        val skippedTooLargeNames: List<String> = emptyList(),
    ) : AgentLoadOutcome()

    data class NoHermesFolder(val reason: String) : AgentLoadOutcome()

    data class EmptyOrMissingAgentsFolder(
        val reason: String,
        val skippedTooLargeNames: List<String> = emptyList(),
    ) : AgentLoadOutcome()

    data class Error(val message: String) : AgentLoadOutcome()
}

object AgentMarkdownParser {
    const val MAX_AGENT_FILE_BYTES = 60L * 1024L // 60 KB (61,440 bytes)

    fun parse(
        fileName: String,
        rawMarkdown: String,
        documentId: String = "",
        sizeBytes: Long = 0L,
    ): AgentProfile {
        val normalized = rawMarkdown
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val lines = normalized.split('\n')
        val firstNonBlankIndex = lines.indexOfFirst { it.isNotBlank() }
        if (firstNonBlankIndex >= 0 && lines[firstNonBlankIndex].trim() == "---") {
            var closingIndex = -1
            for (i in (firstNonBlankIndex + 1) until lines.size) {
                if (lines[i].trim() == "---") {
                    closingIndex = i
                    break
                }
            }
            if (closingIndex > firstNonBlankIndex) {
                val frontmatterLines = lines.subList(firstNonBlankIndex + 1, closingIndex)
                val fields = parseFrontmatterFields(frontmatterLines)
                val body = if (closingIndex + 1 < lines.size) {
                    lines.subList(closingIndex + 1, lines.size).joinToString("\n").trim()
                } else {
                    ""
                }
                val parsedName = fields["name"]?.trim().orEmpty().ifBlank { fileName }
                val parsedDesc = fields["description"]?.trim().orEmpty()
                return AgentProfile(
                    documentId = documentId,
                    fileName = fileName,
                    name = parsedName,
                    description = parsedDesc,
                    instructions = body,
                    sizeBytes = sizeBytes,
                )
            }
        }

        // File without frontmatter: use file name as display name and full content as instructions
        return AgentProfile(
            documentId = documentId,
            fileName = fileName,
            name = fileName,
            description = "",
            instructions = normalized.trim(),
            sizeBytes = sizeBytes,
        )
    }

    private fun parseFrontmatterFields(lines: List<String>): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val colonIndex = trimmed.indexOf(':')
            if (colonIndex <= 0) continue
            val key = trimmed.substring(0, colonIndex).trim().lowercase()
            if (key != "name" && key != "description") continue
            val rawValue = trimmed.substring(colonIndex + 1).trim()
            result[key] = unquoteYamlValue(rawValue)
        }
        return result
    }

    private fun unquoteYamlValue(raw: String): String {
        if (raw.length >= 2) {
            val first = raw.first()
            val last = raw.last()
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                val inner = raw.substring(1, raw.length - 1)
                return if (first == '"') {
                    inner.replace("\\\"", "\"").replace("\\\\", "\\")
                } else {
                    inner.replace("''", "'").replace("\\'", "'")
                }
            }
        }
        return raw
    }
}
