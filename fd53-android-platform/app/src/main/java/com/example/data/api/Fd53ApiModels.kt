package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Generic result wrapper for all FD53 Backend API calls. */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val endpoint: String,
        val statusCode: Int? = null,
        val message: String,
        val isNetworkError: Boolean = false,
        val method: String = "",
        val errorCode: String? = null
    ) : ApiResult<Nothing>
}

// Authentication & Account Management
@JsonClass(generateAdapter = true)
data class EmailLoginRequest(val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String? = null,
    val username: String? = null
)

@JsonClass(generateAdapter = true)
data class PasswordResetRequest(val email: String)

@JsonClass(generateAdapter = true)
data class GoogleExchangeRequest(val code: String)

@JsonClass(generateAdapter = true)
data class GoogleUrlResponse(val url: String)

@JsonClass(generateAdapter = true)
data class EmailCodeRequest(val email: String)

@JsonClass(generateAdapter = true)
data class EmailVerifyCodeRequest(val email: String, val code: String)

@JsonClass(generateAdapter = true)
data class PhoneOtpRequest(@Json(name = "phone_number") val phoneNumber: String)

@JsonClass(generateAdapter = true)
data class PhoneVerifyRequest(
    @Json(name = "phone_number") val phoneNumber: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class OAuthStartRequest(
    val provider: String,
    @Json(name = "redirect_uri") val redirectUri: String = "fd53ai://oauth/callback"
)

@JsonClass(generateAdapter = true)
data class OAuthStartResponse(
    @Json(name = "authorization_url") val authorizationUrl: String,
    val state: String
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: Fd53UserProfile
)

@JsonClass(generateAdapter = true)
data class Fd53UserProfile(
    val id: String,
    val name: String,
    val email: String? = null,
    @Json(name = "phone_number") val phoneNumber: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "plan_tier") val planTier: String = "Free"
)

// AI Chat & Conversations (matched to live FD53 Backend OpenAPI)
@JsonClass(generateAdapter = true)
data class ChatRequest(
    val message: String,
    @Json(name = "conversation_id") val conversationId: String? = null,
    val title: String? = null,
    val history: List<Map<String, String>>? = null,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class ChatProviderDto(
    val id: String? = null,
    val label: String? = null,
    val model: String? = null,
    val version: String? = null
)

@JsonClass(generateAdapter = true)
data class ChatResponse(
    @Json(name = "conversation_id") val conversationId: String = "",
    @Json(name = "thread_id") val threadId: String = "",
    @Json(name = "conversation_created") val conversationCreated: Boolean = false,
    val title: String? = null,
    val text: String? = null,
    val reply: String? = null,
    val module: String? = null,
    val intent: String? = null,
    val provider: ChatProviderDto? = null,
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "asset_urls") val assetUrls: List<String> = emptyList(),
    @Json(name = "video_urls") val videoUrls: List<String> = emptyList(),
    @Json(name = "file_attachments") val fileAttachments: List<FileUploadResponse> = emptyList(),
    @Json(name = "task_id") val taskId: String? = null,
    @Json(name = "library_item_id") val libraryItemId: String? = null,
    val capability: String? = null,
    val result: Map<String, Any?>? = null,
    val platform: Map<String, Any?>? = null,
    @Json(name = "workflow_plan") val workflowPlan: Map<String, Any?>? = null,
    @Json(name = "media_jobs") val mediaJobs: List<PlatformMediaJobPlanDto> = emptyList()
) {
    val displayReply: String
        get() = text?.takeIf { it.isNotBlank() } ?: reply.orEmpty()

    val resolvedThreadId: String
        get() = threadId.ifBlank { conversationId }

    val resolvedMessageId: String
        get() = messageId?.takeIf { it.isNotBlank() } ?: "${resolvedThreadId}_${System.currentTimeMillis()}"
}

@JsonClass(generateAdapter = true)
data class ConversationSummaryDto(
    val id: String = "",
    val threadId: String? = null,
    @Json(name = "thread_id") val threadIdSnake: String? = null,
    @Json(name = "conversation_id") val conversationId: String? = null,
    val title: String = "Untitled conversation",
    val status: String? = null,
    val preview: String = "",
    @Json(name = "is_pinned") val isPinned: Boolean = false,
    @Json(name = "is_archived") val isArchived: Boolean = false,
    @Json(name = "updated_at") val updatedAt: String = "",
    val createdAt: Long? = null,
    @Json(name = "updatedAt") val updatedAtEpochMs: Long? = null
) {
    val resolvedConversationId: String
        get() = conversationId?.takeIf { it.isNotBlank() }
            ?: threadId?.takeIf { it.isNotBlank() }
            ?: threadIdSnake?.takeIf { it.isNotBlank() }
            ?: id

    val resolvedThreadId: String
        get() = threadId?.takeIf { it.isNotBlank() }
            ?: threadIdSnake?.takeIf { it.isNotBlank() }
            ?: conversationId?.takeIf { it.isNotBlank() }
            ?: id
}

