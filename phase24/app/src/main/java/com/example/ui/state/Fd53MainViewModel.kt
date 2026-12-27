package com.example.ui.state

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.Fd53Config
import com.example.config.Fd53Endpoints
import com.example.data.api.*
import com.example.data.network.NetworkMonitor
import com.example.data.prefs.ClientPreferences
import com.example.data.prefs.ClientUiPreferences
import com.example.data.prefs.ThemeMode
import com.example.data.repository.Fd53Repository
import com.example.data.repository.toAppError
import com.example.data.security.SecureTokenStorage
import com.example.diagnostics.*
import com.example.model.AttachedFileUi
import com.example.model.ChatMessageUi
import com.example.routing.Fd53IntentRouteResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Fd53GenerationFlowState(
    val currentStep: Int = 0, // 0=idle, 1=prompt, 2=capability, 3=upload, 4=submit, 5=tracking, 6=result, 7=saved_to_library
    val capabilityKey: String = Fd53CapabilityKeys.CHAT,
    val prompt: String = "",
    val taskId: String? = null,
    val progressPercent: Int = 0,
    val statusLabel: String = "Ready",
    val resultSummary: String? = null,
    val resultUrl: String? = null,
    val savedToLibrary: Boolean = false,
    val error: Fd53AppError? = null
)

data class BackendBannerState(
    val endpoint: String? = null,
    val message: String? = null,
    val isSuccess: Boolean = false
)

data class ImageVersionUi(
    val id: String,
    val label: String,
    val prompt: String,
    val action: String,
    val timestampLabel: String
)

enum class Fd53TokenStatus(val label: String) {
    VALID("Valid"),
    EXPIRED("Expired"),
    MISSING("Missing")
}

data class Fd53UiState(
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val isOfflineSnapshot: Boolean = false,
    val isAuthChecked: Boolean = false,
    val requiresSignIn: Boolean = false,
    val accessTokenStatus: Fd53TokenStatus = Fd53TokenStatus.MISSING,
    val refreshTokenStatus: Fd53TokenStatus = Fd53TokenStatus.MISSING,
    val sessionUser: Fd53UserProfile? = null,
    val pendingOtpSent: Boolean = false,
    // Chat & Conversations
    val activeConversationId: String? = null,
    val activeThreadId: String? = null,
    val activeProjectId: String? = null,
    val chatMessages: List<ChatMessageUi> = emptyList(),
    val conversations: List<ConversationSummaryDto> = emptyList(),
    val attachments: List<AttachedFileUi> = emptyList(),
    // Workspace & Enterprise
    val projects: List<ProjectDto> = emptyList(),
    val selectedProjectDetail: ProjectDetailDto? = null,
    val prompts: List<PromptItemDto> = emptyList(),
    val jobsQueue: List<GenerationJobDto> = emptyList(),
    val aiTasks: List<AiTaskDto> = emptyList(),
    val aiModels: List<AiModelDto> = emptyList(),
    val creditsUsage: CreditsUsageResponse? = null,
    val searchResults: List<GlobalSearchResultDto> = emptyList(),
    val teamMembers: List<TeamMemberDto> = emptyList(),
    val teamComments: List<TeamCommentDto> = emptyList(),
    val teamActivity: List<TeamActivityDto> = emptyList(),
    val marketplaceItems: List<MarketplaceItemDto> = emptyList(),
    val templates: List<TemplateItemDto> = emptyList(),
    val collectionItems: List<MediaItemDto> = emptyList(),
    val viewerMediaItem: MediaItemDto? = null,
    val studioAnalytics: StudioAnalyticsResponse? = null,
    val mediaItems: List<MediaItemDto> = emptyList(),
    val downloads: List<DownloadTaskDto> = emptyList(),
    val dashboardSummary: DashboardSummaryResponse? = null,
    val imageVersions: List<ImageVersionUi> = emptyList(),
    // Library, Notifications, Subscription & Usage
    val libraryItems: List<LibraryItemDto> = emptyList(),
    val notifications: List<NotificationItemDto> = emptyList(),
    val unreadNotifications: Int = 0,
    val remotePlans: List<SubscriptionPlanDto> = emptyList(),
    val accountUsage: AccountUsageResponse? = null,
    val lastJobResponse: StudioJobResponse? = null,
    // Backend Platform, Capabilities, Security & Release Prep
    val backendHealth: BackendHealthResponse? = null,
    val observedApiVersion: String = Fd53Config.API_VERSION,
    val capabilities: Map<String, Boolean> = emptyMap(),
    val featureFlags: Map<String, Boolean> = emptyMap(),
    val deviceSessions: List<DeviceSessionDto> = emptyList(),
    val appVersionInfo: AppVersionResponse? = null,
    val crashReportingEnabled: Boolean = false,
    val legalDocument: LegalDocumentResponse? = null,
    val activeSessionExpiresAtMs: Long = 0L,
    val activeSessionId: String? = null,
    val activeError: Fd53AppError? = null,
    val realtimeEvents: List<RealtimeEventDto> = emptyList(),
    val generationFlow: Fd53GenerationFlowState = Fd53GenerationFlowState(),
    // FD53 AI Core Platform Capabilities (AI Studio)
    val platformCapabilities: List<PlatformCapabilityDto> = emptyList(),
    val platformCapabilitiesLoading: Boolean = false,
    val platformCapabilitiesError: String? = null,
    val platformActiveCapability: String? = null,
    val platformActivePrompt: String = "",
    val platformResult: PlatformRunResponse? = null,
    val platformWorkflow: PlatformWorkflowDto? = null,
    val platformWorkflowHistory: List<PlatformWorkflowDto> = emptyList(),
    val platformMediaJobs: List<PlatformMediaJobPlanDto> = emptyList(),
    val platformMediaJobRecords: List<PlatformMediaJobDto> = emptyList(),
    val platformAssets: List<PlatformMediaAssetDto> = emptyList(),
    val platformMediaProviders: List<PlatformMediaProviderStatusDto> = emptyList(),
    val platformJobActionId: String? = null,
    val platformIsRunning: Boolean = false,
    val platformError: String? = null,
    val platformLastAction: String? = null,
    val isAccountSyncing: Boolean = false,
    val lastAccountSyncLabel: String? = null,
    val creatorProfile: CreatorProfileResponse? = null,
    val communityCreations: List<CommunityCreationDto> = emptyList(),
    val featuredCreators: List<CommunityCreatorDto> = emptyList(),
    val monetizationDashboard: MonetizationDashboardResponse? = null,
    val creatorAnalytics: CreatorAnalyticsResponse? = null,
    val reviews: List<ReviewItemDto> = emptyList(),
    // Enterprise Suite
    val organizations: List<OrganizationDto> = emptyList(),
    val enterpriseDashboard: EnterpriseDashboardResponse? = null,
    val projectTasks: List<ProjectTaskDto> = emptyList(),
    val projectApprovalStage: String = "Draft",
    val enterpriseAssets: List<EnterpriseAssetDto> = emptyList(),
    val loginHistory: List<LoginHistoryDto> = emptyList(),
    val securityAlerts: List<SecurityAlertDto> = emptyList(),
    val securitySettings: SecuritySettingsDto = SecuritySettingsDto(),
    val developerApiKeys: List<ApiKeyItemDto> = emptyList(),
    val developerWebhooks: List<WebhookConfigDto> = emptyList(),
    val developerUsage: DeveloperUsageResponse? = null,
    // AI Experience Layer
    val aiMemories: List<AiMemoryDto> = emptyList(),
    val aiMemoryEnabled: Boolean = true,
    val aiQualityControls: AiQualityControlsDto = AiQualityControlsDto(),
    val knowledgeFiles: List<KnowledgeFileDto> = emptyList(),
    val aiTimeline: List<AiTimelineEventDto> = emptyList(),
    val promptVersions: List<PromptVersionDto> = emptyList(),
    val commandCenterReply: String? = null,
    val workflowHistory: List<WorkflowExecutionRecordDto> = emptyList(),
    // Production Reliability, Trust Center, Developer Platform, Usage Intelligence, Activity, Help & Releases
    val reliabilityStatus: ReliabilityStatusResponse? = null,
    val trustSummary: TrustDataSummaryResponse? = null,
    val lastExportStatus: AccountExportResponse? = null,
    val developerDocs: List<ApiDocEndpointDto> = emptyList(),
    val developerRequestHistory: List<DeveloperRequestLogDto> = emptyList(),
    val usageIntelligence: UsageIntelligenceResponse? = null,
    val globalActivity: List<GlobalActivityItemDto> = emptyList(),
    val helpArticles: List<HelpArticleDto> = emptyList(),
    val releaseInfo: ReleaseManagementResponse? = null,
    // FD53 Marketplace Ecosystem
    val marketplaceTools: List<MarketplaceToolDto> = emptyList(),
    val marketplaceWorkflows: List<MarketplaceWorkflowDto> = emptyList(),
    val marketplaceRecommendations: MarketplaceRecommendationsResponse? = null,
    val industrySolutions: List<IndustrySolutionItemDto> = emptyList(),
    val marketplaceIntegrations: List<MarketplaceIntegrationDto> = emptyList(),
    val marketplaceSubmissions: List<MarketplaceSubmissionDto> = emptyList(),
    val activeMarketplaceReviews: List<MarketplaceReviewDto> = emptyList(),
    val marketplaceAnalytics: MarketplaceAnalyticsResponse? = null,
    // Onboarding, Tutorials, Personalization, Achievements, Growth, Sharing & Readiness
    val onboardingPrefs: OnboardingPreferencesDto = OnboardingPreferencesDto(),
    val guidedTutorials: List<GuidedTutorialDto> = emptyList(),
    val homePersonalization: HomePersonalizationResponse? = null,
    val achievements: List<AchievementDto> = emptyList(),
    val achievementPoints: Int = 0,
    val creatorSuggestions: List<CommunityCreatorDto> = emptyList(),
    val communityChallenges: List<CommunityChallengeDto> = emptyList(),
    val latestShareLink: ShareLinkResponse? = null,
    val publicPreviewPage: PublicPreviewPageResponse? = null,
    val assistantReplyPreview: String? = null,
    // FD53 AI Core Engine & Telemetry
    val aiCoreStatus: AiCoreStatusResponse? = null,
    val lastDetectedIntent: AiCoreIntentResponse? = null,
    val lastRoutedIntent: Fd53IntentRouteResult? = null,
    val lastBackendIntentLabel: String? = null,
    val isDetectingIntent: Boolean = false,
    val recentApiMetrics: List<ApiRequestTelemetryDto> = emptyList(),
    val recentApiErrors: List<ApiRequestTelemetryDto> = emptyList(),
    val lastChatWireTrace: HttpWireTraceDto? = null,
    val lastResponseTimeMs: Long? = null,
    val verificationReport: Fd53VerificationReport = Fd53VerificationReport(),
    val banner: BackendBannerState = BackendBannerState()
) {
    /**
     * Returns true unless FD53 Backend explicitly reports this capability as unavailable.
     */
    fun isCapabilityEnabled(key: String): Boolean = capabilities[key] ?: true

    val isUserSignedIn: Boolean
        get() = sessionUser != null || accessTokenStatus == Fd53TokenStatus.VALID
}

