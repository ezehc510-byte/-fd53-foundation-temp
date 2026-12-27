package com.example.data.api

import com.example.config.Fd53Endpoints
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit contract for FD53 Backend API.
 * Base URL comes strictly from [com.example.config.Fd53Config.BASE_URL].
 * All paths come strictly from [Fd53Endpoints].
 */
interface Fd53ApiService {

    // Health, Capabilities & Release Prep
    @GET(Fd53Endpoints.HEALTH)
    suspend fun getHealth(): Response<BackendHealthResponse>

    @GET(Fd53Endpoints.CAPABILITIES)
    suspend fun getCapabilities(): Response<BackendCapabilitiesResponse>

    @GET(Fd53Endpoints.APP_VERSION)
    suspend fun getAppVersion(
        @Query("platform") platform: String = "android",
        @Query("current") currentVersion: String = ""
    ): Response<AppVersionResponse>

    @POST(Fd53Endpoints.CRASH_REPORTS)
    suspend fun submitCrashReport(@Body request: CrashReportRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.REALTIME_EVENTS)
    suspend fun getRealtimeEvents(@Query("cursor") cursor: String? = null): Response<RealtimeEventsResponse>

    @GET(Fd53Endpoints.LEGAL_TERMS)
    suspend fun getTermsOfService(): Response<LegalDocumentResponse>

    @GET(Fd53Endpoints.LEGAL_PRIVACY)
    suspend fun getPrivacyPolicy(): Response<LegalDocumentResponse>

    @GET(Fd53Endpoints.CREATOR_PROFILE)
    suspend fun getCreatorProfile(): Response<CreatorProfileResponse>

    @POST(Fd53Endpoints.CREATOR_PUBLISH)
    suspend fun publishCreation(@Body request: PublishCreationRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.CREATOR_MONETIZATION)
    suspend fun getCreatorMonetization(): Response<MonetizationDashboardResponse>

    @GET(Fd53Endpoints.CREATOR_ANALYTICS)
    suspend fun getCreatorAnalytics(): Response<CreatorAnalyticsResponse>

    @GET(Fd53Endpoints.COMMUNITY_FEED)
    suspend fun getCommunityFeed(
        @Query("category") category: String? = null,
        @Query("q") query: String? = null
    ): Response<CommunityFeedResponse>

