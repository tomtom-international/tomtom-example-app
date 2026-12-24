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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.application.common.ui.rememberPinMarkerProperties
import com.tomtom.sdk.map.display.compose.TomTomMapComposable
import com.tomtom.sdk.map.display.compose.model.MarkerData
import com.tomtom.sdk.map.display.compose.nodes.Marker
import com.tomtom.sdk.map.display.compose.nodes.MarkerEntry
import com.tomtom.sdk.map.display.compose.nodes.Markers

/**
 * Shows all POI places of the demo through a single `Markers` composable and reports which place
 * the user clicked.
 */
@Composable
@TomTomMapComposable
fun PoiMarkers(
    places: List<MarkerPlace>,
    onPlaceClick: (MarkerPlace) -> Unit,
) {
    Markers(
        markers = places.map { place ->
            MarkerEntry(
                markerId = place.markerId,
                data = MarkerData(geoPoint = place.geoPoint),
                properties = rememberPinMarkerProperties(place.iconRes),
            )
        },
        onClick = { markerId ->
            places.firstOrNull { it.markerId == markerId }?.let(onPlaceClick)
        },
    )
}

/**
 * Shows the TomTom office as a single marker that opens its name label on a long click. Through
 * [isShown], the demo removes the marker from the composition while its label is open.
 */
@Composable
@TomTomMapComposable
fun OfficeMarker(
    place: MarkerPlace,
    isShown: Boolean,
    onLongClick: () -> Unit,
) {
    if (isShown) {
        Marker(
            data = MarkerData(geoPoint = place.geoPoint),
            properties = rememberPinMarkerProperties(place.iconRes, place.pinRes),
            onLongClick = onLongClick,
        )
    }
}

/**
 * Shows a parking marker that the demo hides and shows again through [isVisible].
 */
@Composable
@TomTomMapComposable
fun ParkingMarker(
    place: MarkerPlace,
    isVisible: Boolean,
) {
    Marker(
        data = MarkerData(geoPoint = place.geoPoint),
        properties = rememberPinMarkerProperties(place.iconRes, place.pinRes),
        isVisible = isVisible,
    )
}
