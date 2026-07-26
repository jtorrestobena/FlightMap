package com.example.presentation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import android.util.Log
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.MapsInitializer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Warning
import com.example.BuildConfig
import com.example.domain.model.Flight
import com.example.domain.model.FlightStatus
import androidx.compose.runtime.key
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

@Composable
fun OpenSkyGoogleMapView(
    flights: List<Flight>,
    onFlightSelected: (Flight) -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 120.dp,
    bottomPadding: Dp = 90.dp,
    onSwitchToRadar: (() -> Unit)? = null
) {
    // Default camera center around Spain/Europe (40.4168, -3.7038)
    val defaultSpainCenter = LatLng(40.4168, -3.7038)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultSpainCenter, 5.8f)
    }

    val context = LocalContext.current
    var mapInitializationError by remember { mutableStateOf<String?>(null) }
    var selectedMapFlight by remember { mutableStateOf<Flight?>(null) }
    var currentMapType by remember { mutableStateOf(MapType.NORMAL) }
    var showApiKeyBanner by remember { mutableStateOf(true) }

    val isApiKeyMissingOrPlaceholder = remember {
        val key = BuildConfig.MAPS_API_KEY
        key.isEmpty() || key.contains("Fake") || key.contains("DEFAULT") || key.contains("YOUR_")
    }

    // Try-catch block for Google Map & Google Play Services initialization and error logging
    LaunchedEffect(Unit) {
        try {
            Log.d("OpenSkyGoogleMapView", "Iniciando verificación de Google Maps SDK...")

            val availability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            if (availability != ConnectionResult.SUCCESS) {
                val errorMsg = "Servicios de Google Play no disponibles (Código: $availability)"
                Log.e("OpenSkyGoogleMapView", errorMsg)
                mapInitializationError = errorMsg
            } else {
                MapsInitializer.initialize(context, MapsInitializer.Renderer.LATEST) { renderer ->
                    Log.d("OpenSkyGoogleMapView", "Google Maps SDK cargado correctamente con renderizador: $renderer")
                }
            }

            if (isApiKeyMissingOrPlaceholder) {
                Log.w(
                    "OpenSkyGoogleMapView",
                    "Google Maps API Key no es válida o está ausente. Clave actual: '${BuildConfig.MAPS_API_KEY}'. Habilite 'Maps SDK for Android' en Google Cloud Console."
                )
            }
        } catch (e: Exception) {
            val errorMsg = "Error al inicializar Google Maps SDK: ${e.localizedMessage ?: e.message}"
            Log.e("OpenSkyGoogleMapView", errorMsg, e)
            mapInitializationError = errorMsg
        }
    }

    // Filter flights that have coordinates
    val flightsWithCoords = remember(flights) {
        flights.filter { flight ->
            flight.liveCoordinates != null || flight.status == FlightStatus.ACTIVE
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .testTag("opensky_google_map"),
            cameraPositionState = cameraPositionState,
            contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
            properties = MapProperties(
                mapType = currentMapType,
                isBuildingEnabled = true,
                isIndoorEnabled = false
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                compassEnabled = true,
                mapToolbarEnabled = false
            ),
            onMapClick = {
                selectedMapFlight = null
            }
        ) {
            // Render active plane markers efficiently with native hardware-accelerated markers
            flightsWithCoords.forEach { flight ->
                key(flight.flightIata) {
                    val coords = flight.liveCoordinates
                    val lat = coords?.latitude ?: flight.departure.latitude
                    val lng = coords?.longitude ?: flight.departure.longitude
                    val position = LatLng(lat, lng)
                    val heading = coords?.headingDegrees ?: 0f

                    val isSelected = selectedMapFlight?.flightIata == flight.flightIata

                    val markerState = rememberMarkerState(key = flight.flightIata, position = position)
                    LaunchedEffect(position) {
                        markerState.position = position
                    }

                    Marker(
                        state = markerState,
                        title = "${flight.flightIata} • ${flight.airline.name}",
                        snippet = "${flight.departure.city} (${flight.departure.iataCode}) ➔ ${flight.arrival.city} (${flight.arrival.iataCode})",
                        icon = BitmapDescriptorFactory.defaultMarker(
                            if (isSelected) BitmapDescriptorFactory.HUE_ORANGE else BitmapDescriptorFactory.HUE_YELLOW
                        ),
                        rotation = heading,
                        flat = true,
                        onClick = {
                            selectedMapFlight = flight
                            onFlightSelected(flight)
                            true
                        }
                    )
                }
            }

            // Draw flight path line if a flight is selected
            selectedMapFlight?.let { flight ->
                val depLatLng = LatLng(flight.departure.latitude, flight.departure.longitude)
                val arrLatLng = LatLng(flight.arrival.latitude, flight.arrival.longitude)

                flight.liveCoordinates?.let { live ->
                    val planeLatLng = LatLng(live.latitude, live.longitude)

                    // Path from departure to current position
                    Polyline(
                        points = listOf(depLatLng, planeLatLng),
                        color = Color(0xFF0288D1),
                        width = 8f
                    )

                    // Path from current position to arrival
                    Polyline(
                        points = listOf(planeLatLng, arrLatLng),
                        color = Color(0xFFB0BEC5),
                        width = 5f
                    )
                } ?: run {
                    // Direct route line if live coords not present
                    Polyline(
                        points = listOf(depLatLng, arrLatLng),
                        color = Color(0xFF0288D1),
                        width = 6f
                    )
                }

                // Airport Markers
                key("dep_${flight.departure.iataCode}") {
                    Marker(
                        state = rememberMarkerState(key = "dep_${flight.departure.iataCode}", position = depLatLng),
                        title = "Origen: ${flight.departure.name} (${flight.departure.iataCode})",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                    )
                }

                key("arr_${flight.arrival.iataCode}") {
                    Marker(
                        state = rememberMarkerState(key = "arr_${flight.arrival.iataCode}", position = arrLatLng),
                        title = "Destino: ${flight.arrival.name} (${flight.arrival.iataCode})",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }
            }
        }

        // Top Right Map Controls (Layer Toggle & Center Map)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = topPadding + 8.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = {
                        currentMapType = if (currentMapType == MapType.NORMAL) MapType.SATELLITE else MapType.NORMAL
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Cambiar Tipo de Mapa",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = {
                        cameraPositionState.move(
                            CameraUpdateFactory.newLatLngZoom(defaultSpainCenter, 5.8f)
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Centrar Mapa",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Live OpenSky Radar Badge Top Left
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = topPadding + 8.dp, start = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.85f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF00E676), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "OPENSKY RED LIVE • ${flightsWithCoords.size} AEROARES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                )
            }
        }

        // Map Initialization Error Banner
        mapInitializationError?.let { errorText ->
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding + 48.dp, start = 16.dp, end = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF7F1D1D).copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Error de Inicialización de Google Maps",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (onSwitchToRadar != null) {
                        Surface(
                            onClick = onSwitchToRadar,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "📡 Cambiar a Radar Telemetría",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // API Key Warning Banner if Map Key is Missing or Placeholder
        if (isApiKeyMissingOrPlaceholder && showApiKeyBanner) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding + 48.dp, start = 16.dp, end = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E293B).copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Configuración de Google Maps API",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        IconButton(
                            onClick = { showApiKeyBanner = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Google Maps requiere una clave 'MAPS_API_KEY' activa con 'Maps SDK for Android' habilitado en Google Cloud. Sin ella el mapa se muestra gris.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onSwitchToRadar != null) {
                            Surface(
                                onClick = onSwitchToRadar,
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "📡 Usar Radar Telemetría",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { showApiKeyBanner = false },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Entendido",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Aircraft Detail Floating Card
        AnimatedVisibility(
            visible = selectedMapFlight != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
        ) {
            selectedMapFlight?.let { flight ->
                MapSelectedFlightCard(
                    flight = flight,
                    onClose = { selectedMapFlight = null },
                    onOpenDetail = { onFlightSelected(flight) }
                )
            }
        }
    }
}

