package net.youapps.transport.components.generic

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import org.maplibre.compose.camera.CameraState
import org.maplibre.compose.map.MapOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.OrnamentOptions
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.MaplibreComposable

@Composable
fun EdgeToEdgeMaplibreMap(
    modifier: Modifier = Modifier,
    cameraState: CameraState,
    content: @Composable @MaplibreComposable (() -> Unit)
) {
    MaplibreMap(
        modifier = modifier,
        cameraState = cameraState,
        baseStyle = BaseStyle.Uri(getMapLibreStyleUrl(isSystemInDarkTheme())),
        // padding for the legend at the top to not overlap with the status bar
        options = MapOptions(
            ornamentOptions = OrnamentOptions(
                padding = PaddingValues(top = with(LocalDensity.current) {
                    WindowInsets.statusBars.getTop(this).toDp()
                })
            )
        ),
        content = content
    )
}

private fun getMapLibreStyleUrl(isDarkTheme: Boolean): String {
    val mapStyle = if (isDarkTheme) "dark" else "liberty"
    return "https://tiles.openfreemap.org/styles/$mapStyle"
}