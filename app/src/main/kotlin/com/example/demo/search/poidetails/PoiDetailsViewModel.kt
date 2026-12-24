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

import android.util.Log
import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.application.common.PlaceDetails
import com.example.application.common.TOMTOM_AMSTERDAM_OFFICE
import com.example.application.common.name
import com.tomtom.sdk.location.Place
import com.tomtom.sdk.location.poi.PoiId
import com.tomtom.sdk.search.Search
import com.tomtom.sdk.search.buildTextSearchOptions
import com.tomtom.sdk.search.common.error.SearchFailure
import com.tomtom.sdk.search.ev.buildEvPoiDetailsOptions
import com.tomtom.sdk.search.ev.buildEvSearchOptionsForNearbySearch
import com.tomtom.sdk.search.model.SearchResultType
import com.tomtom.sdk.search.poidetails.PoiDetailsOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the "POI details" demo.
 * Seeds a list that keeps only identifiers and names, then fetches a full details back from an
 * identifier through [Search.requestPoiDetails] or [Search.requestEvPoiDetails].
 */
class PoiDetailsViewModel(
    private val search: Search,
    private val onSearchFailure: (SearchFailure) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PoiDetailsUiState())
    val uiState: StateFlow<PoiDetailsUiState> = _uiState.asStateFlow()

    private var detailsJob: Job? = null

    init {
        viewModelScope.launch {
            val (poiEntries, evEntries) = withContext(ioDispatcher) {
                seedPoiEntries() to seedEvEntries()
            }
            _uiState.update {
                it.copy(
                    savedPois = poiEntries.orEmpty() + evEntries.orEmpty(),
                    isSeeding = false,
                    seedFailed = poiEntries == null || evEntries == null,
                )
            }
        }
    }

    fun onSavedPoiClick(savedPoi: SavedPoi) {
        detailsJob?.cancel()
        detailsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(selectedPoi = savedPoi, isFetchingDetails = true, details = null)
            }

            val details = withContext(ioDispatcher) {
                when (savedPoi) {
                    is SavedPoi.Standard -> requestPoiDetails(savedPoi)
                    is SavedPoi.Ev -> requestEvPoiDetails(savedPoi)
                }
            }

            _uiState.update { it.copy(isFetchingDetails = false, details = details) }
        }
    }

    private fun seedPoiEntries(): List<SavedPoi>? {
        val response = search.search(
            buildTextSearchOptions(query = SEED_POI_QUERY, geoBias = TOMTOM_AMSTERDAM_OFFICE),
        )
        if (response.isFailure()) {
            Log.e(TAG, "Error performing search: ${response.failure()}")
            onSearchFailure(response.failure())
            return null
        }

        return response.value().results
            .filter { it.type == SearchResultType.Poi }
            .take(SEED_LIMIT)
            .map { result ->
                val searchResultId = result.searchResultId
                val poiId = PoiId(searchResultId.id, searchResultId.source)
                SavedPoi.Standard(name = PlaceDetails(result.place).name, poiId = poiId)
            }
    }

    private fun seedEvEntries(): List<SavedPoi>? {
        val response = search.evSearch(buildEvSearchOptionsForNearbySearch(TOMTOM_AMSTERDAM_OFFICE))
        if (response.isFailure()) {
            Log.e(TAG, "Error performing search: ${response.failure()}")
            onSearchFailure(response.failure())
            return null
        }

        return response.value().results
            .take(SEED_LIMIT)
            .mapNotNull { result ->
                result.place.id?.let { placeId ->
                    SavedPoi.Ev(name = PlaceDetails(result.place).name, placeId = placeId)
                }
            }
    }

    private fun requestPoiDetails(savedPoi: SavedPoi.Standard): PlaceDetails? {
        val poiDetailsOptions = PoiDetailsOptions(poiId = savedPoi.poiId)

        val response = search.requestPoiDetails(poiDetailsOptions)

        if (response.isFailure()) {
            Log.e(TAG, "Error performing search: ${response.failure()}")
            onSearchFailure(response.failure())
            return null
        }
        return PlaceDetails(place = response.value().poiDetails.place)
    }

    private fun requestEvPoiDetails(savedPoi: SavedPoi.Ev): PlaceDetails? {
        val evPoiDetailsOptions = buildEvPoiDetailsOptions(savedPoi.placeId)

        val response = search.requestEvPoiDetails(evPoiDetailsOptions)

        if (response.isFailure()) {
            Log.e(TAG, "Error performing search: ${response.failure()}")
            onSearchFailure(response.failure())
            return null
        }
        val evPoiDetails = response.value().evPoiDetails.firstOrNull()
        if (evPoiDetails == null) {
            Log.e(TAG, "No EV POI details returned for ${savedPoi.placeId.id}")
        }
        return evPoiDetails?.let {
            PlaceDetails(place = it.place, accessType = it.accessType)
        }
    }

    override fun onCleared() {
        super.onCleared()
        search.close()
    }

    companion object {
        private const val TAG = "PoiDetailsViewModel"
        private const val SEED_POI_QUERY = "parking"
        private const val SEED_LIMIT = 3

        val SEARCH_KEY = object : CreationExtras.Key<Search> {}
        val SEARCH_FAILURE_KEY = object : CreationExtras.Key<(SearchFailure) -> Unit> {}

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PoiDetailsViewModel(
                    search = this[SEARCH_KEY] as Search,
                    onSearchFailure = this[SEARCH_FAILURE_KEY] as (SearchFailure) -> Unit,
                )
            }
        }
    }
}

sealed interface SavedPoi {
    val id: String
    val name: String

    @get:DrawableRes
    val iconId: Int

    data class Standard(override val name: String, val poiId: PoiId) : SavedPoi {
        override val id: String get() = poiId.id
        override val iconId: Int get() = R.drawable.location_on_32px
    }

    data class Ev(override val name: String, val placeId: Place.Id) : SavedPoi {
        override val id: String get() = placeId.id
        override val iconId: Int get() = R.drawable.tt_asset_icon_evcharger_fill_32
    }
}
