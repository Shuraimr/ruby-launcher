// Extra 24x24 Material icon vector needed by feature:search (outward arrow for web search row).
// Why local: core:designsystem is frozen in this task; should move into RubyIcons later.
// feature:search için ek 24x24 Material simge vektörü (web araması satırı için dışarı ok).
// Neden yerel: bu görevde core:designsystem değişmiyor; sonra RubyIcons'a taşınmalı.
package com.shurai.ruby.feature.search.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal object SearchIcons {
    val ArrowOutward: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowOutward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(
                "M6,6v2h8.59L5,17.59L6.41,19L16,9.41V18h2V6H6z",
            ).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()
    }
}
