package com.example.config

/**
 * Centralized FD53 Backend API path constants mapped directly to the
 * FD53 Backend OpenAPI contract (openapi.json).
 * Combined exclusively with [Fd53Config.BASE_URL].
 */
object Fd53Endpoints {
    // Health, Capabilities & Release Telemetry
    const val HEALTH = "health"
    const val CAPABILITIES = "ai/status"
    const val APP_VERSION = "health"
    const val CRASH_REPORTS = "reports/create"
    const val REALTIME_EVENTS = "realtime/channels"
    const val LEGAL_TERMS = "i18n/languages"
    const val LEGAL_PRIVACY = "openapi.json"

    // Creator Profile, Community, Monetization & Review
    const val CREATOR_PROFILE = "users/me"
    const val CREATOR_PUBLISH = "posts/create"
    const val CREATOR_MONETIZATION = "marketplace/earnings"
    const val CREATOR_ANALYTICS = "usage"
    const val COMMUNITY_FEED = "feed/home"
    const val COMMUNITY_LIKE = "posts/{id}/like"
    const val COMMUNITY_SAVE = "posts/{id}/share"
    const val COMMUNITY_FOLLOW = "users/{id}/follow"
    const val REVIEWS = "ai/approvals"
    const val REVIEW_DECISION = "ai/approvals/{id}/decision"
    const val PROJECT_APPROVALS = "ai/approvals"
    const val PROJECT_APPROVAL_TRANSITION = "ai/approvals/{id}/decision"
    const val PROJECT_TASKS = "ai/loopuni/projects/{id}"
    const val PROJECT_SHARE = "posts/{id}/share"

    // Enterprise Organizations, Dashboard, Assets, Security & Developer Portal
    const val ORGANIZATIONS = "client-apps"
    const val ORGANIZATION_JOIN = "ai/skills/load"
    const val ENTERPRISE_DASHBOARD = "ai/loopuni/dashboard"
    const val ASSET_LIBRARY = "storage/files"
    const val SECURITY_LOGIN_HISTORY = "auth/devices"
    const val SECURITY_ALERTS = "reports"
    const val SECURITY_SETTINGS = "notifications/preferences"
    const val DEVELOPER_API_KEYS = "ai/providers"
    const val DEVELOPER_WEBHOOKS = "ai/tools"
    const val DEVELOPER_USAGE = "usage"

    // AI Experience Layer, Memory, Knowledge, Timeline, Quality Controls, Prompt Versions & Command Center
    const val AI_MEMORIES = "ai/memory/context"
    const val AI_MEMORY_ITEM = "storage/objects/{id}"
    const val AI_MEMORY_SETTINGS = "ai/loopuni/preferences"
    const val AI_QUALITY_CONTROLS = "ai/loopuni/preferences"
    const val AI_TIMELINE = "ai/executions"
    const val KNOWLEDGE_FILES = "ai/knowledge/items"
    const val KNOWLEDGE_FILE_ITEM = "storage/files/{id}"
    const val PROMPT_VERSIONS = "db/prompt_versions"
    const val COMMAND_CENTER = "ai/core/agent/run"
    const val WORKFLOW_HISTORY = "ai/runs"

    // Production Reliability, Trust Center, Account Lifecycle, Usage Intelligence, Activity, Help & Releases
    const val RELIABILITY_STATUS = "metrics"
    const val ISSUES_REPORT = "reports/create"
    const val TRUST_OVERVIEW = "usage"
    const val TRUST_PRIVACY_CONTROLS = "notifications/preferences"
    const val TRUST_DELETE_DATA = "storage/objects/trust_data"
    const val ACCOUNT_EXPORT = "ai/brain/export"
    const val ACCOUNT_RECOVERY = "users/me/language"
    const val DEVELOPER_DOCS = "openapi.json"
    const val DEVELOPER_REQUEST_HISTORY = "ai/tools/executions"
    const val DEVELOPER_API_KEY_REQUEST = "ai/providers/key"
    const val DEVELOPER_WEBHOOK_TEST = "ai/tools/{id}/health"
    const val USAGE_INTELLIGENCE = "usage"
    const val GLOBAL_ACTIVITY = "ai/executions"
    const val HELP_CENTER = "ai/loopuni/knowledge"
    const val SUPPORT_TICKETS = "reports/create"
    const val RELEASES = "ready"

