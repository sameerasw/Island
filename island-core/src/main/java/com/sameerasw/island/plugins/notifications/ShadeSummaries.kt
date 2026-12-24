package com.sameerasw.island.plugins.notifications

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.runtime.mutableStateMapOf
import com.sameerasw.island.R
import com.sameerasw.island.SummaryWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SummaryChip(val icon: Int, val label: Int, val count: Int, val urgent: Boolean = false)

data class ShadeSummary(val text: String, val chips: List<SummaryChip>, val stale: Boolean, val ai: Boolean = false)

object ShadeSummaries {
    private const val SETTLE_MS = 30_000L
    private const val BUSY_SETTLE_MS = 60_000L
    private const val GROUP_INTERVAL_MS = 5 * 60_000L

    private class Group {
        var signature = 0
        var changes = 0
        var lastRun = 0L
        var job: Job? = null
    }

    val summaries = mutableStateMapOf<String, ShadeSummary>()
    private val groups = HashMap<String, Group>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Counts show at once. A written summary waits for the group to settle, to spare the battery
    fun update(context: Context, key: String, packageName: String, appName: String, lines: List<Pair<String, String>>, writer: SummaryWriter?) {
        if (writer == null) {
            groups.remove(key)?.job?.cancel()
            summaries[key] = counted(packageName, lines)
            return
        }
        val group = groups.getOrPut(key) { Group() }
        val signature = lines.hashCode()
        if (signature == group.signature) return
        group.signature = signature
        group.changes++
        summaries[key] = (summaries[key] ?: counted(packageName, lines)).copy(stale = true)
        val settle = if (group.changes > 1) BUSY_SETTLE_MS else SETTLE_MS
        val app = context.applicationContext
        group.job?.cancel()
        group.job = scope.launch {
            val cooldown = if (group.lastRun == 0L) 0L else group.lastRun + GROUP_INTERVAL_MS - SystemClock.elapsedRealtime()
            delay(maxOf(settle, cooldown))
            val saving = app.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            val written = if (saving) null else writer.write(app, appName, lines)
            group.changes = 0
            group.lastRun = SystemClock.elapsedRealtime()
            val counted = counted(packageName, lines)
            summaries[key] = if (written == null) counted else counted.copy(text = written, ai = true)
        }
    }

    fun retain(keys: Set<String>) {
        (groups.keys - keys).forEach { groups.remove(it)?.job?.cancel() }
        (summaries.keys - keys).forEach { summaries.remove(it) }
    }

    fun clear() = retain(emptySet())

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