@JsonClass(generateAdapter = true)
data class ConversationsResponse(
    val threads: List<ConversationSummaryDto> = emptyList(),
    val conversations: List<ConversationSummaryDto> = emptyList()
) {
    val allItems: List<ConversationSummaryDto>
        get() = threads.ifEmpty { conversations }
}

@JsonClass(generateAdapter = true)
data class ThreadMessageDto(
    val role: String = "assistant",
    val content: String = "",
    val model: String? = null,
    val createdAt: Long? = null
)

@JsonClass(generateAdapter = true)
data class AppendThreadMessageRequest(
    val role: String,
    val content: String,
    val model: String? = null,
    val tokensIn: Int? = null,
    val tokensOut: Int? = null
)

@JsonClass(generateAdapter = true)
data class AppendThreadMessageResponse(
    val status: String = "ok"
)

@JsonClass(generateAdapter = true)
data class UpdateConversationRequest(
    val title: String? = null,
    val status: String? = null,
    @Json(name = "is_pinned") val isPinned: Boolean? = null,
    @Json(name = "is_archived") val isArchived: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class UniversalGenerateRequest(
    @Json(name = "tool_id") val toolId: String,
    val prompt: String,
    val parameters: Map<String, String> = emptyMap(),
    @Json(name = "attachment_ids") val attachmentIds: List<String> = emptyList(),
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

// Image & Video Generation / Editing
@JsonClass(generateAdapter = true)
data class ImageGenerateRequest(
    val prompt: String,
    val style: String = "realistic",
    val action: String = "generate",
    @Json(name = "aspect_ratio") val aspectRatio: String = "1:1",
    @Json(name = "smart_crop") val smartCrop: Boolean = false,
    @Json(name = "source_asset_id") val sourceAssetId: String? = null,
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class ImageEditRequest(
    @Json(name = "source_asset_id") val sourceAssetId: String? = null,
    val operation: String,
    val instructions: String,
    @Json(name = "preserve_identity") val preserveIdentity: Boolean = true,
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class VideoGenerateRequest(
    val prompt: String,
    val mode: String = "text_to_video",
    val resolution: String = "1080p",
    @Json(name = "aspect_ratio") val aspectRatio: String = "16:9",
    val orientation: String = "landscape",
    val voice: String? = null,
    val music: String? = null,
    @Json(name = "subtitles_enabled") val subtitlesEnabled: Boolean = true,
    val scenes: List<String> = emptyList(),
    @Json(name = "duration_seconds") val durationSeconds: Int = 8,
    @Json(name = "source_asset_id") val sourceAssetId: String? = null,
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class VideoEditRequest(
    @Json(name = "source_asset_id") val sourceAssetId: String? = null,
    val operation: String,
    val instructions: String,
    @Json(name = "target_language") val targetLanguage: String? = null,
    @Json(name = "speed_multiplier") val speedMultiplier: Double = 1.0,
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class StudioJobResponse(
    @Json(name = "job_id") val jobId: String,
    val status: String,
    @Json(name = "progress_percent") val progressPercent: Int = 0,
    @Json(name = "queue_position") val queuePosition: Int? = null,
    @Json(name = "start_time") val startTime: String? = null,
    @Json(name = "estimated_seconds") val estimatedSeconds: Int? = null,
    @Json(name = "result_url") val resultUrl: String? = null,
    @Json(name = "preview_text") val previewText: String? = null,
    @Json(name = "library_item_id") val libraryItemId: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationJobDto(
    val id: String,
    val title: String,
    val type: String,
    val status: String, // "waiting" | "processing" | "completed" | "failed"
    @Json(name = "progress_percent") val progressPercent: Int = 0,
    @Json(name = "estimated_seconds") val estimatedSeconds: Int? = null,
    @Json(name = "error_message") val errorMessage: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class JobsQueueResponse(val jobs: List<GenerationJobDto> = emptyList())

// Movie & Business Studios
@JsonClass(generateAdapter = true)
data class MovieStudioRequest(
    val stage: String,
    val title: String,
    val prompt: String,
    val genre: String = "Sci-Fi",
    @Json(name = "attachment_ids") val attachmentIds: List<String> = emptyList(),
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

@JsonClass(generateAdapter = true)
data class BusinessStudioRequest(
    val module: String,
    @Json(name = "company_name") val companyName: String,
    val prompt: String,
    val industry: String = "Technology",
    @Json(name = "attachment_ids") val attachmentIds: List<String> = emptyList(),
    @Json(name = "save_to_library") val saveToLibrary: Boolean = true,
    val context: AiCoreContextDto? = null
)

// Projects Workspace
@JsonClass(generateAdapter = true)
data class CreateProjectRequest(
    val name: String,
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class ProjectDto(
    val id: String,
    val name: String,
    val description: String = "",
    @Json(name = "cover_url") val coverUrl: String? = null,
    val status: String = "Active",
    @Json(name = "progress_percent") val progressPercent: Int = 0,
    @Json(name = "file_count") val fileCount: Int = 0,
    @Json(name = "last_edited") val lastEdited: String = ""
)

@JsonClass(generateAdapter = true)
data class ProjectsResponse(val projects: List<ProjectDto> = emptyList())

@JsonClass(generateAdapter = true)
data class ProjectDetailDto(
    val project: ProjectDto,
    val conversations: List<ConversationSummaryDto> = emptyList(),
    val assets: List<MediaItemDto> = emptyList()
)

// Prompt Library
@JsonClass(generateAdapter = true)
data class SavePromptRequest(
    val title: String,
    val content: String,
    val category: String
)

@JsonClass(generateAdapter = true)
data class PromptItemDto(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    @Json(name = "is_favorite") val isFavorite: Boolean = false,
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class PromptsResponse(val prompts: List<PromptItemDto> = emptyList())

// Media Gallery
@JsonClass(generateAdapter = true)
data class MediaItemDto(
    val id: String,
    val name: String,
    val type: String, // "images" | "videos" | "audio" | "documents"
    val url: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "size_bytes") val sizeBytes: Long = 0L,
    @Json(name = "is_favorite") val isFavorite: Boolean = false,
    @Json(name = "source_tag") val sourceTag: String = "generated", // "generated" | "uploaded"
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MediaGalleryResponse(val items: List<MediaItemDto> = emptyList())

@JsonClass(generateAdapter = true)
data class RenameMediaRequest(val name: String)

// Downloads
@JsonClass(generateAdapter = true)
data class DownloadTaskDto(
    val id: String,
    @Json(name = "file_name") val fileName: String,
    @Json(name = "source_url") val sourceUrl: String,
    @Json(name = "mime_type") val mimeType: String = "application/octet-stream",
    val status: String = "paused", // "queued" | "downloading" | "paused" | "completed" | "failed"
    @Json(name = "progress_percent") val progressPercent: Int = 0,
    @Json(name = "size_label") val sizeLabel: String = "—",
    @Json(name = "error_message") val errorMessage: String? = null
)

// Dashboard Summary
@JsonClass(generateAdapter = true)
data class DashboardSummaryResponse(
    @Json(name = "total_generations") val totalGenerations: Long = 0L,
    @Json(name = "images_created") val imagesCreated: Long = 0L,
    @Json(name = "videos_created") val videosCreated: Long = 0L,
    @Json(name = "documents_generated") val documentsGenerated: Long = 0L,
    @Json(name = "storage_used_bytes") val storageUsedBytes: Long = 0L,
    @Json(name = "storage_limit_bytes") val storageLimitBytes: Long = 0L,
    @Json(name = "remaining_credits") val remainingCredits: Long = 0L,
    @Json(name = "subscription_plan") val subscriptionPlan: String = "—"
)

// File Uploads, Library, Notifications, Subscription & Usage
@JsonClass(generateAdapter = true)
data class FileUploadResponse(
    @Json(name = "file_id") val fileId: String,
    @Json(name = "file_name") val fileName: String,
    @Json(name = "mime_type") val mimeType: String,
    @Json(name = "size_bytes") val sizeBytes: Long,
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class LibraryItemDto(
    val id: String,
    val title: String,
    val category: String,
    val subtitle: String,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "updated_at") val updatedAt: String
)

@JsonClass(generateAdapter = true)
data class LibraryResponse(
    val items: List<LibraryItemDto> = emptyList(),
    @Json(name = "total_count") val totalCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class NotificationItemDto(
    val id: String,
    val title: String,
    val body: String,
    val category: String, // "completed" | "failed" | "shared" | "billing" | "security" | "features"
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String
)

@JsonClass(generateAdapter = true)
data class NotificationsResponse(
    val notifications: List<NotificationItemDto> = emptyList(),
    @Json(name = "unread_count") val unreadCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class SubscriptionPlanDto(
    val id: String,
    val name: String,
    @Json(name = "price_display") val priceDisplay: String,
    val cadence: String,
    val badge: String? = null,
    val features: List<String> = emptyList(),
    @Json(name = "is_current") val isCurrent: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SubscriptionPlansResponse(
    val plans: List<SubscriptionPlanDto> = emptyList(),
    @Json(name = "active_plan_id") val activePlanId: String? = null
)

@JsonClass(generateAdapter = true)
data class CheckoutSessionRequest(
    @Json(name = "plan_id") val planId: String,
    @Json(name = "billing_cycle") val billingCycle: String = "monthly"
)

@JsonClass(generateAdapter = true)
data class CheckoutSessionResponse(
    @Json(name = "checkout_url") val checkoutUrl: String,
    @Json(name = "session_id") val sessionId: String
)

@JsonClass(generateAdapter = true)
data class AccountUsageResponse(
    @Json(name = "api_calls_used") val apiCallsUsed: Long = 0L,
    @Json(name = "api_calls_limit") val apiCallsLimit: Long = 0L,
    @Json(name = "storage_used_bytes") val storageUsedBytes: Long = 0L,
    @Json(name = "storage_limit_bytes") val storageLimitBytes: Long = 0L,
    @Json(name = "connected_devices") val connectedDevices: List<ConnectedDeviceDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ConnectedDeviceDto(
    val id: String,
    val name: String,
    val platform: String,
    @Json(name = "last_active") val lastActive: String
)

@JsonClass(generateAdapter = true)
data class GenericStatusResponse(val ok: Boolean, val message: String? = null)
