package net.youapps.transport.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ContextualFlowRow
import androidx.compose.foundation.layout.ContextualFlowRowOverflow
import androidx.compose.foundation.layout.ContextualFlowRowOverflowScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import io.github.dellisd.spatialk.geojson.Point
import io.github.dellisd.spatialk.geojson.Position
import io.github.dellisd.spatialk.geojson.dsl.featureCollection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.youapps.transport.NavRoutes
import net.youapps.transport.R
import net.youapps.transport.components.directions.DepartureItem
import net.youapps.transport.components.directions.TransportLineCard
import net.youapps.transport.components.generic.EdgeToEdgeMaplibreMap
import net.youapps.transport.components.generic.TooltipIconButton
import net.youapps.transport.data.transport.model.Location
import net.youapps.transport.geoPosition
import net.youapps.transport.models.DeparturesModel
import net.youapps.transport.models.DirectionsModel
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.rememberCameraState
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.ClickResult

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeparturesScreen(
    navController: NavController,
    departuresModel: DeparturesModel,
    directionsModel: DirectionsModel,
    location: Location
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isLocationSaved by departuresModel.isLocationSaved.collectAsStateWithLifecycle(false)

    LaunchedEffect(location) {
        departuresModel.location.emit(location)
        departuresModel.fetchDepartures()

        // periodically refresh the list of departures
        while (true) {
            delay(REFRESH_MILLIS_DELAY)
            departuresModel.fetchDepartures()
        }
    }

    val bottomSheetBehavior = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded
    )

    var sheetPeekHeight by remember {
        mutableStateOf(BottomSheetDefaults.SheetPeekHeight)
    }
    BottomSheetScaffold(
        scaffoldState = rememberBottomSheetScaffoldState(
            bottomSheetState = bottomSheetBehavior
        ),
        sheetPeekHeight = animateDpAsState(sheetPeekHeight).value,
        sheetContent = {
            Column {
                val lines by departuresModel.linesFlow.collectAsStateWithLifecycle()
                val linesSorted = lines
                    .sortedWith(compareBy({ it.type }, { it.label }))
                val departures by departuresModel.departuresFlow
                    .collectAsStateWithLifecycle()

                // part that's visible when the sheet is half-expanded
                Column(
                    modifier = Modifier.onGloballyPositioned {
                        // drag handle + content size + some extra spacing to make it look nice
                        sheetPeekHeight =
                            BottomSheetDefaults.SheetPeekHeight + with(density) { it.size.height.toDp() } + 4.dp
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = location.name,
                            style = MaterialTheme.typography.headlineMedium
                        )

                        TooltipIconButton(
                            imageVector = if (isLocationSaved) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = stringResource(R.string.save)
                        ) {
                            if (isLocationSaved) departuresModel.removeSavedLocation()
                            else departuresModel.addSavedLocation()
                        }
                    }

                    OutlinedCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.transport_lines),
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            var maxLines by remember { mutableStateOf(2) }
                            val moreOrCollapseIndicator =
                                @Composable { scope: ContextualFlowRowOverflowScope ->
                                    val areAllItemsVisible = lines.size - scope.shownItemCount == 0
                                    if (areAllItemsVisible) {
                                        IconButton(
                                            onClick = { maxLines = 2 }
                                        ) {
                                            Icon(imageVector = Icons.Default.KeyboardArrowUp, null)
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { maxLines += 2 }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                null
                                            )
                                        }
                                    }
                                }
                            ContextualFlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                maxLines = maxLines,
                                overflow =
                                    ContextualFlowRowOverflow.expandOrCollapseIndicator(
                                        minRowsToShowCollapse = 4,
                                        expandIndicator = moreOrCollapseIndicator,
                                        collapseIndicator = moreOrCollapseIndicator,
                                    ),
                                itemCount = lines.size
                            ) {
                                val line = linesSorted[it]
                                var showDetails by remember { mutableStateOf(false) }

                                TransportLineCard(line, detailed = showDetails) {
                                    showDetails = !showDetails
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(departures.sortedBy { it.departure.planned }) { departure ->
                        DepartureItem(departure) { destination ->
                            scope.launch {
                                directionsModel.origin.emit(location)
                                directionsModel.destination.emit(destination)
                                directionsModel.queryTrips()
                            }
                            navController.navigate(NavRoutes.Directions)
                        }

                        HorizontalDivider()
                    }
                }
            }
        },
        content = { pV ->
            val cameraState = rememberCameraState(
                firstPosition = CameraPosition(
                    target = location.geoPosition() ?: Position(0.0, 0.0),
                    zoom = 10.0
                )
            )

            EdgeToEdgeMaplibreMap(
                modifier = Modifier.padding(pV),
                cameraState = cameraState
            ) {
                val locationSource = rememberGeoJsonSource(
                    data = GeoJsonData.Features(
                        featureCollection {
                            feature(location.geoPosition()?.let { Point(it) }) {
                                put("name", location.name)
                            }
                        }
                    )
                )

                SymbolLayer(
                    id = "location",
                    source = locationSource,
                    iconImage = image(painterResource(R.drawable.ic_geo_marker)),
                    onClick = { _ ->
                        scope.launch {
                            bottomSheetBehavior.expand()
                        }
                        ClickResult.Consume
                    }
                )
            }
        }
    )
}