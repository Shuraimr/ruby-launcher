// Extra 24x24 Material icon vectors needed by feature:drawer and not yet in core:designsystem.
// Why local: core:designsystem is frozen in this task and feature modules do not import each other.
// feature:drawer'ın ihtiyaç duyduğu, henüz core:designsystem'da olmayan 24x24 Material simge vektörleri.
// Neden yerel: bu görevde core:designsystem değişmiyor ve özellik modülleri birbirini görmez.
package com.shurai.ruby.feature.drawer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal object DrawerIcons {
    val Mic: ImageVector by lazy {
        vector(
            "Mic",
            "M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6C9,12.66 10.34,14 12,14z" +
                "M17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28" +
                "c3.28,-0.49 6,-3.31 6,-6.72H17.3z",
        )
    }

    val Disable: ImageVector by lazy {
        vector(
            "Disable",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                "M4,12c0,-4.42 3.58,-8 8,-8 1.85,0 3.55,0.63 4.9,1.69L5.69,16.9C4.63,15.55 4,13.85 4,12z" +
                "M12,20c-1.85,0 -3.55,-0.63 -4.9,-1.69L18.31,7.1C19.37,8.45 20,10.15 20,12c0,4.42 -3.58,8 -8,8z",
        )
    }

    val Sort: ImageVector by lazy {
        vector(
            "Sort",
            "M3,18h6v-2H3v2zM3,6v2h18V6H3zm0,7h12v-2H3v2z",
        )
    }
}

private fun vector(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black),
    ).build()
