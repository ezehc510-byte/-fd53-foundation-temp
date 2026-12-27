package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.api.PlatformCapabilityDto
import com.example.data.api.PlatformMediaAssetDto
import com.example.data.api.PlatformMediaJobDto
import com.example.data.api.PlatformMediaJobPlanDto
import com.example.data.api.PlatformRunResponse
import com.example.data.api.PlatformWorkflowDto
import com.example.ui.components.*
import com.example.ui.state.Fd53UiState
import com.example.ui.theme.LocalFd53Colors

/**
 * FD53 AI Studio — one workspace for every FD53 AI Core platform capability.
 * Modes come from GET /v1/ai/platform/capabilities. Plans, workflows, progress
 * and media jobs come from the FD53 Backend platform routes. This screen only
 * displays AI Core results.
 */
@Composable
fun AiStudioScreen(
    state: Fd53UiState,
    onBack: () -> Unit,
    onLoadCapabilities: () -> Unit,
    onRefreshCapabilities: () -> Unit,
    onSelectCapability: (String) -> Unit,
    onRunCapability: (String, String?) -> Unit,
    onRefreshWorkflow: () -> Unit,
    onProcessWorkflow: () -> Unit,
    onCancelWorkflow: () -> Unit,
    onRefreshMediaJobs: () -> Unit,
    onRefreshAssets: () -> Unit,
    onProcessJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onCancelJob: (String) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalFd53Colors.current
    val capabilities = state.platformCapabilities
    val selectedId = state.platformActiveCapability?.takeIf { active -> capabilities.any { it.id == active } }
        ?: capabilities.firstOrNull()?.id
    val selectedCapability = capabilities.firstOrNull { it.id == selectedId }
    val selectedModeLabel = selectedCapability?.let { aiStudioModeLabel(it.id, it.label) }.orEmpty()
    var promptText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onLoadCapabilities()
    }

    ResponsiveContainer(maxWidth = 920.dp, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Fd53TopBarHeader(
                    title = "AI Studio",
                    subtitle = "FD53 AI Core platform capabilities",
                    onBack = onBack,
                    trailing = {
                        IconButton(
                            onClick = onRefreshCapabilities,
                            enabled = !state.platformCapabilitiesLoading,
                            modifier = Modifier.testTag("ai_studio_refresh_capabilities")
                        ) {
                            Icon(Icons.Rounded.Refresh, "Refresh capabilities")
                        }
                    }
                )
            }
            item {
                BackendStatusBanner(
                    endpoint = state.banner.endpoint,
                    message = state.banner.message,
                    isSuccess = state.banner.isSuccess,
                    onDismiss = onDismissBanner
                )
            }

            if (state.platformCapabilitiesLoading && capabilities.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Loading FD53 AI Core capabilities...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            val capabilityError = state.platformCapabilitiesError
            if (!capabilityError.isNullOrBlank() && capabilities.isEmpty()) {
                item {
                    GlassCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Capability discovery failed", style = MaterialTheme.typography.titleMedium)
                            Text(capabilityError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            EndpointPill("GET /v1/ai/platform/capabilities")
                            OutlinedButton(onClick = onRefreshCapabilities, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Try Again")
                            }
                        }
                    }
                }
            }

            if (capabilities.isNotEmpty()) {
                item {
                    GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Modes from FD53 AI Core", style = MaterialTheme.typography.titleMedium)
                                EndpointPill("${capabilities.size} available")
                            }
                            val modeOptions = capabilities.map { aiStudioModeLabel(it.id, it.label) }
                            SelectableChipStrip(
                                options = modeOptions,
                                selected = selectedModeLabel,
                                onSelect = { chosen ->
                                    capabilities.firstOrNull { aiStudioModeLabel(it.id, it.label) == chosen }
                                        ?.let { onSelectCapability(it.id) }
                                }
                            )
                            selectedCapability?.let { capability ->
                                Text(
                                    aiStudioModeLabel(capability.id, capability.label),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    capability.description.ifBlank { capability.label },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (capability.outputs.isNotEmpty()) {
                                    Text(
                                        "Outputs: ${capability.outputs.take(8).joinToString(", ") { it.replace('_', ' ') }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            EndpointPill("GET /v1/ai/platform/capabilities")
                        }
                    }
                }

                item {
                    GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Create with $selectedModeLabel", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                label = { Text("Prompt") },
                                placeholder = { Text(aiStudioSamplePrompt(selectedId.orEmpty())) },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().testTag("ai_studio_prompt_input")
                            )
                            GradientActionButton(
                                text = if (selectedModeLabel.isBlank()) "Run Workflow" else "Run $selectedModeLabel",
                                icon = Icons.Rounded.AutoAwesome,
                                enabled = promptText.isNotBlank() && state.isOnline && !state.platformIsRunning,
                                isLoading = state.platformIsRunning,
                                onClick = { onRunCapability(promptText, selectedId) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "ai_studio_run_button"
                            )
                            EndpointPill("POST /v1/ai/platform/workflows")
                        }
                    }
                }

                state.platformError?.takeIf { it.isNotBlank() }?.let { error ->
                    item {
                        Text(
                            text = "FD53 AI Core: $error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                val run = state.platformResult
                if (run != null) {
                    val result = run.result
                    val workflow = state.platformWorkflow ?: run.workflow
                    val jobPlans = state.platformMediaJobs.ifEmpty { run.mediaJobs }
                    val jobRecords = state.platformMediaJobRecords
                    val jobAssets = state.platformAssets.ifEmpty { jobRecords.flatMap { it.assets } }
                    val scenes = ((result["scenes"] as? List<*>) ?: (result["scene_generation"] as? List<*>)).orEmpty()
                    val nextSteps = (result["next_steps"] as? List<*>)?.mapNotNull { step ->
                        step?.toString()?.trim()?.takeIf { it.isNotBlank() }
                    }.orEmpty()
                    val summary = platformSummaryText(result)
                    val logline = firstPlatformText(result, "logline")
                    val synopsis = firstPlatformText(result, "synopsis")
                    val concept = firstPlatformText(result, "concept")
                    val screenplayLogline = nestedPlatformText(result, "screenplay", "logline")
                    val overview = logline
                        .ifBlank { screenplayLogline }
                        .ifBlank { concept }
                        .ifBlank { synopsis }
                        .ifBlank { nestedPlatformText(result, "text_to_video", "goal") }
                        .ifBlank { nestedPlatformText(result, "business_plan", "executive_summary") }
                        .ifBlank { nestedPlatformText(result, "store_plan", "positioning") }
                        .ifBlank { nestedPlatformText(result, "text_to_video", "prompt") }
                        .ifBlank { summary }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("FD53 AI Core Result", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    run.resolvedCapabilityLabel.ifBlank { selectedModeLabel },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.accentCyan
                                )
                            }
                            EndpointPill("FD53 AI Core")
                        }
                    }

                    if (summary.isNotBlank() || overview.isNotBlank()) {
                        item {
                            GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Story and overview", style = MaterialTheme.typography.titleMedium)
                                    if (overview.isNotBlank()) {
                                        Text(overview, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (summary.isNotBlank() && summary != overview) {
                                        Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (synopsis.isNotBlank() && synopsis != overview) {
                                        Text("Synopsis", style = MaterialTheme.typography.labelLarge)
                                        Text(synopsis, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (concept.isNotBlank() && concept != overview && concept != synopsis) {
                                        Text("Concept", style = MaterialTheme.typography.labelLarge)
                                        Text(concept, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (run.text.isNotBlank() && result.isEmpty()) {
                                        Text(run.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    if (scenes.isNotEmpty()) {
                        item {
                            GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Scenes (${scenes.size})", style = MaterialTheme.typography.titleMedium)
                                    scenes.forEachIndexed { index, rawScene ->
                                        val scene = rawScene as? Map<*, *> ?: return@forEachIndexed
                                        val number = scene["number"]?.toString()?.takeIf { it.isNotBlank() } ?: (index + 1).toString()
                                        val title = scene["slugline"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["beat"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["title"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: "Scene $number"
                                        val description = scene["summary"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["description"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["purpose"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["prompt"]?.toString().orEmpty()
                                        val conflict = scene["conflict"]?.toString()?.takeIf { it.isNotBlank() }
                                        val camera = scene["camera"]?.toString()?.takeIf { it.isNotBlank() }
                                        val duration = scene["duration"]?.toString()?.takeIf { it.isNotBlank() }
                                            ?: scene["duration_seconds"]?.toString()?.takeIf { it.isNotBlank() }?.let { "${it}s" }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Scene $number", style = MaterialTheme.typography.labelLarge, color = ext.accentCyan)
                                                    val meta = listOfNotNull(camera, duration).joinToString(" · ")
                                                    if (meta.isNotBlank()) EndpointPill(meta)
                                                }
                                                Text(title, style = MaterialTheme.typography.titleSmall)
                                                if (description.isNotBlank()) {
                                                    Text(description, style = MaterialTheme.typography.bodySmall)
                                                }
                                                conflict?.let { value ->
                                                    Text("Conflict: $value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Workflow Progress", style = MaterialTheme.typography.titleMedium)
                                    EndpointPill(
                                        workflow?.status?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() } ?: "Queued"
                                    )
                                }
                                val steps = workflow?.steps.orEmpty()
                                val completed = steps.count { it.status.equals("completed", ignoreCase = true) || it.status.equals("skipped", ignoreCase = true) }
                                val progress = workflow?.progressPercent ?: if (steps.isEmpty()) 0 else ((completed * 100) / steps.size)
                                LinearProgressIndicator(
                                    progress = { progress / 100f },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)),
                                    color = if (workflow?.status.equals("failed", ignoreCase = true)) MaterialTheme.colorScheme.error else ext.accentMint
                                )
                                Text(
                                    if (steps.isEmpty()) "Workflow plan is loading." else "$completed of ${steps.size} steps complete · $progress%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                workflow?.resolvedId?.takeIf { it.isNotBlank() }?.let { id ->
                                    Text("Workflow ID: $id", style = MaterialTheme.typography.labelSmall, color = ext.accentCyan)
                                }
                                steps.forEach { step ->
                                    val done = step.status.equals("completed", ignoreCase = true) || step.status.equals("skipped", ignoreCase = true)
                                    val failed = step.status.equals("failed", ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                done -> Icons.Rounded.CheckCircle
                                                failed -> Icons.Rounded.Warning
                                                else -> Icons.Rounded.RadioButtonUnchecked
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                done -> ext.accentMint
                                                failed -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(step.label.ifBlank { step.id }, style = MaterialTheme.typography.bodyMedium)
                                            val detail = listOf(step.service.replace('_', ' '), step.status).filter { it.isNotBlank() }.joinToString(" · ")
                                            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                workflow?.error?.takeIf { it.isNotBlank() }?.let { error ->
                                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = onRefreshWorkflow,
                                        enabled = !state.platformIsRunning && workflow?.resolvedId?.isNotBlank() == true,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Refresh Progress") }
                                    Button(
                                        onClick = onProcessWorkflow,
                                        enabled = !state.platformIsRunning && workflow?.resolvedId?.isNotBlank() == true,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text(if (state.platformIsRunning) "Processing..." else "Process Pending") }
                                }
                                val workflowActive = workflow?.resolvedId?.isNotBlank() == true && workflow?.isFinished == false
                                if (workflowActive) {
                                    OutlinedButton(
                                        onClick = onCancelWorkflow,
                                        enabled = !state.platformIsRunning,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Cancel Workflow")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Generated Assets & Media Jobs", style = MaterialTheme.typography.titleMedium)
                                    OutlinedButton(
                                        onClick = {
                                            onRefreshMediaJobs()
                                            onRefreshAssets()
                                        },
                                        enabled = state.isOnline,
                                        modifier = Modifier.heightIn(min = 40.dp)
                                    ) { Text("Refresh") }
                                }
                                if (jobAssets.isNotEmpty()) {
                                    Text(
                                        "Generated Assets (${jobAssets.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.accentMint
                                    )
                                    jobAssets.take(8).forEach { asset -> PlatformAssetRow(asset) }
                                    EndpointPill("GET /v1/ai/platform/assets")
                                }
                                if (jobPlans.isEmpty() && jobRecords.isEmpty() && jobAssets.isEmpty()) {
                                    val imageIdeas = (result["images"] as? List<*>).orEmpty()
                                    if (imageIdeas.isEmpty()) {
                                        Text(
                                            "No media jobs for this plan.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        imageIdeas.forEach { raw ->
                                            val image = raw as? Map<*, *> ?: return@forEach
                                            val title = image["title"]?.toString()?.takeIf { it.isNotBlank() } ?: "Image idea"
                                            val prompt = image["prompt"]?.toString().orEmpty()
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(title, style = MaterialTheme.typography.labelLarge)
                                                    if (prompt.isNotBlank()) Text(prompt, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (jobPlans.isNotEmpty()) {
                                    Text("Planned Media Jobs", style = MaterialTheme.typography.labelLarge, color = ext.accentCyan)
                                    jobPlans.take(12).forEach { job ->
                                        PlatformJobPlanRow(job)
                                    }
                                }
                                if (jobRecords.isNotEmpty()) {
                                    Text("Media Job Progress", style = MaterialTheme.typography.labelLarge, color = ext.accentCyan)
                                    val busyJobId = state.platformJobActionId
                                    jobRecords.take(12).forEach { record ->
                                        PlatformJobRecordRow(
                                            record = record,
                                            actionBusy = !state.isOnline || busyJobId == record.id,
                                            onProcess = { onProcessJob(record.id) },
                                            onRetry = { onRetryJob(record.id) },
                                            onCancel = { onCancelJob(record.id) }
                                        )
                                    }
                                    EndpointPill("GET /v1/ai/platform/media-jobs")
                                }
                            }
                        }
                    }

                    if (nextSteps.isNotEmpty()) {
                        item {
                            GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Next Steps", style = MaterialTheme.typography.titleMedium)
                                    nextSteps.forEach { step ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                            Text("•", style = MaterialTheme.typography.bodyMedium, color = ext.accentCyan)
                                            Text(step, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val detailsText = remember(result) { platformDetailsText(result) }
                        if (detailsText.isNotBlank()) {
                            GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Plan Details", style = MaterialTheme.typography.titleMedium)
                                    Text(detailsText, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            val workflowHistory = state.platformWorkflowHistory
            if (workflowHistory.isNotEmpty()) {
                item {
                    GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Workflow History", style = MaterialTheme.typography.titleMedium)
                                EndpointPill("${workflowHistory.size} saved")
                            }
                            workflowHistory.take(12).forEach { wf ->
                                val activeId = state.platformWorkflow?.resolvedId.orEmpty()
                                val isCurrent = wf.resolvedId.isNotBlank() && wf.resolvedId == activeId
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                wf.name.ifBlank { wf.kind.replace('_', ' ') },
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.weight(1f)
                                            )
                                            EndpointPill(wf.status.ifBlank { "queued" }.replace('_', ' ').replaceFirstChar { it.uppercase() })
                                        }
                                        Text(
                                            "${wf.kind.replace('_', ' ')} · ${wf.progressPercent}%${if (isCurrent) " · current" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) ext.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (wf.resolvedId.isNotBlank()) {
                                            Text("Workflow ID: ${wf.resolvedId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        wf.error?.takeIf { it.isNotBlank() }?.let { error ->
                                            Text(error, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            EndpointPill("GET /v1/ai/platform/workflows")
                        }
                    }
                }
            }

            if (capabilities.isEmpty() && !state.platformCapabilitiesLoading && state.platformCapabilitiesError.isNullOrBlank()) {
                item {
                    Text(
                        "No capabilities are available from FD53 AI Core.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PlatformJobPlanRow(job: PlatformMediaJobPlanDto) {
    val title = job.title.ifBlank { job.id.ifBlank { "Media job" } }
    val meta = listOfNotNull(
        job.type.takeIf { it.isNotBlank() },
        job.aspectRatio.takeIf { it.isNotBlank() },
        job.durationSeconds.takeIf { it > 0 }?.let { "${it}s" }
    ).joinToString(" · ")
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (meta.isNotBlank()) EndpointPill(meta)
            }
            if (job.purpose.isNotBlank() && job.purpose != job.title) {
                Text("Purpose: ${job.purpose}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (job.prompt.isNotBlank()) {
                Text(job.prompt, style = MaterialTheme.typography.bodySmall)
            }
            if (job.provider.isNotBlank()) {
                Text("Render service: ${job.provider}", style = MaterialTheme.typography.labelSmall, color = LocalFd53Colors.current.accentCyan)
            }
        }
    }
}

@Composable
private fun PlatformAssetRow(asset: PlatformMediaAssetDto) {
    val ext = LocalFd53Colors.current
    val uriHandler = LocalUriHandler.current
    val url = asset.url.orEmpty()
    val mediaType = asset.mediaType.ifBlank { asset.providerType.substringBefore('_') }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (mediaType.equals("image", ignoreCase = true) && url.isNotBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = asset.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    asset.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                EndpointPill(mediaType.ifBlank { "asset" })
            }
            val meta = listOfNotNull(
                asset.mimeType.takeIf { it.isNotBlank() },
                asset.size.takeIf { it > 0 }?.let { formatAssetSize(it) },
                asset.providerType.takeIf { it.isNotBlank() }?.replace('_', ' ')
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (url.isNotBlank()) {
                Text(
                    url,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.accentCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!mediaType.equals("image", ignoreCase = true)) {
                    TextButton(
                        onClick = { runCatching { uriHandler.openUri(url) } },
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) { Text("Open Asset") }
                } else {
                    TextButton(
                        onClick = { runCatching { uriHandler.openUri(url) } },
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) { Text("Open Image") }
                }
            }
        }
    }
}

@Composable
private fun PlatformJobRecordRow(
    record: PlatformMediaJobDto,
    actionBusy: Boolean,
    onProcess: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val ext = LocalFd53Colors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    record.displayTitle,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                EndpointPill(record.displayStatus)
            }
            val metaParts = buildList {
                record.providerType?.takeIf { it.isNotBlank() }?.let { add(it.replace('_', ' ')) }
                record.mediaType?.takeIf { it.isNotBlank() }?.let { add(it) }
                record.provider?.takeIf { it.isNotBlank() }?.let { add("via $it") }
                if (record.attempts > 0) add("attempt ${record.attempts}")
            }
            if (metaParts.isNotEmpty()) {
                Text(metaParts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = ext.accentCyan)
            }
            if (record.isActive || record.progressPercent > 0) {
                LinearProgressIndicator(
                    progress = { record.progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)),
                    color = if (record.status.equals("failed", ignoreCase = true)) MaterialTheme.colorScheme.error else ext.accentMint
                )
                Text(
                    "Progress: ${record.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            record.events.lastOrNull()?.message?.takeIf { it.isNotBlank() }?.let { message ->
                Text(message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            record.externalJobId?.takeIf { it.isNotBlank() }?.let { id ->
                Text("Provider job: $id", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (record.assets.isNotEmpty()) {
                Text("${record.assets.size} stored asset(s)", style = MaterialTheme.typography.labelSmall, color = ext.accentMint)
            }
            record.error?.takeIf { it.isNotBlank() }?.let { error ->
                Text(error, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            if (record.isActive || record.isRetryable) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (record.isActive) {
                        OutlinedButton(
                            onClick = onProcess,
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("Check Progress") }
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !actionBusy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("Cancel") }
                    }
                    if (record.isRetryable) {
                        Button(
                            onClick = onRetry,
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("Retry Job") }
                    }
                }
            }
        }
    }
}

private fun formatAssetSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1_024.0)
    else -> "$bytes B"
}

private fun aiStudioModeLabel(id: String, fallback: String): String = when (id) {
    "movie_video_creation" -> "Movie Creator"
    "video_generation_workflow" -> "Video Planner"
    "image_generation" -> "Image Creator"
    "audio_creation" -> "Audio Creator"
    "business_intelligence" -> "Business Builder"
    "content_creation" -> "Content Creator"
    "store_product_builder" -> "Store Builder"
    else -> fallback.ifBlank { id.replace('_', ' ').trim().replaceFirstChar { it.uppercase() } }
}

private fun aiStudioSamplePrompt(capabilityId: String): String = when (capabilityId) {
    "movie_video_creation" -> "Create a movie about a robot"
    "video_generation_workflow" -> "Plan a 30-second product launch video generation workflow"
    "image_generation" -> "Generate an image idea for a movie poster"
    "audio_creation" -> "Create voice narration and background music for a product film"
    "business_intelligence" -> "Generate a business plan for a coffee shop"
    "content_creation" -> "Create a social media content campaign for a new app"
    "store_product_builder" -> "Create a product store for handmade candles"
    else -> "Describe what you want to create"
}

private fun firstPlatformText(result: Map<String, Any?>, vararg keys: String): String {
    for (key in keys) {
        val value = result[key] ?: continue
        val text = when (value) {
            is String -> value.trim()
            is Number, is Boolean -> value.toString()
            else -> ""
        }
        if (text.isNotBlank()) return text
    }
    return ""
}

private fun nestedPlatformText(result: Map<String, Any?>, outerKey: String, innerKey: String): String {
    val outer = result[outerKey] as? Map<*, *> ?: return ""
    val value = outer[innerKey] as? String ?: return ""
    return value.trim()
}

private fun platformSummaryText(result: Map<String, Any?>): String =
    firstPlatformText(result, "summary")
        .ifBlank { nestedPlatformText(result, "business_plan", "executive_summary") }
        .ifBlank { nestedPlatformText(result, "store_plan", "positioning") }
        .ifBlank { nestedPlatformText(result, "text_to_video", "goal") }

private fun platformDetailsText(result: Map<String, Any?>): String {
    val consumed = setOf(
        "summary", "logline", "synopsis", "concept", "scenes", "scene_generation",
        "next_steps", "generation_jobs", "media_jobs", "workflow", "images"
    )
    val builder = StringBuilder()
    result.forEach { (key, value) ->
        if (key !in consumed && value != null) appendPlanValue(builder, key, value, 0)
    }
    val text = builder.toString().trim()
    return if (text.length > 6000) text.take(6000).trimEnd() + "\n..." else text
}

private fun appendPlanValue(builder: StringBuilder, label: String, value: Any?, depth: Int) {
    if (value == null) return
    val indent = "  ".repeat(depth.coerceAtMost(3))
    val prettyLabel = label.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }
    when (value) {
        is Map<*, *> -> {
            if (value.isEmpty()) return
            if (prettyLabel.isNotBlank()) builder.append(indent).append(prettyLabel).append(":\n")
            value.forEach { (key, child) ->
                if (key != null && child != null) appendPlanValue(builder, key.toString(), child, depth + 1)
            }
        }
        is Iterable<*> -> {
            val items = value.filterNotNull()
            if (items.isEmpty()) return
            if (prettyLabel.isNotBlank()) builder.append(indent).append(prettyLabel).append(":\n")
            items.forEach { item ->
                when (item) {
                    is Map<*, *>, is Iterable<*> -> {
                        builder.append(indent).append("  - ").append("\n")
                        appendPlanValue(builder, "", item, depth + 2)
                    }
                    else -> builder.append(indent).append("  - ").append(cleanPlanText(item.toString(), 400)).append("\n")
                }
            }
        }
        is String -> if (value.isNotBlank()) {
            builder.append(indent)
            if (prettyLabel.isNotBlank()) builder.append(prettyLabel).append(": ")
            builder.append(cleanPlanText(value, 700)).append("\n")
        }
        else -> {
            val text = value.toString()
            if (text.isNotBlank()) {
                builder.append(indent)
                if (prettyLabel.isNotBlank()) builder.append(prettyLabel).append(": ")
                builder.append(text).append("\n")
            }
        }
    }
}

private fun cleanPlanText(value: String, limit: Int): String {
    val clean = value.replace(Regex("\\s+"), " ").trim()
    return if (clean.length <= limit) clean else clean.take(limit - 3).trimEnd() + "..."
}
