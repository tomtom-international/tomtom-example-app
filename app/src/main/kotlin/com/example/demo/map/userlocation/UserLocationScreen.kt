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

package com.example.demo.map.userlocation

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.application.common.TOMTOM_AMSTERDAM_OFFICE
import com.example.application.common.ui.FixedHeightDemoBottomSheet
import com.example.application.common.ui.isDeviceInLandscape
import com.example.demo.DemoMap
import com.example.demo.DemoViewModel
import com.example.demo.ui.LoadingOverlay
import com.tomtom.sdk.location.GeoLocation
import com.tomtom.sdk.map.display.camera.CameraOptions
import com.tomtom.sdk.map.display.camera.InitialCameraOptions
import com.tomtom.sdk.map.display.compose.nodes.CurrentLocationMarker
import com.tomtom.sdk.map.display.compose.properties.CurrentLocationMarkerProperties
import com.tomtom.sdk.map.display.compose.state.rememberMapViewState
import com.tomtom.sdk.map.display.location.LocationMarkerOptions

/**
 * Demonstrates the user location APIs: the map shows the user location marker, and a button reads
 * the current location from the map, shows whether it is in the visible area, and centers the
 * camera on it.
 */
@Composable
fun UserLocationScreen(
    demoViewModel: DemoViewModel,
    modifier: Modifier = Modifier,
    userLocationViewModel: UserLocationViewModel = viewModel(),
) {
    val isDeviceInLandscape = isDeviceInLandscape()
    val mapUiState by demoViewModel.mapUiState.collectAsStateWithLifecycle()
    val mapDisplayInfrastructure by demoViewModel.mapDisplayInfrastructureFlow.collectAsStateWithLifecycle()
    val mapViewState = rememberMapViewState(
        initialCameraOptions = InitialCameraOptions.LocationBased(
            position = TOMTOM_AMSTERDAM_OFFICE,
        ),
    )
    val context = LocalContext.current

    var hasLocationPermission by remember { mutableStateOf(hasLocationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grantedPermissions ->
        hasLocationPermission = grantedPermissions.values.any { isGranted -> isGranted }
    }
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            userLocationViewModel.startLocationProvider()
        } else {
            permissionLauncher.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
        }
    }

    var cameraOptions by remember { mutableStateOf<CameraOptions?>(null) }
    var locationStatusText by remember { mutableStateOf<String?>(null) }

    val onCheckLocationClick: () -> Unit = {
        val isLocationInVisibleArea = mapViewState.locationState.isCurrentLocationInMapBoundingBox()
        val currentLocation: GeoLocation? = mapViewState.locationState.getCurrentLocation()
        locationStatusText = if (currentLocation != null) {
            val visibilityText = context.getString(
                if (isLocationInVisibleArea) {
                    R.string.demo_user_location_in_view
                } else {
                    R.string.demo_user_location_out_of_view
                },
            )
            context.getString(
                R.string.demo_user_location_status,
                currentLocation.position.latitude,
                currentLocation.position.longitude,
                visibilityText,
            )
        } else {
            context.getString(R.string.demo_user_location_unknown)
        }
        currentLocation?.let { cameraOptions = CameraOptions(position = it.position) }
    }

    Box(modifier = modifier) {
        DemoMap(
            mapUiState = mapUiState,
            mapDisplayInfrastructure = mapDisplayInfrastructure,
            isDeviceInLandscape = isDeviceInLandscape,
            cameraOptions = cameraOptions,
            mapViewState = mapViewState,
        ) {
            CurrentLocationMarker(
                CurrentLocationMarkerProperties {
                    type = LocationMarkerOptions.Type.Chevron
                },
            )
        }

        LaunchedEffect(Unit) {
            demoViewModel.updateSafeAreaTopPadding(0)
        }

        LoadingOverlay(isLoading = mapUiState.isLoading)

        BottomPanel(
            isDeviceInLandscape = isDeviceInLandscape,
            locationStatusText = locationStatusText,
            onCheckLocationClick = onCheckLocationClick,
        )
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@Composable
private fun BottomPanel(
    isDeviceInLandscape: Boolean,
    locationStatusText: String?,
    onCheckLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetPeekHeight = remember { 160.dp }

    FixedHeightDemoBottomSheet(
        sheetPeekHeight = sheetPeekHeight,
        modifier = modifier,
        isDeviceInLandscape = isDeviceInLandscape,
    ) {
        Button(
            onClick = onCheckLocationClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.demo_user_location_check_button))
        }
        locationStatusText?.let { statusText ->
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
