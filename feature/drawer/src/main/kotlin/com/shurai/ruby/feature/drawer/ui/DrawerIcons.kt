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