class Fd53MainViewModel internal constructor(
    application: Application,
    baseUrl: String
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, Fd53Config.BASE_URL)

    private val clientPrefs = ClientPreferences(application)
    private val secureTokenStorage = SecureTokenStorage(application)
    private val networkMonitor = NetworkMonitor(application)
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val projectsAdapter = moshi.adapter(ProjectsResponse::class.java)
    private var realtimeCursor: String? = null

    private val repository = Fd53Repository(
        baseUrl = baseUrl,
        onTokensRefreshedCallback = { access, refresh, expiresIn ->
            viewModelScope.launch {
                val sid = _uiState.value.activeSessionId
                secureTokenStorage.saveSession(access, refresh, expiresIn, sid)
                _uiState.update {
                    it.copy(
                        activeSessionExpiresAtMs = System.currentTimeMillis() + expiresIn * 1000L,
                        requiresSignIn = false,
                        accessTokenStatus = Fd53TokenStatus.VALID,
                        refreshTokenStatus = when {
                            !refresh.isNullOrBlank() && !Fd53Config.isTokenExpired(refresh) -> Fd53TokenStatus.VALID
                            !refresh.isNullOrBlank() -> Fd53TokenStatus.EXPIRED
                            else -> it.refreshTokenStatus
                        }
                    )
                }
            }
        },
        onSessionExpiredCallback = {
            viewModelScope.launch {
                secureTokenStorage.clearSession()
                _uiState.update {
                    it.copy(
                        sessionUser = null,
                        activeSessionExpiresAtMs = 0L,
                        activeSessionId = null,
                        requiresSignIn = true,
                        isAuthChecked = true,
                        accessTokenStatus = Fd53TokenStatus.EXPIRED,
                        refreshTokenStatus = if (it.refreshTokenStatus == Fd53TokenStatus.MISSING) {
                            Fd53TokenStatus.MISSING
                        } else {
                            Fd53TokenStatus.EXPIRED
                        },
                        activeError = null,
                        banner = BackendBannerState(
                            endpoint = Fd53Endpoints.AUTH_LOGIN_EMAIL,
                            message = "Your FD53 session expired. Please sign in to continue.",
                            isSuccess = false
                        )
                    )
                }
            }
        },
        onApiVersionObservedCallback = { version ->
            _uiState.update { it.copy(observedApiVersion = version) }
        },
        onRequestObservedCallback = { endpoint, method, statusCode, durationMs, errorMessage ->
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val metric = ApiRequestTelemetryDto(
                endpoint = endpoint,
                method = method,
                statusCode = statusCode,
                durationMs = durationMs,
                timestampLabel = stamp,
                errorMessage = errorMessage
            )
            _uiState.update { s ->
                s.copy(
                    lastResponseTimeMs = durationMs,
                    recentApiMetrics = (listOf(metric) + s.recentApiMetrics).take(25),
                    recentApiErrors = if (errorMessage != null) (listOf(metric) + s.recentApiErrors).take(20) else s.recentApiErrors
                )
            }
        },
        onWireTraceObservedCallback = { trace ->
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            _uiState.update { it.copy(lastChatWireTrace = trace.copy(timestampLabel = stamp)) }
        }
    )

    val prefs: StateFlow<ClientUiPreferences> = clientPrefs.preferencesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientUiPreferences()
    )

    private val _uiState = MutableStateFlow(Fd53UiState(isOnline = networkMonitor.isOnline.value))
    val uiState: StateFlow<Fd53UiState> = _uiState.asStateFlow()

    init {
        // Load previously synchronized project snapshot and saved chat conversation/thread IDs
        viewModelScope.launch {
            clientPrefs.cachedProjectsJsonFlow.firstOrNull()?.let { json ->
                runCatching { projectsAdapter.fromJson(json) }.getOrNull()?.let { cached ->
                    if (_uiState.value.projects.isEmpty() && cached.projects.isNotEmpty()) {
                        _uiState.update { it.copy(projects = cached.projects, isOfflineSnapshot = !it.isOnline) }
                    }
                }
            }
            val savedConvId = clientPrefs.activeConversationIdFlow.firstOrNull()?.takeIf { it.isNotBlank() }
            val savedThreadId = clientPrefs.activeThreadIdFlow.firstOrNull()?.takeIf { it.isNotBlank() } ?: savedConvId
            if (savedConvId != null && _uiState.value.activeConversationId == null) {
                _uiState.update { it.copy(activeConversationId = savedConvId, activeThreadId = savedThreadId) }
            }
        }
        // Check stored FD53 user session BEFORE running authenticated requests or auth/refresh
        viewModelScope.launch {
            val stored = secureTokenStorage.loadSession()
            var hasAuthenticatedSession = false

            if (stored == null) {
                repository.setSessionToken(null, null)
                _uiState.update {
                    it.copy(
                        isAuthChecked = true,
                        requiresSignIn = true,
                        accessTokenStatus = Fd53TokenStatus.MISSING,
                        refreshTokenStatus = Fd53TokenStatus.MISSING
                    )
                }
            } else {
                val storedRefreshToken = stored.refreshToken
                val accessExpired = Fd53Config.isTokenExpired(stored.accessToken, stored.expiresAtEpochMs)
                val refreshPresent = !storedRefreshToken.isNullOrBlank()
                val refreshValid = refreshPresent && !Fd53Config.isTokenExpired(storedRefreshToken)

                when {
                    !accessExpired -> {
                        repository.setSessionToken(stored.accessToken, storedRefreshToken)
                        hasAuthenticatedSession = true
                        _uiState.update {
                            it.copy(
                                isAuthChecked = true,
                                requiresSignIn = false,
                                accessTokenStatus = Fd53TokenStatus.VALID,
                                refreshTokenStatus = when {
                                    !refreshPresent -> Fd53TokenStatus.MISSING
                                    refreshValid -> Fd53TokenStatus.VALID
                                    else -> Fd53TokenStatus.EXPIRED
                                },
                                activeSessionExpiresAtMs = stored.expiresAtEpochMs,
                                activeSessionId = stored.sessionId
                            )
                        }
                    }
                    refreshValid && storedRefreshToken != null -> {
                        _uiState.update {
                            it.copy(
                                accessTokenStatus = Fd53TokenStatus.EXPIRED,
                                refreshTokenStatus = Fd53TokenStatus.VALID
                            )
                        }
                        if (_uiState.value.isOnline) {
                            when (val refreshRes = repository.refreshSession(storedRefreshToken)) {
                                is ApiResult.Success -> {
                                    val refreshed = refreshRes.data
                                    val nextRefresh = refreshed.refreshToken ?: storedRefreshToken
                                    repository.setSessionToken(refreshed.accessToken, nextRefresh)
                                    secureTokenStorage.saveSession(
                                        refreshed.accessToken,
                                        nextRefresh,
                                        refreshed.expiresInSeconds,
                                        stored.sessionId
                                    )
                                    hasAuthenticatedSession = true
                                    _uiState.update {
                                        it.copy(
                                            isAuthChecked = true,
                                            requiresSignIn = false,
                                            accessTokenStatus = Fd53TokenStatus.VALID,
                                            refreshTokenStatus = when {
                                                nextRefresh.isNullOrBlank() -> Fd53TokenStatus.MISSING
                                                Fd53Config.isTokenExpired(nextRefresh) -> Fd53TokenStatus.EXPIRED
                                                else -> Fd53TokenStatus.VALID
                                            },
                                            activeSessionExpiresAtMs = System.currentTimeMillis() + (refreshed.expiresInSeconds * 1000L),
                                            activeSessionId = stored.sessionId
                                        )
                                    }
                                }
                                is ApiResult.Error -> {
                                    secureTokenStorage.clearSession()
                                    repository.setSessionToken(null, null)
                                    _uiState.update {
                                        it.copy(
                                            isAuthChecked = true,
                                            requiresSignIn = true,
                                            sessionUser = null,
                                            activeSessionExpiresAtMs = 0L,
                                            activeSessionId = null,
                                            accessTokenStatus = Fd53TokenStatus.EXPIRED,
                                            refreshTokenStatus = Fd53TokenStatus.EXPIRED
                                        )
                                    }
                                }
                            }
                        } else {
                            _uiState.update { it.copy(isAuthChecked = true, requiresSignIn = false) }
                        }
                    }
                    else -> {
                        // Access token is expired and no valid refresh token exists — do NOT call auth/refresh
                        secureTokenStorage.clearSession()
                        repository.setSessionToken(null, null)
                        _uiState.update {
                            it.copy(
                                isAuthChecked = true,
                                requiresSignIn = true,
                                sessionUser = null,
                                activeSessionExpiresAtMs = 0L,
                                activeSessionId = null,
                                accessTokenStatus = Fd53TokenStatus.EXPIRED,
                                refreshTokenStatus = if (refreshPresent) Fd53TokenStatus.EXPIRED else Fd53TokenStatus.MISSING
                            )
                        }
                    }
                }
            }

            if (_uiState.value.isOnline) {
                checkBackendHealth(silent = true)
                checkAppVersion()
                if (Fd53Config.HAS_API_KEY || hasAuthenticatedSession) {
                    checkAiCoreStatus()
                    discoverCapabilities()
                }
                if (hasAuthenticatedSession) {
                    syncAccountAll()
                    syncHomePersonalization()
                    syncAiMemoriesSilent()
                    syncAiQualityControlsSilent()
                }
            }
        }
        // Observe connectivity changes and auto-sync when internet returns
        viewModelScope.launch {
            var wasOffline = !networkMonitor.isOnline.value
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online, isOfflineSnapshot = !online && it.projects.isNotEmpty()) }
                if (online && wasOffline) {
                    checkBackendHealth(silent = true)
                    if (Fd53Config.HAS_API_KEY || _uiState.value.isUserSignedIn) {
                        checkAiCoreStatus()
                        discoverCapabilities()
                    }
                    if (_uiState.value.isUserSignedIn) {
                        syncProjects()
                        syncTasks()
                        syncAiMemoriesSilent()
                        syncAccountAll()
                    }
                }
                wasOffline = !online
            }
        }
        // Active task status polling (2.5s when tasks are queued/processing)
        viewModelScope.launch {
            while (true) {
                val s = _uiState.value
                val activeTasks = s.aiTasks.filter {
                    it.status.lowercase() in setOf("waiting", "queued", "processing", "in_progress")
                }
                if (s.isOnline && activeTasks.isNotEmpty()) {
                    pollActiveTasks(activeTasks)
                    delay(Fd53Config.ACTIVE_TASK_POLL_INTERVAL_MS)
                } else {
                    delay(Fd53Config.REALTIME_POLL_INTERVAL_MS)
                }
            }
        }
        // Lifecycle-aware real-time events polling from FD53 Backend
        viewModelScope.launch {
            while (true) {
                delay(Fd53Config.REALTIME_POLL_INTERVAL_MS)
                val s = _uiState.value
                val hasActiveTask = s.aiTasks.any {
                    it.status.lowercase() in setOf("waiting", "queued", "processing", "in_progress")
                }
                if (s.isOnline && (hasActiveTask || s.sessionUser != null)) {
                    pollRealtimeEvents()
                }
            }
        }
    }

    override fun onCleared() {
        networkMonitor.release()
        super.onCleared()
    }

    private fun buildAiCoreContext(workspaceType: String? = null): AiCoreContextDto {
        val s = _uiState.value
        val p = prefs.value
        val q = s.aiQualityControls
        val activeProj = s.selectedProjectDetail?.project
            ?: s.projects.firstOrNull { it.id == s.activeProjectId }
        val fileIds = (
            s.attachments.mapNotNull { it.uploadedFileId } +
                s.knowledgeFiles.take(6).map { it.id } +
                s.selectedProjectDetail?.assets.orEmpty().take(6).map { it.id }
            ).distinct()
        val recentMsgs = s.chatMessages.takeLast(8).map {
            val role = if (it.isUser) "user" else "assistant"
            "$role: ${it.text.take(400)}"
        }
        val memories = if (s.aiMemoryEnabled) {
            s.aiMemories.take(12).map { "[${it.category}] ${it.title}: ${it.content}" }
        } else {
            emptyList()
        }
        val settingsMap = mapOf(
            "language" to p.languageCode,
            "theme" to p.themeMode.name.lowercase(),
            "quality" to q.quality,
            "speed" to q.speed,
            "creativity" to q.creativity.toString(),
            "output_format" to q.outputFormat,
            "privacy_level" to q.privacyLevel
        )
        return AiCoreContextDto(
            projectId = s.activeProjectId,
            projectName = activeProj?.name,
            workspaceType = workspaceType?.takeIf { it.isNotBlank() }
                ?: s.onboardingPrefs.userType,
            fileIds = fileIds,
            recentMessages = recentMsgs,
            memorySnippets = memories,
            userSettings = settingsMap
        )
    }

    private fun syncAiMemoriesSilent() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchAiMemories()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(aiMemories = res.data.memories, aiMemoryEnabled = res.data.memoryEnabled)
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    private fun syncAiQualityControlsSilent() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchAiQualityControls()) {
                is ApiResult.Success -> _uiState.update { it.copy(aiQualityControls = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun checkAiCoreStatus() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchAiCoreStatus()) {
                is ApiResult.Success -> _uiState.update { it.copy(aiCoreStatus = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun clearTelemetryErrors() {
        _uiState.update { it.copy(recentApiErrors = emptyList(), activeError = null) }
    }

    fun runSingleVerificationCheck(checkId: String) {
        if (checkId != "safety" && !guardOnline(Fd53Endpoints.HEALTH)) return
        viewModelScope.launch {
            _uiState.update { s ->
                s.copy(
                    verificationReport = s.verificationReport.copy(
                        isRunning = true,
                        checks = s.verificationReport.checks.map {
                            if (it.id == checkId) it.copy(status = VerificationCheckStatus.RUNNING, summary = "Running check...") else it
                        }
                    )
                )
            }
            val result = executeAndTrackVerificationCheck(checkId)
            _uiState.update { s ->
                s.copy(
                    verificationReport = s.verificationReport.copy(
                        isRunning = false,
                        lastRunAt = Fd53VerificationRunner.currentTimestampLabel(),
                        checks = s.verificationReport.checks.map { if (it.id == checkId) result else it }
                    )
                )
            }
        }
    }

    fun runEndToEndVerificationSuite() {
        viewModelScope.launch {
            val checkIds = _uiState.value.verificationReport.checks.map { it.id }
            _uiState.update { s ->
                s.copy(
                    verificationReport = s.verificationReport.copy(
                        isRunning = true,
                        checks = s.verificationReport.checks.map {
                            it.copy(status = VerificationCheckStatus.PENDING, summary = "Queued...")
                        }
                    )
                )
            }
            for (checkId in checkIds) {
                _uiState.update { s ->
                    s.copy(
                        verificationReport = s.verificationReport.copy(
                            checks = s.verificationReport.checks.map {
                                if (it.id == checkId) it.copy(status = VerificationCheckStatus.RUNNING, summary = "Verifying against FD53 Backend...") else it
                            }
                        )
                    )
                }
                val result = if (!_uiState.value.isOnline && checkId != "safety") {
                    VerificationCheckResult(
                        id = checkId,
                        title = _uiState.value.verificationReport.checks.first { it.id == checkId }.title,
                        endpoint = _uiState.value.verificationReport.checks.first { it.id == checkId }.endpoint,
                        status = VerificationCheckStatus.FAILED,
                        summary = "Offline: reconnect to verify against FD53 Backend"
                    )
                } else {
                    executeAndTrackVerificationCheck(checkId)
                }
                _uiState.update { s ->
                    s.copy(
                        verificationReport = s.verificationReport.copy(
                            checks = s.verificationReport.checks.map { if (it.id == checkId) result else it }
                        )
                    )
                }
            }
            val finalReport = _uiState.value.verificationReport
            _uiState.update { s ->
                s.copy(
                    verificationReport = s.verificationReport.copy(
                        isRunning = false,
                        lastRunAt = Fd53VerificationRunner.currentTimestampLabel()
                    ),
                    banner = BackendBannerState(
                        Fd53Endpoints.AI_CORE_STATUS,
                        "E2E Verification finished: ${finalReport.passedCount}/${finalReport.checks.size} passed, ${finalReport.failedCount} failed.",
                        finalReport.failedCount == 0
                    )
                )
            }
        }
    }

    private suspend fun executeAndTrackVerificationCheck(checkId: String): VerificationCheckResult {
        val snapshot = _uiState.value
        val result = Fd53VerificationRunner.runCheck(
            checkId = checkId,
            repository = repository,
            context = buildAiCoreContext("Diagnostics Verification"),
            activeConversationId = snapshot.activeConversationId,
            activeProjectId = snapshot.activeProjectId,
            uploadedFileIds = snapshot.attachments.mapNotNull { it.uploadedFileId },
            existingTasks = snapshot.aiTasks,
            hasAuthSession = snapshot.sessionUser != null || !repository.getCurrentToken().isNullOrBlank()
        )
        result.taskId?.takeIf { it.isNotBlank() }?.let { tid ->
            val trackedTask = AiTaskDto(
                taskId = tid,
                taskType = "Verification ($checkId)",
                title = result.title,
                status = if (result.status == VerificationCheckStatus.PASSED) "completed" else "queued",
                progressPercent = if (result.status == VerificationCheckStatus.PASSED) 100 else 25,
                resultText = result.summary,
                savedToLibrary = checkId == "story"
            )
            _uiState.update { s ->
                if (s.aiTasks.none { it.taskId == tid }) {
                    s.copy(aiTasks = listOf(trackedTask) + s.aiTasks)
                } else s
            }
        }
        return result
    }

    private fun guardOnline(endpoint: String): Boolean {
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    banner = BackendBannerState(
                        endpoint = endpoint,
                        message = "Offline mode active. AI generation requires an internet connection to FD53 Backend.",
                        isSuccess = false
                    )
                )
            }
            return false
        }
        return true
    }

    fun dismissBanner() = _uiState.update { it.copy(banner = BackendBannerState()) }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { clientPrefs.setThemeMode(mode) } }
    fun setLanguage(code: String) { viewModelScope.launch { clientPrefs.setLanguage(code) } }
    fun setPushEnabled(enabled: Boolean) { viewModelScope.launch { clientPrefs.setPushEnabled(enabled) } }
    fun setGenerationAlerts(enabled: Boolean) { viewModelScope.launch { clientPrefs.setGenerationAlerts(enabled) } }
    fun setPrivacyAnalytics(enabled: Boolean) { viewModelScope.launch { clientPrefs.setPrivacyAnalytics(enabled) } }
    fun setHighContrast(enabled: Boolean) { viewModelScope.launch { clientPrefs.setHighContrast(enabled) } }
    fun setReducedMotion(enabled: Boolean) { viewModelScope.launch { clientPrefs.setReducedMotion(enabled) } }
    fun setTextScaleFactor(scale: Float) { viewModelScope.launch { clientPrefs.setTextScaleFactor(scale) } }
    fun openMediaViewer(item: MediaItemDto) { _uiState.update { it.copy(viewerMediaItem = item) } }

    // Unified AI Task System
    fun syncTasks() {
        if (!guardOnline(Fd53Endpoints.TASKS)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchTasks()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, aiTasks = res.data.tasks) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun cancelTask(id: String) {
        if (!guardOnline(Fd53Endpoints.TASK_CANCEL)) return
        viewModelScope.launch {
            when (val res = repository.cancelTask(id)) {
                is ApiResult.Success -> syncTasks()
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun retryTask(id: String) {
        if (!guardOnline(Fd53Endpoints.TASK_RETRY)) return
        viewModelScope.launch {
            when (val res = repository.retryTask(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        aiTasks = s.aiTasks.map { if (it.taskId == id) res.data else it },
                        banner = BackendBannerState(Fd53Endpoints.TASK_RETRY, "Task ${res.data.taskId} re-queued.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun pauseTask(id: String) {
        if (!guardOnline(Fd53Endpoints.TASK_PAUSE)) return
        viewModelScope.launch {
            when (val res = repository.pauseTask(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(aiTasks = s.aiTasks.map { if (it.taskId == id) it.copy(status = "paused") else it }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun resumeTask(id: String) {
        if (!guardOnline(Fd53Endpoints.TASK_RESUME)) return
        viewModelScope.launch {
            when (val res = repository.resumeTask(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(aiTasks = s.aiTasks.map { if (it.taskId == id) it.copy(status = "processing") else it }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncTemplates(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.TEMPLATES)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchTemplates(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, templates = res.data.templates) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncSmartCollection(category: String) {
        if (!guardOnline(Fd53Endpoints.SMART_COLLECTIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchSmartCollection(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, collectionItems = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // AI Models Catalog
    fun syncModels() {
        if (!guardOnline(Fd53Endpoints.MODELS)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchModels()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, aiModels = res.data.models) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Credits & Usage
    fun syncCreditsUsage() {
        if (!guardOnline(Fd53Endpoints.CREDITS_USAGE)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchCreditsUsage()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, creditsUsage = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Studio Analytics & Dashboard
    fun syncDashboard() {
        if (!guardOnline(Fd53Endpoints.DASHBOARD_SUMMARY)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchDashboardSummary()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, dashboardSummary = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
            when (val analytics = repository.fetchStudioAnalytics()) {
                is ApiResult.Success -> _uiState.update { it.copy(studioAnalytics = analytics.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    // Global Workspace Search
    fun runGlobalSearch(query: String, category: String) {
        if (query.isBlank() || !guardOnline(Fd53Endpoints.WORKSPACE_SEARCH)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.searchWorkspace(query, category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, searchResults = res.data.results) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Team Collaboration
    fun syncTeam() {
        if (!guardOnline(Fd53Endpoints.TEAM_MEMBERS)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchTeamMembers()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, teamMembers = res.data.members) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
            when (val comments = repository.fetchTeamComments()) {
                is ApiResult.Success -> _uiState.update { it.copy(teamComments = comments.data.comments) }
                is ApiResult.Error -> Unit
            }
            when (val act = repository.fetchTeamActivity()) {
                is ApiResult.Success -> _uiState.update { it.copy(teamActivity = act.data.activities) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun inviteMember(email: String, role: String) {
        if (email.isBlank() || !guardOnline(Fd53Endpoints.TEAM_INVITE)) return
        viewModelScope.launch {
            when (val res = repository.inviteTeamMember(email, role)) {
                is ApiResult.Success -> _uiState.update { it.copy(banner = BackendBannerState(Fd53Endpoints.TEAM_INVITE, res.data.message ?: "Invitation sent via FD53 Backend.", true)) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun postComment(message: String) {
        if (message.isBlank() || !guardOnline(Fd53Endpoints.TEAM_COMMENTS)) return
        viewModelScope.launch {
            when (val res = repository.postTeamComment(message, _uiState.value.activeProjectId)) {
                is ApiResult.Success -> _uiState.update { it.copy(teamComments = listOf(res.data) + it.teamComments) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // AI Marketplace
    fun syncMarketplace(category: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplace(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, marketplaceItems = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
            when (val rec = repository.fetchMarketplaceRecommendations()) {
                is ApiResult.Success -> _uiState.update { it.copy(marketplaceRecommendations = rec.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun syncMarketplaceTools(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_TOOLS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceTools(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, marketplaceTools = res.data.tools) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncMarketplaceWorkflows(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_WORKFLOWS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceWorkflows(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, marketplaceWorkflows = res.data.workflows) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncIndustrySolutions(industry: String = "Film Industry") {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_INDUSTRY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchIndustrySolutions(industry)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, industrySolutions = res.data.solutions) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncMarketplaceIntegrations(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_INTEGRATIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceIntegrations(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, marketplaceIntegrations = res.data.integrations) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleMarketplaceIntegration(id: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_INTEGRATION_TOGGLE)) return
        viewModelScope.launch {
            when (val res = repository.toggleMarketplaceIntegration(id)) {
                is ApiResult.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            marketplaceIntegrations = s.marketplaceIntegrations.map {
                                if (it.id == id) it.copy(connected = !it.connected, status = if (!it.connected) "Connected" else "Available") else it
                            },
                            banner = BackendBannerState(Fd53Endpoints.MARKETPLACE_INTEGRATION_TOGGLE, res.data.message ?: "Integration updated on FD53 Backend.", true)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncMarketplaceSubmissions() {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_SUBMISSIONS)) return
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceSubmissions()) {
                is ApiResult.Success -> _uiState.update { it.copy(marketplaceSubmissions = res.data.submissions) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun submitMarketplaceItem(title: String, itemType: String, category: String, description: String, version: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_PUBLISH)) return
        viewModelScope.launch {
            when (val res = repository.submitMarketplaceItem(MarketplaceSubmissionRequest(title.trim(), itemType, category, description.trim(), version.ifBlank { "1.0" }))) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        marketplaceSubmissions = listOf(res.data) + s.marketplaceSubmissions,
                        banner = BackendBannerState(Fd53Endpoints.MARKETPLACE_PUBLISH, "Submitted to FD53 Backend for review.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleMarketplaceFavorite(id: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_FAVORITE)) return
        viewModelScope.launch {
            when (val res = repository.toggleMarketplaceFavorite(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        marketplaceItems = s.marketplaceItems.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it },
                        marketplaceTools = s.marketplaceTools.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it },
                        marketplaceWorkflows = s.marketplaceWorkflows.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun loadMarketplaceReviews(itemId: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_REVIEWS)) return
        _uiState.update { it.copy(activeMarketplaceReviews = emptyList()) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceReviews(itemId)) {
                is ApiResult.Success -> _uiState.update { it.copy(activeMarketplaceReviews = res.data.reviews) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun submitMarketplaceReview(itemId: String, rating: Int, comment: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_REVIEWS)) return
        viewModelScope.launch {
            when (val res = repository.submitMarketplaceReview(itemId, rating, comment)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        activeMarketplaceReviews = listOf(res.data) + s.activeMarketplaceReviews,
                        banner = BackendBannerState(Fd53Endpoints.MARKETPLACE_REVIEWS, "Review posted to FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun replyMarketplaceReview(reviewId: String, reply: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_REVIEW_REPLY)) return
        viewModelScope.launch {
            when (val res = repository.replyMarketplaceReview(reviewId, reply)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        activeMarketplaceReviews = s.activeMarketplaceReviews.map {
                            if (it.id == reviewId) it.copy(creatorResponse = reply.trim()) else it
                        },
                        banner = BackendBannerState(Fd53Endpoints.MARKETPLACE_REVIEW_REPLY, "Creator response saved on FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun reportMarketplaceItem(itemId: String, reason: String) {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_REPORT)) return
        viewModelScope.launch {
            when (val res = repository.reportMarketplaceItem(itemId, reason)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.MARKETPLACE_REPORT, res.data.message ?: "Report sent to FD53 Backend.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncMarketplaceAnalytics() {
        if (!guardOnline(Fd53Endpoints.MARKETPLACE_ANALYTICS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchMarketplaceAnalytics()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, marketplaceAnalytics = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // First Launch Experience & Onboarding
    fun completeOnboarding(userType: String, interests: List<String>, dashboardLayout: String, acceptTerms: Boolean) {
        viewModelScope.launch {
            clientPrefs.setOnboardingCompleted(true)
            if (acceptTerms) clientPrefs.setTermsAccepted(true)
            val payload = OnboardingPreferencesDto(userType, interests, dashboardLayout, acceptTerms)
            _uiState.update { it.copy(onboardingPrefs = payload) }
            if (_uiState.value.isOnline) {
                when (val res = repository.saveOnboardingPreferences(payload)) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(
                            onboardingPrefs = res.data,
                            banner = BackendBannerState(Fd53Endpoints.ONBOARDING_PREFERENCES, "Workspace personalized on FD53 Backend.", true)
                        )
                    }
                    is ApiResult.Error -> Unit
                }
                if (acceptTerms) repository.acceptTerms()
                syncHomePersonalization()
            }
        }
    }

    fun acceptTermsOfService() {
        viewModelScope.launch {
            clientPrefs.setTermsAccepted(true)
            if (_uiState.value.isOnline) {
                when (val res = repository.acceptTerms()) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(banner = BackendBannerState(Fd53Endpoints.LEGAL_TERMS_ACCEPT, res.data.message ?: "Terms accepted and synced to FD53 Backend.", true))
                    }
                    is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
                }
            }
        }
    }

    // AI Guided Experience
    fun syncGuidedTutorials() {
        if (!guardOnline(Fd53Endpoints.GUIDED_TUTORIALS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchGuidedTutorials()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, guidedTutorials = res.data.tutorials) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun markTutorialCompleted(id: String, completed: Boolean = true) {
        if (!guardOnline(Fd53Endpoints.TUTORIAL_PROGRESS)) return
        viewModelScope.launch {
            when (val res = repository.updateTutorialProgress(id, completed, if (completed) 100 else 0)) {
                is ApiResult.Success -> _uiState.update { s ->
                    val existing = s.guidedTutorials.any { it.id == id }
                    val updated = if (existing) s.guidedTutorials.map { if (it.id == id) res.data else it }
                    else listOf(res.data) + s.guidedTutorials
                    s.copy(
                        guidedTutorials = updated,
                        banner = BackendBannerState(Fd53Endpoints.TUTORIAL_PROGRESS, "Tutorial progress saved to FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Dynamic Home Personalization
    fun syncHomePersonalization() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchHomePersonalization()) {
                is ApiResult.Success -> _uiState.update { it.copy(homePersonalization = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    // Achievements
    fun syncAchievements() {
        if (!guardOnline(Fd53Endpoints.ACHIEVEMENTS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchAchievements()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, achievements = res.data.achievements, achievementPoints = res.data.totalPoints)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Community Growth: Suggestions & Challenges
    fun syncCommunityGrowth() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val s = repository.fetchCreatorSuggestions()) {
                is ApiResult.Success -> _uiState.update { it.copy(creatorSuggestions = s.data.creators) }
                is ApiResult.Error -> Unit
            }
            when (val c = repository.fetchCommunityChallenges()) {
                is ApiResult.Success -> _uiState.update { it.copy(communityChallenges = c.data.challenges) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun joinCommunityChallenge(id: String) {
        if (!guardOnline(Fd53Endpoints.COMMUNITY_CHALLENGE_JOIN)) return
        viewModelScope.launch {
            when (val res = repository.joinCommunityChallenge(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        communityChallenges = s.communityChallenges.map {
                            if (it.id == id) it.copy(joined = true, participants = it.participants + 1) else it
                        },
                        banner = BackendBannerState(Fd53Endpoints.COMMUNITY_CHALLENGE_JOIN, res.data.message ?: "Joined community challenge.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Sharing Experience & Public Preview
    fun createShareLink(resourceType: String, resourceId: String, title: String, visibility: String) {
        if (!guardOnline(Fd53Endpoints.SHARE_LINKS)) return
        viewModelScope.launch {
            when (val res = repository.createShareLink(CreateShareLinkRequest(resourceType, resourceId, title, visibility))) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        latestShareLink = res.data,
                        banner = BackendBannerState(Fd53Endpoints.SHARE_LINKS, "Share link ready (${res.data.visibility}).", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun loadPublicPreview(slug: String) {
        if (!guardOnline(Fd53Endpoints.SHARE_PREVIEW)) return
        viewModelScope.launch {
            when (val res = repository.fetchPublicPreview(slug)) {
                is ApiResult.Success -> _uiState.update { it.copy(publicPreviewPage = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Feedback System & App Rating
    fun submitFeedback(type: String, title: String, details: String, rating: Int? = null) {
        if (!guardOnline(Fd53Endpoints.FEEDBACK)) return
        viewModelScope.launch {
            when (val res = repository.submitFeedback(FeedbackSubmitRequest(type, title.trim(), details.trim(), rating))) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.FEEDBACK, res.data.message ?: "Feedback received by FD53 Backend.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun searchHelpDocs(query: String) {
        if (query.isBlank()) {
            syncHelpCenter("All")
            return
        }
        if (!guardOnline(Fd53Endpoints.HELP_SEARCH)) return
        viewModelScope.launch {
            when (val res = repository.searchHelpDocumentation(query)) {
                is ApiResult.Success -> _uiState.update { it.copy(helpArticles = res.data.articles) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun submitAppRating(stars: Int, comment: String) {
        if (!guardOnline(Fd53Endpoints.APP_RATING)) return
        viewModelScope.launch {
            when (val res = repository.submitAppRating(stars, comment)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.APP_RATING, res.data.message ?: "Thank you for rating FD53 AI.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Workflow Builder Execution
    fun executeWorkflow(name: String, steps: List<WorkflowStepDto>) {
        if (steps.isEmpty() || !guardOnline(Fd53Endpoints.WORKFLOWS_EXECUTE)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            handleStudioResult(Fd53Endpoints.WORKFLOWS_EXECUTE, "Workflow", repository.executeWorkflow(name, steps))
        }
    }

    // Export Request
    fun requestExport(assetId: String?, format: String, label: String) {
        if (!guardOnline(Fd53Endpoints.EXPORT)) return
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.requestExport(assetId, format, label)) {
                is ApiResult.Success -> {
                    res.data.downloadUrl?.let { queueDownload("${label.ifBlank { "fd53_export" }}.${format.lowercase()}", it) }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            banner = BackendBannerState(Fd53Endpoints.EXPORT, "Export ${res.data.exportId} (${format}) queued on FD53 Backend.", true)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // File Uploads -> FD53 Backend -> FD53 AI Core Processing -> Result Returned
    fun attachAndUploadFile(uri: Uri) {
        if (!guardOnline(Fd53Endpoints.UPLOADS)) return
        val resolver = getApplication<Application>().contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        var fileName = "attachment"
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) fileName = cursor.getString(idx) ?: fileName
        }
        val localId = UUID.randomUUID().toString()
        _uiState.update {
            it.copy(
                attachments = it.attachments + AttachedFileUi(
                    localId = localId,
                    name = fileName,
                    mimeType = mimeType,
                    uriString = uri.toString(),
                    isUploading = true
                )
            )
        }

        viewModelScope.launch {
            when (val res = repository.uploadUri(resolver, uri)) {
                is ApiResult.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            attachments = s.attachments.map {
                                if (it.localId == localId) it.copy(
                                    uploadedFileId = res.data.fileId,
                                    isUploading = false,
                                    isProcessing = true,
                                    processingStatus = "Processing in FD53 AI Core..."
                                ) else it
                            },
                            banner = BackendBannerState(Fd53Endpoints.UPLOADS, "Uploaded ${res.data.fileName}. Processing in FD53 AI Core...", true)
                        )
                    }
                    processUploadedFile(res.data.fileId, localId, res.data.fileName)
                }
                is ApiResult.Error -> _uiState.update { s ->
                    s.copy(
                        attachments = s.attachments.map { if (it.localId == localId) it.copy(isUploading = false) else it },
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    private suspend fun processUploadedFile(fileId: String, localId: String, fileName: String) {
        val ctx = buildAiCoreContext("File Processing")
        when (val proc = repository.processUploadedFile(fileId, null, ctx)) {
            is ApiResult.Success -> {
                val p = proc.data
                val taskId = p.taskId
                _uiState.update { s ->
                    val newTasks = if (!taskId.isNullOrBlank() && p.status.lowercase() != "completed") {
                        val t = AiTaskDto(
                            taskId = taskId,
                            taskType = "File processing (${p.detectedKind.ifBlank { "asset" }})",
                            title = "Process $fileName",
                            status = p.status
                        )
                        listOf(t) + s.aiTasks.filterNot { it.taskId == taskId }
                    } else s.aiTasks
                    s.copy(
                        aiTasks = newTasks,
                        attachments = s.attachments.map {
                            if (it.localId == localId) it.copy(
                                isProcessing = false,
                                processingStatus = p.status,
                                processingResult = p.summary.ifBlank { p.extractedText },
                                processingTaskId = taskId
                            ) else it
                        },
                        banner = BackendBannerState(
                            Fd53Endpoints.UPLOAD_PROCESS,
                            p.summary.ifBlank { "Processed $fileName via FD53 AI Core." },
                            true
                        )
                    )
                }
                if (p.libraryItemId != null || p.status.lowercase() == "completed") {
                    syncLibrary("all")
                }
            }
            is ApiResult.Error -> _uiState.update { s ->
                s.copy(
                    attachments = s.attachments.map {
                        if (it.localId == localId) it.copy(
                            isProcessing = false,
                            processingStatus = "Uploaded (ready)"
                        ) else it
                    }
                )
            }
        }
    }

    fun removeAttachment(localId: String) = _uiState.update { s -> s.copy(attachments = s.attachments.filterNot { it.localId == localId }) }

    // Chat & Conversations (live FD53 OpenAPI: omit conversation_id on turn 1; save returned conversation_id & thread_id)
    fun sendChatPrompt(prompt: String, mode: String = "auto") {
        val clean = prompt.trim()
        if (clean.isEmpty() || !guardOnline(Fd53Endpoints.CHAT_MESSAGES)) return
        val modeHint = mode.trim().lowercase(Locale.US).ifBlank { "auto" }
        val attachedIds = _uiState.value.attachments.mapNotNull { it.uploadedFileId }
        val attachedNames = _uiState.value.attachments.map { it.name }
        val workspaceHint = if (modeHint == "auto") null
            else modeHint.replaceFirstChar { it.uppercase(Locale.US) }
        val ctx = buildAiCoreContext(workspaceType = workspaceHint)
        val existingConvId = _uiState.value.activeConversationId?.takeIf { it.isNotBlank() }
        val userMsg = ChatMessageUi(UUID.randomUUID().toString(), true, clean, "Now", attachedNames)
        _uiState.update {
            it.copy(
                isLoading = true,
                lastBackendIntentLabel = null,
                chatMessages = it.chatMessages + userMsg,
                attachments = emptyList(),
                banner = BackendBannerState()
            )
        }
        viewModelScope.launch {
            when (val res = repository.sendChat(clean, modeHint, existingConvId, _uiState.value.activeProjectId, attachedIds, ctx)) {
                is ApiResult.Success -> {
                    val resolvedConvId = res.data.conversationId.ifBlank { existingConvId.orEmpty() }.takeIf { it.isNotBlank() }
                    val resolvedThreadId = res.data.resolvedThreadId.ifBlank { resolvedConvId.orEmpty() }.takeIf { it.isNotBlank() }
                    if (resolvedConvId != null || resolvedThreadId != null) {
                        clientPrefs.setActiveConversation(resolvedConvId, resolvedThreadId)
                    }
                    val reply = ChatMessageUi(
                        id = res.data.resolvedMessageId,
                        isUser = false,
                        text = res.data.displayReply.ifBlank { "Empty response from FD53 AI." },
                        timestampLabel = res.data.provider?.label ?: "FD53 AI",
                        imageUrls = res.data.assetUrls,
                        videoUrls = res.data.videoUrls,
                        fileNames = res.data.fileAttachments.map { f -> f.fileName }
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activeConversationId = resolvedConvId,
                            activeThreadId = resolvedThreadId,
                            lastBackendIntentLabel = res.data.intent?.takeIf { label -> label.isNotBlank() }
                                ?.replace('_', ' ')
                                ?.replaceFirstChar { label -> label.uppercase(Locale.US) },
                            chatMessages = it.chatMessages + reply
                        )
                    }
                    if (res.data.conversationCreated) syncConversations()
                    if (res.data.libraryItemId != null) syncLibrary("all")
                    val platformCapability = res.data.capability?.trim().orEmpty()
                    if (platformCapability.isNotBlank()) {
                        val label = _uiState.value.platformCapabilities.firstOrNull { it.id == platformCapability }?.label.orEmpty()
                        val chatRun = PlatformRunResponse(
                            capability = platformCapability,
                            capabilityLabel = label,
                            result = res.data.result.orEmpty(),
                            text = res.data.displayReply,
                            workflow = null,
                            mediaJobs = res.data.mediaJobs
                        )
                        _uiState.update { s ->
                            s.copy(
                                platformIsRunning = true,
                                platformError = null,
                                platformActiveCapability = platformCapability,
                                platformActivePrompt = clean,
                                platformResult = chatRun,
                                platformWorkflow = null,
                                platformMediaJobs = res.data.mediaJobs,
                                platformLastAction = "chat_detected:$platformCapability"
                            )
                        }
                        startPlatformWorkflowInternal(clean, platformCapability, fromChat = true)
                    }
                }
                is ApiResult.Error -> {
                    val err = ChatMessageUi(UUID.randomUUID().toString(), false, res.message, res.endpoint, statusError = res.message)
                    _uiState.update { it.copy(isLoading = false, chatMessages = it.chatMessages + err, banner = BackendBannerState(res.endpoint, res.message, false)) }
                }
            }
        }
    }

    fun syncConversations(query: String? = null) {
        if (!guardOnline(Fd53Endpoints.CHAT_CONVERSATIONS)) return
        viewModelScope.launch {
            when (val res = repository.fetchConversations(query)) {
                is ApiResult.Success -> {
                    val items = res.data.allItems
                    val filtered = if (query.isNullOrBlank()) items else items.filter {
                        it.title.contains(query, ignoreCase = true) || it.resolvedThreadId.contains(query, ignoreCase = true)
                    }
                    _uiState.update { it.copy(conversations = filtered) }
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun openConversation(conversation: ConversationSummaryDto) {
        val convId = conversation.resolvedConversationId
        val threadId = conversation.resolvedThreadId
        if (threadId.isBlank() || !guardOnline(Fd53Endpoints.CHAT_THREAD_MESSAGES)) return
        _uiState.update { it.copy(isLoading = true, activeConversationId = convId, activeThreadId = threadId, banner = BackendBannerState()) }
        viewModelScope.launch {
            clientPrefs.setActiveConversation(convId, threadId)
            when (val res = repository.fetchThreadMessages(threadId)) {
                is ApiResult.Success -> {
                    val mapped = res.data.mapIndexed { idx, msg ->
                        ChatMessageUi(
                            id = "${threadId}_$idx",
                            isUser = msg.role.equals("user", ignoreCase = true),
                            text = msg.content,
                            timestampLabel = if (msg.role.equals("user", ignoreCase = true)) "You" else (msg.model ?: "FD53 AI")
                        )
                    }
                    _uiState.update { it.copy(isLoading = false, chatMessages = mapped) }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false))
                }
            }
        }
    }

    fun updateConversation(id: String, title: String? = null, isPinned: Boolean? = null, isArchived: Boolean? = null) {
        if (!guardOnline(Fd53Endpoints.CHAT_THREAD_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.updateConversation(id, UpdateConversationRequest(title = title, isPinned = isPinned, isArchived = isArchived))) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(conversations = s.conversations.map {
                        if (it.resolvedThreadId == id || it.id == id) res.data.copy(
                            id = res.data.id.ifBlank { it.id },
                            threadId = res.data.threadId ?: it.threadId,
                            title = res.data.title.ifBlank { title ?: it.title }
                        ) else it
                    })
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun deleteConversation(id: String) {
        if (!guardOnline(Fd53Endpoints.CHAT_CONVERSATION_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.deleteConversation(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(conversations = s.conversations.filterNot { it.id == id || it.resolvedThreadId == id }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun clearChat() {
        _uiState.update { it.copy(chatMessages = emptyList(), activeConversationId = null, activeThreadId = null) }
        viewModelScope.launch { clientPrefs.setActiveConversation(null, null) }
    }

    fun buildChatExportText(): String = _uiState.value.chatMessages.joinToString("\n\n") {
        "[${if (it.isUser) "You" else "FD53 AI"}]\n${it.text}"
    }.ifBlank { "No messages in this FD53 AI conversation yet." }

    // Projects (with offline read-only snapshot sync)
    fun syncProjects() {
        if (!_uiState.value.isOnline) {
            _uiState.update { it.copy(isOfflineSnapshot = it.projects.isNotEmpty()) }
            return
        }
        _uiState.update { it.copy(isLoading = true, banner = BackendBannerState()) }
        viewModelScope.launch {
            when (val res = repository.fetchProjects()) {
                is ApiResult.Success -> {
                    runCatching { projectsAdapter.toJson(res.data) }.getOrNull()?.let { clientPrefs.setCachedProjectsJson(it) }
                    _uiState.update { it.copy(isLoading = false, projects = res.data.projects, isOfflineSnapshot = false) }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun createProject(name: String, description: String) {
        if (name.isBlank() || !guardOnline(Fd53Endpoints.PROJECTS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.createProject(name, description)) {
                is ApiResult.Success -> _uiState.update {
                    val updated = listOf(res.data) + it.projects
                    launch { runCatching { projectsAdapter.toJson(ProjectsResponse(updated)) }.getOrNull()?.let { j -> clientPrefs.setCachedProjectsJson(j) } }
                    it.copy(isLoading = false, projects = updated, banner = BackendBannerState(Fd53Endpoints.PROJECTS, "Created \"${res.data.name}\".", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun openProjectDetail(projectId: String) {
        _uiState.update { it.copy(activeProjectId = projectId) }
        if (!_uiState.value.isOnline) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchProjectDetail(projectId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, selectedProjectDetail = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Prompt Library
    fun syncPrompts(category: String? = null, query: String? = null) {
        if (!guardOnline(Fd53Endpoints.PROMPTS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchPrompts(category?.takeIf { it != "All" }, query?.takeIf { it.isNotBlank() })) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, prompts = res.data.prompts) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun savePrompt(title: String, content: String, category: String) {
        if (title.isBlank() || content.isBlank() || !guardOnline(Fd53Endpoints.PROMPTS)) return
        viewModelScope.launch {
            when (val res = repository.savePrompt(title, content, category)) {
                is ApiResult.Success -> _uiState.update { it.copy(prompts = listOf(res.data) + it.prompts, banner = BackendBannerState(Fd53Endpoints.PROMPTS, "Saved prompt.", true)) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun togglePromptFavorite(id: String) {
        if (!guardOnline(Fd53Endpoints.PROMPT_FAVORITE)) return
        viewModelScope.launch {
            when (val res = repository.togglePromptFavorite(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(prompts = s.prompts.map { if (it.id == id) res.data else it }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun duplicatePrompt(id: String) {
        if (!guardOnline(Fd53Endpoints.PROMPT_DUPLICATE)) return
        viewModelScope.launch {
            when (val res = repository.duplicatePrompt(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(prompts = listOf(res.data) + s.prompts) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Legacy queue aliases kept unified with aiTasks
    fun syncJobsQueue() = syncTasks()
    fun cancelJob(id: String) = cancelTask(id)
    fun retryJob(id: String) = retryTask(id)

    // Media Gallery
    fun syncMediaGallery(type: String, sort: String = "newest", query: String? = null, favoriteOnly: Boolean? = null) {
        if (!guardOnline(Fd53Endpoints.MEDIA)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchMedia(type, sort, query, favoriteOnly)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, mediaItems = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleMediaFavorite(id: String) {
        if (!guardOnline(Fd53Endpoints.MEDIA_FAVORITE)) return
        viewModelScope.launch {
            when (val res = repository.toggleMediaFavorite(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(mediaItems = s.mediaItems.map { if (it.id == id) res.data else it }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun renameMedia(id: String, newName: String) {
        if (newName.isBlank() || !guardOnline(Fd53Endpoints.MEDIA_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.renameMedia(id, newName)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(mediaItems = s.mediaItems.map { if (it.id == id) res.data else it }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun deleteMedia(id: String) {
        if (!guardOnline(Fd53Endpoints.MEDIA_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.deleteMedia(id)) {
                is ApiResult.Success -> _uiState.update { s -> s.copy(mediaItems = s.mediaItems.filterNot { it.id == id }) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Download Manager
    fun queueDownload(fileName: String, url: String, mimeType: String = "application/octet-stream") {
        val task = DownloadTaskDto(UUID.randomUUID().toString(), fileName, url, mimeType, "queued", 0, "Pending")
        _uiState.update { it.copy(downloads = listOf(task) + it.downloads, banner = BackendBannerState("Downloads", "Queued \"$fileName\".", true)) }
    }
    fun updateDownloadStatus(id: String, status: String) = _uiState.update { s -> s.copy(downloads = s.downloads.map { if (it.id == id) it.copy(status = status) else it }) }
    fun deleteDownload(id: String) = _uiState.update { s -> s.copy(downloads = s.downloads.filterNot { it.id == id }) }

    // Unified Studio Task Handler -> Track task ID -> Receive result -> Save to Library
    private fun handleStudioResult(endpoint: String, taskType: String, res: ApiResult<StudioJobResponse>) {
        when (res) {
            is ApiResult.Success -> {
                val data = res.data
                val isDone = data.status.lowercase() == "completed"
                val aiTask = AiTaskDto(
                    taskId = data.jobId,
                    taskType = taskType,
                    title = data.previewText ?: taskType,
                    status = data.status,
                    progressPercent = data.progressPercent,
                    queuePosition = data.queuePosition,
                    startTime = data.startTime,
                    estimatedCompletion = data.estimatedSeconds?.let { "${it}s" },
                    resultText = data.previewText,
                    resultUrl = data.resultUrl,
                    libraryItemId = data.libraryItemId,
                    savedToLibrary = isDone || data.libraryItemId != null
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        lastJobResponse = data,
                        aiTasks = listOf(aiTask) + it.aiTasks.filterNot { existing -> existing.taskId == data.jobId },
                        banner = BackendBannerState(
                            endpoint,
                            if (isDone) "Task ${data.jobId} completed & saved to library."
                            else "Task ${data.jobId} queued (${data.status}).",
                            true
                        )
                    )
                }
                if (isDone) {
                    syncLibrary("all")
                }
            }
            is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
        }
    }

    fun generateImage(prompt: String, style: String, action: String, aspectRatio: String, smartCrop: Boolean = false) {
        if (prompt.isBlank() || !guardOnline(Fd53Endpoints.IMAGES_GENERATE)) return
        val sourceId = _uiState.value.attachments.firstOrNull()?.uploadedFileId
        val version = ImageVersionUi(UUID.randomUUID().toString(), "v${_uiState.value.imageVersions.size + 1} · $action", prompt.trim(), action, "Requested")
        val ctx = buildAiCoreContext("Image Studio")
        _uiState.update { it.copy(isLoading = true, imageVersions = listOf(version) + it.imageVersions) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.IMAGES_GENERATE,
                "Image generation",
                repository.generateImage(ImageGenerateRequest(prompt.trim(), style.lowercase(), action.lowercase().replace(" ", "_"), aspectRatio, smartCrop, sourceId, saveToLibrary = true, context = ctx))
            )
        }
    }

    fun editImage(operation: String, instructions: String) {
        if (instructions.isBlank() || !guardOnline(Fd53Endpoints.IMAGES_EDIT)) return
        val sourceId = _uiState.value.attachments.firstOrNull()?.uploadedFileId
        val ctx = buildAiCoreContext("Image Editor")
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.IMAGES_EDIT,
                "Image editing",
                repository.editImage(ImageEditRequest(sourceId, operation.lowercase().replace(" ", "_"), instructions.trim(), saveToLibrary = true, context = ctx))
            )
        }
    }

    fun generateVideo(prompt: String, mode: String, resolution: String, orientation: String, aspectRatio: String, voice: String?, music: String?, subtitlesEnabled: Boolean, scenes: List<String>) {
        if (prompt.isBlank() || !guardOnline(Fd53Endpoints.VIDEOS_GENERATE)) return
        val sourceId = _uiState.value.attachments.firstOrNull()?.uploadedFileId
        val ctx = buildAiCoreContext("Video Studio")
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.VIDEOS_GENERATE,
                "Video generation",
                repository.generateVideo(VideoGenerateRequest(prompt.trim(), mode.lowercase().replace(" ", "_"), resolution.lowercase(), aspectRatio, orientation.lowercase(), voice?.takeIf { it != "None" }, music?.takeIf { it != "None" }, subtitlesEnabled, scenes, sourceAssetId = sourceId, saveToLibrary = true, context = ctx))
            )
        }
    }

    fun editVideo(operation: String, instructions: String, targetLang: String, speed: Double) {
        if (instructions.isBlank() || !guardOnline(Fd53Endpoints.VIDEOS_EDIT)) return
        val sourceId = _uiState.value.attachments.firstOrNull()?.uploadedFileId
        val ctx = buildAiCoreContext("Video Editor")
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.VIDEOS_EDIT,
                "Video editing",
                repository.editVideo(VideoEditRequest(sourceId, operation.lowercase().replace(" ", "_"), instructions.trim(), targetLang.takeIf { it.isNotBlank() }, speed, saveToLibrary = true, context = ctx))
            )
        }
    }

    fun runMovieStudio(stage: String, title: String, genre: String, prompt: String) {
        if (prompt.isBlank() || !guardOnline(Fd53Endpoints.MOVIE_STUDIO_GENERATE)) return
        val ids = _uiState.value.attachments.mapNotNull { it.uploadedFileId }
        val ctx = buildAiCoreContext("Movie Creator")
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.MOVIE_STUDIO_GENERATE,
                "Movie generation",
                repository.runMovieStudio(MovieStudioRequest(stage.lowercase().replace(" ", "_"), title.ifBlank { "Untitled Film" }, prompt.trim(), genre, ids, saveToLibrary = true, context = ctx))
            )
        }
    }

    fun runBusinessStudio(module: String, companyName: String, industry: String, prompt: String) {
        if (prompt.isBlank() || !guardOnline(Fd53Endpoints.BUSINESS_STUDIO_GENERATE)) return
        val ids = _uiState.value.attachments.mapNotNull { it.uploadedFileId }
        val ctx = buildAiCoreContext("Business Studio")
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.BUSINESS_STUDIO_GENERATE,
                "Business generation",
                repository.runBusinessStudio(BusinessStudioRequest(module.lowercase().replace(" ", "_"), companyName.ifBlank { "New Venture" }, prompt.trim(), industry, ids, saveToLibrary = true, context = ctx))
            )
        }
    }

    fun runUniversalTool(toolId: String, prompt: String) {
        if (prompt.isBlank() || !guardOnline(Fd53Endpoints.STUDIO_GENERATE)) return
        val ids = _uiState.value.attachments.mapNotNull { it.uploadedFileId }
        val ctx = buildAiCoreContext(toolId)
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            handleStudioResult(
                Fd53Endpoints.STUDIO_GENERATE,
                toolId.replace("_", " "),
                repository.runUniversalTool(toolId, prompt.trim(), attachmentIds = ids, context = ctx)
            )
        }
    }

    // Auth & Secure Session Persistence
    fun loginEmail(email: String, password: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_LOGIN_EMAIL)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.loginEmail(email, password)) {
                is ApiResult.Success -> {
                    val sessionId = UUID.randomUUID().toString()
                    repository.setSessionToken(res.data.accessToken, res.data.refreshToken)
                    secureTokenStorage.saveSession(res.data.accessToken, res.data.refreshToken, 3600L, sessionId)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthChecked = true,
                            requiresSignIn = false,
                            accessTokenStatus = Fd53TokenStatus.VALID,
                            refreshTokenStatus = when {
                                res.data.refreshToken.isNullOrBlank() -> Fd53TokenStatus.MISSING
                                Fd53Config.isTokenExpired(res.data.refreshToken) -> Fd53TokenStatus.EXPIRED
                                else -> Fd53TokenStatus.VALID
                            },
                            sessionUser = res.data.user,
                            activeSessionId = sessionId,
                            activeSessionExpiresAtMs = System.currentTimeMillis() + 3_600_000L,
                            banner = BackendBannerState(Fd53Endpoints.AUTH_LOGIN_EMAIL, "Signed in as ${res.data.user.name}.", true)
                        )
                    }
                    syncAccountAll()
                    syncHomePersonalization()
                    syncAiMemoriesSilent()
                    syncAiQualityControlsSilent()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeError = if (res.statusCode in setOf(401, 403, 502, 503, 504)) res.toAppError() else null,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }
    fun requestPhoneOtp(phone: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_PHONE_OTP)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.requestPhoneOtp(phone)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, pendingOtpSent = true, banner = BackendBannerState(Fd53Endpoints.AUTH_PHONE_OTP, res.data.message ?: "OTP sent.", true)) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun verifyPhoneOtp(phone: String, code: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_PHONE_VERIFY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.verifyPhoneOtp(phone, code)) {
                is ApiResult.Success -> {
                    val sessionId = UUID.randomUUID().toString()
                    repository.setSessionToken(res.data.accessToken, res.data.refreshToken)
                    secureTokenStorage.saveSession(res.data.accessToken, res.data.refreshToken, 3600L, sessionId)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthChecked = true,
                            requiresSignIn = false,
                            accessTokenStatus = Fd53TokenStatus.VALID,
                            refreshTokenStatus = when {
                                res.data.refreshToken.isNullOrBlank() -> Fd53TokenStatus.MISSING
                                Fd53Config.isTokenExpired(res.data.refreshToken) -> Fd53TokenStatus.EXPIRED
                                else -> Fd53TokenStatus.VALID
                            },
                            pendingOtpSent = false,
                            sessionUser = res.data.user,
                            activeSessionId = sessionId,
                            activeSessionExpiresAtMs = System.currentTimeMillis() + 3_600_000L
                        )
                    }
                    syncAccountAll()
                    syncHomePersonalization()
                    syncAiMemoriesSilent()
                    syncAiQualityControlsSilent()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun registerUser(email: String, password: String, name: String?, username: String?) {
        if (!guardOnline(Fd53Endpoints.AUTH_REGISTER)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.registerUser(email, password, name, username)) {
                is ApiResult.Success -> {
                    val sessionId = UUID.randomUUID().toString()
                    repository.setSessionToken(res.data.accessToken, res.data.refreshToken)
                    secureTokenStorage.saveSession(res.data.accessToken, res.data.refreshToken, 3600L, sessionId)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthChecked = true,
                            requiresSignIn = false,
                            accessTokenStatus = Fd53TokenStatus.VALID,
                            refreshTokenStatus = when {
                                res.data.refreshToken.isNullOrBlank() -> Fd53TokenStatus.MISSING
                                Fd53Config.isTokenExpired(res.data.refreshToken) -> Fd53TokenStatus.EXPIRED
                                else -> Fd53TokenStatus.VALID
                            },
                            sessionUser = res.data.user,
                            activeSessionId = sessionId,
                            activeSessionExpiresAtMs = System.currentTimeMillis() + 3_600_000L,
                            banner = BackendBannerState(Fd53Endpoints.AUTH_REGISTER, "Account created successfully. Welcome, ${res.data.user.name}!", true)
                        )
                    }
                    syncAccountAll()
                    syncHomePersonalization()
                    syncAiMemoriesSilent()
                    syncAiQualityControlsSilent()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeError = if (res.statusCode in setOf(401, 403, 409, 502, 503, 504)) res.toAppError() else null,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun requestPasswordReset(email: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_PASSWORD_RESET)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.requestPasswordReset(email)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(Fd53Endpoints.AUTH_PASSWORD_RESET, res.data.message ?: "Password reset instructions sent to $email.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun requestEmailVerification(email: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_EMAIL_REQUEST)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.requestEmailVerification(email)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(Fd53Endpoints.AUTH_EMAIL_REQUEST, res.data.message ?: "Verification code sent to $email.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun verifyEmail(email: String, code: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_EMAIL_VERIFY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.verifyEmail(email, code)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(Fd53Endpoints.AUTH_EMAIL_VERIFY, res.data.message ?: "Email verified successfully.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun exchangeGoogleOAuth(code: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_OAUTH_EXCHANGE)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.exchangeGoogleOAuth(code)) {
                is ApiResult.Success -> {
                    val sessionId = UUID.randomUUID().toString()
                    repository.setSessionToken(res.data.accessToken, res.data.refreshToken)
                    secureTokenStorage.saveSession(res.data.accessToken, res.data.refreshToken, 3600L, sessionId)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthChecked = true,
                            requiresSignIn = false,
                            accessTokenStatus = Fd53TokenStatus.VALID,
                            refreshTokenStatus = Fd53TokenStatus.VALID,
                            sessionUser = res.data.user,
                            activeSessionId = sessionId,
                            activeSessionExpiresAtMs = System.currentTimeMillis() + 3_600_000L,
                            banner = BackendBannerState(Fd53Endpoints.AUTH_OAUTH_EXCHANGE, "Signed in with Google as ${res.data.user.name}.", true)
                        )
                    }
                    syncAccountAll()
                    syncHomePersonalization()
                    syncAiMemoriesSilent()
                    syncAiQualityControlsSilent()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun deleteAccount() {
        if (!guardOnline(Fd53Endpoints.USERS_ME_DELETE)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.deleteAccount()) {
                is ApiResult.Success -> {
                    repository.setSessionToken(null, null)
                    secureTokenStorage.clearSession()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sessionUser = null,
                            requiresSignIn = true,
                            accessTokenStatus = Fd53TokenStatus.MISSING,
                            refreshTokenStatus = Fd53TokenStatus.MISSING,
                            activeSessionId = null,
                            activeSessionExpiresAtMs = 0L,
                            banner = BackendBannerState(Fd53Endpoints.USERS_ME_DELETE, "Your account has been deleted.", true)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun startOAuth(provider: String) {
        if (provider == "apple") {
            _uiState.update {
                it.copy(banner = BackendBannerState(Fd53Endpoints.AUTH_OAUTH_START, "Apple Sign-In is coming soon.", true))
            }
            return
        }
        if (!guardOnline(Fd53Endpoints.AUTH_OAUTH_START)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchGoogleUrl()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            banner = BackendBannerState(Fd53Endpoints.AUTH_OAUTH_START, "Google OAuth URL ready: ${res.data.url}", true)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }
    fun signOut() {
        viewModelScope.launch {
            val res = repository.logout()
            repository.setSessionToken(null, null)
            secureTokenStorage.clearSession()
            _uiState.update {
                it.copy(
                    sessionUser = null,
                    requiresSignIn = true,
                    accessTokenStatus = Fd53TokenStatus.MISSING,
                    refreshTokenStatus = Fd53TokenStatus.MISSING,
                    activeSessionExpiresAtMs = 0L,
                    activeSessionId = null,
                    deviceSessions = emptyList(),
                    banner = if (res is ApiResult.Success) BackendBannerState(Fd53Endpoints.AUTH_LOGOUT, "Signed out.", true)
                    else BackendBannerState((res as ApiResult.Error).endpoint, res.message, false)
                )
            }
        }
    }

    // Library, Notifications, Subscription & Usage
    fun syncLibrary(category: String) {
        if (!guardOnline(Fd53Endpoints.LIBRARY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchLibrary(category.lowercase())) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, libraryItems = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun syncNotifications() {
        if (!guardOnline(Fd53Endpoints.NOTIFICATIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchNotifications()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, notifications = res.data.notifications, unreadNotifications = res.data.unreadCount) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun syncSubscriptionPlans() {
        if (!guardOnline(Fd53Endpoints.SUBSCRIPTION_PLANS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchSubscriptionPlans()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, remotePlans = res.data.plans) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun requestCheckout(planId: String, billingCycle: String) {
        if (!guardOnline(Fd53Endpoints.SUBSCRIPTION_CHECKOUT)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.createCheckout(planId, billingCycle)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(Fd53Endpoints.SUBSCRIPTION_CHECKOUT, "Checkout session created.", true)) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }
    fun syncAccountUsage() {
        if (!guardOnline(Fd53Endpoints.ACCOUNT_USAGE)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchAccountUsage()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, accountUsage = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Backend Health, Capabilities, Release Prep & Real-Time Sync
    fun dismissError() = _uiState.update { it.copy(activeError = null) }
    fun showError(error: Fd53AppError) = _uiState.update { it.copy(activeError = error) }

    fun checkBackendHealth(silent: Boolean = false) {
        if (!_uiState.value.isOnline) {
            if (!silent) {
                _uiState.update {
                    it.copy(activeError = Fd53AppError(Fd53ErrorKind.NETWORK_DISCONNECTED, message = "Your device is offline. Reconnect to reach FD53 Backend.", endpoint = Fd53Endpoints.HEALTH))
                }
            }
            return
        }
        viewModelScope.launch {
            when (val res = repository.fetchHealth()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        backendHealth = res.data,
                        observedApiVersion = res.data.apiVersion.ifBlank { it.observedApiVersion },
                        banner = if (!silent) BackendBannerState(Fd53Endpoints.HEALTH, "Backend ${res.data.status} (${res.data.displayVersion})", true) else it.banner
                    )
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            backendHealth = BackendHealthResponse(status = "unreachable", apiVersion = it.observedApiVersion, message = res.message),
                            banner = if (!silent) BackendBannerState(res.endpoint, res.message, false) else it.banner
                        )
                    }
                }
            }
        }
    }

    fun discoverCapabilities() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchCapabilities()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        capabilities = res.data.capabilities,
                        featureFlags = res.data.featureFlags,
                        observedApiVersion = res.data.apiVersion.ifBlank { it.observedApiVersion }
                    )
                }
                is ApiResult.Error -> Unit // Preserve default visibility when capability endpoint is unavailable
            }
        }
    }

    fun checkAppVersion() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchAppVersion()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        appVersionInfo = res.data,
                        crashReportingEnabled = res.data.crashReportingEnabled
                    )
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun reportCrashIfEnabled(message: String, stackSummary: String, screenRoute: String) {
        if (!_uiState.value.crashReportingEnabled || !_uiState.value.isOnline) return
        viewModelScope.launch {
            repository.submitCrashReport(
                CrashReportRequest(
                    message = message.take(500),
                    stackSummary = stackSummary.take(1500),
                    appVersion = Fd53Config.APP_VERSION_NAME,
                    apiVersion = _uiState.value.observedApiVersion,
                    platform = Fd53Config.CLIENT_PLATFORM,
                    screenRoute = screenRoute
                )
            )
        }
    }

    private suspend fun pollActiveTasks(activeTasks: List<AiTaskDto>) {
        var anyCompleted = false
        for (task in activeTasks.take(5)) {
            when (val res = repository.fetchTaskDetail(task.taskId)) {
                is ApiResult.Success -> {
                    val updated = res.data
                    val wasDone = task.status.lowercase() == "completed"
                    val isNowDone = updated.status.lowercase() == "completed"
                    if (!wasDone && isNowDone) anyCompleted = true
                    _uiState.update { s ->
                        val nextTasks = s.aiTasks.map { if (it.taskId == updated.taskId) updated else it }
                        val flow = s.generationFlow
                        val nextFlow = if (flow.taskId == updated.taskId) {
                            when (updated.status.lowercase()) {
                                "completed" -> flow.copy(
                                    currentStep = 7,
                                    progressPercent = 100,
                                    statusLabel = "Completed & saved to FD53 Library",
                                    resultSummary = updated.resultText ?: updated.title,
                                    resultUrl = updated.resultUrl,
                                    savedToLibrary = true
                                )
                                "failed", "cancelled" -> flow.copy(
                                    statusLabel = updated.errorMessage ?: "Task ${updated.status}",
                                    error = Fd53AppError(
                                        kind = Fd53ErrorKind.GENERATION_FAILED,
                                        message = updated.errorMessage ?: "FD53 AI Core reported ${updated.status}.",
                                        endpoint = Fd53Endpoints.TASK_DETAIL
                                    )
                                )
                                else -> flow.copy(
                                    currentStep = 5,
                                    progressPercent = updated.progressPercent,
                                    statusLabel = "Tracking task ${updated.taskId} (${updated.status})"
                                )
                            }
                        } else flow
                        s.copy(aiTasks = nextTasks, generationFlow = nextFlow)
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
        if (anyCompleted) {
            syncLibrary("all")
            syncDashboard()
        }
    }

    private fun pollRealtimeEvents() {
        viewModelScope.launch {
            when (val res = repository.fetchRealtimeEvents(realtimeCursor)) {
                is ApiResult.Success -> {
                    realtimeCursor = res.data.nextCursor ?: realtimeCursor
                    if (res.data.events.isNotEmpty()) {
                        var completedViaEvent = false
                        _uiState.update { state ->
                            val updatedTasks = state.aiTasks.map { task ->
                                val ev = res.data.events.lastOrNull { it.taskId == task.taskId }
                                if (ev != null) {
                                    val newStatus = when (ev.type) {
                                        "generation_completed" -> {
                                            completedViaEvent = true
                                            "completed"
                                        }
                                        "job_failed" -> "failed"
                                        else -> task.status
                                    }
                                    task.copy(status = newStatus, progressPercent = ev.progressPercent ?: task.progressPercent)
                                } else task
                            }
                            val unreadDelta = res.data.events.count { it.type == "notification" || it.type == "generation_completed" || it.type == "job_failed" }
                            state.copy(
                                aiTasks = updatedTasks,
                                realtimeEvents = (res.data.events + state.realtimeEvents).take(40),
                                unreadNotifications = state.unreadNotifications + unreadDelta
                            )
                        }
                        if (completedViaEvent) syncLibrary("all")
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    // Account Sync & Device Session Management
    fun syncAccountAll() {
        if (!guardOnline(Fd53Endpoints.ACCOUNT_SYNC)) return
        _uiState.update { it.copy(isAccountSyncing = true) }
        viewModelScope.launch {
            when (val res = repository.syncAccount()) {
                is ApiResult.Success -> {
                    val data = res.data
                    data.preferences?.let { remote ->
                        remote.themeMode?.let { mode ->
                            runCatching { ThemeMode.valueOf(mode.uppercase()) }.getOrNull()?.let { clientPrefs.setThemeMode(it) }
                        }
                        remote.languageCode?.let { clientPrefs.setLanguage(it) }
                        remote.pushNotificationsEnabled?.let { clientPrefs.setPushEnabled(it) }
                        remote.generationAlertsEnabled?.let { clientPrefs.setGenerationAlerts(it) }
                        remote.highContrastEnabled?.let { clientPrefs.setHighContrast(it) }
                        remote.reducedMotionEnabled?.let { clientPrefs.setReducedMotion(it) }
                        remote.textScaleFactor?.let { clientPrefs.setTextScaleFactor(it) }
                    }
                    _uiState.update {
                        it.copy(
                            isAccountSyncing = false,
                            sessionUser = data.profile ?: it.sessionUser,
                            accountUsage = data.usage ?: it.accountUsage,
                            lastAccountSyncLabel = "Synced just now",
                            banner = BackendBannerState(Fd53Endpoints.ACCOUNT_SYNC, "Account, settings, projects & library synced.", true)
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAccountSyncing = false,
                            banner = BackendBannerState(res.endpoint, res.message, false)
                        )
                    }
                }
            }
            // Refresh linked workspace resources
            syncProjects()
            syncLibrary("all")
            syncAccountUsage()
        }
    }

    fun pushPreferencesToBackend() {
        if (!guardOnline(Fd53Endpoints.ACCOUNT_PREFERENCES)) return
        val p = prefs.value
        viewModelScope.launch {
            val dto = AccountPreferencesSyncDto(
                themeMode = p.themeMode.name,
                languageCode = p.languageCode,
                pushNotificationsEnabled = p.pushNotificationsEnabled,
                generationAlertsEnabled = p.generationAlertsEnabled,
                highContrastEnabled = p.highContrastEnabled,
                reducedMotionEnabled = p.reducedMotionEnabled,
                textScaleFactor = p.textScaleFactor
            )
            when (val res = repository.pushAccountPreferences(dto)) {
                is ApiResult.Success -> _uiState.update { it.copy(banner = BackendBannerState(Fd53Endpoints.ACCOUNT_PREFERENCES, "Preferences saved to FD53 Backend.", true)) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun loadDeviceSessions() {
        if (!guardOnline(Fd53Endpoints.AUTH_SESSIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchDeviceSessions()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, deviceSessions = res.data.sessions) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun revokeDeviceSession(sessionId: String) {
        if (!guardOnline(Fd53Endpoints.AUTH_SESSION_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.revokeDeviceSession(sessionId)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        deviceSessions = s.deviceSessions.filterNot { it.id == sessionId },
                        banner = BackendBannerState(Fd53Endpoints.AUTH_SESSION_ITEM, "Device session revoked.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun logoutAllDevices() {
        if (!guardOnline(Fd53Endpoints.AUTH_LOGOUT_ALL)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val res = repository.logoutAllDevices()
            repository.setSessionToken(null, null)
            secureTokenStorage.clearSession()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    sessionUser = null,
                    requiresSignIn = true,
                    accessTokenStatus = Fd53TokenStatus.MISSING,
                    refreshTokenStatus = Fd53TokenStatus.MISSING,
                    deviceSessions = emptyList(),
                    activeSessionId = null,
                    activeSessionExpiresAtMs = 0L,
                    banner = if (res is ApiResult.Success) BackendBannerState(Fd53Endpoints.AUTH_LOGOUT_ALL, "Signed out from all devices.", true)
                    else BackendBannerState((res as ApiResult.Error).endpoint, res.message, false)
                )
            }
        }
    }

    fun loadLegalDocument(docType: String) {
        if (!guardOnline(if (docType == "privacy") Fd53Endpoints.LEGAL_PRIVACY else Fd53Endpoints.LEGAL_TERMS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val res = if (docType == "privacy") repository.fetchPrivacyPolicy() else repository.fetchTermsOfService()
            when (res) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, legalDocument = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, legalDocument = null, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Creator Profile & Workspace AI Assistant (FD53 Backend only)
    fun syncCreatorProfile() {
        if (!guardOnline(Fd53Endpoints.CREATOR_PROFILE)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchCreatorProfile()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, creatorProfile = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncCommunityFeed(category: String = "All", query: String = "") {
        if (!guardOnline(Fd53Endpoints.COMMUNITY_FEED)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchCommunityFeed(category, query)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        communityCreations = res.data.creations,
                        featuredCreators = res.data.featuredCreators
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleLikeCreation(id: String) {
        if (!guardOnline(Fd53Endpoints.COMMUNITY_LIKE)) return
        viewModelScope.launch {
            when (val res = repository.toggleCommunityLike(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        communityCreations = s.communityCreations.map { item ->
                            if (item.id == id) {
                                val nextLiked = !item.isLiked
                                item.copy(
                                    isLiked = nextLiked,
                                    likes = (item.likes + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                )
                            } else item
                        }
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleSaveCreation(id: String) {
        if (!guardOnline(Fd53Endpoints.COMMUNITY_SAVE)) return
        viewModelScope.launch {
            when (val res = repository.toggleCommunitySave(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        communityCreations = s.communityCreations.map { item ->
                            if (item.id == id) item.copy(isSaved = !item.isSaved) else item
                        },
                        banner = BackendBannerState(Fd53Endpoints.COMMUNITY_SAVE, res.data.message ?: "Saved status updated.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun toggleFollowCreator(id: String) {
        if (!guardOnline(Fd53Endpoints.COMMUNITY_FOLLOW)) return
        viewModelScope.launch {
            when (val res = repository.toggleFollowCreator(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        featuredCreators = s.featuredCreators.map { creator ->
                            if (creator.id == id) {
                                val nextFollowing = !creator.isFollowing
                                creator.copy(
                                    isFollowing = nextFollowing,
                                    followers = (creator.followers + if (nextFollowing) 1 else -1).coerceAtLeast(0)
                                )
                            } else creator
                        }
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun publishCreation(request: PublishCreationRequest) {
        if (!guardOnline(Fd53Endpoints.CREATOR_PUBLISH)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.publishCreation(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            banner = BackendBannerState(Fd53Endpoints.CREATOR_PUBLISH, res.data.message ?: "Creation published to FD53 Backend.", true)
                        )
                    }
                    syncCreatorProfile()
                    syncCommunityFeed()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncMonetization() {
        if (!guardOnline(Fd53Endpoints.CREATOR_MONETIZATION)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchCreatorMonetization()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, monetizationDashboard = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncCreatorAnalytics() {
        if (!guardOnline(Fd53Endpoints.CREATOR_ANALYTICS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchCreatorAnalytics()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, creatorAnalytics = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncReviews() {
        if (!guardOnline(Fd53Endpoints.REVIEWS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchReviews()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, reviews = res.data.reviews) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun submitReviewDecision(id: String, decision: String, note: String) {
        if (!guardOnline(Fd53Endpoints.REVIEW_DECISION)) return
        viewModelScope.launch {
            when (val res = repository.submitReviewDecision(id, decision, note)) {
                is ApiResult.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            reviews = s.reviews.map { item ->
                                if (item.id == id) item.copy(
                                    status = if (decision == "comment") item.status else decision,
                                    comment = note.ifBlank { item.comment }
                                ) else item
                            },
                            banner = BackendBannerState(Fd53Endpoints.REVIEW_DECISION, res.data.message ?: "Review updated on FD53 Backend.", true)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun shareProjectWithPermission(projectId: String, email: String, permission: String) {
        if (!guardOnline(Fd53Endpoints.PROJECT_SHARE)) return
        viewModelScope.launch {
            when (val res = repository.shareProject(projectId, email, permission)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.PROJECT_SHARE, res.data.message ?: "Shared with $email ($permission).", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Enterprise Suite (all powered strictly by FD53 Backend)
    fun syncOrganizations() {
        if (!guardOnline(Fd53Endpoints.ORGANIZATIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchOrganizations()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, organizations = res.data.organizations) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun createOrganization(name: String, type: String, description: String, logoUrl: String?) {
        if (!guardOnline(Fd53Endpoints.ORGANIZATIONS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.createOrganization(CreateOrganizationRequest(name.trim(), type.lowercase(), description.trim(), logoUrl))) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        organizations = listOf(res.data) + s.organizations,
                        banner = BackendBannerState(Fd53Endpoints.ORGANIZATIONS, "Organization \"${res.data.name}\" created on FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun joinOrganization(inviteCode: String) {
        if (!guardOnline(Fd53Endpoints.ORGANIZATION_JOIN)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.joinOrganization(inviteCode)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        organizations = listOf(res.data) + s.organizations.filterNot { it.id == res.data.id },
                        banner = BackendBannerState(Fd53Endpoints.ORGANIZATION_JOIN, "Joined \"${res.data.name}\".", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncEnterpriseDashboard() {
        if (!guardOnline(Fd53Endpoints.ENTERPRISE_DASHBOARD)) return
        viewModelScope.launch {
            when (val res = repository.fetchEnterpriseDashboard()) {
                is ApiResult.Success -> _uiState.update { it.copy(enterpriseDashboard = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncProjectTasks(projectId: String) {
        if (!guardOnline(Fd53Endpoints.PROJECT_TASKS)) return
        viewModelScope.launch {
            when (val res = repository.fetchProjectTasks(projectId)) {
                is ApiResult.Success -> _uiState.update { it.copy(projectTasks = res.data.tasks) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun transitionProjectApproval(projectId: String, stage: String, note: String) {
        if (!guardOnline(Fd53Endpoints.PROJECT_APPROVAL_TRANSITION)) return
        viewModelScope.launch {
            when (val res = repository.transitionProjectApproval(projectId, stage, note)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        projectApprovalStage = stage,
                        banner = BackendBannerState(Fd53Endpoints.PROJECT_APPROVAL_TRANSITION, res.data.message ?: "Approval moved to $stage.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncEnterpriseAssets(type: String = "All", query: String = "", collection: String = "All") {
        if (!guardOnline(Fd53Endpoints.ASSET_LIBRARY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchEnterpriseAssets(type, query, collection)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, enterpriseAssets = res.data.assets) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncSecurityCenter() {
        if (!guardOnline(Fd53Endpoints.SECURITY_SETTINGS)) return
        viewModelScope.launch {
            loadDeviceSessions()
            when (val h = repository.fetchLoginHistory()) {
                is ApiResult.Success -> _uiState.update { it.copy(loginHistory = h.data.history) }
                is ApiResult.Error -> Unit
            }
            when (val a = repository.fetchSecurityAlerts()) {
                is ApiResult.Success -> _uiState.update { it.copy(securityAlerts = a.data.alerts) }
                is ApiResult.Error -> Unit
            }
            when (val s = repository.fetchSecuritySettings()) {
                is ApiResult.Success -> _uiState.update { it.copy(securitySettings = s.data) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(s.endpoint, s.message, false)) }
            }
        }
    }

    fun updateSecuritySettings(settings: SecuritySettingsDto) {
        if (!guardOnline(Fd53Endpoints.SECURITY_SETTINGS)) return
        viewModelScope.launch {
            when (val res = repository.updateSecuritySettings(settings)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        securitySettings = res.data,
                        banner = BackendBannerState(Fd53Endpoints.SECURITY_SETTINGS, "Security settings synced to FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncDeveloperPortal() {
        if (!guardOnline(Fd53Endpoints.DEVELOPER_API_KEYS)) return
        viewModelScope.launch {
            when (val k = repository.fetchDeveloperApiKeys()) {
                is ApiResult.Success -> _uiState.update { it.copy(developerApiKeys = k.data.keys) }
                is ApiResult.Error -> Unit
            }
            when (val w = repository.fetchDeveloperWebhooks()) {
                is ApiResult.Success -> _uiState.update { it.copy(developerWebhooks = w.data.webhooks) }
                is ApiResult.Error -> Unit
            }
            when (val u = repository.fetchDeveloperUsage()) {
                is ApiResult.Success -> _uiState.update { it.copy(developerUsage = u.data) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(u.endpoint, u.message, false)) }
            }
            when (val d = repository.fetchDeveloperDocs()) {
                is ApiResult.Success -> _uiState.update { it.copy(developerDocs = d.data.endpoints) }
                is ApiResult.Error -> Unit
            }
            when (val r = repository.fetchDeveloperRequestHistory()) {
                is ApiResult.Success -> _uiState.update { it.copy(developerRequestHistory = r.data.requests) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun requestDeveloperApiKey(name: String, scope: String) {
        if (!guardOnline(Fd53Endpoints.DEVELOPER_API_KEY_REQUEST)) return
        viewModelScope.launch {
            when (val res = repository.requestDeveloperApiKey(name, scope)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(banner = BackendBannerState(Fd53Endpoints.DEVELOPER_API_KEY_REQUEST, res.data.message ?: "API key provisioning requested on FD53 Backend.", true))
                    }
                    syncDeveloperPortal()
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun testDeveloperWebhook(id: String) {
        if (!guardOnline(Fd53Endpoints.DEVELOPER_WEBHOOK_TEST)) return
        viewModelScope.launch {
            when (val res = repository.testDeveloperWebhook(id)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.DEVELOPER_WEBHOOK_TEST, res.data.message ?: "Test webhook dispatched by FD53 Backend.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Production Reliability Center
    fun syncReliabilityCenter() {
        if (!guardOnline(Fd53Endpoints.RELIABILITY_STATUS)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            checkBackendHealth(silent = true)
            when (val res = repository.fetchReliabilityStatus()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, reliabilityStatus = res.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false))
                }
            }
        }
    }

    fun retryFailedTasks() {
        val failed = _uiState.value.aiTasks.filter { it.status.lowercase() == "failed" }
        if (failed.isEmpty()) {
            syncReliabilityCenter()
            return
        }
        if (!guardOnline(Fd53Endpoints.TASK_RETRY)) return
        viewModelScope.launch {
            failed.forEach { task -> repository.retryTask(task.taskId) }
            syncTasks()
            _uiState.update {
                it.copy(banner = BackendBannerState(Fd53Endpoints.TASK_RETRY, "Retried ${failed.size} failed task(s) on FD53 Backend.", true))
            }
        }
    }

    fun reportIssue(category: String, title: String, description: String, context: String = "") {
        if (!guardOnline(Fd53Endpoints.ISSUES_REPORT)) return
        viewModelScope.launch {
            when (val res = repository.reportIssue(ReportIssueRequest(category, title.trim(), description.trim(), context))) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.ISSUES_REPORT, res.data.message ?: "Issue reported to FD53 Backend.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // User Trust Center
    fun syncTrustCenter() {
        if (!guardOnline(Fd53Endpoints.TRUST_OVERVIEW)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchTrustOverview()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, trustSummary = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun updateTrustPrivacyControls(controls: TrustPrivacyControlsDto) {
        if (!guardOnline(Fd53Endpoints.TRUST_PRIVACY_CONTROLS)) return
        viewModelScope.launch {
            when (val res = repository.updateTrustPrivacyControls(controls)) {
                is ApiResult.Success -> _uiState.update { s ->
                    val updatedSummary = (s.trustSummary ?: TrustDataSummaryResponse()).copy(privacyControls = res.data)
                    s.copy(
                        trustSummary = updatedSummary,
                        banner = BackendBannerState(Fd53Endpoints.TRUST_PRIVACY_CONTROLS, "Privacy controls saved to FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun deleteTrustData(scope: String) {
        if (!guardOnline(Fd53Endpoints.TRUST_DELETE_DATA)) return
        viewModelScope.launch {
            when (val res = repository.deleteTrustData(scope)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(banner = BackendBannerState(Fd53Endpoints.TRUST_DELETE_DATA, res.data.message ?: "Deletion request submitted for '$scope'.", true))
                    }
                    syncTrustCenter()
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Advanced Account Management
    fun requestAccountExport() {
        if (!guardOnline(Fd53Endpoints.ACCOUNT_EXPORT)) return
        viewModelScope.launch {
            when (val res = repository.requestAccountExport()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        lastExportStatus = res.data,
                        banner = BackendBannerState(Fd53Endpoints.ACCOUNT_EXPORT, res.data.message, true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun updateAccountRecovery(recoveryEmail: String, recoveryPhone: String) {
        if (!guardOnline(Fd53Endpoints.ACCOUNT_RECOVERY)) return
        viewModelScope.launch {
            when (val res = repository.updateAccountRecovery(recoveryEmail, recoveryPhone)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.ACCOUNT_RECOVERY, res.data.message ?: "Account recovery settings saved on FD53 Backend.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // AI Usage Intelligence
    fun syncUsageIntelligence() {
        if (!guardOnline(Fd53Endpoints.USAGE_INTELLIGENCE)) return
        viewModelScope.launch {
            syncCreditsUsage()
            when (val res = repository.fetchUsageIntelligence()) {
                is ApiResult.Success -> _uiState.update { it.copy(usageIntelligence = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    // Global Activity Center
    fun syncGlobalActivity(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.GLOBAL_ACTIVITY)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchGlobalActivity(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, globalActivity = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Smart Help Center
    fun syncHelpCenter(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.HELP_CENTER)) return
        viewModelScope.launch {
            when (val res = repository.fetchHelpCenter(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(helpArticles = res.data.articles) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun submitSupportTicket(subject: String, message: String, type: String) {
        if (!guardOnline(Fd53Endpoints.SUPPORT_TICKETS)) return
        viewModelScope.launch {
            when (val res = repository.submitSupportTicket(SupportTicketRequest(subject.trim(), message.trim(), type))) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(banner = BackendBannerState(Fd53Endpoints.SUPPORT_TICKETS, res.data.message ?: "Request sent to FD53 Backend support.", true))
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // Release Management
    fun syncReleases() {
        if (!guardOnline(Fd53Endpoints.RELEASES)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            checkAppVersion()
            when (val res = repository.fetchReleases()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, releaseInfo = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // AI Experience Layer (FD53 Backend powers all intelligence)
    fun syncAiMemories() {
        if (!guardOnline(Fd53Endpoints.AI_MEMORIES)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchAiMemories()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, aiMemories = res.data.memories, aiMemoryEnabled = res.data.memoryEnabled)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun updateAiMemory(id: String, category: String, title: String, content: String) {
        if (!guardOnline(Fd53Endpoints.AI_MEMORY_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.updateAiMemory(id, AiMemoryUpdateRequest(category, title.trim(), content.trim()))) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        aiMemories = s.aiMemories.map { if (it.id == id) res.data else it },
                        banner = BackendBannerState(Fd53Endpoints.AI_MEMORY_ITEM, "Memory updated on FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun deleteAiMemory(id: String) {
        if (!guardOnline(Fd53Endpoints.AI_MEMORY_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.deleteAiMemory(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        aiMemories = s.aiMemories.filterNot { it.id == id },
                        banner = BackendBannerState(Fd53Endpoints.AI_MEMORY_ITEM, "Memory deleted.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun setAiMemoryEnabled(enabled: Boolean) {
        if (!guardOnline(Fd53Endpoints.AI_MEMORY_SETTINGS)) return
        viewModelScope.launch {
            when (val res = repository.updateAiMemorySettings(enabled)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        aiMemoryEnabled = res.data.memoryEnabled,
                        banner = BackendBannerState(Fd53Endpoints.AI_MEMORY_SETTINGS, if (enabled) "AI Memory enabled." else "AI Memory disabled.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncAiQualityControls() {
        if (!guardOnline(Fd53Endpoints.AI_QUALITY_CONTROLS)) return
        viewModelScope.launch {
            when (val res = repository.fetchAiQualityControls()) {
                is ApiResult.Success -> _uiState.update { it.copy(aiQualityControls = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun saveAiQualityControls(controls: AiQualityControlsDto) {
        if (!guardOnline(Fd53Endpoints.AI_QUALITY_CONTROLS)) return
        viewModelScope.launch {
            when (val res = repository.updateAiQualityControls(controls)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        aiQualityControls = res.data,
                        banner = BackendBannerState(Fd53Endpoints.AI_QUALITY_CONTROLS, "AI Quality Controls saved to FD53 Backend.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncKnowledgeFiles(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.KNOWLEDGE_FILES)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchKnowledgeFiles(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, knowledgeFiles = res.data.files) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun deleteKnowledgeFile(id: String) {
        if (!guardOnline(Fd53Endpoints.KNOWLEDGE_FILE_ITEM)) return
        viewModelScope.launch {
            when (val res = repository.deleteKnowledgeFile(id)) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        knowledgeFiles = s.knowledgeFiles.filterNot { it.id == id },
                        banner = BackendBannerState(Fd53Endpoints.KNOWLEDGE_FILE_ITEM, "Knowledge file removed.", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncAiTimeline(category: String = "All") {
        if (!guardOnline(Fd53Endpoints.AI_TIMELINE)) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val res = repository.fetchAiTimeline(category)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, aiTimeline = res.data.events) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun syncPromptVersions() {
        if (!guardOnline(Fd53Endpoints.PROMPT_VERSIONS)) return
        viewModelScope.launch {
            when (val res = repository.fetchPromptVersions()) {
                is ApiResult.Success -> _uiState.update { it.copy(promptVersions = res.data.versions) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun savePromptVersion(label: String, promptText: String, variables: Map<String, String>) {
        if (!guardOnline(Fd53Endpoints.PROMPT_VERSIONS)) return
        viewModelScope.launch {
            when (val res = repository.savePromptVersion(SavePromptVersionRequest(label.trim(), promptText.trim(), variables))) {
                is ApiResult.Success -> _uiState.update { s ->
                    s.copy(
                        promptVersions = listOf(res.data) + s.promptVersions,
                        banner = BackendBannerState(Fd53Endpoints.PROMPT_VERSIONS, "Saved version \"${res.data.label}\".", true)
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    fun runCommandCenter(command: String, context: String?) {
        if (!guardOnline(Fd53Endpoints.COMMAND_CENTER)) return
        _uiState.update { it.copy(commandCenterReply = "Sending command to FD53 Backend...") }
        viewModelScope.launch {
            val req = CommandCenterRequest(command.trim(), _uiState.value.activeProjectId, context)
            when (val res = repository.sendCommandCenter(req)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        commandCenterReply = res.data.message.ifBlank { "Command dispatched to FD53 Backend." },
                        banner = BackendBannerState(Fd53Endpoints.COMMAND_CENTER, res.data.message.ifBlank { "Command sent." }, true)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        commandCenterReply = "Unavailable: ${res.message}",
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun syncWorkflowHistory() {
        if (!guardOnline(Fd53Endpoints.WORKFLOW_HISTORY)) return
        viewModelScope.launch {
            when (val res = repository.fetchWorkflowHistory()) {
                is ApiResult.Success -> _uiState.update { it.copy(workflowHistory = res.data.executions) }
                is ApiResult.Error -> _uiState.update { it.copy(banner = BackendBannerState(res.endpoint, res.message, false)) }
            }
        }
    }

    // FD53 AI Core Platform Capabilities (AI Studio)
    fun discoverPlatformCapabilities(force: Boolean = false) {
        val current = _uiState.value
        if (!current.isOnline || current.platformCapabilitiesLoading) return
        if (!force && current.platformCapabilities.isNotEmpty()) return
        _uiState.update { it.copy(platformCapabilitiesLoading = true, platformCapabilitiesError = null) }
        viewModelScope.launch {
            when (val res = repository.fetchPlatformCapabilities()) {
                is ApiResult.Success -> {
                    _uiState.update { s ->
                        val capabilities = res.data.capabilities
                        val selected = s.platformActiveCapability?.takeIf { active -> capabilities.any { it.id == active } }
                            ?: capabilities.firstOrNull()?.id
                        s.copy(
                            platformCapabilities = capabilities,
                            platformCapabilitiesLoading = false,
                            platformCapabilitiesError = null,
                            platformActiveCapability = selected
                        )
                    }
                    syncPlatformWorkflows()
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                    refreshPlatformMediaProviders()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        platformCapabilitiesLoading = false,
                        platformCapabilitiesError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun selectPlatformCapability(capabilityId: String) {
        _uiState.update { it.copy(platformActiveCapability = capabilityId.takeIf { id -> id.isNotBlank() }) }
    }

    fun runPlatformCapability(prompt: String, capability: String? = null) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(platformError = "Enter a prompt first.") }
            return
        }
        if (!guardOnline(Fd53Endpoints.PLATFORM_WORKFLOWS)) return
        val target = capability?.trim()?.takeIf { it.isNotEmpty() } ?: _uiState.value.platformActiveCapability
        _uiState.update {
            it.copy(
                platformIsRunning = true,
                platformError = null,
                platformActiveCapability = target ?: it.platformActiveCapability,
                platformActivePrompt = clean,
                platformResult = null,
                platformWorkflow = null,
                platformMediaJobs = emptyList(),
                platformMediaJobRecords = emptyList(),
                platformAssets = emptyList(),
                platformLastAction = null
            )
        }
        viewModelScope.launch {
            startPlatformWorkflowInternal(clean, target, fromChat = false)
        }
    }

    private fun mergePlatformWorkflow(
        workflows: List<PlatformWorkflowDto>,
        workflow: PlatformWorkflowDto
    ): List<PlatformWorkflowDto> {
        val id = workflow.resolvedId
        return (listOf(workflow) + workflows.filterNot { it.resolvedId == id }).take(25)
    }

    private fun normalizedWorkflow(workflow: PlatformWorkflowDto, fallbackId: String = ""): PlatformWorkflowDto {
        val resolvedId = workflow.resolvedId.ifBlank { fallbackId }
        return workflow.copy(workflowId = resolvedId)
    }

    private fun activePlatformWorkflowId(): String =
        (_uiState.value.platformWorkflow ?: _uiState.value.platformResult?.workflow)?.resolvedId.orEmpty()

    private suspend fun startPlatformWorkflowInternal(prompt: String, capability: String?, fromChat: Boolean) {
        when (val res = repository.startPlatformWorkflow(prompt = prompt, capability = capability, background = true)) {
            is ApiResult.Success -> {
                val data = res.data
                val resolvedWorkflowId = data.workflowId.ifBlank { data.workflow?.resolvedId.orEmpty() }
                val workflow = data.workflow?.let { normalizedWorkflow(it, resolvedWorkflowId) }
                val resolvedCapability = data.capability.ifBlank { capability.orEmpty() }
                val label = _uiState.value.platformCapabilities.firstOrNull { it.id == resolvedCapability }?.label.orEmpty()
                val run = PlatformRunResponse(
                    capability = resolvedCapability,
                    capabilityLabel = label,
                    result = data.result,
                    text = "",
                    workflow = workflow,
                    mediaJobs = data.mediaJobs
                )
                _uiState.update { s ->
                    s.copy(
                        platformIsRunning = false,
                        platformError = null,
                        platformActiveCapability = resolvedCapability.ifBlank { s.platformActiveCapability },
                        platformActivePrompt = prompt,
                        platformResult = run,
                        platformWorkflow = workflow ?: s.platformWorkflow,
                        platformWorkflowHistory = workflow?.let { mergePlatformWorkflow(s.platformWorkflowHistory, it) } ?: s.platformWorkflowHistory,
                        platformMediaJobs = data.mediaJobs,
                        platformLastAction = if (resolvedWorkflowId.isNotBlank()) "workflow:$resolvedWorkflowId" else "plan_ready"
                    )
                }
                if (fromChat) {
                    val workflowName = workflow?.name?.takeIf { it.isNotBlank() }
                        ?: run.resolvedCapabilityLabel.ifBlank { "AI Core" }
                    val status = workflow?.status?.takeIf { it.isNotBlank() } ?: data.status
                    _uiState.update { s ->
                        s.copy(
                            chatMessages = s.chatMessages + ChatMessageUi(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = "FD53 AI Core created a $workflowName workflow ($status). Open AI Studio to view the story, scenes, workflow progress, generated assets and next steps.",
                                timestampLabel = "FD53 AI Core"
                            )
                        )
                    }
                }
                if (resolvedWorkflowId.isNotBlank()) {
                    pollPlatformWorkflow(resolvedWorkflowId)
                    refreshPlatformMediaJobs()
                }
            }
            is ApiResult.Error -> {
                _uiState.update {
                    it.copy(
                        platformIsRunning = false,
                        platformError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
                if (fromChat) {
                    _uiState.update { s ->
                        s.copy(
                            chatMessages = s.chatMessages + ChatMessageUi(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = "FD53 AI Core workflow could not start: ${res.message}",
                                timestampLabel = "FD53 AI Core",
                                statusError = res.message
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun pollPlatformWorkflow(workflowId: String) {
        var last: PlatformWorkflowDto? = null
        repeat(4) { attempt ->
            if (attempt == 0) delay(400L) else delay(1200L)
            when (val res = repository.fetchPlatformWorkflow(workflowId)) {
                is ApiResult.Success -> {
                    val workflow = normalizedWorkflow(res.data.workflow, workflowId)
                    last = workflow
                    _uiState.update { s ->
                        s.copy(
                            platformWorkflow = workflow,
                            platformWorkflowHistory = mergePlatformWorkflow(s.platformWorkflowHistory, workflow),
                            platformLastAction = "workflow:${workflow.resolvedId}"
                        )
                    }
                    if (workflow.isFinished) {
                        refreshPlatformMediaJobs()
                        refreshPlatformAssets()
                        return
                    }
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(platformError = res.message) }
                    return
                }
            }
        }
        last?.let { workflow ->
            if (!workflow.isFinished) {
                _uiState.update { s ->
                    s.copy(platformLastAction = "workflow_pending:${workflow.resolvedId}")
                }
                refreshPlatformMediaJobs()
                refreshPlatformAssets()
            }
        }
    }

    fun refreshPlatformWorkflow() {
        val workflowId = activePlatformWorkflowId()
        if (workflowId.isBlank() || !guardOnline(Fd53Endpoints.PLATFORM_WORKFLOW_ITEM)) return
        _uiState.update { it.copy(platformIsRunning = true, platformError = null) }
        viewModelScope.launch {
            when (val res = repository.fetchPlatformWorkflow(workflowId)) {
                is ApiResult.Success -> {
                    val workflow = normalizedWorkflow(res.data.workflow, workflowId)
                    _uiState.update { s ->
                        s.copy(
                            platformIsRunning = false,
                            platformWorkflow = workflow,
                            platformWorkflowHistory = mergePlatformWorkflow(s.platformWorkflowHistory, workflow),
                            platformLastAction = "workflow:${workflow.resolvedId}"
                        )
                    }
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        platformIsRunning = false,
                        platformError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun processPlatformWorkflow() {
        val workflowId = activePlatformWorkflowId()
        if (workflowId.isBlank() || !guardOnline(Fd53Endpoints.PLATFORM_WORKFLOW_PROCESS)) return
        _uiState.update { it.copy(platformIsRunning = true, platformError = null) }
        viewModelScope.launch {
            when (val res = repository.processPlatformWorkflow(workflowId)) {
                is ApiResult.Success -> {
                    val workflow = normalizedWorkflow(res.data.workflow, workflowId)
                    _uiState.update { s ->
                        s.copy(
                            platformIsRunning = false,
                            platformWorkflow = workflow,
                            platformWorkflowHistory = mergePlatformWorkflow(s.platformWorkflowHistory, workflow),
                            platformLastAction = "workflow:${workflow.resolvedId}",
                            platformError = workflow.error?.takeIf { it.isNotBlank() }
                        )
                    }
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        platformIsRunning = false,
                        platformError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun cancelPlatformWorkflow() {
        val workflowId = activePlatformWorkflowId()
        if (workflowId.isBlank() || !guardOnline(Fd53Endpoints.PLATFORM_WORKFLOW_CANCEL)) return
        _uiState.update { it.copy(platformIsRunning = true, platformError = null) }
        viewModelScope.launch {
            when (val res = repository.cancelPlatformWorkflow(workflowId)) {
                is ApiResult.Success -> {
                    val workflow = normalizedWorkflow(res.data.workflow, workflowId)
                    _uiState.update { s ->
                        s.copy(
                            platformIsRunning = false,
                            platformWorkflow = workflow,
                            platformWorkflowHistory = mergePlatformWorkflow(s.platformWorkflowHistory, workflow),
                            platformLastAction = "workflow_cancelled:${workflow.resolvedId}",
                            platformError = null
                        )
                    }
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        platformIsRunning = false,
                        platformError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun refreshPlatformMediaJobs() {
        if (!_uiState.value.isOnline) return
        val workflowId = activePlatformWorkflowId().takeIf { it.isNotBlank() }
        viewModelScope.launch {
            when (val res = repository.fetchPlatformMediaJobs(limit = 25, workflowId = workflowId)) {
                is ApiResult.Success -> _uiState.update { it.copy(platformMediaJobRecords = res.data.jobs) }
                is ApiResult.Error -> _uiState.update { it.copy(platformError = it.platformError?.takeIf { e -> e.isNotBlank() } ?: res.message) }
            }
        }
    }

    fun refreshPlatformAssets() {
        if (!_uiState.value.isOnline) return
        val workflowId = activePlatformWorkflowId().takeIf { it.isNotBlank() }
        viewModelScope.launch {
            when (val res = repository.fetchPlatformAssets(workflowId = workflowId, limit = 50)) {
                is ApiResult.Success -> _uiState.update { it.copy(platformAssets = res.data.assets) }
                is ApiResult.Error -> _uiState.update {
                    it.copy(platformError = it.platformError?.takeIf { e -> e.isNotBlank() } ?: res.message)
                }
            }
        }
    }

    fun refreshPlatformMediaProviders() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchPlatformMediaProviders()) {
                is ApiResult.Success -> _uiState.update { it.copy(platformMediaProviders = res.data.providerTypes) }
                is ApiResult.Error -> Unit
            }
        }
    }

    private fun runPlatformJobAction(
        jobId: String,
        actionLabel: String,
        call: suspend () -> ApiResult<PlatformMediaJobActionResponse>
    ) {
        val cleanId = jobId.trim()
        if (cleanId.isBlank()) return
        if (!guardOnline(Fd53Endpoints.PLATFORM_MEDIA_JOBS)) return
        _uiState.update { it.copy(platformJobActionId = cleanId, platformError = null) }
        viewModelScope.launch {
            when (val res = call()) {
                is ApiResult.Success -> {
                    val job = res.data.job
                    val workflowFromResponse = res.data.workflow?.let {
                        normalizedWorkflow(it, _uiState.value.platformWorkflow?.resolvedId.orEmpty())
                    }
                    _uiState.update { s ->
                        val records = if (job != null) {
                            val replaced = s.platformMediaJobRecords.map { if (it.id == job.id) job else it }
                            if (replaced.any { it.id == job.id }) replaced else listOf(job) + replaced
                        } else s.platformMediaJobRecords
                        s.copy(
                            platformJobActionId = null,
                            platformMediaJobRecords = records,
                            platformWorkflow = workflowFromResponse ?: s.platformWorkflow,
                            platformWorkflowHistory = workflowFromResponse?.let {
                                mergePlatformWorkflow(s.platformWorkflowHistory, it)
                            } ?: s.platformWorkflowHistory,
                            platformLastAction = actionLabel,
                            platformError = if (!res.data.cancelled && res.data.reason != null && actionLabel.startsWith("job_cancel")) {
                                "This media job is no longer active."
                            } else null
                        )
                    }
                    val jobWorkflowId = job?.workflowId.orEmpty()
                    if (workflowFromResponse == null && jobWorkflowId.isNotBlank()) {
                        val workflowId = jobWorkflowId
                        when (val wfRes = repository.fetchPlatformWorkflow(workflowId)) {
                            is ApiResult.Success -> {
                                val workflow = normalizedWorkflow(wfRes.data.workflow, workflowId)
                                _uiState.update { s ->
                                    s.copy(
                                        platformWorkflow = workflow,
                                        platformWorkflowHistory = mergePlatformWorkflow(s.platformWorkflowHistory, workflow)
                                    )
                                }
                            }
                            is ApiResult.Error -> Unit
                        }
                    }
                    refreshPlatformMediaJobs()
                    refreshPlatformAssets()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        platformJobActionId = null,
                        platformError = res.message,
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    fun processPlatformMediaJob(jobId: String) {
        runPlatformJobAction(jobId, "job_process:$jobId") { repository.processPlatformMediaJob(jobId) }
    }

    fun retryPlatformMediaJob(jobId: String) {
        runPlatformJobAction(jobId, "job_retry:$jobId") { repository.retryPlatformMediaJob(jobId) }
    }

    fun cancelPlatformMediaJob(jobId: String) {
        runPlatformJobAction(jobId, "job_cancel:$jobId") { repository.cancelPlatformMediaJob(jobId) }
    }

    fun syncPlatformWorkflows() {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            when (val res = repository.fetchPlatformWorkflows()) {
                is ApiResult.Success -> _uiState.update { s ->
                    val activeId = activePlatformWorkflowId()
                    val active = s.platformWorkflow?.let { current ->
                        res.data.workflows.firstOrNull { it.resolvedId == activeId }?.let { normalizedWorkflow(it, activeId) } ?: current
                    }
                    s.copy(
                        platformWorkflowHistory = res.data.workflows.map { normalizedWorkflow(it) }.take(25),
                        platformWorkflow = active
                    )
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun askWorkspaceAssistant(workspace: String, prompt: String) {
        if (!guardOnline(Fd53Endpoints.CHAT_MESSAGES)) return
        val ctx = buildAiCoreContext(workspace)
        _uiState.update { it.copy(assistantReplyPreview = "Requesting guidance from FD53 Backend...") }
        viewModelScope.launch {
            val res = repository.sendChat(
                prompt = prompt,
                mode = "assistant_${workspace.lowercase().replace(" ", "_")}",
                conversationId = _uiState.value.activeConversationId,
                projectId = _uiState.value.activeProjectId,
                attachmentIds = _uiState.value.attachments.mapNotNull { it.uploadedFileId },
                context = ctx
            )
            when (res) {
                is ApiResult.Success -> {
                    val savedConvId = res.data.conversationId.ifBlank { _uiState.value.activeConversationId }
                    val savedThreadId = res.data.resolvedThreadId.ifBlank { _uiState.value.activeThreadId }
                    if (!savedConvId.isNullOrBlank() || !savedThreadId.isNullOrBlank()) {
                        clientPrefs.setActiveConversation(savedConvId, savedThreadId)
                    }
                    _uiState.update {
                        it.copy(
                            activeConversationId = savedConvId,
                            activeThreadId = savedThreadId,
                            assistantReplyPreview = res.data.displayReply
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        assistantReplyPreview = "Assistant unavailable: ${res.message}",
                        banner = BackendBannerState(res.endpoint, res.message, false)
                    )
                }
            }
        }
    }

    /**
     * Universal AI Composer pipeline:
     * User prompt -> Intent detection from FD53 Backend -> Select capability ->
     * Create task -> Track progress -> Return result -> Save to library.
     */
    fun submitUniversalComposer(prompt: String, onResolvedRoute: (String) -> Unit = {}) {
        val clean = prompt.trim()
        val validationError = Fd53RequestValidator.validatePrompt(clean)
        if (validationError != null) {
            _uiState.update { it.copy(banner = BackendBannerState(Fd53Endpoints.CHAT_MESSAGES, validationError, false)) }
            return
        }
        sendChatPrompt(clean, "auto")
        onResolvedRoute("chat")
    }

    // Universal Generation Flow (Prompt -> Capability -> Upload -> Submit -> Task ID -> Track -> Result -> Save to Library)
    fun resetGenerationFlow() {
        _uiState.update { it.copy(generationFlow = Fd53GenerationFlowState()) }
    }

    fun runUniversalGenerationFlow(prompt: String, capabilityKey: String) {
        val validationError = Fd53RequestValidator.validatePrompt(prompt)
        if (validationError != null) {
            _uiState.update {
                it.copy(
                    generationFlow = it.generationFlow.copy(
                        statusLabel = validationError,
                        error = Fd53AppError(Fd53ErrorKind.GENERATION_FAILED, message = validationError, endpoint = Fd53Endpoints.TASKS)
                    )
                )
            }
            return
        }
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    generationFlow = it.generationFlow.copy(
                        statusLabel = "Network disconnected",
                        error = Fd53AppError(Fd53ErrorKind.NETWORK_DISCONNECTED, message = "Reconnect to submit this generation to FD53 Backend.", endpoint = Fd53Endpoints.TASKS)
                    )
                )
            }
            return
        }

        val attachmentIds = _uiState.value.attachments.mapNotNull { it.uploadedFileId }
        val ctx = buildAiCoreContext(Fd53CapabilityKeys.displayLabel(capabilityKey))
        _uiState.update {
            it.copy(
                generationFlow = Fd53GenerationFlowState(
                    currentStep = 4,
                    capabilityKey = capabilityKey,
                    prompt = prompt.trim(),
                    progressPercent = 15,
                    statusLabel = "Submitting task to FD53 Backend..."
                )
            )
        }

        viewModelScope.launch {
            val params = if (attachmentIds.isNotEmpty()) mapOf("attachments" to attachmentIds.joinToString(",")) else emptyMap()
            when (val res = repository.createTask(capabilityKey, prompt.trim(), params, ctx)) {
                is ApiResult.Success -> {
                    val task = res.data
                    val isDone = task.status.lowercase() == "completed"
                    _uiState.update { s ->
                        s.copy(
                            aiTasks = listOf(task) + s.aiTasks.filterNot { it.taskId == task.taskId },
                            generationFlow = s.generationFlow.copy(
                                currentStep = if (isDone) 7 else 5,
                                taskId = task.taskId,
                                progressPercent = if (isDone) 100 else task.progressPercent,
                                statusLabel = if (isDone) "Completed & saved to FD53 Library" else "Tracking task ${task.taskId} (${task.status})",
                                resultSummary = if (isDone) (task.resultText ?: task.title) else null,
                                resultUrl = task.resultUrl,
                                savedToLibrary = isDone || task.savedToLibrary
                            )
                        )
                    }
                    if (isDone) syncLibrary("all")
                }
                is ApiResult.Error -> {
                    val appErr = res.toAppError()
                    _uiState.update {
                        it.copy(
                            generationFlow = it.generationFlow.copy(
                                statusLabel = appErr.title,
                                error = appErr
                            )
                        )
                    }
                }
            }
        }
    }
}
