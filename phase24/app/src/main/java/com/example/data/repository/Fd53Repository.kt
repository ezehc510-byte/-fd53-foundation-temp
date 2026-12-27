package com.example.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.config.Fd53Config
import com.example.config.Fd53Endpoints
import com.example.data.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException

/**
 * Single client-side gateway to FD53 Backend APIs.
 * Every URL comes from Fd53Config.BASE_URL and every path comes from Fd53Endpoints.
 */
class Fd53Repository(
    private var accessTokenProvider: () -> String? = { null },
    private var onTokensRefreshedCallback: (accessToken: String, refreshToken: String?, expiresInSeconds: Long) -> Unit = { _, _, _ -> },
    private var onSessionExpiredCallback: () -> Unit = {},
    private var onApiVersionObservedCallback: (String) -> Unit = {},
    private var onRequestObservedCallback: (endpoint: String, method: String, statusCode: Int?, durationMs: Long, errorMessage: String?) -> Unit = { _, _, _, _, _ -> },
    private var onWireTraceObservedCallback: (HttpWireTraceDto) -> Unit = {},
    private val baseUrl: String = Fd53Config.BASE_URL,
    private val apiKeyProvider: () -> String? = { Fd53Config.resolveApiKey() }
) {
    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    private val apiClient = Fd53ApiClient(
        baseUrl = baseUrl,
        apiKeyProvider = apiKeyProvider,
        tokenProvider = { cachedToken ?: accessTokenProvider() },
        refreshTokenProvider = { cachedRefreshToken },
        onTokensRefreshed = { access, refresh, expiresIn ->
            cachedToken = access
            if (!refresh.isNullOrBlank()) cachedRefreshToken = refresh
            onTokensRefreshedCallback(access, refresh, expiresIn)
        },
        onSessionExpired = {
            cachedToken = null
            cachedRefreshToken = null
            onSessionExpiredCallback()
        },
        onApiVersionObserved = { onApiVersionObservedCallback(it) },
        onRequestObserved = { ep, method, code, ms, err -> onRequestObservedCallback(ep, method, code, ms, err) },
        onWireTraceObserved = { trace -> onWireTraceObservedCallback(trace) }
    )
    private val service: Fd53ApiService = apiClient.service

    fun setSessionToken(token: String?, refreshToken: String? = cachedRefreshToken) {
        cachedToken = token
        cachedRefreshToken = if (token == null) null else refreshToken
    }

    fun getCurrentToken(): String? = cachedToken

    private suspend fun <T> safeCall(
        endpoint: String,
        call: suspend () -> Response<T>
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else {
                val rawError = response.errorBody()?.string()
                val parsed = Fd53ErrorParser.parse(rawError, response.code())
                val httpMethod = runCatching { response.raw().request.method }.getOrDefault("")
                ApiResult.Error(
                    endpoint = endpoint,
                    statusCode = response.code(),
                    message = parsed.message,
                    method = httpMethod,
                    errorCode = parsed.code
                )
            }
        } catch (e: IOException) {
            ApiResult.Error(
                endpoint = endpoint,
                message = "Unable to connect to FD53 Backend (${e.localizedMessage ?: "offline"}).",
                isNetworkError = true
            )
        } catch (e: Exception) {
            ApiResult.Error(
                endpoint = endpoint,
                message = e.localizedMessage ?: "Unexpected error calling FD53 Backend."
            )
        }
    }

    // Health, Capabilities, Release Prep & Legal
    suspend fun fetchHealth(): ApiResult<BackendHealthResponse> = safeCall(Fd53Endpoints.HEALTH) { service.getHealth() }
    suspend fun fetchCapabilities(): ApiResult<BackendCapabilitiesResponse> = safeCall(Fd53Endpoints.CAPABILITIES) { service.getCapabilities() }
    suspend fun fetchAppVersion(): ApiResult<AppVersionResponse> =
        safeCall(Fd53Endpoints.APP_VERSION) { service.getAppVersion(Fd53Config.CLIENT_PLATFORM, Fd53Config.APP_VERSION_NAME) }
    suspend fun submitCrashReport(request: CrashReportRequest): ApiResult<GenericStatusResponse> =
        safeCall(Fd53Endpoints.CRASH_REPORTS) { service.submitCrashReport(request) }
    suspend fun fetchRealtimeEvents(cursor: String? = null): ApiResult<RealtimeEventsResponse> =
        safeCall(Fd53Endpoints.REALTIME_EVENTS) { service.getRealtimeEvents(cursor) }
    suspend fun fetchTermsOfService(): ApiResult<LegalDocumentResponse> = safeCall(Fd53Endpoints.LEGAL_TERMS) { service.getTermsOfService() }
    suspend fun fetchPrivacyPolicy(): ApiResult<LegalDocumentResponse> = safeCall(Fd53Endpoints.LEGAL_PRIVACY) { service.getPrivacyPolicy() }
    suspend fun fetchCreatorProfile(): ApiResult<CreatorProfileResponse> = safeCall(Fd53Endpoints.CREATOR_PROFILE) { service.getCreatorProfile() }
    suspend fun publishCreation(request: PublishCreationRequest): ApiResult<GenericStatusResponse> {
        if (request.title.isBlank()) return ApiResult.Error(Fd53Endpoints.CREATOR_PUBLISH, message = "Title is required to publish.")
        return safeCall(Fd53Endpoints.CREATOR_PUBLISH) { service.publishCreation(request) }
    }
    suspend fun fetchCreatorMonetization(): ApiResult<MonetizationDashboardResponse> = safeCall(Fd53Endpoints.CREATOR_MONETIZATION) { service.getCreatorMonetization() }
    suspend fun fetchCreatorAnalytics(): ApiResult<CreatorAnalyticsResponse> = safeCall(Fd53Endpoints.CREATOR_ANALYTICS) { service.getCreatorAnalytics() }
    suspend fun fetchCommunityFeed(category: String? = null, query: String? = null): ApiResult<CommunityFeedResponse> =
        safeCall(Fd53Endpoints.COMMUNITY_FEED) { service.getCommunityFeed(category?.takeIf { it != "All" && it != "Trending" }, query?.takeIf { it.isNotBlank() }) }
    suspend fun toggleCommunityLike(id: String) = safeCall(Fd53Endpoints.COMMUNITY_LIKE) { service.toggleCommunityLike(id) }
    suspend fun toggleCommunitySave(id: String) = safeCall(Fd53Endpoints.COMMUNITY_SAVE) { service.toggleCommunitySave(id) }
    suspend fun toggleFollowCreator(id: String) = safeCall(Fd53Endpoints.COMMUNITY_FOLLOW) { service.toggleFollowCreator(id) }
    suspend fun fetchReviews() = safeCall(Fd53Endpoints.REVIEWS) { service.getReviews() }
    suspend fun submitReviewDecision(id: String, decision: String, note: String) =
        safeCall(Fd53Endpoints.REVIEW_DECISION) { service.submitReviewDecision(id, ReviewDecisionRequest(decision, note)) }
    suspend fun shareProject(projectId: String, email: String, permission: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validateEmail(email)?.let { return ApiResult.Error(Fd53Endpoints.PROJECT_SHARE, message = it) }
        return safeCall(Fd53Endpoints.PROJECT_SHARE) { service.shareProject(projectId, ProjectShareRequest(email.trim(), permission.lowercase())) }
    }

    // Enterprise Suite
    suspend fun fetchOrganizations() = safeCall(Fd53Endpoints.ORGANIZATIONS) { service.getOrganizations() }
    suspend fun createOrganization(request: CreateOrganizationRequest): ApiResult<OrganizationDto> {
        if (request.name.isBlank()) return ApiResult.Error(Fd53Endpoints.ORGANIZATIONS, message = "Organization name is required.")
        return safeCall(Fd53Endpoints.ORGANIZATIONS) { service.createOrganization(request) }
    }
    suspend fun joinOrganization(inviteCode: String): ApiResult<OrganizationDto> {
        if (inviteCode.isBlank()) return ApiResult.Error(Fd53Endpoints.ORGANIZATION_JOIN, message = "Invite code is required.")
        return safeCall(Fd53Endpoints.ORGANIZATION_JOIN) { service.joinOrganization(JoinOrganizationRequest(inviteCode.trim())) }
    }
    suspend fun fetchEnterpriseDashboard() = safeCall(Fd53Endpoints.ENTERPRISE_DASHBOARD) { service.getEnterpriseDashboard() }
    suspend fun fetchProjectTasks(projectId: String) = safeCall(Fd53Endpoints.PROJECT_TASKS) { service.getProjectTasks(projectId) }
    suspend fun transitionProjectApproval(projectId: String, stage: String, note: String) =
        safeCall(Fd53Endpoints.PROJECT_APPROVAL_TRANSITION) { service.transitionProjectApproval(projectId, ApprovalTransitionRequest(stage, note)) }
    suspend fun fetchEnterpriseAssets(type: String? = null, query: String? = null, collection: String? = null) =
        safeCall(Fd53Endpoints.ASSET_LIBRARY) {
            service.getEnterpriseAssets(
                type = type?.takeIf { it != "All" }?.lowercase()?.replace(" ", "_"),
                query = query?.takeIf { it.isNotBlank() },
                collection = collection?.takeIf { it != "All" }
            )
        }
    suspend fun fetchLoginHistory() = safeCall(Fd53Endpoints.SECURITY_LOGIN_HISTORY) { service.getLoginHistory() }
    suspend fun fetchSecurityAlerts() = safeCall(Fd53Endpoints.SECURITY_ALERTS) { service.getSecurityAlerts() }
    suspend fun fetchSecuritySettings() = safeCall(Fd53Endpoints.SECURITY_SETTINGS) { service.getSecuritySettings() }
    suspend fun updateSecuritySettings(settings: SecuritySettingsDto) = safeCall(Fd53Endpoints.SECURITY_SETTINGS) { service.updateSecuritySettings(settings) }
    suspend fun fetchDeveloperApiKeys() = safeCall(Fd53Endpoints.DEVELOPER_API_KEYS) { service.getDeveloperApiKeys() }
    suspend fun fetchDeveloperWebhooks() = safeCall(Fd53Endpoints.DEVELOPER_WEBHOOKS) { service.getDeveloperWebhooks() }
    suspend fun fetchDeveloperUsage() = safeCall(Fd53Endpoints.DEVELOPER_USAGE) { service.getDeveloperUsage() }

    // AI Experience Layer
    suspend fun fetchAiMemories() = safeCall(Fd53Endpoints.AI_MEMORIES) { service.getAiMemories() }
    suspend fun updateAiMemory(id: String, request: AiMemoryUpdateRequest) =
        safeCall(Fd53Endpoints.AI_MEMORY_ITEM) { service.updateAiMemory(id, request) }
    suspend fun deleteAiMemory(id: String) =
        safeCall(Fd53Endpoints.AI_MEMORY_ITEM) { service.deleteAiMemory(id) }
    suspend fun updateAiMemorySettings(enabled: Boolean) =
        safeCall(Fd53Endpoints.AI_MEMORY_SETTINGS) { service.updateAiMemorySettings(AiMemorySettingsDto(enabled)) }
    suspend fun fetchAiQualityControls() = safeCall(Fd53Endpoints.AI_QUALITY_CONTROLS) { service.getAiQualityControls() }
    suspend fun updateAiQualityControls(controls: AiQualityControlsDto) =
        safeCall(Fd53Endpoints.AI_QUALITY_CONTROLS) { service.updateAiQualityControls(controls) }
    suspend fun fetchKnowledgeFiles(category: String? = null) =
        safeCall(Fd53Endpoints.KNOWLEDGE_FILES) { service.getKnowledgeFiles(category?.takeIf { it != "All" }) }
    suspend fun deleteKnowledgeFile(id: String) =
        safeCall(Fd53Endpoints.KNOWLEDGE_FILE_ITEM) { service.deleteKnowledgeFile(id) }
    suspend fun fetchAiTimeline(category: String? = null) =
        safeCall(Fd53Endpoints.AI_TIMELINE) { service.getAiTimeline(category?.takeIf { it != "All" }?.lowercase()) }
    suspend fun fetchPromptVersions() = safeCall(Fd53Endpoints.PROMPT_VERSIONS) { service.getPromptVersions() }
    suspend fun savePromptVersion(request: SavePromptVersionRequest) =
        safeCall(Fd53Endpoints.PROMPT_VERSIONS) { service.savePromptVersion(request) }
    suspend fun sendCommandCenter(request: CommandCenterRequest) =
        safeCall(Fd53Endpoints.COMMAND_CENTER) { service.sendCommandCenter(request) }
    suspend fun fetchWorkflowHistory() = safeCall(Fd53Endpoints.WORKFLOW_HISTORY) { service.getWorkflowHistory() }

    // Production Reliability, Trust Center, Account Lifecycle, Developer Platform, Usage Intelligence, Activity, Help & Releases
    suspend fun fetchReliabilityStatus() = safeCall(Fd53Endpoints.RELIABILITY_STATUS) { service.getReliabilityStatus() }
    suspend fun reportIssue(request: ReportIssueRequest): ApiResult<GenericStatusResponse> {
        if (request.title.isBlank()) return ApiResult.Error(Fd53Endpoints.ISSUES_REPORT, message = "Issue title is required.")
        return safeCall(Fd53Endpoints.ISSUES_REPORT) { service.reportIssue(request) }
    }
    suspend fun fetchTrustOverview() = safeCall(Fd53Endpoints.TRUST_OVERVIEW) { service.getTrustOverview() }
    suspend fun updateTrustPrivacyControls(controls: TrustPrivacyControlsDto) =
        safeCall(Fd53Endpoints.TRUST_PRIVACY_CONTROLS) { service.updateTrustPrivacyControls(controls) }
    suspend fun deleteTrustData(scope: String) =
        safeCall(Fd53Endpoints.TRUST_DELETE_DATA) { service.deleteTrustData(DeleteDataRequest(scope)) }
    suspend fun requestAccountExport() = safeCall(Fd53Endpoints.ACCOUNT_EXPORT) { service.requestAccountExport() }
    suspend fun updateAccountRecovery(recoveryEmail: String, recoveryPhone: String): ApiResult<GenericStatusResponse> {
        if (recoveryEmail.isNotBlank()) {
            Fd53RequestValidator.validateEmail(recoveryEmail)?.let { return ApiResult.Error(Fd53Endpoints.ACCOUNT_RECOVERY, message = it) }
        }
        return safeCall(Fd53Endpoints.ACCOUNT_RECOVERY) { service.updateAccountRecovery(AccountRecoveryRequest(recoveryEmail.trim(), recoveryPhone.trim())) }
    }
    suspend fun fetchDeveloperDocs() = safeCall(Fd53Endpoints.DEVELOPER_DOCS) { service.getDeveloperDocs() }
    suspend fun fetchDeveloperRequestHistory() = safeCall(Fd53Endpoints.DEVELOPER_REQUEST_HISTORY) { service.getDeveloperRequestHistory() }
    suspend fun requestDeveloperApiKey(name: String, scope: String): ApiResult<GenericStatusResponse> {
        if (name.isBlank()) return ApiResult.Error(Fd53Endpoints.DEVELOPER_API_KEY_REQUEST, message = "Key label is required.")
        return safeCall(Fd53Endpoints.DEVELOPER_API_KEY_REQUEST) { service.requestDeveloperApiKey(ApiKeyProvisionRequest(name.trim(), scope)) }
    }
    suspend fun testDeveloperWebhook(id: String) = safeCall(Fd53Endpoints.DEVELOPER_WEBHOOK_TEST) { service.testDeveloperWebhook(id) }
    suspend fun fetchUsageIntelligence() = safeCall(Fd53Endpoints.USAGE_INTELLIGENCE) { service.getUsageIntelligence() }
    suspend fun fetchGlobalActivity(category: String? = null) =
        safeCall(Fd53Endpoints.GLOBAL_ACTIVITY) { service.getGlobalActivity(category?.takeIf { it != "All" }?.lowercase()) }
    suspend fun fetchHelpCenter(category: String? = null) =
        safeCall(Fd53Endpoints.HELP_CENTER) { service.getHelpCenter(category?.takeIf { it != "All" }?.lowercase()) }
    suspend fun submitSupportTicket(request: SupportTicketRequest): ApiResult<GenericStatusResponse> {
        if (request.subject.isBlank() || request.message.isBlank()) {
            return ApiResult.Error(Fd53Endpoints.SUPPORT_TICKETS, message = "Subject and description are required.")
        }
        return safeCall(Fd53Endpoints.SUPPORT_TICKETS) { service.submitSupportTicket(request) }
    }
    suspend fun fetchReleases() = safeCall(Fd53Endpoints.RELEASES) { service.getReleases() }

    // FD53 Marketplace Ecosystem
    suspend fun fetchMarketplaceTools(category: String? = null) =
        safeCall(Fd53Endpoints.MARKETPLACE_TOOLS) { service.getMarketplaceTools(category?.takeIf { it != "All" }) }
    suspend fun fetchMarketplaceWorkflows(category: String? = null) =
        safeCall(Fd53Endpoints.MARKETPLACE_WORKFLOWS) { service.getMarketplaceWorkflows(category?.takeIf { it != "All" }) }
    suspend fun fetchMarketplaceRecommendations() =
        safeCall(Fd53Endpoints.MARKETPLACE_RECOMMENDATIONS) { service.getMarketplaceRecommendations() }
    suspend fun fetchIndustrySolutions(industry: String? = null) =
        safeCall(Fd53Endpoints.MARKETPLACE_INDUSTRY) { service.getIndustrySolutions(industry?.takeIf { it != "All" }) }
    suspend fun fetchMarketplaceIntegrations(category: String? = null) =
        safeCall(Fd53Endpoints.MARKETPLACE_INTEGRATIONS) { service.getMarketplaceIntegrations(category?.takeIf { it != "All" }) }
    suspend fun toggleMarketplaceIntegration(id: String) =
        safeCall(Fd53Endpoints.MARKETPLACE_INTEGRATION_TOGGLE) { service.toggleMarketplaceIntegration(id) }
    suspend fun submitMarketplaceItem(request: MarketplaceSubmissionRequest): ApiResult<MarketplaceSubmissionDto> {
        if (request.title.isBlank() || request.description.isBlank()) {
            return ApiResult.Error(Fd53Endpoints.MARKETPLACE_PUBLISH, message = "Title and description are required.")
        }
        return safeCall(Fd53Endpoints.MARKETPLACE_PUBLISH) { service.submitMarketplaceItem(request) }
    }
    suspend fun fetchMarketplaceSubmissions() =
        safeCall(Fd53Endpoints.MARKETPLACE_SUBMISSIONS) { service.getMarketplaceSubmissions() }
    suspend fun toggleMarketplaceFavorite(id: String) =
        safeCall(Fd53Endpoints.MARKETPLACE_FAVORITE) { service.toggleMarketplaceFavorite(id) }
    suspend fun fetchMarketplaceReviews(id: String) =
        safeCall(Fd53Endpoints.MARKETPLACE_REVIEWS) { service.getMarketplaceReviews(id) }
    suspend fun submitMarketplaceReview(id: String, rating: Int, comment: String): ApiResult<MarketplaceReviewDto> {
        if (comment.isBlank()) return ApiResult.Error(Fd53Endpoints.MARKETPLACE_REVIEWS, message = "Review comment is required.")
        return safeCall(Fd53Endpoints.MARKETPLACE_REVIEWS) { service.submitMarketplaceReview(id, SubmitMarketplaceReviewRequest(rating.coerceIn(1, 5), comment.trim())) }
    }
    suspend fun replyMarketplaceReview(reviewId: String, response: String) =
        safeCall(Fd53Endpoints.MARKETPLACE_REVIEW_REPLY) { service.replyMarketplaceReview(reviewId, MarketplaceReviewReplyRequest(response.trim())) }
    suspend fun reportMarketplaceItem(id: String, reason: String) =
        safeCall(Fd53Endpoints.MARKETPLACE_REPORT) { service.reportMarketplaceItem(id, MarketplaceReportRequest(reason.trim())) }
    suspend fun fetchMarketplaceAnalytics() =
        safeCall(Fd53Endpoints.MARKETPLACE_ANALYTICS) { service.getMarketplaceAnalytics() }

    // Onboarding, Tutorials, Home Personalization, Achievements, Growth, Sharing, Feedback & App Store Readiness
    suspend fun fetchOnboardingPreferences() =
        safeCall(Fd53Endpoints.ONBOARDING_PREFERENCES) { service.getOnboardingPreferences() }
    suspend fun saveOnboardingPreferences(prefs: OnboardingPreferencesDto) =
        safeCall(Fd53Endpoints.ONBOARDING_PREFERENCES) { service.saveOnboardingPreferences(prefs) }
    suspend fun fetchGuidedTutorials() =
        safeCall(Fd53Endpoints.GUIDED_TUTORIALS) { service.getGuidedTutorials() }
    suspend fun updateTutorialProgress(id: String, completed: Boolean, progressPercent: Int) =
        safeCall(Fd53Endpoints.TUTORIAL_PROGRESS) { service.updateTutorialProgress(id, TutorialProgressRequest(completed, progressPercent)) }
    suspend fun fetchHomePersonalization() =
        safeCall(Fd53Endpoints.HOME_PERSONALIZATION) { service.getHomePersonalization() }
    suspend fun fetchAchievements() =
        safeCall(Fd53Endpoints.ACHIEVEMENTS) { service.getAchievements() }
    suspend fun fetchCreatorSuggestions() =
        safeCall(Fd53Endpoints.COMMUNITY_SUGGESTIONS) { service.getCreatorSuggestions() }
    suspend fun fetchCommunityChallenges() =
        safeCall(Fd53Endpoints.COMMUNITY_CHALLENGES) { service.getCommunityChallenges() }
    suspend fun joinCommunityChallenge(id: String) =
        safeCall(Fd53Endpoints.COMMUNITY_CHALLENGE_JOIN) { service.joinCommunityChallenge(id) }
    suspend fun createShareLink(request: CreateShareLinkRequest) =
        safeCall(Fd53Endpoints.SHARE_LINKS) { service.createShareLink(request) }
    suspend fun fetchPublicPreview(slug: String) =
        safeCall(Fd53Endpoints.SHARE_PREVIEW) { service.getPublicPreview(slug) }
    suspend fun submitFeedback(request: FeedbackSubmitRequest): ApiResult<GenericStatusResponse> {
        if (request.title.isBlank() || request.details.isBlank()) {
            return ApiResult.Error(Fd53Endpoints.FEEDBACK, message = "Title and details are required.")
        }
        return safeCall(Fd53Endpoints.FEEDBACK) { service.submitFeedback(request) }
    }
    suspend fun searchHelpDocumentation(query: String) =
        safeCall(Fd53Endpoints.HELP_SEARCH) { service.searchHelpDocumentation(query.trim()) }
    suspend fun submitAppRating(stars: Int, comment: String) =
        safeCall(Fd53Endpoints.APP_RATING) { service.submitAppRating(AppRatingRequest(stars.coerceIn(1, 5), comment.trim())) }
    suspend fun acceptTerms() =
        safeCall(Fd53Endpoints.LEGAL_TERMS_ACCEPT) { service.acceptTerms() }

    // Auth, Device Sessions & Account Sync
    suspend fun registerUser(email: String, password: String, name: String?, username: String?): ApiResult<AuthSessionResponse> {
        Fd53RequestValidator.validateEmail(email)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_REGISTER, message = it)
        }
        if (password.length < 8) return ApiResult.Error(Fd53Endpoints.AUTH_REGISTER, message = "Password must be at least 8 characters.")
        return safeCall(Fd53Endpoints.AUTH_REGISTER) { service.registerUser(RegisterRequest(email.trim(), password, name?.trim()?.takeIf { it.isNotBlank() }, username?.trim()?.takeIf { it.isNotBlank() })) }
    }

    suspend fun requestPasswordReset(email: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validateEmail(email)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_PASSWORD_RESET, message = it)
        }
        return safeCall(Fd53Endpoints.AUTH_PASSWORD_RESET) { service.requestPasswordReset(PasswordResetRequest(email.trim())) }
    }

    suspend fun fetchGoogleUrl(): ApiResult<GoogleUrlResponse> =
        safeCall(Fd53Endpoints.AUTH_OAUTH_START) { service.getGoogleUrl() }

    suspend fun exchangeGoogleOAuth(code: String): ApiResult<AuthSessionResponse> {
        if (code.isBlank()) return ApiResult.Error(Fd53Endpoints.AUTH_OAUTH_EXCHANGE, message = "Authorization code is required.")
        return safeCall(Fd53Endpoints.AUTH_OAUTH_EXCHANGE) { service.exchangeGoogleOAuth(GoogleExchangeRequest(code.trim())) }
    }

    suspend fun deleteAccount(): ApiResult<GenericStatusResponse> =
        safeCall(Fd53Endpoints.USERS_ME_DELETE) { service.deleteAccount() }

    suspend fun requestEmailVerification(email: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validateEmail(email)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_EMAIL_REQUEST, message = it)
        }
        return safeCall(Fd53Endpoints.AUTH_EMAIL_REQUEST) { service.requestEmailVerification(EmailCodeRequest(email.trim())) }
    }

    suspend fun verifyEmail(email: String, code: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validateEmail(email)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_EMAIL_VERIFY, message = it)
        }
        if (code.trim().length != 6) return ApiResult.Error(Fd53Endpoints.AUTH_EMAIL_VERIFY, message = "Enter a valid 6-digit verification code.")
        return safeCall(Fd53Endpoints.AUTH_EMAIL_VERIFY) { service.verifyEmailCode(EmailVerifyCodeRequest(email.trim(), code.trim())) }
    }

    suspend fun loginEmail(email: String, password: String): ApiResult<AuthSessionResponse> {
        Fd53RequestValidator.validateEmail(email)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_LOGIN_EMAIL, message = it)
        }
        if (password.isBlank()) return ApiResult.Error(Fd53Endpoints.AUTH_LOGIN_EMAIL, message = "Password is required.")
        return safeCall(Fd53Endpoints.AUTH_LOGIN_EMAIL) { service.loginWithEmail(EmailLoginRequest(email.trim(), password)) }
    }
    suspend fun requestPhoneOtp(phone: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validatePhone(phone)?.let {
            return ApiResult.Error(Fd53Endpoints.AUTH_PHONE_OTP, message = it)
        }
        return safeCall(Fd53Endpoints.AUTH_PHONE_OTP) { service.requestPhoneOtp(PhoneOtpRequest(phone.trim())) }
    }
    suspend fun verifyPhoneOtp(phone: String, code: String): ApiResult<AuthSessionResponse> {
        if (code.trim().length < 4) return ApiResult.Error(Fd53Endpoints.AUTH_PHONE_VERIFY, message = "Enter a valid OTP verification code.")
        return safeCall(Fd53Endpoints.AUTH_PHONE_VERIFY) { service.verifyPhoneOtp(PhoneVerifyRequest(phone.trim(), code.trim())) }
    }
    suspend fun refreshSession(refreshToken: String): ApiResult<TokenRefreshResponse> {
        if (refreshToken.isBlank() || Fd53Config.isTokenExpired(refreshToken)) {
            return ApiResult.Error(
                endpoint = Fd53Endpoints.AUTH_REFRESH,
                statusCode = 401,
                message = "No valid refresh token stored."
            )
        }
        return safeCall(Fd53Endpoints.AUTH_REFRESH) {
            service.refreshSession(RefreshTokenRequest(refreshToken))
        }
    }
    suspend fun fetchProfile() = safeCall(Fd53Endpoints.AUTH_ME) { service.getProfile() }
    suspend fun fetchDeviceSessions() = safeCall(Fd53Endpoints.AUTH_SESSIONS) { service.getDeviceSessions() }
    suspend fun revokeDeviceSession(id: String) = safeCall(Fd53Endpoints.AUTH_SESSION_ITEM) { service.revokeDeviceSession(id) }
    suspend fun logout() = safeCall(Fd53Endpoints.AUTH_LOGOUT) { service.logout() }
    suspend fun logoutAllDevices() = safeCall(Fd53Endpoints.AUTH_LOGOUT_ALL) { service.logoutAllDevices() }
    suspend fun syncAccount() = safeCall(Fd53Endpoints.ACCOUNT_SYNC) { service.syncAccount() }
    suspend fun pushAccountPreferences(prefs: AccountPreferencesSyncDto) =
        safeCall(Fd53Endpoints.ACCOUNT_PREFERENCES) { service.updateAccountPreferences(prefs) }

    // Dashboard, Analytics & Credits
    suspend fun fetchDashboardSummary() = safeCall(Fd53Endpoints.DASHBOARD_SUMMARY) { service.getDashboardSummary() }
    suspend fun fetchStudioAnalytics() = safeCall(Fd53Endpoints.ANALYTICS_STUDIO) { service.getStudioAnalytics() }
    suspend fun fetchCreditsUsage() = safeCall(Fd53Endpoints.CREDITS_USAGE) { service.getCreditsUsage() }

    // FD53 AI Core Engine
    suspend fun fetchAiCoreStatus() = safeCall(Fd53Endpoints.AI_CORE_STATUS) { service.getAiCoreStatus() }
    suspend fun detectAiCoreIntent(prompt: String, attachmentIds: List<String>, context: AiCoreContextDto): ApiResult<AiCoreIntentResponse> {
        Fd53RequestValidator.validatePrompt(prompt)?.let {
            return ApiResult.Error(Fd53Endpoints.AI_CORE_INTENT, message = it)
        }
        return safeCall(Fd53Endpoints.AI_CORE_INTENT) {
            service.detectAiCoreIntent(AiCoreIntentRequest(prompt.trim(), attachmentIds, context))
        }
    }
    suspend fun executeAiCore(request: AiCoreExecuteRequest): ApiResult<AiTaskDto> {
        Fd53RequestValidator.validatePrompt(request.prompt)?.let {
            return ApiResult.Error(Fd53Endpoints.AI_CORE_EXECUTE, message = it)
        }
        return safeCall(Fd53Endpoints.AI_CORE_EXECUTE) { service.executeAiCore(request) }
    }

    // Unified AI Task System
    suspend fun fetchTasks() = safeCall(Fd53Endpoints.TASKS) { service.getTasks() }
    suspend fun fetchTaskDetail(id: String) = safeCall(Fd53Endpoints.TASK_DETAIL) { service.getTaskDetail(id) }
    suspend fun createTask(
        taskType: String,
        prompt: String,
        params: Map<String, String> = emptyMap(),
        context: AiCoreContextDto? = null
    ): ApiResult<AiTaskDto> {
        Fd53RequestValidator.validatePrompt(prompt)?.let {
            return ApiResult.Error(Fd53Endpoints.TASK_CREATE, message = it)
        }
        return safeCall(Fd53Endpoints.TASK_CREATE) {
            service.createTask(CreateAiTaskRequest(taskType, prompt.trim(), params, saveToLibrary = true, context = context))
        }
    }
    suspend fun cancelTask(id: String) = safeCall(Fd53Endpoints.TASK_CANCEL) { service.cancelTask(id) }
    suspend fun retryTask(id: String) = safeCall(Fd53Endpoints.TASK_RETRY) { service.retryTask(id) }
    suspend fun pauseTask(id: String) = safeCall(Fd53Endpoints.TASK_PAUSE) { service.pauseTask(id) }
    suspend fun resumeTask(id: String) = safeCall(Fd53Endpoints.TASK_RESUME) { service.resumeTask(id) }
    suspend fun fetchTemplates(category: String? = null) = safeCall(Fd53Endpoints.TEMPLATES) { service.getTemplates(category?.takeIf { it != "All" }) }
    suspend fun fetchSmartCollection(category: String) = safeCall(Fd53Endpoints.SMART_COLLECTIONS) { service.getSmartCollection(category.lowercase()) }

    // AI Models Catalog
    suspend fun fetchModels() = safeCall(Fd53Endpoints.MODELS) { service.getModels() }

    // Global Workspace Search
    suspend fun searchWorkspace(query: String, category: String? = null) =
        safeCall(Fd53Endpoints.WORKSPACE_SEARCH) { service.searchWorkspace(query.trim(), category?.takeIf { it != "All" }?.lowercase()) }

    // Team Collaboration
    suspend fun fetchTeamMembers() = safeCall(Fd53Endpoints.TEAM_MEMBERS) { service.getTeamMembers() }
    suspend fun inviteTeamMember(email: String, role: String): ApiResult<GenericStatusResponse> {
        Fd53RequestValidator.validateEmail(email)?.let { return ApiResult.Error(Fd53Endpoints.TEAM_INVITE, message = it) }
        return safeCall(Fd53Endpoints.TEAM_INVITE) { service.inviteTeamMember(InviteMemberRequest(email.trim(), role)) }
    }
    suspend fun fetchTeamComments() = safeCall(Fd53Endpoints.TEAM_COMMENTS) { service.getTeamComments() }
    suspend fun postTeamComment(message: String, projectId: String? = null) = safeCall(Fd53Endpoints.TEAM_COMMENTS) { service.postTeamComment(PostCommentRequest(message.trim(), projectId)) }
    suspend fun fetchTeamActivity() = safeCall(Fd53Endpoints.TEAM_ACTIVITY) { service.getTeamActivity() }

    // Marketplace
    suspend fun fetchMarketplace(category: String? = null) =
        safeCall(Fd53Endpoints.MARKETPLACE) { service.getMarketplace(category?.takeIf { it != "All" }) }

    // Workflow Builder
    suspend fun executeWorkflow(name: String, steps: List<WorkflowStepDto>) =
        safeCall(Fd53Endpoints.WORKFLOWS_EXECUTE) { service.executeWorkflow(ExecuteWorkflowRequest(name.ifBlank { "Untitled Workflow" }, steps)) }

    // Export Pipeline
    suspend fun requestExport(assetId: String?, format: String, label: String) =
        safeCall(Fd53Endpoints.EXPORT) { service.requestExport(ExportRequest(assetId, format, label)) }

    // FD53 AI Core Platform Capabilities (capability discovery + workflow routes)
    suspend fun fetchPlatformCapabilities(): ApiResult<PlatformCapabilitiesResponse> =
        safeCall(Fd53Endpoints.PLATFORM_CAPABILITIES) { service.getPlatformCapabilities() }

    suspend fun runPlatformCapability(prompt: String, capability: String? = null): ApiResult<PlatformRunResponse> {
        val clean = prompt.trim()
        if (clean.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_RUN, message = "Prompt is required.")
        return safeCall(Fd53Endpoints.PLATFORM_RUN) {
            service.runPlatformCapability(
                PlatformRunRequest(clean, capability?.trim()?.takeIf { it.isNotEmpty() })
            )
        }
    }

    suspend fun startPlatformWorkflow(
        prompt: String,
        capability: String? = null,
        background: Boolean = true,
        name: String? = null
    ): ApiResult<PlatformWorkflowStartResponse> {
        val clean = prompt.trim()
        if (clean.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_WORKFLOWS, message = "Prompt is required.")
        return safeCall(Fd53Endpoints.PLATFORM_WORKFLOWS) {
            service.startPlatformWorkflow(
                PlatformWorkflowRequest(
                    prompt = clean,
                    capability = capability?.trim()?.takeIf { it.isNotEmpty() },
                    name = name?.trim()?.takeIf { it.isNotEmpty() },
                    background = background
                )
            )
        }
    }

    suspend fun fetchPlatformWorkflows(limit: Int = 25): ApiResult<PlatformWorkflowsResponse> =
        safeCall(Fd53Endpoints.PLATFORM_WORKFLOWS) { service.listPlatformWorkflows(limit.coerceIn(1, 100)) }

    suspend fun fetchPlatformWorkflow(workflowId: String): ApiResult<PlatformWorkflowResponse> {
        val cleanId = workflowId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_WORKFLOWS, message = "Workflow ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_WORKFLOW_ITEM.replace("{workflowId}", cleanId)) {
            service.getPlatformWorkflow(cleanId)
        }
    }

    suspend fun processPlatformWorkflow(workflowId: String): ApiResult<PlatformWorkflowResponse> {
        val cleanId = workflowId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_WORKFLOWS, message = "Workflow ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_WORKFLOW_PROCESS.replace("{workflowId}", cleanId)) {
            service.processPlatformWorkflow(cleanId)
        }
    }

    suspend fun cancelPlatformWorkflow(workflowId: String): ApiResult<PlatformWorkflowResponse> {
        val cleanId = workflowId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_WORKFLOWS, message = "Workflow ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_WORKFLOW_CANCEL.replace("{workflowId}", cleanId)) {
            service.cancelPlatformWorkflow(cleanId)
        }
    }

    suspend fun fetchPlatformMediaJobs(
        limit: Int = 25,
        workflowId: String? = null
    ): ApiResult<PlatformMediaJobsResponse> =
        safeCall(Fd53Endpoints.PLATFORM_MEDIA_JOBS) {
            service.listPlatformMediaJobs(
                limit = limit.coerceIn(1, 100),
                workflowId = workflowId?.trim()?.takeIf { it.isNotEmpty() }
            )
        }

    suspend fun fetchPlatformMediaJob(jobId: String): ApiResult<PlatformMediaJobResponse> {
        val cleanId = jobId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_MEDIA_JOBS, message = "Media job ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_MEDIA_JOB_ITEM.replace("{jobId}", cleanId)) {
            service.getPlatformMediaJob(cleanId)
        }
    }

    suspend fun processPlatformMediaJob(jobId: String): ApiResult<PlatformMediaJobActionResponse> {
        val cleanId = jobId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_MEDIA_JOBS, message = "Media job ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_MEDIA_JOB_PROCESS.replace("{jobId}", cleanId)) {
            service.processPlatformMediaJob(cleanId)
        }
    }

    suspend fun retryPlatformMediaJob(jobId: String): ApiResult<PlatformMediaJobActionResponse> {
        val cleanId = jobId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_MEDIA_JOBS, message = "Media job ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_MEDIA_JOB_RETRY.replace("{jobId}", cleanId)) {
            service.retryPlatformMediaJob(cleanId)
        }
    }

    suspend fun cancelPlatformMediaJob(jobId: String): ApiResult<PlatformMediaJobActionResponse> {
        val cleanId = jobId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.PLATFORM_MEDIA_JOBS, message = "Media job ID is required.")
        return safeCall(Fd53Endpoints.PLATFORM_MEDIA_JOB_CANCEL.replace("{jobId}", cleanId)) {
            service.cancelPlatformMediaJob(cleanId)
        }
    }

    suspend fun fetchPlatformMediaProviders(): ApiResult<PlatformMediaProvidersResponse> =
        safeCall(Fd53Endpoints.PLATFORM_MEDIA_PROVIDERS) { service.getPlatformMediaProviders() }

    suspend fun fetchPlatformAssets(
        workflowId: String? = null,
        limit: Int = 50
    ): ApiResult<PlatformAssetsResponse> =
        safeCall(Fd53Endpoints.PLATFORM_ASSETS) {
            service.listPlatformAssets(
                workflowId = workflowId?.trim()?.takeIf { it.isNotEmpty() },
                limit = limit.coerceIn(1, 100)
            )
        }

    // Chat & Conversations (live OpenAPI flow: omit conversation_id on first turn; never call POST /ai/threads)
    suspend fun sendChat(
        prompt: String,
        mode: String,
        conversationId: String?,
        projectId: String?,
        attachmentIds: List<String>,
        context: AiCoreContextDto? = null
    ): ApiResult<ChatResponse> {
        Fd53RequestValidator.validatePrompt(prompt)?.let { return ApiResult.Error(Fd53Endpoints.CHAT_MESSAGES, message = it) }
        val cleanConvId = conversationId?.trim()?.takeIf { it.isNotEmpty() }
        val enrichedContext = context?.copy(
            userSettings = context.userSettings + mapOf("mode" to mode)
        )
        return safeCall(Fd53Endpoints.CHAT_MESSAGES) {
            service.sendChatMessage(
                ChatRequest(
                    message = prompt.trim(),
                    conversationId = cleanConvId,
                    context = enrichedContext
                )
            )
        }
    }

    suspend fun fetchConversations(query: String? = null) =
        safeCall(Fd53Endpoints.CHAT_CONVERSATIONS) { service.getConversations(query) }

    suspend fun fetchThreadMessages(threadId: String, limit: Int = 50): ApiResult<List<ThreadMessageDto>> {
        val cleanId = threadId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.CHAT_THREAD_MESSAGES, message = "Thread ID is required.")
        return safeCall(Fd53Endpoints.CHAT_THREAD_MESSAGES.replace("{threadId}", cleanId)) {
            service.getThreadMessages(cleanId, limit)
        }
    }

    suspend fun appendThreadMessage(
        threadId: String,
        role: String,
        content: String,
        model: String? = null
    ): ApiResult<AppendThreadMessageResponse> {
        val cleanId = threadId.trim()
        if (cleanId.isEmpty()) return ApiResult.Error(Fd53Endpoints.CHAT_THREAD_MESSAGES, message = "Thread ID is required.")
        return safeCall(Fd53Endpoints.CHAT_THREAD_MESSAGES.replace("{threadId}", cleanId)) {
            service.appendThreadMessage(cleanId, AppendThreadMessageRequest(role = role, content = content, model = model))
        }
    }

    suspend fun updateConversation(id: String, request: UpdateConversationRequest) =
        safeCall(Fd53Endpoints.CHAT_THREAD_ITEM.replace("{threadId}", id)) { service.updateConversation(id, request) }

    suspend fun deleteConversation(id: String) =
        safeCall(Fd53Endpoints.CHAT_CONVERSATION_ITEM) { service.deleteConversation(id) }

    // Projects Workspace
    suspend fun fetchProjects() = safeCall(Fd53Endpoints.PROJECTS) { service.getProjects() }
    suspend fun createProject(name: String, description: String) = safeCall(Fd53Endpoints.PROJECTS) { service.createProject(CreateProjectRequest(name.trim(), description.trim())) }
    suspend fun fetchProjectDetail(id: String) = safeCall(Fd53Endpoints.PROJECT_ITEM) { service.getProjectDetail(id) }

    // Prompts
    suspend fun fetchPrompts(category: String? = null, query: String? = null) = safeCall(Fd53Endpoints.PROMPTS) { service.getPrompts(category, query) }
    suspend fun savePrompt(title: String, content: String, category: String) = safeCall(Fd53Endpoints.PROMPTS) { service.savePrompt(SavePromptRequest(title.trim(), content.trim(), category)) }
    suspend fun togglePromptFavorite(id: String) = safeCall(Fd53Endpoints.PROMPT_FAVORITE) { service.togglePromptFavorite(id) }
    suspend fun duplicatePrompt(id: String) = safeCall(Fd53Endpoints.PROMPT_DUPLICATE) { service.duplicatePrompt(id) }

    // Queue
    suspend fun fetchJobsQueue() = safeCall(Fd53Endpoints.JOBS) { service.getJobsQueue() }
    suspend fun cancelJob(id: String) = safeCall(Fd53Endpoints.JOB_CANCEL) { service.cancelJob(id) }
    suspend fun retryJob(id: String) = safeCall(Fd53Endpoints.JOB_RETRY) { service.retryJob(id) }

    // Media
    suspend fun fetchMedia(type: String, sort: String = "newest", query: String? = null, favoriteOnly: Boolean? = null) =
        safeCall(Fd53Endpoints.MEDIA) { service.getMediaGallery(type.lowercase(), sort.lowercase(), query?.takeIf { it.isNotBlank() }, favoriteOnly) }
    suspend fun toggleMediaFavorite(id: String) = safeCall(Fd53Endpoints.MEDIA_FAVORITE) { service.toggleMediaFavorite(id) }
    suspend fun renameMedia(id: String, name: String) = safeCall(Fd53Endpoints.MEDIA_ITEM) { service.renameMedia(id, RenameMediaRequest(name.trim())) }
    suspend fun deleteMedia(id: String) = safeCall(Fd53Endpoints.MEDIA_ITEM) { service.deleteMedia(id) }

    // Studios
    suspend fun runUniversalTool(
        toolId: String,
        prompt: String,
        params: Map<String, String> = emptyMap(),
        attachmentIds: List<String> = emptyList(),
        context: AiCoreContextDto? = null
    ): ApiResult<StudioJobResponse> {
        Fd53RequestValidator.validatePrompt(prompt)?.let { return ApiResult.Error(Fd53Endpoints.STUDIO_GENERATE, message = it) }
        return safeCall(Fd53Endpoints.STUDIO_GENERATE) {
            service.runUniversalTool(UniversalGenerateRequest(toolId, prompt.trim(), params, attachmentIds, saveToLibrary = true, context = context))
        }
    }
    suspend fun generateImage(request: ImageGenerateRequest) = safeCall(Fd53Endpoints.IMAGES_GENERATE) { service.generateImage(request) }
    suspend fun editImage(request: ImageEditRequest) = safeCall(Fd53Endpoints.IMAGES_EDIT) { service.editImage(request) }
    suspend fun generateVideo(request: VideoGenerateRequest) = safeCall(Fd53Endpoints.VIDEOS_GENERATE) { service.generateVideo(request) }
    suspend fun editVideo(request: VideoEditRequest) = safeCall(Fd53Endpoints.VIDEOS_EDIT) { service.editVideo(request) }
    suspend fun runMovieStudio(request: MovieStudioRequest) = safeCall(Fd53Endpoints.MOVIE_STUDIO_GENERATE) { service.runMovieStudio(request) }
    suspend fun runBusinessStudio(request: BusinessStudioRequest) = safeCall(Fd53Endpoints.BUSINESS_STUDIO_GENERATE) { service.runBusinessStudio(request) }

    // Uploads & AI Core File Processing
    suspend fun uploadUri(resolver: ContentResolver, uri: Uri): ApiResult<FileUploadResponse> = withContext(Dispatchers.IO) {
        try {
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var fileName = "fd53_upload"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) fileName = cursor.getString(idx) ?: fileName
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext ApiResult.Error(Fd53Endpoints.UPLOADS, message = "Could not read selected file bytes.")
            Fd53RequestValidator.validateUpload(fileName, bytes.size.toLong())?.let { validationError ->
                return@withContext ApiResult.Error(Fd53Endpoints.UPLOADS, message = validationError)
            }
            val part = MultipartBody.Part.createFormData("file", fileName, bytes.toRequestBody(mimeType.toMediaTypeOrNull()))
            safeCall(Fd53Endpoints.UPLOADS) { service.uploadFile(part) }
        } catch (e: Exception) {
            ApiResult.Error(Fd53Endpoints.UPLOADS, message = e.localizedMessage ?: "Failed to prepare file upload.")
        }
    }

    suspend fun processUploadedFile(fileId: String, instruction: String? = null, context: AiCoreContextDto): ApiResult<FileProcessResponse> =
        safeCall(Fd53Endpoints.UPLOAD_PROCESS) { service.processUploadedFile(fileId, FileProcessRequest(fileId, instruction, context)) }

    // Library, Notifications, Subscription & Usage
    suspend fun fetchLibrary(category: String) = safeCall(Fd53Endpoints.LIBRARY) { service.getLibrary(category) }
    suspend fun fetchNotifications() = safeCall(Fd53Endpoints.NOTIFICATIONS) { service.getNotifications() }
    suspend fun markNotificationRead(id: String) = safeCall(Fd53Endpoints.NOTIFICATION_READ) { service.markNotificationRead(id) }
    suspend fun fetchSubscriptionPlans() = safeCall(Fd53Endpoints.SUBSCRIPTION_PLANS) { service.getSubscriptionPlans() }
    suspend fun createCheckout(planId: String, billingCycle: String) = safeCall(Fd53Endpoints.SUBSCRIPTION_CHECKOUT) { service.createCheckoutSession(CheckoutSessionRequest(planId, billingCycle)) }
    suspend fun fetchAccountUsage() = safeCall(Fd53Endpoints.ACCOUNT_USAGE) { service.getAccountUsage() }
}

