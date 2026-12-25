package com.majek.hazmny.ui.style

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors

/**
 * The values in STYLE.md, in one place. Screens read these instead of choosing
 * their own radii, tints or gradients.
 */
object HazmnyStyle {

    /** The anchor: one gradient, navy, used by the single strong element. */
    val AnchorGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF34659F), Color(0xFF1B3F72), Color(0xFF10233F))
    )

    /** The header: the same navy, one step lighter at the reading start. */
    val HeaderGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF1F4677), Color(0xFF142C50))
    )

    /** Pale fill for icon tiles and chips: the hue, heavily diluted. */
    fun tint(color: Color, alpha: Float = 0.12f): Color = color.copy(alpha = alpha)

    // Radius scale
    val RowRadius: Dp = 12.dp
    val CardRadius: Dp = 16.dp
    val HeroRadius: Dp = 20.dp

    // Icon tile: radius tied to size, never chosen per screen
    val TileSize: Dp = 44.dp
    val TileRadius: Dp = 14.dp
    val TileSizeLarge: Dp = 48.dp
    val TileRadiusLarge: Dp = 16.dp

    /** Money and counts use tabular figures so columns do not shimmy. */
    const val TabularFigures = "tnum"

    fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
}

/**
 * Category colour + glyph for one envelope. A name that matches no category
 * gets no glyph: the tile shows the envelope's first letter instead of a
 * meaningless star.
 */
/**
 * The icon library the edit sheet offers, keyed by what the database stores. One rounded
 * family, one weight, so the tiles read as a set; the keys already saved by an older
 * build keep their meaning.
 */
val EnvelopeIconChoices: List<Pair<String, ImageVector>> = listOf(
    "home" to Icons.Rounded.Home,
    "cart" to Icons.Rounded.ShoppingCart,
    "restaurant" to Icons.Rounded.Restaurant,
    "cafe" to Icons.Rounded.LocalCafe,
    "car" to Icons.Rounded.DirectionsCar,
    "fuel" to Icons.Rounded.LocalGasStation,
    "place" to Icons.Rounded.Place,
    "flight" to Icons.Rounded.Flight,
    "medical" to Icons.Rounded.MedicalServices,
    "pharmacy" to Icons.Rounded.LocalPharmacy,
    "school" to Icons.Rounded.School,
    "book" to Icons.Rounded.MenuBook,
    "fitness" to Icons.Rounded.FitnessCenter,
    "child" to Icons.Rounded.ChildCare,
    "pets" to Icons.Rounded.Pets,
    "clothes" to Icons.Rounded.Checkroom,
    "movie" to Icons.Rounded.Movie,
    "gift" to Icons.Rounded.CardGiftcard,
    "wifi" to Icons.Rounded.Wifi,
    "phone" to Icons.Rounded.Smartphone,
    "receipt" to Icons.Rounded.ReceiptLong,
    "savings" to Icons.Rounded.Savings,
    "build" to Icons.Rounded.Build,
    "cleaning" to Icons.Rounded.CleaningServices,
    "calendar" to Icons.Rounded.Event,
    "warning" to Icons.Rounded.Warning,
    "bolt" to Icons.Rounded.Bolt,
    "person" to Icons.Rounded.Person,
    "favorite" to Icons.Rounded.Favorite,
    "send" to Icons.Rounded.Send
)

/** The colour choices, keyed by what the database stores. */
val EnvelopeColorChoices: List<Pair<String, Color>> = listOf(
    "emerald" to HazmnyColors.EmeraldGreen,
    "amber" to HazmnyColors.Amber,
    "blue" to HazmnyColors.BlueAccent,
    "red" to HazmnyColors.RedAlert,
    "navy" to HazmnyColors.NavyPrimary
)

/** The tints an envelope without a chosen colour cycles through: stable per name. */
private val EnvelopeFallbackColors = listOf(
    HazmnyColors.EmeraldGreen,
    HazmnyColors.BlueAccent,
    HazmnyColors.Amber,
    HazmnyColors.RedAlert,
    HazmnyColors.NavyPrimary
)

/**
 * What an envelope's tile shows. The icon is his choice, from the envelope editor, and
 * nothing is inferred from the name: an envelope he has not given an icon shows its own
 * initial instead. Every envelope therefore gets one treatment, never an icon for one and
 * a letter for the next. The tint falls back to a stable colour for the name, so two
 * envelopes still look different from each other.
 */
fun envelopeVisuals(
    name: String,
    iconKey: String? = null,
    colorKey: String? = null
): Pair<ImageVector?, Color> {
    val icon = iconKey?.let { key -> EnvelopeIconChoices.firstOrNull { it.first == key }?.second }
    val color = colorKey?.let { key -> EnvelopeColorChoices.firstOrNull { it.first == key }?.second }
        ?: EnvelopeFallbackColors[(name.hashCode().rem(EnvelopeFallbackColors.size) + EnvelopeFallbackColors.size) % EnvelopeFallbackColors.size]
    return icon to color
}
