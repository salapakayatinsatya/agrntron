package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActionState
import com.example.data.DataUiState
import com.example.data.ItineraryStop
import com.example.data.StopCategory
import com.example.data.TripFocus
import com.example.data.TripPlan
import com.example.ui.components.formatInr
import com.example.ui.theme.CategoryCulture
import com.example.ui.theme.CategorySports
import com.example.ui.theme.CategoryTransport

private val travelStyles = listOf("Backpacker", "Student Group", "Balanced")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    tripsState: DataUiState<List<TripPlan>>,
    selectedTripId: String?,
    planActionState: ActionState,
    showCreateSheet: Boolean,
    onShowCreateSheetChange: (Boolean) -> Unit,
    onSelectTrip: (String?) -> Unit,
    onGenerateTrip: (String, Int, Int, TripFocus, String) -> Unit,
    onClearError: () -> Unit,
    onToggleStop: (TripPlan, Int) -> Unit,
    onSpeakStop: (ItineraryStop) -> Unit,
    onSpeakTripOverview: (TripPlan) -> Unit,
    onDeleteTrip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trips = (tripsState as? DataUiState.Success)?.data.orEmpty()
    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }

    if (selectedTrip != null) {
        BackHandler { onSelectTrip(null) }
        TripDetailView(
            trip = selectedTrip,
            onBack = { onSelectTrip(null) },
            onToggleStop = { idx -> onToggleStop(selectedTrip, idx) },
            onSpeakStop = onSpeakStop,
            onSpeakOverview = { onSpeakTripOverview(selectedTrip) },
            onDelete = { onDeleteTrip(selectedTrip.id) },
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "AI Trip Planner",
                            style = MaterialTheme.typography.displaySmall
                        )
                        Text(
                            text = "Tourism, youth sports & cultural circuits tailored to your ₹ budget",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (planActionState is ActionState.Working) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        "Crafting your India itinerary...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "Blending monuments, youth sports hubs, and INR estimates.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                } else if (planActionState is ActionState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    planActionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearError) { Text("Dismiss") }
                            }
                        }
                    }
                }

                when (tripsState) {
                    is DataUiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is DataUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    tripsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is DataUiState.Success -> {
                        if (trips.isEmpty()) {
                            item {
                                EmptyPlannerCard(onCreate = { onShowCreateSheetChange(true) })
                            }
                        } else {
                            items(trips, key = { it.id }) { trip ->
                                TripSummaryCard(
                                    trip = trip,
                                    onOpen = { onSelectTrip(trip.id) },
                                    onSpeak = { onSpeakTripOverview(trip) },
                                    onDelete = { onDeleteTrip(trip.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onShowCreateSheetChange(false) },
            sheetState = sheetState
        ) {
            CreateTripSheetContent(
                isWorking = planActionState is ActionState.Working,
                onCancel = { onShowCreateSheetChange(false) },
                onSubmit = { region, days, budget, focus, style ->
                    onGenerateTrip(region, days, budget, focus, style)
                    onShowCreateSheetChange(false)
                }
            )
        }
    }
}

@Composable
private fun EmptyPlannerCard(onCreate: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("No journeys planned yet", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "Pick any Indian region, your youth sports or culture focus, and budget in ₹ — Mitra builds a day-by-day audio-guided itinerary.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onCreate,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("empty_plan_create_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate First Plan")
            }
        }
    }
}

@Composable
private fun TripSummaryCard(
    trip: TripPlan,
    onOpen: () -> Unit,
    onSpeak: () -> Unit,
    onDelete: () -> Unit
) {
    val doneCount = trip.itinerary.count { it.completed }
    val totalCount = trip.itinerary.size.coerceAtLeast(1)
    val progress = doneCount.toFloat() / totalCount.toFloat()

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_card_${trip.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${trip.focusEnum().label} • ${trip.durationDays}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.testTag("speak_trip_${trip.id}")
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Listen to trip overview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_trip_${trip.id}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete trip",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = trip.title,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = trip.region,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (trip.summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = trip.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Est. ${formatInr(trip.estimatedCostInr)} / ${formatInr(trip.budgetLimitInr)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "$doneCount/${trip.itinerary.size} stops",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun TripDetailView(
    trip: TripPlan,
    onBack: () -> Unit,
    onToggleStop: (Int) -> Unit,
    onSpeakStop: (ItineraryStop) -> Unit,
    onSpeakOverview: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("trip_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to trips")
                    }
                    Text(
                        text = trip.region,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val summaryText = buildString {
                                appendLine("Explore India — ${trip.title}")
                                appendLine("${trip.region} • ${trip.durationDays} days • Est. ${formatInr(trip.estimatedCostInr)} (Budget ${formatInr(trip.budgetLimitInr)})")
                                if (trip.summary.isNotBlank()) {
                                    appendLine()
                                    appendLine(trip.summary)
                                }
                                appendLine()
                                trip.itinerary.forEach { stop ->
                                    appendLine("Day ${stop.day} [${stop.categoryEnum().label}]: ${stop.title} — ${stop.location} (${formatInr(stop.estimatedCostInr)})")
                                }
                                if (trip.youthNote.isNotBlank()) {
                                    appendLine()
                                    appendLine("Mitra Tip: ${trip.youthNote}")
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Explore India: ${trip.title}")
                                putExtra(Intent.EXTRA_TEXT, summaryText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Trip Plan"))
                        },
                        modifier = Modifier.testTag("trip_detail_share_button")
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share trip summary",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onSpeakOverview,
                        modifier = Modifier.testTag("trip_detail_speak_button")
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Speak trip overview",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("trip_detail_delete_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete trip")
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(text = trip.title, style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = trip.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${trip.durationDays} Days",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Est. ${formatInr(trip.estimatedCostInr)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (trip.youthNote.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Youth Advancement & Savings Tip",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    trip.youthNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Day-by-Day Audio Stops",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(trip.itinerary) { index, stop ->
                val badgeColor = when (stop.categoryEnum()) {
                    StopCategory.SPORTS -> CategorySports
                    StopCategory.CULTURE -> CategoryCulture
                    StopCategory.TOURISM -> CategoryTransport
                }
                val badgeIcon = when (stop.categoryEnum()) {
                    StopCategory.SPORTS -> Icons.Filled.SportsScore
                    StopCategory.CULTURE -> Icons.Filled.TempleHindu
                    StopCategory.TOURISM -> Icons.Filled.Explore
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (stop.completed) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleStop(index) },
                                modifier = Modifier.testTag("toggle_stop_$index")
                            ) {
                                Icon(
                                    imageVector = if (stop.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (stop.completed) "Mark incomplete" else "Mark visited",
                                    tint = if (stop.completed) badgeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "DAY ${stop.day}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor
                                    )
                                    Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${stop.categoryEnum().label} • ${stop.duration}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = stop.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (stop.completed) TextDecoration.LineThrough else null
                                )
                                Text(
                                    text = "${stop.location} • ${formatInr(stop.estimatedCostInr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                onClick = { onSpeakStop(stop) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("audio_tour_stop_$index")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = "Play audio tour for ${stop.title}",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        if (stop.guidanceScript.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stop.guidanceScript,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, end = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateTripSheetContent(
    isWorking: Boolean,
    onCancel: () -> Unit,
    onSubmit: (String, Int, Int, TripFocus, String) -> Unit
) {
    var region by remember { mutableStateOf("") }
    var daysSlider by remember { mutableFloatStateOf(4f) }
    var budgetText by remember { mutableStateOf("15000") }
    var focus by remember { mutableStateOf(TripFocus.BALANCED) }
    var style by remember { mutableStateOf("Student Group") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Plan Your India Journey", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = region,
            onValueChange = { region = it },
            label = { Text("Destination or circuit") },
            placeholder = { Text("e.g. Rishikesh, Hampi, Kerala, Ladakh") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("plan_region_input")
        )

        Column {
            Text(
                text = "Duration: ${daysSlider.toInt()} days",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = daysSlider,
                onValueChange = { daysSlider = it },
                valueRange = 2f..10f,
                steps = 7,
                modifier = Modifier.testTag("plan_days_slider")
            )
        }

        OutlinedTextField(
            value = budgetText,
            onValueChange = { input -> budgetText = input.filter { it.isDigit() }.take(7) },
            label = { Text("Target Budget (INR ₹)") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("plan_budget_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Primary Focus", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TripFocus.entries) { option ->
                    FilterChip(
                        selected = focus == option,
                        onClick = { focus = option },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("focus_chip_${option.name.lowercase()}")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Travel Style", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(travelStyles) { option ->
                    FilterChip(
                        selected = style == option,
                        onClick = { style = option },
                        label = { Text(option) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val budgetInr = budgetText.toIntOrNull()?.coerceIn(1000, 10_000_000) ?: 15000
                    onSubmit(region, daysSlider.toInt(), budgetInr, focus, style)
                },
                enabled = region.isNotBlank() && !isWorking,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(2f)
                    .testTag("generate_trip_submit_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate Plan")
            }
        }
    }
}
