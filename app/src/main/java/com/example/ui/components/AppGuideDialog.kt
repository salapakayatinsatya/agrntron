package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private data class GuideFeatureItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tint: @Composable () -> Color
)

@Composable
fun AppGuideDialog(
    onDismiss: () -> Unit
) {
    val features = listOf(
        GuideFeatureItem(
            title = "Mitra AI Voice Guide",
            description = "Speak or type in 13 Indian languages (incl. Telugu, Hindi, Tamil & more) with live narration and saved audio stories.",
            icon = Icons.Filled.GraphicEq,
            tint = { MaterialTheme.colorScheme.primary }
        ),
        GuideFeatureItem(
            title = "AI Trip Planner",
            description = "Generate day-by-day Tourism, Sports, and Culture routes with INR estimates, checklists, audio briefings, and sharing.",
            icon = Icons.Filled.Map,
            tint = { MaterialTheme.colorScheme.secondary }
        ),
        GuideFeatureItem(
            title = "Separated INR Budget",
            description = "Track spending across Stay (28%), Transport (24%), Food (20%), Sports (16%), and Culture (12%) with AI savings tips.",
            icon = Icons.Filled.AccountBalanceWallet,
            tint = { MaterialTheme.colorScheme.tertiary }
        ),
        GuideFeatureItem(
            title = "Nearby Essentials",
            description = "Find real nearby hotels, restaurants, and hospitals by GPS or city search, with Maps directions, calling, and 112 emergency dialer.",
            icon = Icons.Filled.NearMe,
            tint = { MaterialTheme.colorScheme.primary }
        ),
        GuideFeatureItem(
            title = "Cloud Sync & Web View",
            description = "Keep trips, expenses, and saved guides synced with Google Sign-In, plus a quick in-app Web Page companion.",
            icon = Icons.Filled.CloudDone,
            tint = { MaterialTheme.colorScheme.secondary }
        )
    )

    val steps = listOf(
        "Discover" to "Tap a one-tap itinerary, pick a Culture or Sports pillar, or open the Web Page pill.",
        "Mitra" to "Choose your language and mode, tap the mic or send a question, and bookmark useful replies.",
        "Planner" to "Tap New AI Plan to build a custom trip, check off stops, listen to briefings, or share it.",
        "Nearby" to "Allow GPS or type a city name, filter Hotels, Restaurants, or Hospitals, then tap Maps or Call.",
        "Budget" to "Tap Add Expense to log INR costs, tap any split card to filter it, and ask the Budget Coach for tips."
    )

    val notes = listOf(
        "Requires internet for AI guidance, trip generation, cloud sync, and live Nearby searches.",
        "Nearby places come from OpenStreetMap — confirm timings, room availability, or hospital services before heading out.",
        "Allow microphone permission for voice input and location permission for GPS-based Nearby results.",
        "Adjust auto-speak and narration speed anytime from the Profile icon in the top bar.",
        "In any medical or safety emergency in India, call 112 directly from the Hospitals filter."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Guide & Key Features",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "What Explore India can do and how to use it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "What It Can Do",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    features.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.tint(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "How to Use",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    steps.forEachIndexed { index, (tabLabel, instruction) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = instruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Important Points",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        notes.forEach { note ->
                            Text(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_guide_dialog_button")
            ) {
                Text("Got it")
            }
        }
    )
}
