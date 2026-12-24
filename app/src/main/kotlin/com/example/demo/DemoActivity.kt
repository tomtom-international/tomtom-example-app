/*
Copyright 2026 TomTom International BV.

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/

package com.example.demo

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.example.Destination
import com.example.Destination.ChildActivityDestination
import com.example.Destination.ChildActivityDestination.AutocompleteDestination
import com.example.Destination.ChildActivityDestination.EvSearchDestination
import com.example.Destination.ChildActivityDestination.ManualMapManagementDestination
import com.example.Destination.ChildActivityDestination.MapConfigurationDestination
import com.example.Destination.ChildActivityDestination.MarkersDestination
import com.example.Destination.ChildActivityDestination.PoiAlongRouteDestination
import com.example.Destination.ChildActivityDestination.PoiDetailsDestination
import com.example.Destination.ChildActivityDestination.PoiSearchAreaDestination
import com.example.Destination.ChildActivityDestination.RoutePlanningDestination
import com.example.Destination.ChildActivityDestination.RouteWithTimingDestination
import com.example.Destination.ChildActivityDestination.RoutingWithWaypointsDestination
import com.example.Destination.ChildActivityDestination.SimpleMapDestination
import com.example.Destination.ChildActivityDestination.UserLocationDestination
import com.example.MainActivity.Companion.DESTINATION_KEY
import com.example.application.common.MARKERS_ZOOM_PADDING_DP
import com.example.application.common.ui.ErrorSnackbarHost
import com.example.application.common.ui.safeAreaStartPadding
import com.example.application.ui.theme.NavSdkExampleTheme
import com.example.demo.map.configuration.MapConfigurationScreen
import com.example.demo.map.manualmapmanagement.ManualMapManagementScreen
import com.example.demo.map.markers.MarkersScreen
import com.example.demo.map.simplemap.SimpleMapScreen
import com.example.demo.map.userlocation.UserLocationScreen
import com.example.demo.routing.routeplanning.RoutePlanningScreen
import com.example.demo.routing.routewithtiming.RouteWithTimingScreen
import com.example.demo.routing.routingwithwaypoints.RoutingWithWaypointsScreen
import com.example.demo.search.area.PoiSearchAreaScreen
import com.example.demo.search.autocomplete.AutocompleteScreen
import com.example.demo.search.ev.EvSearchScreen
import com.example.demo.search.poialongroute.PoiAlongRouteScreen
import com.example.demo.search.poidetails.PoiDetailsScreen
import com.tomtom.sdk.init.TomTomSdk
import com.tomtom.sdk.map.display.camera.CameraOptions
import com.tomtom.sdk.map.display.camera.CameraTrackingMode
import com.tomtom.sdk.map.display.compose.TomTomMap
import com.tomtom.sdk.map.display.compose.TomTomMapComposable
import com.tomtom.sdk.map.display.compose.model.GesturesConfig
import com.tomtom.sdk.map.display.compose.model.MapDisplayInfrastructure
import com.tomtom.sdk.map.display.compose.state.MapViewState
import kotlinx.serialization.json.Json

/**
 * Base Activity with shared map scaffolding used by the demos.
 */
class DemoActivity : ComponentActivity() {
    private val viewModel: DemoViewModel by viewModels(extrasProducer = {
        MutableCreationExtras().apply {
            set(DemoViewModel.NAVIGATION_KEY, TomTomSdk.navigation)
        }
    }) { DemoViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        actionBar?.hide()
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val destination = intent.extras?.getString(DESTINATION_KEY)?.let {
            Json.decodeFromString(ChildActivityDestination.serializer(), it)
        }

        setContent {
            NavSdkExampleTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.navigationBars,
                ) { innerPadding ->
                    DemoScreen(viewModel, destination, innerPadding)
                }
            }
        }
    }
}

@Composable
private fun DemoScreen(
    demoViewModel: DemoViewModel,
    destination: Destination?,
    innerPadding: PaddingValues,
) {
    Box(
        modifier = Modifier
            .padding(innerPadding),
    ) {
        when (destination) {
            is RoutePlanningDestination -> RoutePlanningScreen(demoViewModel = demoViewModel)
            is RoutingWithWaypointsDestination -> RoutingWithWaypointsScreen(demoViewModel = demoViewModel)
            is RouteWithTimingDestination -> RouteWithTimingScreen(demoViewModel = demoViewModel)
            is EvSearchDestination -> EvSearchScreen(demoViewModel = demoViewModel)
            is PoiAlongRouteDestination -> PoiAlongRouteScreen(demoViewModel = demoViewModel)
            is AutocompleteDestination -> AutocompleteScreen(demoViewModel = demoViewModel)
            is PoiSearchAreaDestination -> PoiSearchAreaScreen(demoViewModel = demoViewModel)
            is PoiDetailsDestination -> PoiDetailsScreen(demoViewModel = demoViewModel)
            is MapConfigurationDestination -> MapConfigurationScreen(demoViewModel = demoViewModel)
            is UserLocationDestination -> UserLocationScreen(demoViewModel = demoViewModel)
            is ManualMapManagementDestination -> ManualMapManagementScreen(demoViewModel = demoViewModel)
            is MarkersDestination -> MarkersScreen(demoViewModel = demoViewModel)
            is SimpleMapDestination -> SimpleMapScreen()
            else -> { /* Null (navigation not yet resolved) or a Destination not routed through this activity. */ }
        }

        ErrorSnackbarHost(
            errorStateFlow = demoViewModel.errorState,
            modifier = Modifier.align(Alignment.BottomCenter),
            onErrorShown = { demoViewModel.clearErrorState() },
        )
    }
}

@Composable
fun DemoMap(
    mapUiState: DemoMapUiState,
    mapDisplayInfrastructure: MapDisplayInfrastructure,
    isDeviceInLandscape: Boolean,
    modifier: Modifier = Modifier,
    cameraOptions: CameraOptions? = null,
    zoomToAllMarkers: Boolean = false,
    disableGestures: Boolean = false,
    mapViewState: MapViewState,
    onMapReady: () -> Unit = { },
    content:
        @Composable
        @TomTomMapComposable () -> Unit = { },
) {
    val localDensity = LocalDensity.current
    mapViewState.safeArea = PaddingValues(
        start = safeAreaStartPadding(isDeviceInLandscape),
        bottom = localDensity.run { mapUiState.safeAreaBottomPadding.toDp() },
        top = localDensity.run { mapUiState.safeAreaTopPadding.toDp() },
    )

    if (disableGestures) {
        mapViewState.gestureState.config = GesturesConfig {
            isMultiPointerPanEnabled = false
            isRotationEnabled = false
            isScrollEnabled = false
            isTiltEnabled = false
            isZoomEnabled = false
        }
    }

    LaunchedEffect(zoomToAllMarkers) {
        mapViewState.cameraState.zoomToAllMarkers(padding = MARKERS_ZOOM_PADDING_DP)
    }

    LaunchedEffect(cameraOptions) {
        cameraOptions?.let { mapViewState.cameraState.animateCamera(it) }
    }

    TomTomMap(
        modifier = modifier,
        infrastructure = mapDisplayInfrastructure,
        state = mapViewState,
        onMapReady = onMapReady,
        content = content,
    )
}

@Stable
data class DemoMapUiState(
    val isLoading: Boolean = false,
    val safeAreaTopPadding: Int = 0,
    val safeAreaBottomPadding: Int = 0,
    val cameraTrackingMode: CameraTrackingMode = CameraTrackingMode.None,
)
