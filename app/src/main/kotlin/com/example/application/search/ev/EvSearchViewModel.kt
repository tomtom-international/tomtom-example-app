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

@file:Suppress("detekt:TooManyFunctions")

package com.example.application.search.ev

import android.util.Log
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.application.common.EV_SEARCH_DEFAULT_RADIUS_KM
import com.example.application.common.PlaceDetails
import com.example.application.search.SearchPanelState
import com.example.application.search.SearchResultItemContent
import com.example.application.search.SearchViewModel
import com.example.application.search.toSearchResultItemContent
import com.tomtom.quantity.Distance
import com.tomtom.sdk.common.Result
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.location.LocationProvider
import com.tomtom.sdk.search.Search
import com.tomtom.sdk.search.common.error.SearchFailure
import com.tomtom.sdk.search.ev.EvSearchOptions
import com.tomtom.sdk.search.ev.EvSearchResponse
import com.tomtom.sdk.search.ev.buildEvSearchOptionsForNearbySearch
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * ViewModel for EV charging search.
 * Manages EV charging filters and runs searches.
 */
class EvSearchViewModel(
    private val geoPoint: GeoPoint? = null,
    private val onSearchSuccess: (List<SearchResultItemContent>) -> Unit,
    onSearchFailure: (SearchFailure) -> Unit,
    search: Search,
    locationProvider: LocationProvider,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SearchViewModel(
        search = search,
        locationProvider = locationProvider,
        ioDispatcher = ioDispatcher,
        onSearchFailure = onSearchFailure,
        onPoiSearchSuccess = {},
        cleanMap = {},
        toggleBottomSheet = {},
    ) {
    private val _evSearchUiState: MutableStateFlow<EvSearchUiState> = MutableStateFlow(EvSearchUiState())
    val evSearchUiState: StateFlow<EvSearchUiState> = _evSearchUiState.asStateFlow()

    fun setSelectedFilterCategory(category: EvFilterCategory?) {
        _evSearchUiState.update { currentState ->
            currentState.copy(selectedFilterCategory = category)
        }
    }

    fun setEvPoiFocusDetails(evPoiFocusDetails: PlaceDetails?) {
        _evSearchUiState.update { currentState ->
            currentState.copy(evPoiFocusDetails = evPoiFocusDetails)
        }
    }

    private val _activeFilters: MutableStateFlow<SnapshotStateMap<EvFilterCategory, Set<EvFilterOption>>> =
        MutableStateFlow(SnapshotStateMap())
    val activeFilters: StateFlow<SnapshotStateMap<EvFilterCategory, Set<EvFilterOption>>> = _activeFilters.asStateFlow()

    private fun getActiveFilters(evFilter: EvFilter): Set<EvFilterOption>? =
        _activeFilters.value[evFilterCategories[evFilter]]

    fun resetActiveFilters() {
        _activeFilters.update { SnapshotStateMap() }
        performEvSearch()
    }

    fun addActiveFilter(
        category: EvFilterCategory,
        filterOption: EvFilterOption,
    ) {
        if (category.allowsMultipleOptions) {
            _activeFilters.update { currentFilters ->
                val currentOptions = currentFilters[category] ?: emptySet()
                currentFilters[category] = currentOptions + filterOption
                currentFilters
            }
        } else {
            _activeFilters.update { currentFilters ->
                currentFilters[category] = setOf(filterOption)
                currentFilters
            }
        }
        performEvSearch()
    }

    fun removeActiveFilter(
        category: EvFilterCategory,
        filterOption: EvFilterOption,
    ) {
        if (category.allowsMultipleOptions) {
            _activeFilters.update { currentFilters ->
                val currentOptions = currentFilters[category] ?: emptySet()
                if (currentOptions.isEmpty() || (currentOptions - filterOption).isEmpty()) {
                    currentFilters.remove(category)
                } else {
                    currentFilters[category] = currentOptions - filterOption
                }
                currentFilters
            }
        } else {
            _activeFilters.update { currentFilters ->
                currentFilters.remove(category)
                currentFilters
            }
        }
        performEvSearch()
    }

    fun performEvSearch() {
        val powerFilter = getActiveFilters(EvFilter.CHARGING_SPEED)?.first() as? ChargingSpeedEvFilterOption
        val statusFilter = getActiveFilters(EvFilter.STATE)?.first() as? StatusEvFilterOption
        val connectorsFilter = getActiveFilters(EvFilter.CONNECTOR_TYPE)?.map {
            (it as ConnectorTypeEvFilterOption).connectorType
        }?.toList() ?: emptyList()
        val accessTypesFilter = getActiveFilters(EvFilter.ACCESS_TYPE)?.map {
            (it as AccessTypeEvFilterOption).accessType
        }?.toList() ?: emptyList()

        val geoBias = geoPoint ?: locationProvider.lastKnownLocation?.position ?: return
        viewModelScope.launch {
            val evSearchOptions = buildEvSearchOptionsForNearbySearch(
                geoBias = geoBias,
                init = {
                    radius = Distance.kilometers(EV_SEARCH_DEFAULT_RADIUS_KM)
                    // Charging power range, for example Power.kilowatts(100) to Power.kilowatts(900).
                    minPower = powerFilter?.minPower
                    maxPower = powerFilter?.maxPower
                    // Connector types to accept, for example listOf(ConnectorType.Tesla).
                    connectors = connectorsFilter
                    // Availability of the charging points, for example Status.Available.
                    status = statusFilter?.status
                    // Access types to accept, for example listOf(AccessType.Public).
                    accessTypes = accessTypesFilter
                },
            )

            performEvSearch(searchApi = search, evSearchOptions = evSearchOptions)
        }
    }

    private suspend fun performEvSearch(
        searchApi: Search,
        evSearchOptions: EvSearchOptions,
    ) = withContext(ioDispatcher) {
        try {
            val searchResponse: Result<EvSearchResponse, SearchFailure> = searchApi.evSearch(evSearchOptions)

            if (searchResponse.isSuccess()) {
                val resultsProcessed = searchResponse.value().results
                    .map { it.toSearchResultItemContent(evSearchOptions.geoBias) }

                if (resultsProcessed.isEmpty()) {
                    setSearchPanelState(SearchPanelState.NoResults)
                } else {
                    setSearchPanelState(SearchPanelState.ResultsFetched)
                }
                setSearchResults(resultsProcessed)
                onSearchSuccess(resultsProcessed)
            } else {
                setSearchPanelState(SearchPanelState.Error)
                onSearchFailure(searchResponse.failure())
            }
        } catch (e: IOException) {
            Log.e(TAG, "Error performing search", e)
            setSearchPanelState(SearchPanelState.Error)
        }
    }

    companion object {
        val LOCATION_PROVIDER_KEY = object : CreationExtras.Key<LocationProvider> {}
        val SEARCH_KEY = object : CreationExtras.Key<Search> {}
        val GEO_POINT_KEY = object : CreationExtras.Key<GeoPoint> {}
        val SEARCH_SUCCESS_KEY = object : CreationExtras.Key<(List<SearchResultItemContent>) -> Unit> {}
        val SEARCH_FAILURE_KEY = object : CreationExtras.Key<(SearchFailure) -> Unit> {}

        private const val TAG = "EvSearchViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                EvSearchViewModel(
                    locationProvider = this[LOCATION_PROVIDER_KEY] as LocationProvider,
                    search = this[SEARCH_KEY] as Search,
                    geoPoint = this[GEO_POINT_KEY] as GeoPoint,
                    onSearchSuccess = this[SEARCH_SUCCESS_KEY] as (List<SearchResultItemContent>) -> Unit,
                    onSearchFailure = this[SEARCH_FAILURE_KEY] as (SearchFailure) -> Unit,
                )
            }
        }
    }
}
