package com.sameerasw.island.plugins.notifications

import androidx.compose.runtime.mutableStateMapOf
import com.sameerasw.island.R

data class SummaryChip(val icon: Int, val label: Int, val count: Int, val urgent: Boolean = false)

data class ShadeSummary(val text: String, val chips: List<SummaryChip>, val stale: Boolean, val ai: Boolean = false)

object ShadeSummaries {
    val summaries = mutableStateMapOf<String, ShadeSummary>()

    fun update(key: String, packageName: String, lines: List<Pair<String, String>>) {
        summaries[key] = counted(packageName, lines)
    }

    fun retain(keys: Set<String>) {
        (summaries.keys - keys).forEach { summaries.remove(it) }
    }

    fun clear() = summaries.clear()

    private val PULL = Regex("pull request|\\bPR\\b|\\bPR #", RegexOption.IGNORE_CASE)
    private val ISSUE = Regex("\\bissue", RegexOption.IGNORE_CASE)
    private val REVIEW = Regex("\\breview", RegexOption.IGNORE_CASE)
    private val MENTION = Regex("mentioned|replied|assigned you", RegexOption.IGNORE_CASE)
    private val URGENT = Regex("urgent|asap|action required|critical|security|failed|failing", RegexOption.IGNORE_CASE)

    // Pull requests and the like only mean something for GitHub
    private fun kindsFor(packageName: String): List<Kind> = when (packageName) {
        "com.github.android" -> KINDS
        "com.reddit.frontpage" -> KINDS.filter { it.pattern === MENTION }
        else -> KINDS.filter { it.pattern === URGENT || it.pattern === MENTION }
    }

    private fun counted(packageName: String, lines: List<Pair<String, String>>): ShadeSummary {
        val texts = lines.map { "${it.first} ${it.second}" }
        val chips = kindsFor(packageName).mapNotNull { kind ->
            val count = texts.count { kind.pattern.containsMatchIn(it) }
            if (count > 0) SummaryChip(kind.icon, kind.label, count, kind.pattern === URGENT) else null
        }
        return ShadeSummary("", chips, stale = false)
    }

    private class Kind(val pattern: Regex, val icon: Int, val label: Int)

    private val KINDS by lazy {
        listOf(
            Kind(URGENT, R.drawable.ic_octicon_urgent, R.string.island_summary_urgent),
            Kind(PULL, R.drawable.ic_octicon_pull_request, R.string.island_summary_pulls),
            Kind(ISSUE, R.drawable.ic_octicon_issue, R.string.island_summary_issues),
            Kind(REVIEW, R.drawable.ic_octicon_review, R.string.island_summary_reviews),
            Kind(MENTION, R.drawable.ic_octicon_mention, R.string.island_summary_mentions),
        )
    }
}