fun ApiResult.Error.toAppError(): Fd53AppError {
    val kind = when {
        isNetworkError -> Fd53ErrorKind.NETWORK_DISCONNECTED
        statusCode == 402 -> Fd53ErrorKind.SUBSCRIPTION_REQUIRED
        statusCode == 401 || statusCode == 403 -> Fd53ErrorKind.PERMISSION_DENIED
        statusCode in setOf(400, 422) -> Fd53ErrorKind.VALIDATION_ERROR
        statusCode in setOf(502, 503, 504) || (statusCode == null && endpoint == Fd53Endpoints.HEALTH) -> Fd53ErrorKind.BACKEND_UNAVAILABLE
        endpoint == Fd53Endpoints.UPLOADS -> Fd53ErrorKind.UPLOAD_FAILED
        endpoint.contains("generate") || endpoint.contains("edit") || endpoint == Fd53Endpoints.TASKS || endpoint == Fd53Endpoints.TASK_CREATE -> Fd53ErrorKind.GENERATION_FAILED
        statusCode != null && statusCode in 400..499 -> Fd53ErrorKind.VALIDATION_ERROR
        else -> Fd53ErrorKind.BACKEND_UNAVAILABLE
    }
    val title = if (kind == Fd53ErrorKind.VALIDATION_ERROR && !errorCode.isNullOrBlank()) {
        "Invalid Request ($errorCode)"
    } else {
        kind.defaultTitle
    }
    val methodPrefix = if (method.isNotBlank()) "$method " else ""
    val codePart = if (!errorCode.isNullOrBlank()) " | Code: $errorCode" else ""
    return Fd53AppError(
        kind = kind,
        title = title,
        message = message,
        endpoint = endpoint,
        statusCode = statusCode,
        details = "Request: $methodPrefix${Fd53Config.BASE_URL}$endpoint | Status: ${statusCode ?: "Network"}$codePart | Client: ${Fd53Config.APP_VERSION_NAME}",
        method = method,
        errorCode = errorCode
    )
}
