package xyz.zidajoseph.speedometerlimitermanager.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.zidajoseph.speedometerlimitermanager.R
import kotlin.math.min

val Ink = Color(HaloColors.INK)
val InkSoft = Color(HaloColors.INK_SOFT)
val InkOff = Color(HaloColors.INK_OFF)
val Accent = Color(HaloColors.CALM.accent)
val OnAccent = Color(HaloColors.BACKGROUND)
val PanelFill = Color(HaloColors.FILL_OFF)
val ButtonFill = Color(0x14FFFFFF)

private val Outfit = FontFamily(
    Font(R.font.outfit_light, FontWeight.Light),
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
)

/**
 * Fond Halo, et unité de mesure de la maquette : à l'intérieur, 1 dp vaut 1 pixel d'un écran 1280 × 720.
 *
 * Les autoradios déclarent souvent une densité fausse. Tout est donc proportionnel à la taille
 * réelle de l'écran, sans tenir compte de la densité ni de la taille de police du système.
 */
@Composable
fun HaloScreen(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Color(HaloColors.BACKGROUND))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val unit = min(constraints.maxWidth / 1280f, constraints.maxHeight / 720f)
        CompositionLocalProvider(LocalDensity provides Density(unit, fontScale = 1f)) { content() }
    }
}

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 24,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Ink,
    lineHeight: Int = size * 5 / 4,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) = BasicText(
    text = text,
    modifier = modifier,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    style = TextStyle(
        color = color,
        fontFamily = Outfit,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        textAlign = align,
        fontFeatureSettings = "tnum",
    ),
)

/**
 * Grand nombre, qui occupe [height] dans la mise en page sans être coupé.
 * La police réserve sinon beaucoup de vide au-dessus et en dessous des chiffres.
 */
@Composable
fun BigNumber(text: String, size: Int, height: Int, color: Color = Ink) = Label(
    text,
    Modifier.height(height.dp).wrapContentHeight(unbounded = true),
    size = size,
    weight = FontWeight.Light,
    color = color,
)

/** Décorative : le texte voisin ou le bouton porte la description. */
@Composable
fun Icon(@DrawableRes id: Int, size: Int, tint: Color = Ink, modifier: Modifier = Modifier) =
    Image(painterResource(id), contentDescription = null, modifier.size(size.dp), colorFilter = ColorFilter.tint(tint))

/** Bouton en pilule, avec icône et texte. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    primary: Boolean = false,
    height: Int = 64,
) = Row(
    modifier
        .height(height.dp)
        .clip(CircleShape)
        .background(if (primary) Accent else ButtonFill)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 26.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
) {
    val ink = if (primary) OnAccent else Ink
    if (icon != null) Icon(icon, 28, ink)
    Label(text, size = 23, color = ink, weight = if (primary) FontWeight.Medium else FontWeight.Normal)
}

/** Bouton rond ou carré portant un seul symbole. */
@Composable
fun SymbolButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 64,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) = Box(
    modifier
        .size(size.dp)
        .clip(shape)
        .background(ButtonFill)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
) { content() }

/** Dessin de l'interrupteur ; l'appui est géré par la ligne ou la carte qui le contient. */
@Composable
fun SwitchMark(on: Boolean, accent: Color = Accent) = Box(
    Modifier
        .size(96.dp, 54.dp)
        .clip(CircleShape)
        .background(if (on) accent else Color(0x29FFFFFF))
        .padding(6.dp),
    contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(if (on) OnAccent else Color(0xFFC3CDD3)))
}

/** Choix exclusif entre quelques valeurs. */
@Composable
fun <T> Segments(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.clip(CircleShape).background(ButtonFill).padding(5.dp).selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
) {
    options.forEach { (value, text) ->
        val on = value == selected
        Box(
            Modifier
                .height(54.dp)
                .clip(CircleShape)
                .background(if (on) Accent else Color.Transparent)
                .selectable(on, role = Role.RadioButton) { onSelect(value) }
                .padding(horizontal = 19.dp),
            contentAlignment = Alignment.Center,
        ) {
            Label(text, size = 22, weight = FontWeight.Medium, color = if (on) OnAccent else Ink)
        }
    }
}

/** En-tête des écrans secondaires. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.height(64.dp),
    horizontalArrangement = Arrangement.spacedBy(20.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    SymbolButton(stringResource(R.string.back), onBack) { Icon(R.drawable.ic_back, 34) }
    Label(title, Modifier.weight(1f).semantics { heading() }, size = 36, weight = FontWeight.Medium)
    trailing()
}

fun Modifier.haloPanel(fill: Color = PanelFill, edge: Color = Color(HaloColors.EDGE_OFF), radius: Int = 44): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape).background(fill).border(2.dp, edge, shape)
}
