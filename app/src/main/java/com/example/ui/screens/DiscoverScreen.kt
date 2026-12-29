package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BudgetExpense
import com.example.data.DataUiState
import com.example.data.GuideMode
import com.example.data.SavedGuide
import com.example.data.TripFocus
import com.example.data.TripPlan
import com.example.ui.components.YatraDrawableImage
import com.example.ui.components.formatInr
import com.example.ui.theme.MarigoldContainer

data class QuickPlanPreset(
    val title: String,
    val region: String,
    val days: Int,
    val budgetInr: Int,
    val focus: TripFocus,
    val tag: String
)

private val quickPresets = listOf(
    QuickPlanPreset("Jaipur Heritage Loop", "Jaipur, Rajasthan", 3, 10000, TripFocus.CULTURE, "Culture • ₹10k"),
    QuickPlanPreset("Rishikesh Adventure Camp", "Rishikesh, Uttarakhand", 4, 12000, TripFocus.SPORTS, "Sports • ₹12k"),
    QuickPlanPreset("Hampi Cycle & Ruins", "Hampi, Karnataka", 3, 9500, TripFocus.BALANCED, "Balanced • ₹9.5k"),
    QuickPlanPreset("Shillong Youth Trail", "Meghalaya & Shillong", 5, 16000, TripFocus.TOURISM, "Northeast • ₹16k")
)

@Composable
fun DiscoverScreen(
    userName: String,
    tripsState: DataUiState<List<TripPlan>>,
    expensesState: DataUiState<List<BudgetExpense>>,
    guidesState: DataUiState<List<SavedGuide>>,
    onOpenVoiceGuide: (GuideMode, String?) -> Unit,
    onQuickPlan: (QuickPlanPreset) -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenBudget: () -> Unit,
    onSpeakGuide: (SavedGuide) -> Unit,
    onDeleteGuide: (String) -> Unit,
    onOpenWebPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trips = (tripsState as? DataUiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? DataUiState.Success)?.data.orEmpty()
    val guides = (guidesState as? DataUiState.Success)?.data.orEmpty()
    val totalBudget = trips.sumOf { it.budgetLimitInr }
    val totalSpent = expenses.sumOf { it.amountInr }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                val firstName = userName.substringBefore(" ").ifBlank { "Explorer" }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Namaste, $firstName",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Explore India with voice",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        onClick = onOpenWebPage,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.testTag("open_web_page_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Web Page",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                    ) {
                        YatraDrawableImage(
                            resId = R.drawable.img_hero_india_1798547645138,
                            contentDescription = "Golden hour view of Jaipur sandstone palace arches",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.38f to Color.Black.copy(alpha = 0.25f),
                                        1f to Color.Black.copy(alpha = 0.84f)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MarigoldContainer.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = "LIVE AI AUDIO GUIDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF332000),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Tourism, Youth Sports & Living Heritage",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onOpenVoiceGuide(GuideMode.TOUR_GUIDE, null) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("hero_voice_guide_button")
                            ) {
                                Icon(
                                    Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Talk to Mitra")
                            }
                        }
                    }
                }
            }

            // Snapshot Row: Saved Plans & Budget
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SnapshotStatCard(
                        title = "Saved Plans",
                        value = "${trips.size}",
                        subtitle = if (trips.isEmpty()) "Plan your first trip" else "${trips.sumOf { it.durationDays }} days mapped",
                        icon = Icons.Filled.Bookmark,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenPlanner,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_saved_plans_card")
                    )
                    SnapshotStatCard(
                        title = "Budget Spent",
                        value = formatInr(totalSpent),
                        subtitle = if (totalBudget > 0) "of ${formatInr(totalBudget)} target" else "Tap to log INR",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenBudget,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_budget_card")
                    )
                }
            }

            // Two Core Youth Advancement Pillars with Generated Imagery
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Youth Advancement Pillars",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PillarPhotoCard(
                            imageRes = R.drawable.img_culture_heritage_1798547644672,
                            title = "Culture & Heritage",
                            subtitle = "Stepwells, arts & festivals",
                            icon = Icons.Filled.TempleHindu,
                            onClick = {
                                onOpenVoiceGuide(
                                    GuideMode.CULTURE_STORY,
                                    "Recommend a youth cultural heritage trail in India with iconic monuments and folk crafts under 10000 rupees."
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pillar_culture_card")
                        )
                        PillarPhotoCard(
                            imageRes = R.drawable.img_youth_sports_1798547644769,
                            title = "Sports & Trails",
                            subtitle = "Treks, rafting & camps",
                            icon = Icons.Filled.SportsScore,
                            onClick = {
                                onOpenVoiceGuide(
                                    GuideMode.SPORTS_SCOUT,
                                    "Suggest exciting youth sports hubs, trekking trails, and Khelo India venues to visit on a student budget."
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pillar_sports_card")
                        )
                    }
                }
            }

            // Quick AI Plan Launchers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "One-Tap AI Itineraries",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = onOpenPlanner,
                            modifier = Modifier.testTag("view_all_plans_button")
                        ) {
                            Text(
                                text = "Custom",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(quickPresets) { preset ->
                            Card(
                                onClick = { onQuickPlan(preset) },
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier
                                    .width(216.dp)
                                    .testTag("preset_${preset.region.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = preset.tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${preset.days} days • ${preset.region}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Generate with AI",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent saved trips preview
            if (trips.isNotEmpty()) {
                item {
                    Text(
                        text = "Your Active Journeys",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(trips.take(2), key = { it.id }) { trip ->
                    Card(
                        onClick = { onOpenTrip(trip.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_trip_card_${trip.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (trip.focusEnum()) {
                                        TripFocus.SPORTS -> Icons.Filled.SportsScore
                                        TripFocus.CULTURE -> Icons.Filled.TempleHindu
                                        else -> Icons.Filled.GraphicEq
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trip.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${trip.region} • ${trip.durationDays} days • ${formatInr(trip.estimatedCostInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open trip",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Saved audio guides shelf
            if (guides.isNotEmpty()) {
                item {
                    Text(
                        text = "Saved Audio Stories",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(guides.take(3), key = { it.id }) { guide ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .clickable { onSpeakGuide(guide) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = "Play ${guide.title}",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = guide.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${guide.modeEnum().label} • ${guide.language}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteGuide(guide.id) },
                                modifier = Modifier.testTag("delete_guide_${guide.id}")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete saved guide",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(10.dp))
            Text(text = value, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PillarPhotoCard(
    imageRes: Int,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3.4f)
        ) {
            YatraDrawableImage(
                resId = imageRes,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.25f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.8f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MarigoldContainer, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
