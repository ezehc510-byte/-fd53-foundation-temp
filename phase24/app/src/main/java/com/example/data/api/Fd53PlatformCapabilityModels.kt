package com.example.data.api

import com.squareup.moshi.Json

/**
 * Models for the FD53 AI Core platform capability routes exposed by
 * FD53 Backend (for example, `/v1/ai/platform/capabilities`). Capability discovery and all planning
 * come from FD53 AI Core; the Android app only displays the results.
 */

data class PlatformCapabilitiesResponse(
    val version: String = "",
    val provider: String = "",
    val capabilities: List<PlatformCapabilityDto> = emptyList()
)

data class PlatformCapabilityDto(
    val id: String = "",
    val label: String = "",
    val category: String = "",
    val description: String = "",
    val outputs: List<String> = emptyList()
)

data class PlatformRunRequest(
    val prompt: String,
    val capability: String? = null
)

data class PlatformWorkflowRequest(
    val prompt: String,
    val capability: String? = null,
    val name: String? = null,
    val background: Boolean = true
)

data class PlatformRunResponse(
    val version: String = "",
    val provider: String = "",
    @Json(name = "generated_by") val generatedBy: String = "",
    val capability: String = "",
    @Json(name = "capability_label") val capabilityLabel: String = "",
    val result: Map<String, Any?> = emptyMap(),
    val text: String = "",
    val workflow: PlatformWorkflowDto? = null,
    @Json(name = "media_jobs") val mediaJobs: List<PlatformMediaJobPlanDto> = emptyList()
) {
    val resolvedCapabilityLabel: String
        get() = capabilityLabel.ifBlank {
            capability.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }
        }
}

data class PlatformWorkflowStepDto(
    val id: String = "",
    val label: String = "",
    val service: String = "ai_core",
    val capability: String? = null,
    val status: String = "pending",
    val error: String? = null,
    val result: Map<String, Any?>? = null,
    @Json(name = "mediaJobId") val mediaJobId: String? = null,
    @Json(name = "dependsOn") val dependsOn: List<String> = emptyList()
)

data class PlatformWorkflowDto(
    @Json(name = "_id") val id: String = "",
    val workflowId: String = "",
    val name: String = "",
    val kind: String = "",
    val status: String = "",
    val progress: Int = 0,
    val currentStep: String? = null,
    val prompt: String = "",
    val steps: List<PlatformWorkflowStepDto> = emptyList(),
    val result: Map<String, Any?>? = null,
    val mediaJobId: String? = null,
    val error: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
) {
    val resolvedId: String
        get() = workflowId.ifBlank { id }

    val progressPercent: Int
        get() = progress.coerceIn(0, 100)

    val isFinished: Boolean
        get() = status.lowercase() in setOf("completed", "failed", "cancelled")
}

data class PlatformWorkflowStartResponse(
    val workflowId: String = "",
    val workflow: PlatformWorkflowDto? = null,
    val status: String = "",
    val capability: String = "",
    val result: Map<String, Any?> = emptyMap(),
    @Json(name = "media_jobs") val mediaJobs: List<PlatformMediaJobPlanDto> = emptyList(),
    val track: String = ""
)

data class PlatformWorkflowsResponse(
    val workflows: List<PlatformWorkflowDto> = emptyList(),
    val total: Int = 0
)

data class PlatformWorkflowResponse(
    val workflow: PlatformWorkflowDto = PlatformWorkflowDto()
)

data class PlatformMediaJobPlanDto(
    val id: String = "",
    val type: String = "",
    val title: String = "",
    val purpose: String = "",
    val prompt: String = "",
    @Json(name = "negative_prompt") val negativePrompt: String = "",
    @Json(name = "aspect_ratio") val aspectRatio: String = "",
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    val provider: String = "",
    val note: String = ""
)

data class PlatformMediaJobDto(
    @Json(name = "_id") val id: String = "",
    val workflowId: String = "",
    @Json(name = "stepId") val stepId: String? = null,
    val endpoint: String = "",
    val status: String = "",
    val progress: Int = 0,
    val providerType: String? = null,
    val provider: String? = null,
    val mediaType: String? = null,
    val title: String? = null,
    val prompt: String? = null,
    val externalJobId: String? = null,
    val request: Map<String, Any?>? = null,
    val response: Map<String, Any?>? = null,
    val result: Map<String, Any?>? = null,
    val assets: List<PlatformMediaAssetDto> = emptyList(),
    val events: List<PlatformMediaJobEventDto> = emptyList(),
    val attempts: Int = 0,
    val error: String? = null,
    val createdAt: Long = 0,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val cancelledAt: Long? = null
) {
    val isActive: Boolean
        get() = status.lowercase() in setOf("queued", "planning", "waiting_for_provider", "running")

    val isRetryable: Boolean
        get() = status.equals("failed", ignoreCase = true)

    val progressPercent: Int
        get() = progress.coerceIn(0, 100)

    val displayStatus: String
        get() = status.ifBlank { "queued" }.replace('_', ' ').replaceFirstChar { it.uppercase() }

    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() }
            ?: request?.get("title")?.toString()?.takeIf { it.isNotBlank() }
            ?: prompt?.takeIf { it.isNotBlank() }?.take(60)
            ?: "Media job"
}

data class PlatformMediaJobEventDto(
    val status: String = "",
    val progress: Int = 0,
    val message: String = "",
    val at: Long = 0
)

data class PlatformMediaAssetDto(
    @Json(name = "_id") val id: String = "",
    val assetId: String = "",
    val fileId: String = "",
    val workflowId: String = "",
    val mediaJobId: String = "",
    val name: String = "",
    val mimeType: String = "",
    val size: Long = 0,
    val url: String? = null,
    val mediaType: String = "",
    val providerType: String = "",
    val provider: String? = null,
    val title: String? = null,
    val prompt: String? = null,
    val status: String = "",
    val createdAt: Long = 0
) {
    val displayName: String
        get() = name.ifBlank { title?.takeIf { it.isNotBlank() } ?: "Generated asset" }
}

data class PlatformMediaJobsResponse(
    val jobs: List<PlatformMediaJobDto> = emptyList(),
    val total: Int = 0
)

data class PlatformMediaJobResponse(
    val job: PlatformMediaJobDto? = null
)

data class PlatformMediaJobActionResponse(
    val job: PlatformMediaJobDto? = null,
    val workflow: PlatformWorkflowDto? = null,
    val cancelled: Boolean = false,
    val reason: String? = null
)

data class PlatformAssetsResponse(
    val assets: List<PlatformMediaAssetDto> = emptyList(),
    val total: Int = 0
)

data class PlatformMediaProviderStatusDto(
    val id: String = "",
    val type: String = "",
    val label: String = "",
    @Json(name = "media_type") val mediaType: String = "",
    val description: String = "",
    val configured: Boolean = false,
    val provider: String? = null,
    val source: String = "none",
    val tasks: List<String> = emptyList()
)

data class PlatformMediaProvidersResponse(
    val protocol: String = "",
    val lifecycle: List<String> = emptyList(),
    @Json(name = "provider_types") val providerTypes: List<PlatformMediaProviderStatusDto> = emptyList(),
    val note: String = ""
)
