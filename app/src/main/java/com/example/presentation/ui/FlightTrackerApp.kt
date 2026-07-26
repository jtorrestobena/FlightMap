package com.example.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplaneTicket
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Flight
import com.example.presentation.mvi.FlightIntent
import com.example.presentation.mvi.FlightUiEffect
import com.example.presentation.mvi.NavigationTab
import com.example.presentation.ui.components.ExpressiveFloatingFilterToolbar
import com.example.presentation.ui.components.ExpressiveFloatingHeaderBar
import com.example.presentation.ui.components.ExpressiveFloatingNavigationBar
import com.example.presentation.ui.components.ExpressiveFloatingSuggestionsBar
import com.example.presentation.ui.components.FlightCard
import com.example.presentation.ui.components.FlightDetailBottomSheet
import com.example.presentation.ui.components.FlightRadarCanvas
import com.example.presentation.ui.components.OpenSkyGoogleMapView
import com.example.presentation.viewmodel.FlightViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightTrackerApp(
    viewModel: FlightViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Collect single-shot effects
    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is FlightUiEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is FlightUiEffect.FlightSelected -> {
                    // Flight detail opened
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            val focusManager = LocalFocusManager.current
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            val topContentPadding = if (uiState.activeTab == NavigationTab.LIVE_FLIGHTS) {
                statusBarTop + 260.dp
            } else {
                statusBarTop + 90.dp
            }
            val bottomContentPadding = navBarBottom + 85.dp

            val quickSuggestions = remember {
                listOf(
                    "Madrid",
                    "Barcelona",
                    "Sevilla",
                    "Valencia",
                    "Roma",
                    "Londres",
                    "París",
                    "Tokio",
                    "Málaga",
                    "Bilbao",
                    "Iberia",
                    "Vueling"
                )
            }

            // Layer 1: Full-screen Scrollable Content
            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState.activeTab) {
                    NavigationTab.LIVE_FLIGHTS -> {
                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (uiState.filteredFlights.isEmpty()) {
                            EmptyStateView(
                                message = if (uiState.searchQuery.isNotEmpty())
                                    "No se encontraron vuelos para \"${uiState.searchQuery}\""
                                else
                                    "No hay vuelos disponibles en este filtro.",
                                onReset = {
                                    viewModel.processIntent(FlightIntent.SearchQueryChanged(""))
                                    viewModel.processIntent(FlightIntent.StatusFilterSelected(null))
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    top = topContentPadding,
                                    bottom = bottomContentPadding,
                                    start = 16.dp,
                                    end = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = uiState.filteredFlights,
                                    key = { it.flightIata }
                                ) { flight ->
                                    AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn() + slideInVertically()
                                    ) {
                                        FlightCard(
                                            flight = flight,
                                            onClick = { viewModel.processIntent(FlightIntent.SelectFlight(flight)) },
                                            onToggleFavorite = { viewModel.processIntent(FlightIntent.ToggleFavorite(flight)) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    NavigationTab.RADAR_MAP -> {
                        var useGoogleMapsView by remember { mutableStateOf(true) }

                        if (useGoogleMapsView) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OpenSkyGoogleMapView(
                                    flights = uiState.flights,
                                    onFlightSelected = { flight ->
                                        viewModel.processIntent(FlightIntent.SelectFlight(flight))
                                    },
                                    onSwitchToRadar = {
                                        useGoogleMapsView = false
                                    },
                                    topPadding = statusBarTop + 105.dp,
                                    bottomPadding = navBarBottom + 85.dp,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // View Mode Switcher Floating Pill (placed right below top flight tracker header bar)
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = statusBarTop + 62.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                    shadowElevation = 6.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { useGoogleMapsView = true },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (useGoogleMapsView) MaterialTheme.colorScheme.primary else Color.Transparent
                                        ) {
                                            Text(
                                                text = "🗺️ Mapa OpenSky",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (useGoogleMapsView) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        Surface(
                                            onClick = { useGoogleMapsView = false },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (!useGoogleMapsView) MaterialTheme.colorScheme.primary else Color.Transparent
                                        ) {
                                            Text(
                                                text = "📡 Telemetría Radar",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (!useGoogleMapsView) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val primaryActive = uiState.flights.firstOrNull { it.status == com.example.domain.model.FlightStatus.ACTIVE } ?: uiState.flights.firstOrNull()
                            if (primaryActive != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            top = topContentPadding,
                                            bottom = bottomContentPadding,
                                            start = 16.dp,
                                            end = 16.dp
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Monitor de Radar Aéreo",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = "Visualización de telemetría y trayectoria",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }

                                        Surface(
                                            onClick = { useGoogleMapsView = true },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Ver Mapa",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    FlightRadarCanvas(flight = primaryActive)

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                        text = "Vuelos Activos Detectados (${uiState.flights.count { it.status == com.example.domain.model.FlightStatus.ACTIVE }})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(uiState.flights.filter { it.status == com.example.domain.model.FlightStatus.ACTIVE }) { activeFlight ->
                                            FlightCard(
                                                flight = activeFlight,
                                                onClick = { viewModel.processIntent(FlightIntent.SelectFlight(activeFlight)) },
                                                onToggleFavorite = { viewModel.processIntent(FlightIntent.ToggleFavorite(activeFlight)) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                EmptyStateView(message = "No hay aeronaves en radar activo")
                            }
                        }
                    }

                    NavigationTab.FAVORITES -> {
                        if (uiState.favorites.isEmpty()) {
                            EmptyStateView(
                                message = "No tienes vuelos guardados en tus favoritos.\nToca el icono de corazón en cualquier vuelo para guardarlo.",
                                icon = Icons.Default.Favorite
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    top = topContentPadding,
                                    bottom = bottomContentPadding,
                                    start = 16.dp,
                                    end = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = uiState.favorites,
                                    key = { "fav_${it.flightIata}" }
                                ) { favFlight ->
                                    FlightCard(
                                        flight = favFlight,
                                        onClick = { viewModel.processIntent(FlightIntent.SelectFlight(favFlight)) },
                                        onToggleFavorite = { viewModel.processIntent(FlightIntent.ToggleFavorite(favFlight)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Layer 2: Floating Top Controls Overlay with Frosted Glass Blur Backdrop
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                // Top Blurred Scrim Background to soften items scrolling behind (only on list views)
                if (uiState.activeTab != NavigationTab.RADAR_MAP) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(topContentPadding)
                            .blur(16.dp)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    ExpressiveFloatingHeaderBar(
                        totalFlightsCount = uiState.flights.size,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.processIntent(FlightIntent.RefreshFlights) }
                    )

                    if (uiState.activeTab == NavigationTab.LIVE_FLIGHTS) {
                        // Translucent Search Input Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                            tonalElevation = 4.dp
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { query ->
                                    viewModel.processIntent(FlightIntent.SearchQueryChanged(query))
                                },
                                placeholder = { Text("Nº vuelo o ciudad...") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar")
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.processIntent(FlightIntent.SearchQueryChanged("")) }) {
                                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Limpiar")
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        viewModel.processIntent(FlightIntent.SearchQueryChanged(uiState.searchQuery))
                                    }
                                ),
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_text_field")
                            )
                        }

                        // Expressive Floating Quick Search Suggestions Bar
                        ExpressiveFloatingSuggestionsBar(
                            suggestions = quickSuggestions,
                            currentQuery = uiState.searchQuery,
                            onSuggestionClicked = { newQuery ->
                                viewModel.processIntent(FlightIntent.SearchQueryChanged(newQuery))
                            }
                        )

                        // Expressive Floating Status Filter Toolbar
                        ExpressiveFloatingFilterToolbar(
                            selectedStatus = uiState.selectedStatusFilter,
                            onStatusSelected = { status ->
                                viewModel.processIntent(FlightIntent.StatusFilterSelected(status))
                            }
                        )
                    }
                }
            }

            // Layer 3: Floating Bottom Navigation Bar Overlay with Blur Scrim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                // Bottom Blurred Scrim Background
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(100.dp)
                        .blur(16.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                )
                            )
                        )
                )

                ExpressiveFloatingNavigationBar(
                    activeTab = uiState.activeTab,
                    favoritesCount = uiState.favorites.size,
                    isRefreshing = uiState.isRefreshing,
                    onTabSelected = { tab -> viewModel.processIntent(FlightIntent.SelectTab(tab)) },
                    onRefreshRequested = { viewModel.processIntent(FlightIntent.RefreshFlights) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }
    }

    // Modal Bottom Sheet for selected flight details
    uiState.selectedFlight?.let { flight ->
        FlightDetailBottomSheet(
            flight = flight,
            sheetState = sheetState,
            onDismiss = { viewModel.processIntent(FlightIntent.SelectFlight(null)) },
            onToggleFavorite = { viewModel.processIntent(FlightIntent.ToggleFavorite(flight)) }
        )
    }
}

@Composable
private fun EmptyStateView(
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.AirplaneTicket,
    onReset: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (onReset != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    onClick = onReset,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "Restablecer Filtros",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
