package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.GeoPoint
import com.example.data.NearbyPlace
import com.example.data.NearbyPlacesRepository
import com.example.data.PlaceType
import com.example.ui.theme.CategoryFood
import com.example.ui.theme.CategoryStay
import com.example.ui.theme.ErrorCrimson
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun NearbyScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { NearbyPlacesRepository() }

    var selectedType by remember { mutableStateOf(PlaceType.HOTEL) }
    var cityQuery by remember { mutableStateOf("") }
    var activePoint by remember { mutableStateOf<GeoPoint?>(null) }
    var places by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    fun loadForPoint(point: GeoPoint, type: PlaceType) {
        isLoading = true
        errorMessage = null
        activePoint = point
        scope.launch {
            repo.fetchNearbyPlaces(point, type).fold(
                onSuccess = { list ->
                    places = list
                    isLoading = false
                    if (list.isEmpty()) {
                        errorMessage = "No ${type.label.lowercase()} found within 5 km. Tap Open in Maps below."
                    }
                },
                onFailure = { err ->
                    places = emptyList()
                    isLoading = false
                    errorMessage = err.localizedMessage ?: "Unable to load nearby places right now."
                }
            )
        }
    }

    fun tryDeviceLocation() {
        val loc = repo.getLastKnownDeviceLocation(context)
        if (loc != null) {
            loadForPoint(loc, selectedType)
        } else {
            errorMessage = "No recent GPS fix yet. Enter any Indian city below or tap Open in Maps."
        }
    }

    fun searchCity(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        isLoading = true
        errorMessage = null
        scope.launch {
            repo.geocodeCity(clean).fold(
                onSuccess = { point -> loadForPoint(point, selectedType) },
                onFailure = { err ->
                    isLoading = false
                    errorMessage = err.localizedMessage ?: "Could not locate \"$clean\"."
                }
            )
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            tryDeviceLocation()
        } else {
            errorMessage = "Location permission skipped. Search any Indian city or open Maps directly."
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission && activePoint == null) {
            tryDeviceLocation()
        }
    }

    val openInMaps: (String, GeoPoint?, NearbyPlace?) -> Unit = { query, point, specific ->
        val uri = when {
            specific != null -> Uri.parse(
                "geo:${specific.latitude},${specific.longitude}?q=${specific.latitude},${specific.longitude}(${Uri.encode(specific.name)})"
            )
            point != null -> Uri.parse("geo:${point.latitude},${point.longitude}?q=${Uri.encode(query)}")
            else -> Uri.parse("geo:0,0?q=${Uri.encode(query + " " + cityQuery.ifBlank { "India" })}")
        }
        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val webFallback = when {
                specific != null -> "https://www.google.com/maps/search/?api=1&query=${specific.latitude},${specific.longitude}"
                point != null -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode("$query near ${point.latitude},${point.longitude}")}"
                else -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode("$query ${cityQuery.ifBlank { "India" }}")}"
            }
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webFallback)))
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text("Nearby Essentials", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Real nearby hotels, restaurants & hospitals around your location",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search bar + GPS button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        placeholder = { Text("Enter city (e.g. Jaipur, Hyderabad)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = { searchCity(cityQuery) },
                                modifier = Modifier.testTag("nearby_search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search city")
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { searchCity(cityQuery) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nearby_city_input")
                    )
                    Surface(
                        onClick = {
                            if (hasLocationPermission) {
                                tryDeviceLocation()
                            } else {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("nearby_gps_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.MyLocation,
                                contentDescription = "Use my location",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Category selector chips: Hotels / Restaurants / Hospitals
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlaceType.entries.forEach { type ->
                        val icon = when (type) {
                            PlaceType.HOTEL -> Icons.Filled.Hotel
                            PlaceType.RESTAURANT -> Icons.Filled.Restaurant
                            PlaceType.HOSPITAL -> Icons.Filled.LocalHospital
                        }
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                activePoint?.let { loadForPoint(it, type) }
                            },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(type.label, maxLines = 1) },
                            modifier = Modifier.testTag("nearby_chip_${type.name.lowercase()}")
                        )
                    }
                }
            }

            // Active point + quick Maps fallback
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activePoint?.label ?: "Choose GPS or search a city",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { openInMaps(selectedType.mapsQuery, activePoint, null) },
                        modifier = Modifier.testTag("nearby_open_maps_button")
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Maps")
                    }
                }
            }

            // Emergency / Quick Actions row
            if (selectedType == PlaceType.HOSPITAL) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "India Emergency Helplines",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    "National Emergency: 112 • Ambulance: 108",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                                },
                                modifier = Modifier.testTag("call_112_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("112")
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Finding nearby ${selectedType.label.lowercase()}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!hasLocationPermission && activePoint == null) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            locationLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("grant_location_button")
                                    ) {
                                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Allow Location")
                                    }
                                }
                            }
                        }
                    }
                }

                items(places, key = { it.id }) { place ->
                    NearbyPlaceCard(
                        place = place,
                        onOpenMap = { openInMaps(place.name, activePoint, place) },
                        onCall = {
                            if (place.phone.isNotBlank()) {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyPlaceCard(
    place: NearbyPlace,
    onOpenMap: () -> Unit,
    onCall: () -> Unit
) {
    val accent = when (place.type) {
        PlaceType.HOTEL -> CategoryStay
        PlaceType.RESTAURANT -> CategoryFood
        PlaceType.HOSPITAL -> ErrorCrimson
    }
    val icon = when (place.type) {
        PlaceType.HOTEL -> Icons.Filled.Hotel
        PlaceType.RESTAURANT -> Icons.Filled.Restaurant
        PlaceType.HOSPITAL -> Icons.Filled.LocalHospital
    }
    val distLabel = if (place.distanceMeters >= 1000f) {
        String.format(Locale.US, "%.1f km", place.distanceMeters / 1000f)
    } else {
        "${place.distanceMeters.toInt()} m"
    }

    Card(
        onClick = onOpenMap,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(distLabel, place.detail).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                if (place.address.isNotBlank()) {
                    Text(
                        text = place.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (place.phone.isNotBlank()) {
                IconButton(onClick = onCall) {
                    Icon(Icons.Filled.Call, contentDescription = "Call ${place.name}", tint = MaterialTheme.colorScheme.secondary)
                }
            }
            IconButton(onClick = onOpenMap) {
                Icon(Icons.Filled.Directions, contentDescription = "Open ${place.name} in Maps", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
