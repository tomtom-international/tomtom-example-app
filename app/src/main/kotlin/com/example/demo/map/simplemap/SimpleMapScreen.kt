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

package com.example.demo.map.simplemap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.tomtom.sdk.init.TomTomSdk
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.map.display.MapLocationInfrastructure
import com.tomtom.sdk.map.display.camera.InitialCameraOptions
import com.tomtom.sdk.map.display.compose.TomTomMap
import com.tomtom.sdk.map.display.compose.model.MapDisplayInfrastructure
import com.tomtom.sdk.map.display.compose.state.rememberMapViewState

private val TOMTOM_AMSTERDAM_OFFICE = GeoPoint(latitude = 52.3772449, longitude = 4.9097159)
private const val INITIAL_CAMERA_ZOOM = 12.0

@Composable
fun SimpleMapScreen() {
    val initialCameraOptions: InitialCameraOptions = remember {
        InitialCameraOptions.LocationBased(
            position = TOMTOM_AMSTERDAM_OFFICE,
            zoom = INITIAL_CAMERA_ZOOM,
        )
    }
    val mapDisplayInfrastructure = remember {
        MapDisplayInfrastructure(
            sdkContext = TomTomSdk.sdkContext,
        ) {
            locationInfrastructure = MapLocationInfrastructure {
                locationProvider = TomTomSdk.locationProvider
            }
        }
    }
    val mapViewState = rememberMapViewState(initialCameraOptions = initialCameraOptions)

    TomTomMap(
        state = mapViewState,
        infrastructure = mapDisplayInfrastructure,
    )
}
