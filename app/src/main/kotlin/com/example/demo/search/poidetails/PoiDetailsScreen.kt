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

package com.example.demo.search.poidetails

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.application.common.PlaceDetails
import com.example.application.common.locationDetails
import com.example.application.map.model.MapScreenUiState.ErrorState.SearchError
import com.example.application.search.ev.model.EvAccessType
import com.example.demo.DemoViewModel
import com.example.demo.search.poidetails.PoiDetailsViewModel.Companion.SEARCH_FAILURE_KEY
import com.example.demo.search.poidetails.PoiDetailsViewModel.Companion.SEARCH_KEY
import com.tomtom.sdk.init.TomTomSdk
import com.tomtom.sdk.init.createSearch
import com.tomtom.sdk.search.common.error.SearchFailure

/**
 * Demo for POI details requests.
 * Lists entries that hold only an identifier and a name, and shows the record fetched back for
 * the selected entry.
 */
@Composable
fun PoiDetailsScreen(
    demoViewModel: DemoViewModel,
    modifier: Modifier = Modifier,
    viewModel: PoiDetailsViewModel = viewModel(
        factory = PoiDetailsViewModel.Factory,
        extras = MutableCreationExtras().apply {
            set(SEARCH_KEY, TomTomSdk.createSearch())
            set(SEARCH_FAILURE_KEY) { _: SearchFailure ->
                demoViewModel.updateErrorState { SearchError }
            }
        },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        PoiDetailsHeader()

        when {
            uiState.isSeeding -> LoadingState()
            uiState.seedFailed && uiState.savedPois.isEmpty() -> ErrorState()
            else -> SavedPoiList(
                uiState = uiState,
                onSavedPoiClick = { viewModel.onSavedPoiClick(it) },
            )
        }
    }
}

@Composable
private fun PoiDetailsHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Text(
            text = stringResource(R.string.demo_search_poi_details_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 2.dp),
        )
        Text(
            text = stringResource(R.string.demo_search_poi_details_explanation),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    CircularProgressIndicator(modifier = modifier.padding(16.dp))
}

@Composable
private fun ErrorState(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.demo_search_poi_details_seed_failed),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun SavedPoiList(
    uiState: PoiDetailsUiState,
    onSavedPoiClick: (SavedPoi) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = modifier,
    ) {
        items(uiState.savedPois) { savedPoi ->
            val isSelected = savedPoi == uiState.selectedPoi
            SavedPoiRow(
                savedPoi = savedPoi,
                isFetchingDetails = isSelected && uiState.isFetchingDetails,
                details = uiState.details.takeIf { isSelected },
                onClick = { onSavedPoiClick(savedPoi) },
            )
        }
    }
}

@Composable
private fun SavedPoiRow(
    savedPoi: SavedPoi,
    isFetchingDetails: Boolean,
    details: PlaceDetails?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .padding(16.dp)
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(savedPoi.iconId),
            contentDescription = stringResource(R.string.search_content_description_search_result),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(32.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = savedPoi.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            PoiDetailValue(
                label = when (savedPoi) {
                    is SavedPoi.Standard -> stringResource(R.string.demo_search_poi_details_poi_id)
                    is SavedPoi.Ev -> stringResource(R.string.demo_search_poi_details_ev_poi_id)
                },
                value = savedPoi.id,
            )

            if (isFetchingDetails) {
                CircularProgressIndicator(modifier = Modifier.padding(top = 8.dp))
            }
            details?.let { PoiDetailsContent(details = it) }
        }
    }
}

@Composable
private fun PoiDetailsContent(
    details: PlaceDetails,
    modifier: Modifier = Modifier,
) {
    val poi = details.place.details

    Column(modifier = modifier.padding(top = 8.dp)) {
        PoiDetailValue(
            label = stringResource(R.string.demo_search_poi_details_label_address),
            value = details.locationDetails,
        )
        PoiDetailValue(
            label = stringResource(R.string.demo_search_poi_details_label_phone),
            value = poi?.phones?.firstOrNull(),
        )
        PoiDetailValue(
            label = stringResource(R.string.demo_search_poi_details_label_website),
            value = poi?.urls?.firstOrNull(),
        )
        PoiDetailValue(
            label = stringResource(R.string.demo_search_poi_details_label_access_type),
            value = details.accessType?.let {
                stringResource(EvAccessType.fromType(it).accessTypeDescription)
            },
        )
        PoiDetailValue(
            label = stringResource(R.string.demo_search_poi_details_label_charging_stations),
            value = poi?.chargingPark?.chargingStations
                ?.takeIf { it.isNotEmpty() }
                ?.size
                ?.toString(),
        )
    }
}

@Composable
private fun PoiDetailValue(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
) {
    if (!value.isNullOrBlank()) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$label: ") }
                append(value)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = modifier.padding(top = 4.dp),
        )
    }
}