    // FD53 Marketplace Ecosystem
    const val MARKETPLACE_TOOLS = "ai/tools"
    const val MARKETPLACE_WORKFLOWS = "ai/loopuni/templates"
    const val MARKETPLACE_RECOMMENDATIONS = "ai/apps"
    const val MARKETPLACE_INDUSTRY = "marketplace/products"
    const val MARKETPLACE_INTEGRATIONS = "ai/skills"
    const val MARKETPLACE_INTEGRATION_TOGGLE = "ai/tools/{id}/execute"
    const val MARKETPLACE_PUBLISH = "marketplace/products"
    const val MARKETPLACE_SUBMISSIONS = "marketplace/orders"
    const val MARKETPLACE_FAVORITE = "posts/{id}/like"
    const val MARKETPLACE_REVIEWS = "posts/{id}/comments"
    const val MARKETPLACE_REVIEW_REPLY = "ai/tools/{reviewId}/execute"
    const val MARKETPLACE_REPORT = "posts/{id}/share"
    const val MARKETPLACE_ANALYTICS = "marketplace/earnings"

    // Onboarding, Guided Tutorials, Home Personalization, Achievements, Growth, Sharing, Feedback & App Store Readiness
    const val ONBOARDING_PREFERENCES = "ai/loopuni/preferences"
    const val GUIDED_TUTORIALS = "ai/loopuni/knowledge"
    const val TUTORIAL_PROGRESS = "ai/tools/{id}/execute"
    const val HOME_PERSONALIZATION = "ai/loopuni/dashboard"
    const val ACHIEVEMENTS = "ai/loopuni/brain"
    const val COMMUNITY_SUGGESTIONS = "hashtags/trending"
    const val COMMUNITY_CHALLENGES = "feed/home"
    const val COMMUNITY_CHALLENGE_JOIN = "users/{id}/follow"
    const val SHARE_LINKS = "realtime/publish"
    const val SHARE_PREVIEW = "users/profile/{slug}"
    const val FEEDBACK = "ai/knowledge/feedback"
    const val HELP_SEARCH = "search/posts"
    const val APP_RATING = "ai/knowledge/feedback"
    const val LEGAL_TERMS_ACCEPT = "auth/token/verify"

    // Auth, Sessions & Account Sync
    const val AUTH_REGISTER = "auth/register"
    const val AUTH_LOGIN_EMAIL = "auth/login"
    const val AUTH_PHONE_OTP = "auth/otp/request"
    const val AUTH_PHONE_VERIFY = "auth/otp/verify"
    const val AUTH_EMAIL_REQUEST = "auth/email/request"
    const val AUTH_EMAIL_VERIFY = "auth/email/verify"
    const val AUTH_OAUTH_START = "auth/google/url"
    const val AUTH_OAUTH_EXCHANGE = "auth/google/exchange"
    const val AUTH_PASSWORD_RESET = "auth/password/reset"
    const val AUTH_REFRESH = "auth/refresh"
    const val AUTH_ME = "auth/me"
    const val USERS_ME_DELETE = "users/me"
    const val AUTH_SESSIONS = "auth/devices"
    const val AUTH_SESSION_ITEM = "auth/devices/{id}"
    const val AUTH_LOGOUT = "auth/logout"
    const val AUTH_LOGOUT_ALL = "auth/logout"
    const val ACCOUNT_USAGE = "usage"
    const val ACCOUNT_SYNC = "users/me"
    const val ACCOUNT_PREFERENCES = "ai/loopuni/preferences"

    // Dashboard & Analytics
    const val DASHBOARD_SUMMARY = "ai/loopuni/dashboard"
    const val ANALYTICS_STUDIO = "usage"
    const val CREDITS_USAGE = "usage"

    // FD53 AI Core Engine
    const val AI_CORE_STATUS = "ai/core/status"
    const val AI_CORE_INTENT = "ai/core/reason/intent"
    const val AI_CORE_EXECUTE = "ai/agent/execute"
    const val UPLOAD_PROCESS = "ai/analyze"

    // Unified AI Task System
    const val TASKS = "ai/agents/tasks"
    const val TASK_CREATE = "ai/agent/run"
    const val TASK_DETAIL = "ai/agents/tasks/{id}"
    const val TASK_CANCEL = "ai/agent/cancel"
    const val TASK_RETRY = "ai/agent/execute"
    const val TASK_PAUSE = "ai/agent/cancel"
    const val TASK_RESUME = "ai/agent/run"

    // Templates & Smart Collections
    const val TEMPLATES = "ai/loopuni/templates"
    const val SMART_COLLECTIONS = "db/{category}"

    // AI Models Catalog
    const val MODELS = "ai/models"

