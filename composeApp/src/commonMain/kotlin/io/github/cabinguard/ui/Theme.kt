package io.github.cabinguard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.cabinguard.resources.*
import org.jetbrains.compose.resources.Font
import io.github.cabinguard.core.alerts.Severity
import io.github.cabinguard.core.sensing.Activity

/** The cabin palette: dark, high contrast, amber for caution and red for warning, as on flight-deck displays. */
object CG {
    val bg = Color(0xFF090C11)
    val panel = Color(0xFF0F151D)
    val panel2 = Color(0xFF151D28)
    val card = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF101721), Color(0xFF0E141C)))
    val share = Color(0xFF2E5E48)
    val t1 = Color(0xFF1D6A80)
    val t2 = Color(0xFF2BB7D6)
    val t3 = Color(0xFFB47CFF)
    val line = Color(0xFF222D3C)
    val ink = Color(0xFFE9EEF4)
    val mute = Color(0xFFAAB5C4)
    val dim = Color(0xFF808C9D)
    val warn = Color(0xFFFF4D4F)
    val caut = Color(0xFFFFB020)
    val cyan = Color(0xFF38C6E0)
    val call = Color(0xFF4C8DFF)
    val ok = Color(0xFF3DDC84)
    val sleep = Color(0xFF966EE6)

    val doors = mapOf(
        "L1" to Color(0xFF4C8DFF), "L2" to Color(0xFF38C6E0), "L3" to Color(0xFF3DDC84), "L4" to Color(0xFFF0C84A),
        "R1" to Color(0xFFB48CFF), "R2" to Color(0xFFFF8A5C), "R3" to Color(0xFFFF6FAE), "R4" to Color(0xFFA7E36A),
    )

    fun door(id: String): Color = doors[id] ?: mute

    /** The preview's zone colours: forward blue, mid cyan, aft violet. */
    fun zone(z: io.github.cabinguard.core.cabin.CabinZone): Color = when (z) {
        io.github.cabinguard.core.cabin.CabinZone.FORWARD -> Color(0xFF6EA8FF)
        io.github.cabinguard.core.cabin.CabinZone.MID -> Color(0xFF38C6E0)
        io.github.cabinguard.core.cabin.CabinZone.AFT -> Color(0xFFB48CFF)
    }

    fun severity(s: Severity?): Color = when (s) {
        Severity.WARNING -> warn
        Severity.CAUTION -> caut
        null -> line
    }

    fun activity(a: Activity): Color = when (a) {
        Activity.WATCHING -> Color(0xFF4C8DFF)
        Activity.SLEEPING -> sleep
        Activity.READING -> Color(0xFFEBB946)
        Activity.EATING -> Color(0xFF46C882)
        Activity.LAPTOP -> Color(0xFF38C6E0)
        Activity.PHONE -> Color(0xFFEB78AF)
        Activity.RESTING -> Color(0xFF808C9E)
        Activity.AWAY -> Color(0xFF2C3440)
    }
}

@Composable
fun CabinGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = CG.cyan,
            onPrimary = Color(0xFF001018),
            secondary = CG.call,
            background = CG.bg,
            onBackground = CG.ink,
            surface = CG.panel,
            onSurface = CG.ink,
            surfaceVariant = CG.panel2,
            onSurfaceVariant = CG.mute,
            outline = CG.line,
            error = CG.warn,
        ),
        typography = appTypography(),
        content = content,
    )
}

/**
 * Every style in one font family: Noto Sans SC, cut down to the characters the app can show.
 * The browser build has no Chinese font of its own, so without it the Chinese UI would show empty boxes.
 */
@Composable
private fun appTypography(): Typography {
    val family = FontFamily(
        Font(Res.font.noto_sans_sc_regular, FontWeight.Normal),
        Font(Res.font.noto_sans_sc_bold, FontWeight.Bold),
    )
    fun TextStyle.f() = copy(fontFamily = family)
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.f(), displayMedium = b.displayMedium.f(), displaySmall = b.displaySmall.f(),
        headlineLarge = b.headlineLarge.f(), headlineMedium = b.headlineMedium.f(), headlineSmall = b.headlineSmall.f(),
        titleLarge = b.titleLarge.f(), titleMedium = b.titleMedium.f(), titleSmall = b.titleSmall.f(),
        bodyLarge = b.bodyLarge.f(), bodyMedium = b.bodyMedium.f(), bodySmall = b.bodySmall.f(),
        labelLarge = b.labelLarge.f(), labelMedium = b.labelMedium.f(), labelSmall = b.labelSmall.f(),
    )
}
