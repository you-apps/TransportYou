package net.youapps.transport

import io.github.dellisd.spatialk.geojson.Position
import net.youapps.transport.data.transport.model.Location


fun Location.geoPosition() = position?.let { Position(it.longitude, it.latitude) }