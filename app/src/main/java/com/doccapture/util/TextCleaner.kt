package com.doccapture.util

object TextCleaner {

    fun clean(rawText: String): String {
        if (rawText.isBlank()) return ""

        return rawText
            // Normalize whitespace
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            // Remove junk characters
            .replace(Regex("[^\n\\p{Print}\\p{L}\\p{N}\\p{P}\\p{Z}]"), "")
            // Collapse multiple spaces into one
            .replace(Regex(" {2,}"), " ")
            // Merge broken lines that are part of the same sentence
            .split("\n")
            .fold(mutableListOf<String>()) { lines, current ->
                val trimmed = current.trim()
                if (trimmed.isEmpty()) {
                    // Preserve paragraph breaks (empty lines)
                    lines.add("")
                } else if (lines.isNotEmpty() && lines.last().isNotEmpty() && shouldMerge(lines.last(), trimmed)) {
                    // Merge with previous line
                    lines[lines.lastIndex] = lines.last() + " " + trimmed
                } else {
                    lines.add(trimmed)
                }
                lines
            }
            // Remove excessive blank lines (max 1 between sections)
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun shouldMerge(previous: String, current: String): Boolean {
        // Don't merge if current line looks like a new section
        if (current.startsWith("•") || current.startsWith("-") || current.startsWith("*")) return false
        if (current.matches(Regex("^\\d+[.):]\\s.*"))) return false  // numbered list
        if (current.first().isUpperCase() && previous.endsWith(".")) return false  // new sentence after period

        // Don't merge if previous line looks like a title (short + no punctuation)
        if (previous.length < 40 && !previous.endsWith(",") && !previous.endsWith("-")) return false

        // Merge if previous line doesn't end with sentence-ending punctuation
        val lastChar = previous.last()
        return lastChar != '.' && lastChar != ':' && lastChar != '!' && lastChar != '?'
    }
}