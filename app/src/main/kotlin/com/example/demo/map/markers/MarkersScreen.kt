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

package com.example.demo.map.markers

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.application.common.TOMTOM_AMSTERDAM_OFFICE
import com.example.application.common.extension.toPx
import com.example.application.common.ui.FixedHeightBottomSheet
import com.example.application.common.ui.isDeviceInLandscape
import com.example.application.common.ui.safeAreaStartPadding
import com.example.demo.DemoViewModel
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.map.display.camera.InitialCameraOptions
import com.tomtom.sdk.map.display.compose.TomTomMap
import com.tomtom.sdk.map.display.compose.model.MarkerData
import com.tomtom.sdk.map.display.compose.nodes.Marker
import com.tomtom.sdk.map.display.compose.properties.MarkerProperties
import com.tomtom.sdk.map.display.compose.state.MapViewState
import com.tomtom.sdk.map.display.compose.state.rememberMapViewState
import com.tomtom.sdk.map.display.image.ImageFactory
import kotlin.math.roundToInt

private const val MARKERS_CAMERA_ZOOM = 15.0
private val SHEET_PEEK_HEIGHT = 256.dp

/**
 * Markers demo. It shows a group of POI markers, a marker that reacts to a long click, a marker
 * that can be hidden, and a label anchored to the place of the selected marker.
 */
@Composable
fun MarkersScreen(
    demoViewModel: DemoViewModel,
    modifier: Modifier = Modifier,
) {
    val isDeviceInLandscape = isDeviceInLandscape()
    val mapUiState by demoViewModel.mapUiState.collectAsStateWithLifecycle()
    val mapDisplayInfrastructure by demoViewModel.mapDisplayInfrastructureFlow.collectAsStateWithLifecycle()
    val mapViewState = rememberMapViewState(
        initialCameraOptions = InitialCameraOptions.LocationBased(
            position = TOMTOM_AMSTERDAM_OFFICE,
            zoom = MARKERS_CAMERA_ZOOM,
        ),
    )

    var selectedPlace by remember { mutableStateOf<MarkerPlace?>(null) }
    var isParkingMarkerVisible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        demoViewModel.updateSafeAreaTopPadding(0)
    }

    val localDensity = LocalDensity.current
    mapViewState.safeArea = PaddingValues(
        start = safeAreaStartPadding(isDeviceInLandscape),
        bottom = localDensity.run { mapUiState.safeAreaBottomPadding.toDp() },
        top = localDensity.run { mapUiState.safeAreaTopPadding.toDp() },
    )

    val amsterdam = GeoPoint(latitude = 52.377956, longitude = 4.902194)
    val markerData = remember { MarkerData(geoPoint = amsterdam) }

    val markerProperties = remember {
        MarkerProperties(
            pinImage = ImageFactory.fromResource(R.drawable.tt_pin),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        TomTomMap(
            infrastructure = mapDisplayInfrastructure,
            state = mapViewState,
        ) {
            PoiMarkers(
                places = POI_PLACES,
                onPlaceClick = { place -> selectedPlace = place },
            )
            OfficeMarker(
                place = OFFICE_PLACE,
                isShown = selectedPlace != OFFICE_PLACE,
                onLongClick = { selectedPlace = OFFICE_PLACE },
            )
            ParkingMarker(
                place = PARKING_PLACE,
                isVisible = isParkingMarkerVisible,
            )
            Marker(
                data = markerData,
                properties = markerProperties,
            )
        }

        MarkerLabel(
            mapViewState = mapViewState,
            position = selectedPlace?.geoPoint,
            text = selectedPlace?.let { stringResource(it.nameRes) }.orEmpty(),
            onDismiss = { selectedPlace = null },
        )

        BottomPanel(
            isParkingMarkerVisible = isParkingMarkerVisible,
            onParkingMarkerVisibilityChange = { isVisible -> isParkingMarkerVisible = isVisible },
            onSafeAreaBottomPaddingUpdate = { bottomPadding ->
                demoViewModel.updateSafeAreaBottomPadding(bottomPadding)
            },
            isDeviceInLandscape = isDeviceInLandscape,
        )
    }
}

@Composable
private fun MarkerLabel(
    mapViewState: MapViewState,
    position: GeoPoint?,
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cameraState = mapViewState.cameraState.data
    val labelOffset by produceState(
        initialValue = Offset.Unspecified,
        key1 = position,
        key2 = cameraState,
    ) {
        value = position
            ?.let { mapViewState.getScreenOffsetForGeoPoint(it) }
            ?: Offset.Unspecified
    }

    val anchor = labelOffset
    if (position != null && anchor.isFinite) {
        var labelWidth by remember { mutableIntStateOf(0) }
        var labelHeight by remember { mutableIntStateOf(0) }

        Box(
            modifier = modifier
                .offset {
                    IntOffset(
                        x = (anchor.x - labelWidth / 2).roundToInt(),
                        y = (anchor.y - labelHeight).roundToInt(),
                    )
                }
                .onGloballyPositioned {
                    labelWidth = it.size.width
                    labelHeight = it.size.height
                }
                .background(color = MaterialTheme.colorScheme.surface)
                .clickable { onDismiss() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(text = text)
        }
    }
}

@Composable
private fun BottomPanel(
    isParkingMarkerVisible: Boolean,
    onParkingMarkerVisibilityChange: (Boolean) -> Unit,
    onSafeAreaBottomPaddingUpdate: (Int) -> Unit,
    isDeviceInLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val localDensity = LocalDensity.current

    LaunchedEffect(Unit) {
        if (isDeviceInLandscape) {
            onSafeAreaBottomPaddingUpdate(0)
        } else {
            onSafeAreaBottomPaddingUpdate(SHEET_PEEK_HEIGHT.toPx(localDensity))
        }
    }

    FixedHeightBottomSheet(
        sheetPeekHeight = SHEET_PEEK_HEIGHT,
        isDeviceInLandscape = isDeviceInLandscape,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(top = 32.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.demo_markers_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 2.dp),
            )
            Text(
                text = stringResource(R.string.demo_markers_instructions),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            SwitchRow(
                textRes = R.string.demo_markers_parking_visibility,
                checked = isParkingMarkerVisible,
                onCheckedChange = onParkingMarkerVisibilityChange,
            )
        }
    }
}

@Composable
private fun SwitchRow(
    @StringRes textRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
