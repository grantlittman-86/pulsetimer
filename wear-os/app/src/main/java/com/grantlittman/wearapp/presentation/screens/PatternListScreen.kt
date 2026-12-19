package com.grantlittman.wearapp.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RevealValue
import androidx.wear.compose.material3.SwipeToReveal
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberRevealState
import com.grantlittman.wearapp.R
import com.grantlittman.wearapp.data.model.Pattern
import com.grantlittman.wearapp.timer.TimerState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Home screen showing all saved patterns and presets.
 * Sorted: recently used first, then presets, then alphabetical.
 */
@Composable
fun PatternListScreen(
    patternsFlow: Flow<List<Pattern>>,
    timerStateFlow: StateFlow<TimerState>,
    savedPatternId: String? = null,
    onSavedPatternShown: () -> Unit = {},
    onOpenTimer: () -> Unit,
    onPatternSelected: (Pattern) -> Unit,
    onPatternEdit: (Pattern) -> Unit,
    onPatternDelete: (Pattern) -> Unit,
    onCreateNew: () -> Unit,
    onScreenOffCues: () -> Unit
) {
    val rawPatterns by patternsFlow.collectAsState(initial = emptyList())
    val listState = rememberScalingLazyListState()
    val timerState by timerStateFlow.collectAsState()
    val hasSession = timerState.patternId != null
    val sessionStatus = when {
        timerState.isFinished -> "Completed"
        timerState.isPaused -> "Paused"
        else -> "Running"
    }

    // Sort: recently used first, then presets, then by name
    val patterns = rawPatterns.sortedWith(
        compareByDescending<Pattern> { it.lastUsedAt ?: 0L }
            .thenByDescending { it.isPreset }
            .thenBy { it.name }
    )

    // Wait for the persisted row to reach the collector before revealing it.
    // Preserve the normal recency/preset/name ordering rather than assuming it is last.
    LaunchedEffect(savedPatternId, patterns, hasSession) {
        val index = patterns.indexOfFirst { it.id == savedPatternId }
        if (savedPatternId != null && index >= 0) {
            listState.scrollToItem(index + if (hasSession) 4 else 2)
            onSavedPatternShown()
        }
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Header
        item {
            Text(
                text = "PulseTimer",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 4.dp)
            )
        }

        if (hasSession) {
            item {
                Button(
                    onClick = onOpenTimer,
                    label = { Text("View timer") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    text = if (timerState.isFinished) {
                        "Tap Done to switch patterns or edit/delete the active one."
                    } else {
                        "Stop the timer to switch patterns or edit/delete the active one."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
        }

        // Create new button
        item {
            Button(
                onClick = onCreateNew,
                label = { Text("+ New Pattern") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (patterns.isEmpty()) {
            item {
                Text(
                    text = "Loading patterns...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(patterns, key = { it.id }) { pattern ->
                // Presets cannot be deleted (FR-1.5); pass null to suppress the
                // Delete action in SwipeToReveal for those rows.
                val deleteCallback: (() -> Unit)? = if (pattern.isPreset) {
                    null
                } else {
                    { onPatternDelete(pattern) }
                }
                PatternCard(
                    pattern = pattern,
                    sessionStatus = sessionStatus.takeIf { timerState.patternId == pattern.id },
                    canStart = !hasSession || timerState.patternId == pattern.id,
                    onStart = { onPatternSelected(pattern) },
                    onEdit = { onPatternEdit(pattern) },
                    onDelete = deleteCallback
                )
            }
        }

        // Bottom spacing
        item {
            Text("Help", style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 12.dp))
        }
        item {
            Button(
                onClick = onScreenOffCues,
                label = { Text("Screen-off troubleshooting") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PatternCard(
    pattern: Pattern,
    sessionStatus: String?,
    canStart: Boolean,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val revealState = rememberRevealState()
    val scope = rememberCoroutineScope()

    val cardContent: @Composable () -> Unit = {
        Card(
            onClick = onStart,
            enabled = canStart,
            border = if (sessionStatus != null) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else null,
            modifier = Modifier.fillMaxWidth()
                .alpha(if (canStart) 1f else 0.45f)
                .semantics {
                    selected = sessionStatus != null
                    stateDescription = sessionStatus ?: if (!canStart) {
                        "Stop or dismiss the current timer to start this pattern"
                    } else "Ready"
                }
        ) {
            Column(
                modifier = Modifier.padding(4.dp)
            ) {
                if (sessionStatus != null) {
                    Text(
                        text = sessionStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Pattern name (defensive null check — Gson can bypass Kotlin non-null)
                    Text(
                        text = pattern.name ?: "Untitled",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (pattern.isPreset) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PRESET",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = formatPatternSummary(pattern),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // A session uses a snapshot. Do not offer mutations that cannot affect it.
    if (sessionStatus != null) {
        cardContent()
    } else {
        SwipeToReveal(
            primaryAction = {
                PrimaryActionButton(
                    onClick = {
                        scope.launch { revealState.animateTo(RevealValue.Covered) }
                        onEdit()
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = "Edit"
                        )
                    },
                    text = { Text("Edit") }
                )
            },
            onSwipePrimaryAction = onEdit,
            secondaryAction = if (onDelete != null) {
                {
                    SecondaryActionButton(
                        onClick = {
                            scope.launch { revealState.animateTo(RevealValue.Covered) }
                            onDelete()
                        },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = "Delete"
                            )
                        }
                    )
                }
            } else {
                null
            },
            revealState = revealState,
            modifier = Modifier.fillMaxWidth()
        ) {
            cardContent()
        }
    }
}

/**
 * Builds a compact summary like "5 min \u00B7 every 1 min \u00B7 2 milestones"
 */
private fun formatPatternSummary(pattern: Pattern): String {
    val parts = mutableListOf<String>()

    pattern.totalDurationMillis?.let {
        parts.add(formatDurationShort(it))
    } ?: parts.add("No limit")

    // Defensive: repeatingInterval could be null at runtime via Gson
    pattern.repeatingInterval?.let {
        parts.add("every ${formatDurationShort(it.intervalMillis)}")
    }

    val milestones = pattern.milestones
    if (milestones != null && milestones.isNotEmpty()) {
        val count = milestones.size
        parts.add("${count}ms") // short for milestones
    }

    return parts.joinToString(" \u00B7 ")
}

/**
 * Formats milliseconds into a short human-readable string.
 */
internal fun formatDurationShort(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return when {
        minutes >= 60 -> {
            val hours = minutes / 60
            val remainingMin = minutes % 60
            if (remainingMin > 0) "${hours}h ${remainingMin}m" else "${hours}h"
        }
        minutes > 0 && seconds > 0 -> "${minutes}m ${seconds}s"
        minutes > 0 -> "${minutes} min"
        else -> "${seconds}s"
    }
}
