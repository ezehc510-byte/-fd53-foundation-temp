package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.theme.LocalFd53Colors

private data class StudioHubEntry(
    val title: String,
    val description: String,
    val endpoint: String,
    val route: String,
    val icon: ImageVector
)

@Composable
fun StudiosHubScreen(
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        StudioHubEntry(
            "AI Studio",
            "Movie Creator, Video Planner, Image Creator, Business Builder, Content Creator & Store Builder via FD53 AI Core.",
            "GET /v1/ai/platform/capabilities",
            "ai_studio",
            Icons.Rounded.AutoAwesome
        ),
        StudioHubEntry(
            "Production Studio",
            "Film Production, Marketing Agency & Business deliverable suites.",
            "POST /v1/ai/loopuni/studio",
            "production_studio",
            Icons.Rounded.MovieFilter
        ),
        StudioHubEntry(
            "Organizations",
            "Companies, Studios, Agencies, Teams, Schools & Communities.",
            "GET /v1/client-apps",
            "organizations",
            Icons.Rounded.CorporateFare
        ),
        StudioHubEntry(
            "Asset Management",
            "Brand files, templates, media, tags, permissions & versions.",
            "GET /v1/storage/files",
            "asset_library",
            Icons.Rounded.FolderShared
        ),
        StudioHubEntry(
            "Creator Studio",
            "Start from an idea, prompt, uploaded file, template, or existing project.",
            "FD53 Unified Workspace",
            "creator_studio",
            Icons.Rounded.WorkspacePremium
        ),
        StudioHubEntry(
            "Creator Community",
            "Discover trending creations, featured creators, publish works, and interact.",
            "GET /v1/feed/home",
            "community",
            Icons.Rounded.Explore
        ),
        StudioHubEntry(
            "Review Center",
            "Comments, feedback, approval requests, revisions, and version comparisons.",
            "GET /v1/ai/approvals",
            "reviews",
            Icons.Rounded.RateReview
        ),
        StudioHubEntry(
            "Creator Profile",
            "Portfolio, published creations, followers, collections, earnings, and analytics.",
            "GET /v1/users/me",
            "creator_profile",
            Icons.Rounded.AccountCircle
        ),
        StudioHubEntry(
            "Image Studio",
            "Generate, regenerate, upscale, remove background, replace objects & styles.",
            "POST /v1/ai/generate",
            "image_studio",
            Icons.Rounded.Image
        ),
        StudioHubEntry(
            "Video Studio",
            "Text-to-video, image-to-video, 4K cinematic, animation & extensions.",
            "POST /v1/ai/creative/run",
            "video_studio",
            Icons.Rounded.MovieCreation
        ),
        StudioHubEntry(
            "Image Editor",
            "Remove objects, swap outfits, relight, restore old photos, weather & seasons.",
            "POST /v1/ai/creative/run",
            "image_editor",
            Icons.Rounded.AutoFixHigh
        ),
        StudioHubEntry(
            "Video Editor",
            "AI subtitles, auto captions, translation, voice swap, slow-mo & FX.",
            "POST /v1/ai/creative/run",
            "video_editor",
            Icons.Rounded.VideoSettings
        ),
        StudioHubEntry(
            "Movie Studio",
            "Full pipeline: ideas, screenplays, dialogues, storyboards, posters & trailers.",
            "POST /v1/ai/creative/run",
            "movie_studio",
            Icons.Rounded.Theaters
        ),
        StudioHubEntry(
            "Business Studio",
            "Startup ideas, plans, financial projections, pitch decks, logos & sites.",
            "POST /v1/ai/generate",
            "business_studio",
            Icons.Rounded.BusinessCenter
        ),
        StudioHubEntry(
            "Voice & Music Studio",
            "Natural narration, voice cloning pipelines & custom soundtrack generation.",
            "POST /v1/ai/loopuni/studio",
            "tool/voice_generator",
            Icons.Rounded.GraphicEq
        ),
        StudioHubEntry(
            "Code & Doc Assistants",
            "Architecture, debugging, contracts, PDFs, Word docs & ZIP analysis.",
            "POST /v1/ai/loopuni/studio",
            "tool/code_assistant",
            Icons.Rounded.Code
        )
    )

    ResponsiveContainer(maxWidth = 920.dp, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Fd53TopBarHeader(
                    title = "Creation Studios",
                    subtitle = "Specialized workspaces routed to FD53 Backend"
                )
            }
            entries.forEach { entry ->
                item {
                    GlassCard(
                        onClick = { onNavigate(entry.route) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_entry_${entry.route}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = entry.title,
                                        tint = LocalFd53Colors.current.accentCyan,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = entry.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                EndpointPill(entry.endpoint)
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
