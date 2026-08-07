// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import helium314.keyboard.latin.R

// Inter (SIL OFL 1.1, see LICENSE-OFL-1.1) - one variable font file covering every weight the
// app's Typography actually uses, via Compose's FontVariation API. Swapped in for the stock
// system font across the whole settings UI (was looking dated/generic before).
@OptIn(ExperimentalTextApi::class)
private val InterFontFamily = FontFamily(
    Font(R.font.inter_variable, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter_variable, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter_variable, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter_variable, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

@Composable
fun Theme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val material3 = Typography()
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(LocalContext.current)
        else dynamicLightColorScheme(LocalContext.current)
    } else {
        // todo (later): more colors
        if (dark) darkColorScheme(
            primary = colorResource(R.color.accent),
        )
        else lightColorScheme(
            primary = colorResource(R.color.accent)
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            displayLarge = material3.displayLarge.copy(fontFamily = InterFontFamily),
            displayMedium = material3.displayMedium.copy(fontFamily = InterFontFamily),
            displaySmall = material3.displaySmall.copy(fontFamily = InterFontFamily),
            headlineLarge = material3.headlineLarge.copy(fontFamily = InterFontFamily),
            headlineMedium = material3.headlineMedium.copy(fontFamily = InterFontFamily),
            headlineSmall = material3.headlineSmall.copy(fontFamily = InterFontFamily),
            titleLarge = material3.titleLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
            titleMedium = material3.titleMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
            titleSmall = material3.titleSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
            bodyLarge = material3.bodyLarge.copy(fontFamily = InterFontFamily),
            bodyMedium = material3.bodyMedium.copy(fontFamily = InterFontFamily),
            bodySmall = material3.bodySmall.copy(fontFamily = InterFontFamily),
            labelLarge = material3.labelLarge.copy(fontFamily = InterFontFamily),
            labelMedium = material3.labelMedium.copy(fontFamily = InterFontFamily),
            labelSmall = material3.labelSmall.copy(fontFamily = InterFontFamily),
        ),
        //shapes = Shapes(),
        content = content
    )
}

const val previewDark = true
