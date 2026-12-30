package io.github.xavierro.helloclaude

/** Une section « ## 0.7.0 (date) » de CHANGELOG.md. */
data class Release(val version: String, val date: String, val changes: List<String>)

fun parseChangelog(text: String): List<Release> =
    text.split(Regex("(?m)^## ")).drop(1).map { section ->
        val lines = section.lines()
        val title = lines.first().trim()
        Release(
            version = title.substringBefore(' '),
            date = title.substringAfter(' ', "").trim().removeSurrounding("(", ")"),
            changes = lines.filter { it.startsWith("- ") }.map { it.removePrefix("- ").trim() }
        )
    }