    @POST(Fd53Endpoints.COMMUNITY_LIKE)
    suspend fun toggleCommunityLike(@Path("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.COMMUNITY_SAVE)
    suspend fun toggleCommunitySave(@Path("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.COMMUNITY_FOLLOW)
    suspend fun toggleFollowCreator(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.REVIEWS)
    suspend fun getReviews(): Response<ReviewsResponse>

    @POST(Fd53Endpoints.REVIEW_DECISION)
    suspend fun submitReviewDecision(
        @Path("id") id: String,
        @Body request: ReviewDecisionRequest
    ): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.PROJECT_SHARE)
    suspend fun shareProject(
        @Path("id") projectId: String,
        @Body request: ProjectShareRequest
    ): Response<GenericStatusResponse>

    // Enterprise Organizations, Dashboard, Tasks, Approvals, Assets, Security & Developer Portal
    @GET(Fd53Endpoints.ORGANIZATIONS)
    suspend fun getOrganizations(): Response<OrganizationsResponse>

    @POST(Fd53Endpoints.ORGANIZATIONS)
    suspend fun createOrganization(@Body request: CreateOrganizationRequest): Response<OrganizationDto>

    @POST(Fd53Endpoints.ORGANIZATION_JOIN)
    suspend fun joinOrganization(@Body request: JoinOrganizationRequest): Response<OrganizationDto>

    @GET(Fd53Endpoints.ENTERPRISE_DASHBOARD)
    suspend fun getEnterpriseDashboard(): Response<EnterpriseDashboardResponse>

    @GET(Fd53Endpoints.PROJECT_TASKS)
    suspend fun getProjectTasks(@Path("id") projectId: String): Response<ProjectTasksResponse>

    @POST(Fd53Endpoints.PROJECT_APPROVAL_TRANSITION)
    suspend fun transitionProjectApproval(
        @Path("id") projectId: String,
        @Body request: ApprovalTransitionRequest
    ): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.ASSET_LIBRARY)
    suspend fun getEnterpriseAssets(
        @Query("type") type: String? = null,
        @Query("q") query: String? = null,
        @Query("collection") collection: String? = null
    ): Response<EnterpriseAssetsResponse>

    @GET(Fd53Endpoints.SECURITY_LOGIN_HISTORY)
    suspend fun getLoginHistory(): Response<LoginHistoryResponse>

    @GET(Fd53Endpoints.SECURITY_ALERTS)
    suspend fun getSecurityAlerts(): Response<SecurityAlertsResponse>

    @GET(Fd53Endpoints.SECURITY_SETTINGS)
    suspend fun getSecuritySettings(): Response<SecuritySettingsDto>

    @PUT(Fd53Endpoints.SECURITY_SETTINGS)
    suspend fun updateSecuritySettings(@Body request: SecuritySettingsDto): Response<SecuritySettingsDto>

    @GET(Fd53Endpoints.DEVELOPER_API_KEYS)
    suspend fun getDeveloperApiKeys(): Response<ApiKeysResponse>

    @GET(Fd53Endpoints.DEVELOPER_WEBHOOKS)
    suspend fun getDeveloperWebhooks(): Response<WebhooksResponse>

    @GET(Fd53Endpoints.DEVELOPER_USAGE)
    suspend fun getDeveloperUsage(): Response<DeveloperUsageResponse>

    // AI Experience Layer, Memory, Quality Controls, Knowledge, Timeline, Prompt Versions, Command Center & Workflow History
    @GET(Fd53Endpoints.AI_MEMORIES)
    suspend fun getAiMemories(): Response<AiMemoriesResponse>

    @PUT(Fd53Endpoints.AI_MEMORY_ITEM)
    suspend fun updateAiMemory(
        @Path("id") id: String,
        @Body request: AiMemoryUpdateRequest
    ): Response<AiMemoryDto>

    @DELETE(Fd53Endpoints.AI_MEMORY_ITEM)
    suspend fun deleteAiMemory(@Path("id") id: String): Response<GenericStatusResponse>

    @PUT(Fd53Endpoints.AI_MEMORY_SETTINGS)
    suspend fun updateAiMemorySettings(@Body request: AiMemorySettingsDto): Response<AiMemorySettingsDto>

    @GET(Fd53Endpoints.AI_QUALITY_CONTROLS)
    suspend fun getAiQualityControls(): Response<AiQualityControlsDto>

    @PUT(Fd53Endpoints.AI_QUALITY_CONTROLS)
    suspend fun updateAiQualityControls(@Body request: AiQualityControlsDto): Response<AiQualityControlsDto>

    @GET(Fd53Endpoints.KNOWLEDGE_FILES)
    suspend fun getKnowledgeFiles(@Query("category") category: String? = null): Response<KnowledgeFilesResponse>

    @DELETE(Fd53Endpoints.KNOWLEDGE_FILE_ITEM)
    suspend fun deleteKnowledgeFile(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.AI_TIMELINE)
    suspend fun getAiTimeline(@Query("category") category: String? = null): Response<AiTimelineResponse>

    @GET(Fd53Endpoints.PROMPT_VERSIONS)
    suspend fun getPromptVersions(): Response<PromptVersionsResponse>

    @POST(Fd53Endpoints.PROMPT_VERSIONS)
    suspend fun savePromptVersion(@Body request: SavePromptVersionRequest): Response<PromptVersionDto>

    @POST(Fd53Endpoints.COMMAND_CENTER)
    suspend fun sendCommandCenter(@Body request: CommandCenterRequest): Response<CommandCenterResponse>

    @GET(Fd53Endpoints.WORKFLOW_HISTORY)
    suspend fun getWorkflowHistory(): Response<WorkflowHistoryResponse>

    // Production Reliability, Trust Center, Account Lifecycle, Developer Platform, Usage Intelligence, Activity, Help & Releases
    @GET(Fd53Endpoints.RELIABILITY_STATUS)
    suspend fun getReliabilityStatus(): Response<ReliabilityStatusResponse>

    @POST(Fd53Endpoints.ISSUES_REPORT)
    suspend fun reportIssue(@Body request: ReportIssueRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.TRUST_OVERVIEW)
    suspend fun getTrustOverview(): Response<TrustDataSummaryResponse>

    @PUT(Fd53Endpoints.TRUST_PRIVACY_CONTROLS)
    suspend fun updateTrustPrivacyControls(@Body request: TrustPrivacyControlsDto): Response<TrustPrivacyControlsDto>

    @HTTP(method = "DELETE", path = Fd53Endpoints.TRUST_DELETE_DATA, hasBody = true)
    suspend fun deleteTrustData(@Body request: DeleteDataRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.ACCOUNT_EXPORT)
    suspend fun requestAccountExport(): Response<AccountExportResponse>

    @PUT(Fd53Endpoints.ACCOUNT_RECOVERY)
    suspend fun updateAccountRecovery(@Body request: AccountRecoveryRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.DEVELOPER_DOCS)
    suspend fun getDeveloperDocs(): Response<DeveloperDocsResponse>

    @GET(Fd53Endpoints.DEVELOPER_REQUEST_HISTORY)
    suspend fun getDeveloperRequestHistory(): Response<DeveloperRequestHistoryResponse>

    @POST(Fd53Endpoints.DEVELOPER_API_KEY_REQUEST)
    suspend fun requestDeveloperApiKey(@Body request: ApiKeyProvisionRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.DEVELOPER_WEBHOOK_TEST)
    suspend fun testDeveloperWebhook(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.USAGE_INTELLIGENCE)
    suspend fun getUsageIntelligence(): Response<UsageIntelligenceResponse>

    @GET(Fd53Endpoints.GLOBAL_ACTIVITY)
    suspend fun getGlobalActivity(@Query("category") category: String? = null): Response<GlobalActivityResponse>

    @GET(Fd53Endpoints.HELP_CENTER)
    suspend fun getHelpCenter(@Query("category") category: String? = null): Response<HelpCenterResponse>

    @POST(Fd53Endpoints.SUPPORT_TICKETS)
    suspend fun submitSupportTicket(@Body request: SupportTicketRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.RELEASES)
    suspend fun getReleases(): Response<ReleaseManagementResponse>

    // FD53 Marketplace Ecosystem
    @GET(Fd53Endpoints.MARKETPLACE_TOOLS)
    suspend fun getMarketplaceTools(@Query("category") category: String? = null): Response<MarketplaceToolsResponse>

    @GET(Fd53Endpoints.MARKETPLACE_WORKFLOWS)
    suspend fun getMarketplaceWorkflows(@Query("category") category: String? = null): Response<MarketplaceWorkflowsResponse>

    @GET(Fd53Endpoints.MARKETPLACE_RECOMMENDATIONS)
    suspend fun getMarketplaceRecommendations(): Response<MarketplaceRecommendationsResponse>

    @GET(Fd53Endpoints.MARKETPLACE_INDUSTRY)
    suspend fun getIndustrySolutions(@Query("industry") industry: String? = null): Response<IndustrySolutionsResponse>

    @GET(Fd53Endpoints.MARKETPLACE_INTEGRATIONS)
    suspend fun getMarketplaceIntegrations(@Query("category") category: String? = null): Response<MarketplaceIntegrationsResponse>

    @POST(Fd53Endpoints.MARKETPLACE_INTEGRATION_TOGGLE)
    suspend fun toggleMarketplaceIntegration(@Path("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.MARKETPLACE_PUBLISH)
    suspend fun submitMarketplaceItem(@Body request: MarketplaceSubmissionRequest): Response<MarketplaceSubmissionDto>

    @GET(Fd53Endpoints.MARKETPLACE_SUBMISSIONS)
    suspend fun getMarketplaceSubmissions(): Response<MarketplaceSubmissionsResponse>

    @POST(Fd53Endpoints.MARKETPLACE_FAVORITE)
    suspend fun toggleMarketplaceFavorite(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.MARKETPLACE_REVIEWS)
    suspend fun getMarketplaceReviews(@Path("id") id: String): Response<MarketplaceReviewsResponse>

    @POST(Fd53Endpoints.MARKETPLACE_REVIEWS)
    suspend fun submitMarketplaceReview(
        @Path("id") id: String,
        @Body request: SubmitMarketplaceReviewRequest
    ): Response<MarketplaceReviewDto>

    @POST(Fd53Endpoints.MARKETPLACE_REVIEW_REPLY)
    suspend fun replyMarketplaceReview(
        @Path("reviewId") reviewId: String,
        @Body request: MarketplaceReviewReplyRequest
    ): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.MARKETPLACE_REPORT)
    suspend fun reportMarketplaceItem(
        @Path("id") id: String,
        @Body request: MarketplaceReportRequest
    ): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.MARKETPLACE_ANALYTICS)
    suspend fun getMarketplaceAnalytics(): Response<MarketplaceAnalyticsResponse>

    // Onboarding, Tutorials, Home Personalization, Achievements, Growth, Sharing, Feedback & App Store Readiness
    @GET(Fd53Endpoints.ONBOARDING_PREFERENCES)
    suspend fun getOnboardingPreferences(): Response<OnboardingPreferencesDto>

    @PUT(Fd53Endpoints.ONBOARDING_PREFERENCES)
    suspend fun saveOnboardingPreferences(@Body request: OnboardingPreferencesDto): Response<OnboardingPreferencesDto>

    @GET(Fd53Endpoints.GUIDED_TUTORIALS)
    suspend fun getGuidedTutorials(): Response<GuidedTutorialsResponse>

    @POST(Fd53Endpoints.TUTORIAL_PROGRESS)
    suspend fun updateTutorialProgress(
        @Path("id") id: String,
        @Body request: TutorialProgressRequest
    ): Response<GuidedTutorialDto>

    @GET(Fd53Endpoints.HOME_PERSONALIZATION)
    suspend fun getHomePersonalization(): Response<HomePersonalizationResponse>

    @GET(Fd53Endpoints.ACHIEVEMENTS)
    suspend fun getAchievements(): Response<AchievementsResponse>

    @GET(Fd53Endpoints.COMMUNITY_SUGGESTIONS)
    suspend fun getCreatorSuggestions(): Response<CreatorSuggestionsResponse>

    @GET(Fd53Endpoints.COMMUNITY_CHALLENGES)
    suspend fun getCommunityChallenges(): Response<CommunityChallengesResponse>

    @POST(Fd53Endpoints.COMMUNITY_CHALLENGE_JOIN)
    suspend fun joinCommunityChallenge(@Path("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.SHARE_LINKS)
    suspend fun createShareLink(@Body request: CreateShareLinkRequest): Response<ShareLinkResponse>

    @GET(Fd53Endpoints.SHARE_PREVIEW)
    suspend fun getPublicPreview(@Path("slug") slug: String): Response<PublicPreviewPageResponse>

    @POST(Fd53Endpoints.FEEDBACK)
    suspend fun submitFeedback(@Body request: FeedbackSubmitRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.HELP_SEARCH)
    suspend fun searchHelpDocumentation(@Query("q") query: String): Response<HelpCenterResponse>

    @POST(Fd53Endpoints.APP_RATING)
    suspend fun submitAppRating(@Body request: AppRatingRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.LEGAL_TERMS_ACCEPT)
    suspend fun acceptTerms(): Response<GenericStatusResponse>

    // Auth, Sessions & Account Sync
    @POST(Fd53Endpoints.AUTH_REGISTER)
    suspend fun registerUser(@Body request: RegisterRequest): Response<AuthSessionResponse>

    @POST(Fd53Endpoints.AUTH_LOGIN_EMAIL)
    suspend fun loginWithEmail(@Body request: EmailLoginRequest): Response<AuthSessionResponse>

    @POST(Fd53Endpoints.AUTH_PASSWORD_RESET)
    suspend fun requestPasswordReset(@Body request: PasswordResetRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.AUTH_OAUTH_START)
    suspend fun getGoogleUrl(): Response<GoogleUrlResponse>

    @POST(Fd53Endpoints.AUTH_OAUTH_EXCHANGE)
    suspend fun exchangeGoogleOAuth(@Body request: GoogleExchangeRequest): Response<AuthSessionResponse>

    @DELETE(Fd53Endpoints.USERS_ME_DELETE)
    suspend fun deleteAccount(): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_EMAIL_REQUEST)
    suspend fun requestEmailVerification(@Body request: EmailCodeRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_EMAIL_VERIFY)
    suspend fun verifyEmailCode(@Body request: EmailVerifyCodeRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_PHONE_OTP)
    suspend fun requestPhoneOtp(@Body request: PhoneOtpRequest): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_PHONE_VERIFY)
    suspend fun verifyPhoneOtp(@Body request: PhoneVerifyRequest): Response<AuthSessionResponse>

    @POST(Fd53Endpoints.AUTH_REFRESH)
    suspend fun refreshSession(@Body request: RefreshTokenRequest): Response<TokenRefreshResponse>

    @GET(Fd53Endpoints.AUTH_ME)
    suspend fun getProfile(): Response<Fd53UserProfile>

    @GET(Fd53Endpoints.AUTH_SESSIONS)
    suspend fun getDeviceSessions(): Response<DeviceSessionsResponse>

    @DELETE(Fd53Endpoints.AUTH_SESSION_ITEM)
    suspend fun revokeDeviceSession(@Path("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_LOGOUT)
    suspend fun logout(): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.AUTH_LOGOUT_ALL)
    suspend fun logoutAllDevices(): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.ACCOUNT_SYNC)
    suspend fun syncAccount(): Response<AccountSyncResponse>

    @PUT(Fd53Endpoints.ACCOUNT_PREFERENCES)
    suspend fun updateAccountPreferences(@Body request: AccountPreferencesSyncDto): Response<GenericStatusResponse>

    // Dashboard, Analytics & Credits
    @GET(Fd53Endpoints.DASHBOARD_SUMMARY)
    suspend fun getDashboardSummary(): Response<DashboardSummaryResponse>

    @GET(Fd53Endpoints.ANALYTICS_STUDIO)
    suspend fun getStudioAnalytics(): Response<StudioAnalyticsResponse>

    @GET(Fd53Endpoints.CREDITS_USAGE)
    suspend fun getCreditsUsage(): Response<CreditsUsageResponse>

    // FD53 AI Core Engine
    @GET(Fd53Endpoints.AI_CORE_STATUS)
    suspend fun getAiCoreStatus(): Response<AiCoreStatusResponse>

    @POST(Fd53Endpoints.AI_CORE_INTENT)
    suspend fun detectAiCoreIntent(@Body request: AiCoreIntentRequest): Response<AiCoreIntentResponse>

    @POST(Fd53Endpoints.AI_CORE_EXECUTE)
    suspend fun executeAiCore(@Body request: AiCoreExecuteRequest): Response<AiTaskDto>

    // Unified AI Task System
    @GET(Fd53Endpoints.TASKS)
    suspend fun getTasks(): Response<AiTasksResponse>

    @GET(Fd53Endpoints.TASK_DETAIL)
    suspend fun getTaskDetail(@Path("id") id: String): Response<AiTaskDto>

    @POST(Fd53Endpoints.TASK_CREATE)
    suspend fun createTask(@Body request: CreateAiTaskRequest): Response<AiTaskDto>

    @POST(Fd53Endpoints.TASK_CANCEL)
    suspend fun cancelTask(@Query("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.TASK_RETRY)
    suspend fun retryTask(@Query("id") id: String): Response<AiTaskDto>

    @POST(Fd53Endpoints.TASK_PAUSE)
    suspend fun pauseTask(@Query("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.TASK_RESUME)
    suspend fun resumeTask(@Query("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.TEMPLATES)
    suspend fun getTemplates(@Query("category") category: String? = null): Response<TemplatesResponse>

    @GET(Fd53Endpoints.SMART_COLLECTIONS)
    suspend fun getSmartCollection(@Path("category") category: String): Response<MediaGalleryResponse>

    // AI Models Catalog
    @GET(Fd53Endpoints.MODELS)
    suspend fun getModels(): Response<AiModelsResponse>

    // Global Workspace Search
    @GET(Fd53Endpoints.WORKSPACE_SEARCH)
    suspend fun searchWorkspace(
        @Query("q") query: String,
        @Query("category") category: String? = null
    ): Response<GlobalSearchResponse>

    // Team Collaboration
    @GET(Fd53Endpoints.TEAM_MEMBERS)
    suspend fun getTeamMembers(): Response<TeamMembersResponse>

    @POST(Fd53Endpoints.TEAM_INVITE)
    suspend fun inviteTeamMember(@Body request: InviteMemberRequest): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.TEAM_COMMENTS)
    suspend fun getTeamComments(): Response<TeamCommentsResponse>

    @POST(Fd53Endpoints.TEAM_COMMENTS)
    suspend fun postTeamComment(@Body request: PostCommentRequest): Response<TeamCommentDto>

    @GET(Fd53Endpoints.TEAM_ACTIVITY)
    suspend fun getTeamActivity(): Response<TeamActivityResponse>

    // AI Marketplace
    @GET(Fd53Endpoints.MARKETPLACE)
    suspend fun getMarketplace(@Query("category") category: String? = null): Response<MarketplaceResponse>

    // Workflow Builder
    @POST(Fd53Endpoints.WORKFLOWS_EXECUTE)
    suspend fun executeWorkflow(@Body request: ExecuteWorkflowRequest): Response<StudioJobResponse>

    // Export Pipeline
    @POST(Fd53Endpoints.EXPORT)
    suspend fun requestExport(@Body request: ExportRequest): Response<ExportResponse>

    // FD53 AI Core Platform Capabilities (discovery + workflow routes)
    @GET(Fd53Endpoints.PLATFORM_CAPABILITIES)
    suspend fun getPlatformCapabilities(): Response<PlatformCapabilitiesResponse>

    @POST(Fd53Endpoints.PLATFORM_RUN)
    suspend fun runPlatformCapability(@Body request: PlatformRunRequest): Response<PlatformRunResponse>

    @POST(Fd53Endpoints.PLATFORM_WORKFLOWS)
    suspend fun startPlatformWorkflow(@Body request: PlatformWorkflowRequest): Response<PlatformWorkflowStartResponse>

    @GET(Fd53Endpoints.PLATFORM_WORKFLOWS)
    suspend fun listPlatformWorkflows(@Query("limit") limit: Int = 25): Response<PlatformWorkflowsResponse>

    @GET(Fd53Endpoints.PLATFORM_WORKFLOW_ITEM)
    suspend fun getPlatformWorkflow(@Path("workflowId") workflowId: String): Response<PlatformWorkflowResponse>

    @POST(Fd53Endpoints.PLATFORM_WORKFLOW_PROCESS)
    suspend fun processPlatformWorkflow(@Path("workflowId") workflowId: String): Response<PlatformWorkflowResponse>

    @POST(Fd53Endpoints.PLATFORM_WORKFLOW_CANCEL)
    suspend fun cancelPlatformWorkflow(@Path("workflowId") workflowId: String): Response<PlatformWorkflowResponse>

    @GET(Fd53Endpoints.PLATFORM_MEDIA_JOBS)
    suspend fun listPlatformMediaJobs(
        @Query("limit") limit: Int = 25,
        @Query("workflowId") workflowId: String? = null
    ): Response<PlatformMediaJobsResponse>

    @GET(Fd53Endpoints.PLATFORM_MEDIA_JOB_ITEM)
    suspend fun getPlatformMediaJob(@Path("jobId") jobId: String): Response<PlatformMediaJobResponse>

    @POST(Fd53Endpoints.PLATFORM_MEDIA_JOB_PROCESS)
    suspend fun processPlatformMediaJob(@Path("jobId") jobId: String): Response<PlatformMediaJobActionResponse>

    @POST(Fd53Endpoints.PLATFORM_MEDIA_JOB_RETRY)
    suspend fun retryPlatformMediaJob(@Path("jobId") jobId: String): Response<PlatformMediaJobActionResponse>

    @POST(Fd53Endpoints.PLATFORM_MEDIA_JOB_CANCEL)
    suspend fun cancelPlatformMediaJob(@Path("jobId") jobId: String): Response<PlatformMediaJobActionResponse>

    @GET(Fd53Endpoints.PLATFORM_MEDIA_PROVIDERS)
    suspend fun getPlatformMediaProviders(): Response<PlatformMediaProvidersResponse>

    @GET(Fd53Endpoints.PLATFORM_ASSETS)
    suspend fun listPlatformAssets(
        @Query("workflowId") workflowId: String? = null,
        @Query("limit") limit: Int = 50
    ): Response<PlatformAssetsResponse>

    // AI Chat & Conversation Management (strictly live OpenAPI routes)
    @POST(Fd53Endpoints.CHAT_MESSAGES)
    suspend fun sendChatMessage(@Body request: ChatRequest): Response<ChatResponse>

    @GET(Fd53Endpoints.CHAT_CONVERSATIONS)
    suspend fun getConversations(@Query("q") query: String? = null): Response<ConversationsResponse>

    @GET(Fd53Endpoints.CHAT_THREAD_MESSAGES)
    suspend fun getThreadMessages(
        @Path("threadId") threadId: String,
        @Query("limit") limit: Int = 50
    ): Response<List<ThreadMessageDto>>

    @POST(Fd53Endpoints.CHAT_THREAD_MESSAGES)
    suspend fun appendThreadMessage(
        @Path("threadId") threadId: String,
        @Body request: AppendThreadMessageRequest
    ): Response<AppendThreadMessageResponse>

    @PATCH(Fd53Endpoints.CHAT_THREAD_ITEM)
    suspend fun updateConversation(
        @Path("threadId") threadId: String,
        @Body request: UpdateConversationRequest
    ): Response<ConversationSummaryDto>

    @DELETE(Fd53Endpoints.CHAT_CONVERSATION_ITEM)
    suspend fun deleteConversation(@Path("id") id: String): Response<GenericStatusResponse>

    // Projects Workspace
    @GET(Fd53Endpoints.PROJECTS)
    suspend fun getProjects(): Response<ProjectsResponse>

    @POST(Fd53Endpoints.PROJECTS)
    suspend fun createProject(@Body request: CreateProjectRequest): Response<ProjectDto>

    @GET(Fd53Endpoints.PROJECT_ITEM)
    suspend fun getProjectDetail(@Path("id") id: String): Response<ProjectDetailDto>

    @DELETE(Fd53Endpoints.PROJECT_ITEM)
    suspend fun deleteProject(@Path("id") id: String): Response<GenericStatusResponse>

    // Prompt Library
    @GET(Fd53Endpoints.PROMPTS)
    suspend fun getPrompts(
        @Query("category") category: String? = null,
        @Query("q") query: String? = null
    ): Response<PromptsResponse>

    @POST(Fd53Endpoints.PROMPTS)
    suspend fun savePrompt(@Body request: SavePromptRequest): Response<PromptItemDto>

    @POST(Fd53Endpoints.PROMPT_FAVORITE)
    suspend fun togglePromptFavorite(@Path("id") id: String): Response<PromptItemDto>

    @POST(Fd53Endpoints.PROMPT_DUPLICATE)
    suspend fun duplicatePrompt(@Path("id") id: String): Response<PromptItemDto>

    // Generation Queue
    @GET(Fd53Endpoints.JOBS)
    suspend fun getJobsQueue(): Response<JobsQueueResponse>

    @POST(Fd53Endpoints.JOB_CANCEL)
    suspend fun cancelJob(@Query("id") id: String): Response<GenericStatusResponse>

    @POST(Fd53Endpoints.JOB_RETRY)
    suspend fun retryJob(@Query("id") id: String): Response<GenerationJobDto>

    // Media Gallery
    @GET(Fd53Endpoints.MEDIA)
    suspend fun getMediaGallery(
        @Query("type") type: String,
        @Query("sort") sort: String = "newest",
        @Query("q") query: String? = null,
        @Query("favorite") favoriteOnly: Boolean? = null
    ): Response<MediaGalleryResponse>

    @POST(Fd53Endpoints.MEDIA_FAVORITE)
    suspend fun toggleMediaFavorite(@Path("id") id: String): Response<MediaItemDto>

    @PATCH(Fd53Endpoints.MEDIA_ITEM)
    suspend fun renameMedia(
        @Path("id") id: String,
        @Body request: RenameMediaRequest
    ): Response<MediaItemDto>

    @DELETE(Fd53Endpoints.MEDIA_ITEM)
    suspend fun deleteMedia(@Path("id") id: String): Response<GenericStatusResponse>

    // Studios & Generation
    @POST(Fd53Endpoints.STUDIO_GENERATE)
    suspend fun runUniversalTool(@Body request: UniversalGenerateRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.IMAGES_GENERATE)
    suspend fun generateImage(@Body request: ImageGenerateRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.IMAGES_EDIT)
    suspend fun editImage(@Body request: ImageEditRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.VIDEOS_GENERATE)
    suspend fun generateVideo(@Body request: VideoGenerateRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.VIDEOS_EDIT)
    suspend fun editVideo(@Body request: VideoEditRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.MOVIE_STUDIO_GENERATE)
    suspend fun runMovieStudio(@Body request: MovieStudioRequest): Response<StudioJobResponse>

    @POST(Fd53Endpoints.BUSINESS_STUDIO_GENERATE)
    suspend fun runBusinessStudio(@Body request: BusinessStudioRequest): Response<StudioJobResponse>

    // Uploads & AI Core File Processing
    @Multipart
    @POST(Fd53Endpoints.UPLOADS)
    suspend fun uploadFile(@Part file: MultipartBody.Part): Response<FileUploadResponse>

    @POST(Fd53Endpoints.UPLOAD_PROCESS)
    suspend fun processUploadedFile(
        @Query("file_id") fileId: String,
        @Body request: FileProcessRequest
    ): Response<FileProcessResponse>

    @GET(Fd53Endpoints.LIBRARY)
    suspend fun getLibrary(@Query("category") category: String): Response<LibraryResponse>

    @DELETE(Fd53Endpoints.LIBRARY_ITEM)
    suspend fun deleteLibraryItem(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.NOTIFICATIONS)
    suspend fun getNotifications(): Response<NotificationsResponse>

    @POST(Fd53Endpoints.NOTIFICATION_READ)
    suspend fun markNotificationRead(@Path("id") id: String): Response<GenericStatusResponse>

    @GET(Fd53Endpoints.SUBSCRIPTION_PLANS)
    suspend fun getSubscriptionPlans(): Response<SubscriptionPlansResponse>

    @POST(Fd53Endpoints.SUBSCRIPTION_CHECKOUT)
    suspend fun createCheckoutSession(@Body request: CheckoutSessionRequest): Response<CheckoutSessionResponse>

    @GET(Fd53Endpoints.ACCOUNT_USAGE)
    suspend fun getAccountUsage(): Response<AccountUsageResponse>
}
