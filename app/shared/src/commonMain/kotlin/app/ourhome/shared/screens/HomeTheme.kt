package app.ourhome.shared.screens

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.ourhome.resources.Res
import app.ourhome.resources.figtree
import app.ourhome.resources.gabarito
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

object HomeColors {
    val text = Color(0xFF12302F)
    val secondaryText = Color(0xFF526C6B)
    val primary = Color(0xFF0D4A4C)
    val onPrimary = Color.White
    val accent = Color(0xFFFFE2B4)
    val chip = Color(0xFFE3ECEA)
    val outline = Color(0xFF7C9694)
    val done = Color(0xFF2B7A4B)
    val alert = Color(0xFFB3361E)
    val surface = Color.White
}

class HomeTypography(
    heading: FontFamily,
    body: FontFamily,
) {
    val display = TextStyle(fontFamily = heading, fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 1.em)
    val screenTitle = TextStyle(fontFamily = heading, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 1.1.em)
    val section = TextStyle(fontFamily = heading, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 1.2.em)
    val rowTitle = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 1.25.em)
    val rowDetail = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 1.3.em)
    val small = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 1.35.em)
    val field = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 16.sp)
    val button = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val label = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    val mainButton = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 17.sp)
}

private val LocalHomeTypography = staticCompositionLocalOf<HomeTypography> { error("Use HomeTheme") }

val HomeType: HomeTypography
    @Composable @ReadOnlyComposable
    get() = LocalHomeTypography.current

@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    val typography =
        HomeTypography(
            heading = family(Res.font.gabarito, FontWeight.SemiBold, FontWeight.Bold),
            body = family(Res.font.figtree, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold),
        )
    MaterialTheme(
        colorScheme =
            lightColorScheme(
                primary = HomeColors.primary,
                onPrimary = HomeColors.onPrimary,
                surface = HomeColors.surface,
                onSurface = HomeColors.text,
            ),
    ) {
        CompositionLocalProvider(
            LocalHomeTypography provides typography,
            LocalContentColor provides HomeColors.text,
            content = content,
        )
    }
}

/** Both fonts are variable: one file holds every weight. */
@Composable
private fun family(
    font: FontResource,
    vararg weights: FontWeight,
): FontFamily =
    FontFamily(
        weights.map { weight ->
            Font(font, weight, variationSettings = FontVariation.Settings(weight, FontStyle.Normal))
        },
    )
