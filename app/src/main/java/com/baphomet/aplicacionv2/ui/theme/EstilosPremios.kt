package com.baphomet.aplicacionv2.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.baphomet.aplicacionv2.R

data class DisenoTarjeta(
    val nombre: String,
    val fondoBrush: Brush,
    val colorTexto: Color,
    val colorSubtexto: Color,
    val colorBorde: Color
)

object EstilosPremios {

    // --- 1. LAS 5 TIPOGRAFÍAS PARA EL TEXTO EN COREANO ---
    val FontDoHyeon = FontFamily(Font(R.font.do_hyeon, FontWeight.Normal))
    val FontHiMelody = FontFamily(Font(R.font.hi_melody, FontWeight.Normal))
    val FontNanumBrush = FontFamily(Font(R.font.nanum_brush_script, FontWeight.Normal))
    val FontEastSeaDokdo = FontFamily(Font(R.font.east_sea_dokdo, FontWeight.Normal))
    val FontNanumPen = FontFamily(Font(R.font.nanum_pen_script, FontWeight.Normal))

    fun obtenerTipografiaCoreano(clave: String?): FontFamily {
        return when (clave) {
            "FONT_DO_HYEON" -> FontDoHyeon
            "FONT_HI_MELODY" -> FontHiMelody
            "FONT_NANUM_BRUSH" -> FontNanumBrush
            "FONT_EAST_SEA_DOKDO" -> FontEastSeaDokdo
            "FONT_NANUM_PEN" -> FontNanumPen
            else -> FontFamily.Default
        }
    }

    // --- 2. LOS 3 DISEÑOS / FONDOS DE TARJETA (DEGRADADOS INTENSOS) ---
    fun obtenerDisenoTarjeta(
        clave: String?,
        fondoDefault: Color,
        textoDefault: Color,
        subtextoDefault: Color,
        bordeDefault: Color
    ): DisenoTarjeta {
        return when (clave) {
            "CARD_HANJI_CREMA" -> DisenoTarjeta(
                nombre = "Papel Hanji Crema",
                fondoBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE6A94D), // Ámbar dorado intenso arriba
                        Color(0xFFF3CE8B), // Dorado medio en el centro
                        Color(0xFFFDF2D6)  // Crema luminoso abajo
                    )
                ),
                colorTexto = Color(0xFF2B1A06),
                colorSubtexto = Color(0xFF5C3D16),
                colorBorde = Color(0xFFC98A2C)
            )
            "CARD_BRISA_JEJU" -> DisenoTarjeta(
                nombre = "Brisa de Jeju",
                fondoBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF155E95), // Azul océano profundo arriba
                        Color(0xFF3E8BC4), // Azul cerúleo medio
                        Color(0xFF8CC4EC)  // Celeste claro abajo
                    )
                ),
                colorTexto = Color.White,
                colorSubtexto = Color(0xFFE3F2FD),
                colorBorde = Color(0xFF0E446E)
            )
            "CARD_NOCHE_HANOK" -> DisenoTarjeta(
                nombre = "Noche en Hanok",
                fondoBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4A154B), // Púrpura ciruela intenso arriba
                        Color(0xFF33296B), // Índigo profundo en el centro
                        Color(0xFF5B4B9E)  // Violeta/lavanda oscuro abajo
                    )
                ),
                colorTexto = Color(0xFFF8FAFC),
                colorSubtexto = Color(0xFFE2D9F3),
                colorBorde = Color(0xFFD4AF37)
            )
            else -> DisenoTarjeta(
                nombre = "Estándar",
                fondoBrush = Brush.verticalGradient(
                    colors = listOf(fondoDefault, fondoDefault)
                ),
                colorTexto = textoDefault,
                colorSubtexto = subtextoDefault,
                colorBorde = bordeDefault
            )
        }
    }

    // --- 3. LOS 2 TEMAS GLOBALES DE LA APLICACIÓN ---
    val EsquemaJadeDinastia: ColorScheme = lightColorScheme(
        primary = Color(0xFF146C50),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFB7EAD6),
        onPrimaryContainer = Color(0xFF002116),
        secondary = Color(0xFF3E6655),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC7EBDA),
        onSecondaryContainer = Color(0xFF072016),
        background = Color(0xFFE4F2EB),
        onBackground = Color(0xFF131F19),
        surface = Color(0xFFE4F2EB),
        onSurface = Color(0xFF131F19),
        surfaceVariant = Color(0xFFCDE2D7),
        onSurfaceVariant = Color(0xFF384B42),
        surfaceContainerLowest = Color(0xFFF4FBF7),
        surfaceContainerLow = Color(0xFFDCF0E6),
        surfaceContainer = Color(0xFFD3E8DD),
        surfaceContainerHigh = Color(0xFFC8E0D4),
        surfaceContainerHighest = Color(0xFFBDD8CA),
        outlineVariant = Color(0xFF9FBDB0)
    )

    val EsquemaFlorCerezo: ColorScheme = lightColorScheme(
        primary = Color(0xFFB8325A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9E2),
        onPrimaryContainer = Color(0xFF3E0018),
        secondary = Color(0xFF75565E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9E2),
        onSecondaryContainer = Color(0xFF2B151C),
        background = Color(0xFFFCEEF2),
        onBackground = Color(0xFF22191C),
        surface = Color(0xFFFCEEF2),
        onSurface = Color(0xFF22191C),
        surfaceVariant = Color(0xFFF2DCE2),
        onSurfaceVariant = Color(0xFF514347),
        surfaceContainerLowest = Color(0xFFFFF8FA),
        surfaceContainerLow = Color(0xFFF9E5EB),
        surfaceContainer = Color(0xFFF4DCE3),
        surfaceContainerHigh = Color(0xFFEED3DB),
        surfaceContainerHighest = Color(0xFFE8CAD3),
        outlineVariant = Color(0xFFD5B6BF)
    )
}