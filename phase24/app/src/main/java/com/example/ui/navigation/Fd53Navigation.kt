package com.example.ui.navigation

import android.content.ClipDescription
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.components.FloatingLiveJobCard
import com.example.ui.screens.*
import com.example.ui.state.Fd53MainViewModel
import com.example.ui.theme.LocalFd53Colors
import com.example.ui.theme.LocalReducedMotion

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopLevelDestination("chat", "Chat", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopLevelDestination("studios", "Studios", Icons.Rounded.GridView, Icons.Outlined.GridView),
    TopLevelDestination("library", "Library", Icons.Rounded.Folder, Icons.Outlined.Folder),
    TopLevelDestination("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

private val supportedDropMimePrefixes = listOf(
    "image/",
    "video/",
    "audio/",
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml",
    "application/zip",
    "application/x-zip-compressed"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Fd53AppShell(
    viewModel: Fd53MainViewModel,
    navController: NavHostController = rememberNavController()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showPrimaryChrome = topLevelDestinations.any { it.route == currentRoute }
    val ext = LocalFd53Colors.current
    val reducedMotion = LocalReducedMotion.current
    var isDraggingFile by remember { mutableStateOf(false) }
    var showCommandCenter by remember { mutableStateOf(false) }
    var promptedSignIn by remember { mutableStateOf(false) }

    LaunchedEffect(state.isAuthChecked, state.requiresSignIn, state.sessionUser) {
        if (state.isAuthChecked && state.requiresSignIn && !state.isUserSignedIn) {
            promptedSignIn = true
            if (currentRoute != "auth") {
                navController.navigate("auth") {
                    launchSingleTop = true
                }
            }
        } else if (promptedSignIn && state.sessionUser != null && currentRoute == "auth") {
            promptedSignIn = false
            navController.navigate("home") {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val activeLiveTask = remember(state.aiTasks) {
        state.aiTasks.firstOrNull { task ->
            task.status.lowercase() in setOf("processing", "waiting", "paused", "failed")
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateSmart(route: String) {
        if (topLevelDestinations.any { it.route == route }) navigateTopLevel(route)
        else navController.navigate(route) { launchSingleTop = true }
    }

    fun handleUniversalSubmit(prompt: String, targetRoute: String) {
        if (targetRoute.isBlank()) {
            viewModel.submitUniversalComposer(prompt)
            return
        }
        when (targetRoute) {
            "image_studio" -> {
                viewModel.generateImage(prompt = prompt, style = "Realistic", action = "Generate", aspectRatio = "1:1")
                navigateSmart("image_studio")
            }
            "video_studio" -> {
                viewModel.generateVideo(
                    prompt = prompt,
                    mode = "text_to_video",
                    resolution = "1080p",
                    orientation = "landscape",
                    aspectRatio = "16:9",
                    voice = null,
                    music = null,
                    subtitlesEnabled = true,
                    scenes = emptyList()
                )
                navigateSmart("video_studio")
            }
            "image_editor" -> {
                navigateSmart("image_editor")
            }
            "movie_studio" -> {
                viewModel.runMovieStudio("Idea", "Untitled Movie", "Sci-Fi", prompt)
                navigateSmart("movie_studio")
            }
            "business_studio" -> {
                viewModel.runBusinessStudio("Business Plan", "New Venture", "Technology", prompt)
                navigateSmart("business_studio")
            }
            else -> {
                viewModel.sendChatPrompt(prompt)
                if (targetRoute.startsWith("tool/")) navigateSmart(targetRoute)
                else navigateTopLevel("chat")
            }
        }
    }

    val dropTarget = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isDraggingFile = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isDraggingFile = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDraggingFile = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDraggingFile = false
                val clipData = event.toAndroidDragEvent().clipData ?: return false
                var handled = false
                for (i in 0 until clipData.itemCount) {
                    val uri: Uri? = clipData.getItemAt(i).uri
                    if (uri != null) {
                        viewModel.attachAndUploadFile(uri)
                        handled = true
                    }
                }
                return handled
            }
        }
    }

    val transitionDuration = if (reducedMotion) 0 else 180
    val popDuration = if (reducedMotion) 0 else 150

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.isCtrlPressed) {
                    when (keyEvent.key) {
                        Key.N -> {
                            if (keyEvent.isShiftPressed) navigateSmart("projects")
                            else {
                                viewModel.clearChat()
                                navigateTopLevel("chat")
                            }
                            true
                        }
                        Key.K -> {
                            showCommandCenter = true
                            true
                        }
                        Key.U -> {
                            navigateSmart("gallery")
                            true
                        }
                        Key.E -> {
                            navigateSmart("export")
                            true
                        }
                        Key.Z -> {
                            if (navController.previousBackStackEntry != null) {
                                navController.popBackStack()
                            }
                            true
                        }
                        Key.Y -> {
                            navigateSmart("queue")
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    val mimes = event.mimeTypes()
                    mimes.any { mime ->
                        mime == ClipDescription.MIMETYPE_TEXT_URILIST ||
                            supportedDropMimePrefixes.any { prefix -> mime.startsWith(prefix, ignoreCase = true) }
                    } || mimes.isEmpty()
                },
                target = dropTarget
            )
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showPrimaryChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ext.accentCyan,
                                    selectedTextColor = ext.accentCyan,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showPrimaryChrome && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ext.accentCyan,
                                        selectedTextColor = ext.accentCyan,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (!state.isOnline) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiOff,
                                        contentDescription = "Offline mode",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Offline mode — browse synced projects. AI generation resumes automatically when back online.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            enterTransition = {
                                if (reducedMotion) fadeIn(tween(0))
                                else fadeIn(tween(transitionDuration)) + slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Start,
                                    tween(transitionDuration)
                                ) { it / 18 }
                            },
                            exitTransition = { fadeOut(tween(if (reducedMotion) 0 else 140)) },
                            popEnterTransition = { fadeIn(tween(popDuration)) },
                            popExitTransition = {
                                if (reducedMotion) fadeOut(tween(0))
                                else fadeOut(tween(popDuration)) + slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.End,
                                    tween(popDuration)
                                ) { it / 18 }
                            }
                        ) {
                            composable("home") {
                                HomeScreen(
                                    state = state,
                                    onNavigate = ::navigateSmart,
                                    onUniversalSubmit = ::handleUniversalSubmit,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onOpenViewer = { media ->
                                        viewModel.openMediaViewer(media)
                                        navController.navigate("viewer")
                                    },
                                    onOpenProject = { id ->
                                        viewModel.openProjectDetail(id)
                                        navController.navigate("project_detail")
                                    },
                                    onUsePrompt = { prompt ->
                                        viewModel.sendChatPrompt(prompt)
                                        navigateTopLevel("chat")
                                    },
                                    onRemoveAttachment = viewModel::removeAttachment
                                )
                            }
                            composable("chat") {
                                ChatScreen(
                                    state = state,
                                    onSendPrompt = viewModel::sendChatPrompt,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onClearChat = viewModel::clearChat,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onSearchConversations = viewModel::syncConversations,
                                    onOpenConversation = viewModel::openConversation,
                                    onUpdateConversation = viewModel::updateConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onExportTranscript = viewModel::buildChatExportText,
                                    onOpenAiStudio = { navigateSmart("ai_studio") },
                                    modifier = Modifier.imePadding()
                                )
                            }
                            composable("collections") {
                                SmartCollectionsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncCollection = viewModel::syncSmartCollection,
                                    onOpenViewer = { media ->
                                        viewModel.openMediaViewer(media)
                                        navController.navigate("viewer")
                                    },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("templates") {
                                TemplateCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncTemplates,
                                    onUseTemplate = { prompt ->
                                        viewModel.sendChatPrompt(prompt)
                                        navigateTopLevel("chat")
                                    },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("viewer") {
                                MediaViewerScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onDownload = { name, url ->
                                        viewModel.queueDownload(name, url)
                                        navController.navigate("downloads")
                                    },
                                    onDelete = viewModel::deleteMedia
                                )
                            }
                            composable("dashboard") {
                                DashboardScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = {
                                        viewModel.syncDashboard()
                                        viewModel.syncEnterpriseDashboard()
                                    },
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("models") {
                                ModelsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncModels,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("credits") {
                                CreditsUsageScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncUsageIntelligence,
                                    onOpenSubscription = { navController.navigate("subscription") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("search") {
                                GlobalSearchScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSearch = viewModel::runGlobalSearch,
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("team") {
                                TeamCollaborationScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncTeam,
                                    onInvite = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace") {
                                MarketplaceScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplace,
                                    onSaveTemplate = { title, category, description ->
                                        viewModel.savePrompt(title = title, content = description, category = category)
                                    },
                                    onToggleFavorite = viewModel::toggleMarketplaceFavorite,
                                    onLoadReviews = viewModel::loadMarketplaceReviews,
                                    onSubmitReview = viewModel::submitMarketplaceReview,
                                    onReplyReview = viewModel::replyMarketplaceReview,
                                    onReportItem = viewModel::reportMarketplaceItem,
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_tools") {
                                ToolDiscoveryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplaceTools,
                                    onToggleFavorite = viewModel::toggleMarketplaceFavorite,
                                    onLoadReviews = viewModel::loadMarketplaceReviews,
                                    onSubmitReview = viewModel::submitMarketplaceReview,
                                    onReplyReview = viewModel::replyMarketplaceReview,
                                    onReportItem = viewModel::reportMarketplaceItem,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_workflows") {
                                WorkflowMarketplaceScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplaceWorkflows,
                                    onSaveWorkflow = { title, category, description ->
                                        viewModel.savePrompt(title = title, content = description, category = category)
                                    },
                                    onCustomizeWorkflow = { navigateSmart("workflows") },
                                    onToggleFavorite = viewModel::toggleMarketplaceFavorite,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_industry") {
                                IndustrySolutionsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncIndustrySolutions,
                                    onOpenStudio = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_integrations") {
                                IntegrationCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplaceIntegrations,
                                    onToggleIntegration = viewModel::toggleMarketplaceIntegration,
                                    onOpenApiPortal = { navigateSmart("api_portal") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_publish") {
                                MarketplacePublishScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplaceSubmissions,
                                    onSubmit = viewModel::submitMarketplaceItem,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("marketplace_analytics") {
                                MarketplaceAnalyticsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMarketplaceAnalytics,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("workflows") {
                                WorkflowBuilderScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onExecuteWorkflow = viewModel::executeWorkflow,
                                    onSyncHistory = viewModel::syncWorkflowHistory,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("export") {
                                ExportScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onExport = viewModel::requestExport,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("projects") {
                                ProjectsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncProjects = viewModel::syncProjects,
                                    onCreateProject = viewModel::createProject,
                                    onOpenProject = { id ->
                                        viewModel.openProjectDetail(id)
                                        navController.navigate("project_detail")
                                    },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("project_detail") {
                                ProjectDetailScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenChat = { navigateTopLevel("chat") },
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onTransitionApproval = viewModel::transitionProjectApproval,
                                    onLoadTasks = viewModel::syncProjectTasks,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("prompts") {
                                PromptLibraryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncPrompts = viewModel::syncPrompts,
                                    onSavePrompt = viewModel::savePrompt,
                                    onToggleFavorite = viewModel::togglePromptFavorite,
                                    onDuplicate = viewModel::duplicatePrompt,
                                    onUseInChat = { promptText ->
                                        viewModel.sendChatPrompt(promptText)
                                        navigateTopLevel("chat")
                                    },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("queue") {
                                GenerationQueueScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = viewModel::syncTasks,
                                    onCancel = viewModel::cancelTask,
                                    onRetry = viewModel::retryTask,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("gallery") {
                                MediaGalleryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = { type, sort, q, fav -> viewModel.syncMediaGallery(type, sort, q, if (fav) true else null) },
                                    onToggleFavorite = viewModel::toggleMediaFavorite,
                                    onDownload = { name, url ->
                                        viewModel.queueDownload(name, url)
                                        navController.navigate("downloads")
                                    },
                                    onRename = viewModel::renameMedia,
                                    onDelete = viewModel::deleteMedia,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onOpenViewer = { media ->
                                        viewModel.openMediaViewer(media)
                                        navController.navigate("viewer")
                                    }
                                )
                            }
                            composable("downloads") {
                                DownloadsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onUpdateStatus = viewModel::updateDownloadStatus,
                                    onDelete = viewModel::deleteDownload,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("studios") {
                                StudiosHubScreen(onNavigate = ::navigateSmart)
                            }
                            composable("ai_studio") {
                                AiStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onLoadCapabilities = { viewModel.discoverPlatformCapabilities(false) },
                                    onRefreshCapabilities = { viewModel.discoverPlatformCapabilities(true) },
                                    onSelectCapability = viewModel::selectPlatformCapability,
                                    onRunCapability = viewModel::runPlatformCapability,
                                    onRefreshWorkflow = viewModel::refreshPlatformWorkflow,
                                    onProcessWorkflow = viewModel::processPlatformWorkflow,
                                    onCancelWorkflow = viewModel::cancelPlatformWorkflow,
                                    onRefreshMediaJobs = viewModel::refreshPlatformMediaJobs,
                                    onRefreshAssets = viewModel::refreshPlatformAssets,
                                    onProcessJob = viewModel::processPlatformMediaJob,
                                    onRetryJob = viewModel::retryPlatformMediaJob,
                                    onCancelJob = viewModel::cancelPlatformMediaJob,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("library") {
                                LibraryScreen(
                                    state = state,
                                    onSyncCategory = viewModel::syncLibrary,
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    prefs = prefs,
                                    state = state,
                                    onSetTheme = viewModel::setThemeMode,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetPush = viewModel::setPushEnabled,
                                    onSetGenAlerts = viewModel::setGenerationAlerts,
                                    onSetPrivacyAnalytics = viewModel::setPrivacyAnalytics,
                                    onSetHighContrast = viewModel::setHighContrast,
                                    onSetReducedMotion = viewModel::setReducedMotion,
                                    onSetTextScale = viewModel::setTextScaleFactor,
                                    onSyncUsage = viewModel::syncAccountUsage,
                                    onSyncAccountAll = viewModel::syncAccountAll,
                                    onPushPreferences = viewModel::pushPreferencesToBackend,
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("generate_flow") {
                                UniversalGenerationFlowScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onSubmitFlow = viewModel::runUniversalGenerationFlow,
                                    onReset = viewModel::resetGenerationFlow,
                                    onOpenQueue = { navController.navigate("queue") },
                                    onOpenLibrary = { navigateTopLevel("library") }
                                )
                            }
                            composable("dev_mode") {
                                DeveloperModeScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onRunConnectionTest = {
                                        viewModel.checkBackendHealth(silent = false)
                                        viewModel.checkAiCoreStatus()
                                        viewModel.discoverCapabilities()
                                        viewModel.checkAppVersion()
                                        viewModel.syncTasks()
                                    },
                                    onRefreshCapabilities = viewModel::discoverCapabilities,
                                    onTestCrashReport = {
                                        viewModel.reportCrashIfEnabled("Manual diagnostic ping", "DeveloperModeScreen test", "dev_mode")
                                    },
                                    onRunVerificationSuite = viewModel::runEndToEndVerificationSuite,
                                    onRunVerificationCheck = viewModel::runSingleVerificationCheck,
                                    onAttachFile = viewModel::attachAndUploadFile,
                                    onClearErrors = viewModel::clearTelemetryErrors
                                )
                            }
                            composable("devices") {
                                DeviceSessionsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onLoadSessions = viewModel::loadDeviceSessions,
                                    onRevokeSession = viewModel::revokeDeviceSession,
                                    onLogoutAllDevices = viewModel::logoutAllDevices,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable(
                                route = "legal/{docType}",
                                arguments = listOf(navArgument("docType") { type = NavType.StringType })
                            ) { entry ->
                                val docType = entry.arguments?.getString("docType") ?: "terms"
                                LegalDocumentScreen(
                                    docType = docType,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onLoad = viewModel::loadLegalDocument
                                )
                            }
                            composable("creator_studio") {
                                CreatorStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onNavigate = ::navigateSmart,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onAskAssistant = viewModel::askWorkspaceAssistant,
                                    onInviteCollaborator = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment
                                )
                            }
                            composable("creator_profile") {
                                CreatorProfileScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncProfile = viewModel::syncCreatorProfile,
                                    onUseTemplate = { prompt ->
                                        viewModel.sendChatPrompt(prompt)
                                        navigateTopLevel("chat")
                                    },
                                    onNavigate = ::navigateSmart,
                                    onAttachCover = viewModel::attachAndUploadFile,
                                    onPublish = viewModel::publishCreation
                                )
                            }
                            composable("community") {
                                CommunityScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncFeed = viewModel::syncCommunityFeed,
                                    onToggleLike = viewModel::toggleLikeCreation,
                                    onToggleSave = viewModel::toggleSaveCreation,
                                    onToggleFollow = viewModel::toggleFollowCreator,
                                    onAttachCover = viewModel::attachAndUploadFile,
                                    onPublish = viewModel::publishCreation,
                                    onOpenProfile = { navController.navigate("creator_profile") },
                                    onSyncGrowth = viewModel::syncCommunityGrowth,
                                    onJoinChallenge = viewModel::joinCommunityChallenge,
                                    onOpenSharePreview = { navigateSmart("share_preview") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("monetization") {
                                CreatorMonetizationScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncMonetization,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("creator_analytics") {
                                CreatorAnalyticsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncCreatorAnalytics,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("reviews") {
                                ReviewSystemScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncReviews,
                                    onSubmitDecision = viewModel::submitReviewDecision,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("organizations") {
                                OrganizationsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncOrganizations,
                                    onCreate = viewModel::createOrganization,
                                    onJoin = viewModel::joinOrganization,
                                    onAttachLogo = viewModel::attachAndUploadFile,
                                    onNavigate = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("production_studio") {
                                ProductionStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSubmitTool = { toolId, prompt, params ->
                                        val contextHeader = params.entries
                                            .filter { it.value.isNotBlank() }
                                            .joinToString(" | ") { "${it.key}: ${it.value}" }
                                        val combined = if (contextHeader.isNotBlank()) "[$contextHeader]\n$prompt" else prompt
                                        viewModel.runUniversalTool(toolId, combined)
                                    },
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("asset_library") {
                                AssetLibraryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncEnterpriseAssets,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("security_center") {
                                SecurityCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncSecurityCenter,
                                    onUpdateSettings = viewModel::updateSecuritySettings,
                                    onRevokeSession = viewModel::revokeDeviceSession,
                                    onLogoutAllDevices = viewModel::logoutAllDevices,
                                    onRequestExport = viewModel::requestAccountExport,
                                    onUpdateRecovery = viewModel::updateAccountRecovery,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("api_portal") {
                                EnterpriseApiPortalScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncDeveloperPortal,
                                    onOpenDeveloperDiagnostics = { navController.navigate("dev_mode") },
                                    onRequestApiKey = viewModel::requestDeveloperApiKey,
                                    onTestWebhook = viewModel::testDeveloperWebhook,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("reliability") {
                                ReliabilityCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncReliabilityCenter,
                                    onRetryFailed = viewModel::retryFailedTasks,
                                    onOpenDiagnostics = { navController.navigate("dev_mode") },
                                    onReportIssue = { cat, title, desc -> viewModel.reportIssue(cat, title, desc, "reliability_center") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("trust_center") {
                                TrustCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncTrustCenter,
                                    onUpdatePrivacy = viewModel::updateTrustPrivacyControls,
                                    onDeleteData = viewModel::deleteTrustData,
                                    onRequestExport = viewModel::requestAccountExport,
                                    onOpenAiTimeline = { navController.navigate("ai_timeline") },
                                    onOpenKnowledge = { navController.navigate("knowledge") },
                                    onOpenPrivacyPolicy = { navController.navigate("legal/privacy") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("global_activity") {
                                GlobalActivityScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncGlobalActivity,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("help_center") {
                                HelpCenterScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncHelpCenter,
                                    onSearchDocs = viewModel::searchHelpDocs,
                                    onOpenTutorials = { navigateSmart("tutorials") },
                                    onSubmitTicket = viewModel::submitSupportTicket,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("releases") {
                                ReleaseManagementScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncReleases,
                                    onSubmitRating = viewModel::submitAppRating,
                                    onAcceptTerms = viewModel::acceptTermsOfService,
                                    onOpenPrivacy = { navigateSmart("legal/privacy") },
                                    onOpenTerms = { navigateSmart("legal/terms") },
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("onboarding") {
                                OnboardingScreen(
                                    state = state,
                                    onComplete = { userType, interests, layout, acceptTerms ->
                                        viewModel.completeOnboarding(userType, interests, layout, acceptTerms)
                                        navController.popBackStack()
                                    },
                                    onOpenTerms = { navigateSmart("legal/terms") },
                                    onOpenPrivacy = { navigateSmart("legal/privacy") }
                                )
                            }
                            composable("tutorials") {
                                GuidedTutorialsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncGuidedTutorials,
                                    onCompleteTutorial = { id -> viewModel.markTutorialCompleted(id) },
                                    onOpenRoute = ::navigateSmart,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("achievements") {
                                AchievementsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncAchievements,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("feedback") {
                                FeedbackScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSubmitFeedback = viewModel::submitFeedback,
                                    onSubmitAppRating = viewModel::submitAppRating,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("share_preview") {
                                PublicSharePreviewScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onCreateShareLink = viewModel::createShareLink,
                                    onLoadPreview = viewModel::loadPublicPreview,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("ai_memory") {
                                AiMemoryScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncAiMemories,
                                    onToggleMemory = viewModel::setAiMemoryEnabled,
                                    onUpdateMemory = viewModel::updateAiMemory,
                                    onDeleteMemory = viewModel::deleteAiMemory,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("prompt_studio") {
                                PromptEngineeringScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSyncVersions = viewModel::syncPromptVersions,
                                    onSaveVersion = viewModel::savePromptVersion,
                                    onTestPrompt = viewModel::askWorkspaceAssistant,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("knowledge") {
                                KnowledgeWorkspaceScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncKnowledgeFiles,
                                    onUploadFile = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDeleteFile = viewModel::deleteKnowledgeFile,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("quality_controls") {
                                AiQualityControlsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncAiQualityControls,
                                    onSave = viewModel::saveAiQualityControls,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("ai_timeline") {
                                AiTimelineScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSync = viewModel::syncAiTimeline,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("image_studio") {
                                ImageStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onGenerate = viewModel::generateImage,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onOpenEditor = { navController.navigate("image_editor") },
                                    onDismissBanner = viewModel::dismissBanner,
                                    onAskAssistant = viewModel::askWorkspaceAssistant,
                                    onInviteCollaborator = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment
                                )
                            }
                            composable("video_studio") {
                                VideoStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onGenerate = viewModel::generateVideo,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onOpenEditor = { navController.navigate("video_editor") },
                                    onDismissBanner = viewModel::dismissBanner,
                                    onAskAssistant = viewModel::askWorkspaceAssistant,
                                    onInviteCollaborator = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment
                                )
                            }
                            composable("image_editor") {
                                ImageEditorScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onApplyEdit = viewModel::editImage,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("video_editor") {
                                VideoEditorScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onApplyEdit = viewModel::editVideo,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("movie_studio") {
                                MovieStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onGenerateStage = viewModel::runMovieStudio,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onAskAssistant = viewModel::askWorkspaceAssistant,
                                    onInviteCollaborator = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment
                                )
                            }
                            composable("business_studio") {
                                BusinessStudioScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onGenerateModule = viewModel::runBusinessStudio,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onAskAssistant = viewModel::askWorkspaceAssistant,
                                    onInviteCollaborator = viewModel::inviteMember,
                                    onPostComment = viewModel::postComment
                                )
                            }
                            composable(
                                route = "tool/{toolId}",
                                arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                            ) { entry ->
                                val toolId = entry.arguments?.getString("toolId").orEmpty()
                                UniversalToolScreen(
                                    toolId = toolId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSubmit = viewModel::runUniversalTool,
                                    onAttachUri = viewModel::attachAndUploadFile,
                                    onRemoveAttachment = viewModel::removeAttachment,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("notifications") {
                                NotificationsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = viewModel::syncNotifications,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("subscription") {
                                SubscriptionScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onRefreshPlans = viewModel::syncSubscriptionPlans,
                                    onSelectPlan = viewModel::requestCheckout,
                                    onDismissBanner = viewModel::dismissBanner
                                )
                            }
                            composable("auth") {
                                AuthScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onEmailLogin = viewModel::loginEmail,
                                    onRegisterUser = viewModel::registerUser,
                                    onRequestPasswordReset = viewModel::requestPasswordReset,
                                    onRequestOtp = viewModel::requestPhoneOtp,
                                    onVerifyOtp = viewModel::verifyPhoneOtp,
                                    onRequestEmailVerification = viewModel::requestEmailVerification,
                                    onVerifyEmail = viewModel::verifyEmail,
                                    onOAuthStart = viewModel::startOAuth,
                                    onExchangeGoogleOAuth = viewModel::exchangeGoogleOAuth,
                                    onSignOut = viewModel::signOut,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onOpenDevices = { navController.navigate("devices") },
                                    onLogoutAllDevices = viewModel::logoutAllDevices
                                )
                            }
                            composable("account") {
                                AuthScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onEmailLogin = viewModel::loginEmail,
                                    onRegisterUser = viewModel::registerUser,
                                    onRequestPasswordReset = viewModel::requestPasswordReset,
                                    onRequestOtp = viewModel::requestPhoneOtp,
                                    onVerifyOtp = viewModel::verifyPhoneOtp,
                                    onRequestEmailVerification = viewModel::requestEmailVerification,
                                    onVerifyEmail = viewModel::verifyEmail,
                                    onOAuthStart = viewModel::startOAuth,
                                    onExchangeGoogleOAuth = viewModel::exchangeGoogleOAuth,
                                    onSignOut = viewModel::signOut,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onDismissBanner = viewModel::dismissBanner,
                                    onOpenDevices = { navController.navigate("devices") },
                                    onLogoutAllDevices = viewModel::logoutAllDevices
                                )
                            }
                        }
                    }
                }

                // Floating Live Job Card overlaid above bottom edge (hidden when already on Queue screen)
                if (currentRoute != "queue") {
                    FloatingLiveJobCard(
                        task = activeLiveTask,
                        onPause = viewModel::pauseTask,
                        onResume = viewModel::resumeTask,
                        onCancel = viewModel::cancelTask,
                        onRetry = viewModel::retryTask,
                        onOpenResult = { navigateSmart("queue") },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }

                // Global Professional Error Experience Overlay
                state.activeError?.let { appError ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xAA090B10))
                    ) {
                        Fd53ErrorScreen(
                            error = appError,
                            onRetry = {
                                viewModel.dismissError()
                                viewModel.checkBackendHealth(silent = false)
                                viewModel.discoverCapabilities()
                            },
                            onDismiss = viewModel::dismissError,
                            onOpenSubscription = {
                                viewModel.dismissError()
                                navController.navigate("subscription")
                            }
                        )
                    }
                }
            }
        }

        // Global Drag & Drop Upload Overlay
        AnimatedVisibility(
            visible = isDraggingFile,
            enter = fadeIn(tween(if (reducedMotion) 0 else 150)),
            exit = fadeOut(tween(if (reducedMotion) 0 else 150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB090B10))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .border(2.dp, ext.accentCyan, RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), RoundedCornerShape(28.dp))
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = "Drop file to upload",
                        tint = ext.accentCyan,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = "Drop file to upload to FD53 Backend",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Supports Images, Videos, Audio, PDF, Word, and ZIP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Universal Command Center accessible from anywhere via Ctrl+K
        if (showCommandCenter) {
            com.example.ui.components.CommandCenterSheet(
                currentRoute = currentRoute,
                isOnline = state.isOnline,
                lastReply = state.commandCenterReply,
                onRunCommand = viewModel::runCommandCenter,
                onAttachFile = viewModel::attachAndUploadFile,
                onNavigate = ::navigateSmart,
                onDismiss = { showCommandCenter = false }
            )
        }
    }
}