@Composable
private fun PlaneMarkerBadge(
    callsign: String,
    heading: Float,
    isSelected: Boolean,
    status: FlightStatus
) {
    val planeColor = when {
        isSelected -> Color(0xFFFF9800) // Vibrant Amber Orange for selected
        status == FlightStatus.ACTIVE -> Color(0xFFFFD54F) // OpenSky signature yellow aircraft
        status == FlightStatus.LANDED -> Color(0xFF4CAF50)
        else -> Color(0xFF9E9E9E)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Callsign Tag
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isSelected) Color(0xFF000000) else Color(0xCC0F172A),
            shadowElevation = if (isSelected) 6.dp else 2.dp
        ) {
            Text(
                text = callsign,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isSelected) Color(0xFFFF9800) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                ),
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Airplane Icon rotated by Heading
        Surface(
            shape = CircleShape,
            color = if (isSelected) Color.White else Color(0xFF0F172A).copy(alpha = 0.9f),
            shadowElevation = 4.dp,
            modifier = Modifier.size(if (isSelected) 36.dp else 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.AirplanemodeActive,
                    contentDescription = callsign,
                    tint = planeColor,
                    modifier = Modifier
                        .size(if (isSelected) 22.dp else 18.dp)
                        .rotate(heading - 90f) // Material airplane icon points right/up by default
                )
            }
        }
    }
}

@Composable
private fun AirportMarkerBadge(
    iataCode: String,
    isOrigin: Boolean
) {
    val badgeColor = if (isOrigin) Color(0xFF00C853) else Color(0xFFD50000)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeColor,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = iataCode,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
        }
    }
}

@Composable
private fun MapSelectedFlightCard(
    flight: Flight,
    onClose: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Top Row Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = flight.flightIata,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = flight.airline.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Origin -> Destination Route
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = flight.departure.city,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${flight.departure.iataCode} • ${flight.departure.scheduledTime}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = flight.arrival.city,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${flight.arrival.iataCode} • ${flight.arrival.scheduledTime}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }

            // Telemetry snippet if active
            flight.liveCoordinates?.let { live ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Alt: ${live.altitudeMeters.toInt()}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Text(
                            text = "Vel: ${live.speedKmh.toInt()}km/h",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Text(
                            text = "Rumbo: ${live.headingDegrees.toInt()}°",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                onClick = onOpenDetail,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ver detalles completos del vuelo",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
