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
    val endpoint: String = "",
    val status: String = "",
    val externalJobId: String? = null,
    val request: Map<String, Any?>? = null,
    val response: Map<String, Any?>? = null,
    val error: String? = null,
    val createdAt: Long = 0
)

data class PlatformMediaJobsResponse(
    val jobs: List<PlatformMediaJobDto> = emptyList(),
    val total: Int = 0
)
