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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R
import com.example.application.common.TOMTOM_AMSTERDAM_OFFICE
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.map.display.compose.model.MarkerId

/**
 * A place that the markers demo shows on the map.
 *
 * @property nameRes The name shown in the label of the place.
 * @property iconRes The icon drawn on top of the marker pin.
 * @property geoPoint The location of the place.
 * @property pinRes The image of the marker pin.
 * @property markerId The identifier of the marker of the place. It stays the same for the lifetime
 * of the place, so the demo can trace a marker click back to the place it stands for.
 */
class MarkerPlace(
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int,
    val geoPoint: GeoPoint,
    @DrawableRes val pinRes: Int = R.drawable.tt_pin,
    val markerId: MarkerId = MarkerId(),
)

/**
 * The places shown together through a single `Markers` composable.
 */
val POI_PLACES = listOf(
    MarkerPlace(
        nameRes = R.string.demo_markers_place_restaurant,
        iconRes = R.drawable.tt_asset_icon_restaurant_fill_32,
        geoPoint = GeoPoint(latitude = 52.378512, longitude = 4.911028),
    ),
    MarkerPlace(
        nameRes = R.string.demo_markers_place_cafe,
        iconRes = R.drawable.tt_asset_icon_cafe_line_32,
        geoPoint = GeoPoint(latitude = 52.375993, longitude = 4.907436),
    ),
    MarkerPlace(
        nameRes = R.string.demo_markers_place_hotel,
        iconRes = R.drawable.tt_asset_icon_hotelmotel_fill_32,
        geoPoint = GeoPoint(latitude = 52.374621, longitude = 4.912284),
    ),
)

/**
 * The place shown by the marker that reacts to a long click.
 */
val OFFICE_PLACE = MarkerPlace(
    nameRes = R.string.demo_markers_place_office,
    iconRes = R.drawable.tt_asset_icon_star_line_32,
    geoPoint = TOMTOM_AMSTERDAM_OFFICE,
    pinRes = R.drawable.tt_pin_red,
)

/**
 * The place shown by the marker whose visibility the demo toggles.
 */
val PARKING_PLACE = MarkerPlace(
    nameRes = R.string.demo_markers_place_parking,
    iconRes = R.drawable.tt_asset_icon_parking_fill_32,
    geoPoint = GeoPoint(latitude = 52.379147, longitude = 4.905903),
    pinRes = R.drawable.tt_pin_green,
)
