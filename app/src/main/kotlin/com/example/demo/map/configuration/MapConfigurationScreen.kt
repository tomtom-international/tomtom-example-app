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

package com.example.demo.map.configuration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.application.common.ui.FixedHeightDemoBottomSheet
import com.example.application.common.ui.isDeviceInLandscape
import com.example.demo.DemoMap
import com.example.demo.DemoViewModel
import com.example.demo.ui.LoadingOverlay
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.map.display.camera.CameraTrackingMode
import com.tomtom.sdk.map.display.camera.InitialCameraOptions
import com.tomtom.sdk.map.display.compose.model.GesturesConfig
import com.tomtom.sdk.map.display.compose.nodes.Traffic
import com.tomtom.sdk.map.display.compose.state.MapViewState
import com.tomtom.sdk.map.display.compose.state.TrafficState
import com.tomtom.sdk.map.display.compose.state.rememberMapViewState
import com.tomtom.sdk.map.display.compose.state.rememberTrafficState
import com.tomtom.sdk.map.display.gesture.GestureType
import com.tomtom.sdk.map.display.style.StandardStyles
import com.tomtom.sdk.map.display.style.StyleMode
import kotlin.time.Duration

/**
 * Demonstrates map configuration: the map starts over the Alps with custom camera options and the
 * dark driving style. Switches toggle hill shading, the traffic flow and incident layers, and a
 * gesture exclusion that makes the map ignore panning while zooming. Tapping a traffic incident
 * shows its cause and delay in a snackbar.
 */
@Composable
fun MapConfigurationScreen(
    demoViewModel: DemoViewModel,
    modifier: Modifier = Modifier,
    mapConfigurationViewModel: MapConfigurationViewModel = viewModel(),
) {
    val isDeviceInLandscape = isDeviceInLandscape()
    val mapUiState by demoViewModel.mapUiState.collectAsStateWithLifecycle()
    val mapDisplayInfrastructure by demoViewModel.mapDisplayInfrastructureFlow.collectAsStateWithLifecycle()

    val mapViewState = rememberMapViewState(
        initialCameraOptions = InitialCameraOptions.LocationBased(
            position = INNSBRUCK,
            zoom = ZOOM,
            tilt = TILT,
            rotation = ROTATION,
            fieldOfView = FIELD_OF_VIEW,
        ),
        initialStyle = StandardStyles.TomTomOrbisMaps.DRIVING,
    ) {
        // Optional configuration block. For example:

        // Disable camera tracking.
        cameraState.trackingMode = CameraTrackingMode.None

        // Set the dark style mode.
        styleState.styleMode = StyleMode.DARK

        // Define safe area padding around the map.
        safeArea = PaddingValues(PADDING)
    }

    val trafficState = rememberTrafficState(
        showTrafficFlow = true,
    )

    var isHillShadingShown by rememberSaveable { mutableStateOf(true) }
    SideEffect {
        if (isHillShadingShown) {
            mapViewState.styleState.showHillShading = true
        } else {
            mapViewState.styleState.showHillShading = false
        }
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val tappedIncident by mapConfigurationViewModel.tappedIncident.collectAsStateWithLifecycle()
    LaunchedEffect(tappedIncident) {
        tappedIncident?.let { incident ->
            val cause = incident.descriptions.firstOrNull()?.cause
                ?: context.getString(R.string.demo_map_configuration_traffic_incident_fallback_cause)
            val message = if (incident.delay > Duration.ZERO) {
                context.getString(
                    R.string.demo_map_configuration_traffic_incident_cause_with_delay,
                    cause,
                    incident.delay.inWholeMinutes,
                )
            } else {
                cause
            }
            snackbarHostState.showSnackbar(message)
            mapConfigurationViewModel.onTappedIncidentShown()
        }
    }

    Box(modifier = modifier) {
        DemoMap(
            mapUiState = mapUiState,
            mapDisplayInfrastructure = mapDisplayInfrastructure,
            isDeviceInLandscape = isDeviceInLandscape,
            mapViewState = mapViewState,
        ) {
            Traffic(
                state = trafficState,
                onTrafficIncidentClick = { trafficIncidents, _ ->
                    mapConfigurationViewModel.onTrafficIncidentClick(trafficIncidents)
                },
            )
        }

        LaunchedEffect(Unit) {
            demoViewModel.updateSafeAreaTopPadding(0)
        }

        LoadingOverlay(isLoading = mapUiState.isLoading)

        BottomPanel(
            isDeviceInLandscape = isDeviceInLandscape,
            mapViewState = mapViewState,
            trafficState = trafficState,
            isHillShadingShown = isHillShadingShown,
            onHillShadingShownChange = { isShown -> isHillShadingShown = isShown },
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun BottomPanel(
    isDeviceInLandscape: Boolean,
    mapViewState: MapViewState,
    trafficState: TrafficState,
    isHillShadingShown: Boolean,
    onHillShadingShownChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetPeekHeight = remember { 256.dp }
    val isPanningExcludedWhileZooming = mapViewState.gestureState.config
        .exclusions[GestureType.Move]
        ?.contains(GestureType.Scale) == true

    FixedHeightDemoBottomSheet(
        sheetPeekHeight = sheetPeekHeight,
        modifier = modifier,
        isDeviceInLandscape = isDeviceInLandscape,
    ) {
        LabeledSwitchRow(label = stringResource(R.string.demo_map_configuration_hill_shading_label)) {
            Switch(
                checked = isHillShadingShown,
                onCheckedChange = onHillShadingShownChange,
            )
        }
        LabeledSwitchRow(label = stringResource(R.string.demo_map_configuration_traffic_flow_label)) {
            Switch(
                checked = trafficState.showTrafficFlow,
                onCheckedChange = { isVisible ->
                    if (isVisible) {
                        trafficState.showTrafficFlow = true
                    } else {
                        trafficState.showTrafficFlow = false
                    }
                },
            )
        }
        LabeledSwitchRow(label = stringResource(R.string.demo_map_configuration_traffic_incidents_label)) {
            Switch(
                checked = trafficState.showTrafficIncidents,
                onCheckedChange = { isVisible ->
                    if (isVisible) {
                        trafficState.showTrafficIncidents = true
                    } else {
                        trafficState.showTrafficIncidents = false
                    }
                },
            )
        }
        LabeledSwitchRow(label = stringResource(R.string.demo_map_configuration_gesture_exclusion_label)) {
            Switch(
                checked = isPanningExcludedWhileZooming,
                onCheckedChange = { isExcluded ->
                    if (isExcluded) {
                        mapViewState.gestureState.config = GesturesConfig {
                            exclusions = mapOf(
                                GestureType.Move to setOf(GestureType.Scale),
                            )
                        }
                    } else {
                        mapViewState.gestureState.config = GesturesConfig {
                            exclusions = mapOf(
                                GestureType.Move to setOf(),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun LabeledSwitchRow(
    label: String,
    modifier: Modifier = Modifier,
    switch: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
        switch()
    }
}

private val INNSBRUCK = GeoPoint(latitude = 47.2692, longitude = 11.4041)
private val PADDING = 16.dp
private const val ZOOM = 10.0
private const val TILT = 45.0
private const val ROTATION = 25.0
private const val FIELD_OF_VIEW = 45.0