    // Global Workspace Search
    const val WORKSPACE_SEARCH = "search/posts"

    // Team Collaboration
    const val TEAM_MEMBERS = "auth/roles"
    const val TEAM_INVITE = "auth/email/request"
    const val TEAM_COMMENTS = "db/team_comments"
    const val TEAM_ACTIVITY = "ai/executions"

    // AI Marketplace
    const val MARKETPLACE = "marketplace/products"

    // Workflow Builder
    const val WORKFLOWS_EXECUTE = "ai/workflow/run"

    // Export Pipeline
    const val EXPORT = "ai/brain/export"

    // FD53 AI Core Platform Capabilities (capability discovery + workflows)
    const val PLATFORM_CAPABILITIES = "ai/platform/capabilities"
    const val PLATFORM_RUN = "ai/platform/run"
    const val PLATFORM_WORKFLOWS = "ai/platform/workflows"
    const val PLATFORM_WORKFLOW_ITEM = "ai/platform/workflows/{workflowId}"
    const val PLATFORM_WORKFLOW_PROCESS = "ai/platform/workflows/{workflowId}/process"
    const val PLATFORM_WORKFLOW_CANCEL = "ai/platform/workflows/{workflowId}/cancel"
    const val PLATFORM_MEDIA_JOBS = "ai/platform/media-jobs"
    const val PLATFORM_MEDIA_JOB_ITEM = "ai/platform/media-jobs/{jobId}"
    const val PLATFORM_MEDIA_JOB_PROCESS = "ai/platform/media-jobs/{jobId}/process"
    const val PLATFORM_MEDIA_JOB_RETRY = "ai/platform/media-jobs/{jobId}/retry"
    const val PLATFORM_MEDIA_JOB_CANCEL = "ai/platform/media-jobs/{jobId}/cancel"
    const val PLATFORM_MEDIA_PROVIDERS = "ai/platform/media/providers"
    const val PLATFORM_ASSETS = "ai/platform/assets"

    // Chat & Conversations (live OpenAPI contract; do NOT call POST /ai/threads)
    const val CHAT_MESSAGES = "ai/core/chat"
    const val CHAT_CONVERSATIONS = "ai/threads"
    const val CHAT_THREAD_ITEM = "ai/threads/{threadId}"
    const val CHAT_THREAD_MESSAGES = "ai/threads/{threadId}/messages"
    const val CHAT_CONVERSATION_ITEM = "ai/loopuni/history/{id}"

    // Projects Workspace
    const val PROJECTS = "ai/loopuni/projects"
    const val PROJECT_ITEM = "ai/loopuni/projects/{id}"

    // Prompt Library
    const val PROMPTS = "db/prompts"
    const val PROMPT_FAVORITE = "posts/{id}/like"
    const val PROMPT_DUPLICATE = "ai/loopuni/history/{id}/duplicate"

    // Generation Queue (legacy alias synced with tasks)
    const val JOBS = "media/queue"
    const val JOB_CANCEL = "ai/agent/cancel"
    const val JOB_RETRY = "ai/agent/execute"

    // Media Gallery
    const val MEDIA = "media/queue"
    const val MEDIA_ITEM = "posts/{id}"
    const val MEDIA_FAVORITE = "posts/{id}/like"

    // Studios & Generation
    const val STUDIO_GENERATE = "ai/loopuni/studio"
    const val STORY_GENERATE = "ai/story/generate"
    const val SCREENPLAY_GENERATE = "ai/screenplay/generate"
    const val CHARACTERS_PLAN = "ai/characters/plan"
    const val SCENES_PLAN = "ai/scenes/plan"
    const val CODE_ANALYZE = "ai/core/code/analyze"
    const val BRAIN_SUMMARIZE = "ai/brain/summarize"
    const val IMAGES_GENERATE = "ai/generate"
    const val IMAGES_EDIT = "ai/creative/run"
    const val VIDEOS_GENERATE = "ai/creative/run"
    const val VIDEOS_EDIT = "ai/creative/run"
    const val MOVIE_STUDIO_GENERATE = "ai/creative/run"
    const val BUSINESS_STUDIO_GENERATE = "ai/generate"

    // Uploads, Library, Notifications & Billing
    const val UPLOADS = "storage/upload"
    const val LIBRARY = "storage/files"
    const val LIBRARY_ITEM = "storage/files/{id}"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATION_READ = "notifications/{id}/read"
    const val SUBSCRIPTION_PLANS = "marketplace/products"
    const val SUBSCRIPTION_CHECKOUT = "marketplace/orders/checkout"
}
