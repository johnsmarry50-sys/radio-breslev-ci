package ci.radiobreslev.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ci.radiobreslev.app.R
import ci.radiobreslev.app.data.Book
import ci.radiobreslev.app.data.Track
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/* ------------------------------------------------------------------ effets */

/** Effet 3D au toucher : la carte s’enfonce et bascule légèrement. */
fun Modifier.press3d(source: MutableInteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "scale")
    val r by animateFloatAsState(if (pressed) 7f else 0f, spring(stiffness = Spring.StiffnessMedium), label = "tilt")
    graphicsLayer {
        scaleX = s
        scaleY = s
        rotationX = r
        cameraDistance = 16f * density
    }
}

/** Carte en relief : dégradé, ombre portée, liseré de lumière en haut. */
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    brush: Brush = C.card,
    corner: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(corner)
    val click = if (onClick != null) Modifier.clickable(interactionSource = src, indication = ripple(), onClick = onClick) else Modifier
    Box(
        modifier
            .press3d(src)
            .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(brush)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.02f))), shape)
            .then(click),
        content = content,
    )
}

/* -------------------------------------------------------------- pochettes */

/** Pochette RadioKing ; la flamme s’affiche pendant le chargement. */
@Composable
fun CoverImage(url: String, modifier: Modifier = Modifier) {
    Box(
        modifier.background(Brush.radialGradient(listOf(Color(0xFF5A2A10), C.Night))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.flamme),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.6f),
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Pochette en 3D : elle flotte doucement pendant l’écoute et se penche sous le doigt. */
@Composable
fun Cover3D(url: String, playing: Boolean, modifier: Modifier = Modifier) {
    val float = rememberInfiniteTransition(label = "float")
    val sway by float.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sway",
    )
    val amp by animateFloatAsState(if (playing) 1f else 0.3f, tween(900), label = "amp")
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = { scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = 0.45f, stiffness = 180f)) } },
                onDragCancel = { scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = 0.45f, stiffness = 180f)) } },
            ) { change, d ->
                change.consume()
                scope.launch {
                    drag.snapTo(Offset((drag.value.x + d.x).coerceIn(-260f, 260f), (drag.value.y + d.y).coerceIn(-260f, 260f)))
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        // Halo de la flamme derrière la pochette
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = 1.25f; scaleY = 1.25f; alpha = 0.55f + 0.25f * amp }
                .background(Brush.radialGradient(listOf(C.Fire.copy(alpha = 0.55f), C.Fire.copy(alpha = 0.12f), Color.Transparent))),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    rotationY = sway * 8f * amp + drag.value.x / 10f
                    rotationX = -sway * 3f * amp - drag.value.y / 10f
                    translationY = -sway * 6f * amp
                    cameraDistance = 14f * density
                    shadowElevation = 30.dp.toPx()
                    this.shape = shape
                    clip = true
                },
        ) {
            CoverImage(url, Modifier.fillMaxSize())
            // Reflet de lumière
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.22f),
                            0.35f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.18f),
                        ),
                    ),
            )
        }
    }
}

/* ------------------------------------------------------------ bouton 3D */

@Composable
fun PlayButton3D(playing: Boolean, busy: Boolean, size: Dp, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "press")
    Box(
        Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(22.dp, CircleShape, ambientColor = C.Gold, spotColor = C.GoldDeep)
            .clip(CircleShape)
            .background(Brush.radialGradient(0f to C.GoldLight, 0.55f to C.Gold, 1f to C.GoldDeep))
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Reflet en haut du bouton
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = size * 0.07f)
                .size(size * 0.58f, size * 0.3f)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent))),
        )
        Crossfade(targetState = playing || busy, label = "icon") { on ->
            Icon(
                imageVector = if (on) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (on) "Mettre en pause" else "Écouter le direct",
                tint = C.Night,
                modifier = Modifier.size(size * 0.5f),
            )
        }
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.fillMaxSize().padding(3.dp),
                color = C.Night.copy(alpha = 0.55f),
                strokeWidth = 3.dp,
            )
        }
    }
}

/** Petit bouton rond des commandes du lecteur. */
@Composable
fun RoundAction(icon: ImageVector, label: String, active: Boolean = false, tint: Color = C.Ink, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (active) C.Gold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f), label = "bg")
    Box(
        Modifier
            .size(52.dp)
            .press3d(src)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
            .clickable(interactionSource = src, indication = ripple(), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (active) C.Gold else tint, modifier = Modifier.size(24.dp))
    }
}

/* -------------------------------------------------------------- éléments */

@Composable
fun LivePill(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "live")
    val a by t.animateFloat(1f, 0.25f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dot")
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).graphicsLayer { alpha = a }.clip(CircleShape).background(C.Live))
        Spacer(Modifier.width(7.dp))
        Text("En direct", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 26.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.headlineSmall, color = C.Ink, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Pastille d’icône dorée en relief. */
@Composable
fun IconBadge(icon: ImageVector, size: Dp = 44.dp, brush: Brush = C.gold, tint: Color = C.Night) {
    Box(
        Modifier
            .size(size)
            .shadow(10.dp, CircleShape, ambientColor = C.GoldDeep, spotColor = C.GoldDeep)
            .clip(CircleShape)
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = size * 0.06f)
                .size(size * 0.6f, size * 0.3f)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent))),
        )
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.Surface2)
            .border(1.dp, C.Line, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            val bg by animateColorAsState(if (on) C.Gold else Color.Transparent, tween(220), label = "seg")
            val fg by animateColorAsState(if (on) C.Night else C.Muted, tween(220), label = "segText")
            Box(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

/** Barre de progression du titre en cours (mise à jour toutes les demi-secondes, sans toucher au reste de l’écran). */
@Composable
fun TrackProgress(track: Track?, modifier: Modifier = Modifier) {
    if (track == null || track.end <= track.start) return
    val now by produceState(System.currentTimeMillis(), track) {
        while (true) {
            value = System.currentTimeMillis()
            delay(500)
        }
    }
    val d = track.end - track.start
    val el = (now - track.start).coerceIn(0L, d)
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(el.toFloat() / d.toFloat())
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(C.Gold, C.Fire))),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(mmss(el), color = C.Muted, style = MaterialTheme.typography.labelSmall)
            Text("-" + mmss(d - el), color = C.Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

fun mmss(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/* -------------------------------------------------------------- livres 3D */

/** Livre en relief : couverture bleu nuit, dos ombré, tranche des pages et cadre doré. */
@Composable
fun Book3D(book: Book, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 14.dp, bottomEnd = 14.dp)
    Box(
        modifier
            .width(136.dp)
            .height(190.dp)
            .press3d(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        // Tranche des pages
        Box(
            Modifier
                .fillMaxSize()
                .offset(x = 6.dp, y = 5.dp)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(Color(0xFFCDBE9C), Color(0xFFF1E6CB)))),
        )
        Box(
            Modifier
                .fillMaxSize()
                .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xFF2E4588), Color(0xFF16224A), C.Night))),
        ) {
            Box(Modifier.fillMaxHeight().width(14.dp).background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))))
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(9.dp)
                    .border(1.dp, C.Gold.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
            )
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    book.he,
                    fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp,
                    color = C.GoldLight, textAlign = TextAlign.Center, maxLines = 3,
                )
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = C.Fire, modifier = Modifier.size(22.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(book.fr, color = Color.White, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (book.note.isNotBlank()) {
                        Text(book.note, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // Lumière qui glisse sur la couverture
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(0f to Color.White.copy(alpha = 0.16f), 0.4f to Color.Transparent)))
        }
    }
}

/** Carrousel en perspective : les éléments pivotent selon leur distance au centre. */
@Composable
fun <T> CoverFlow(items: List<T>, itemWidth: Dp, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val state = rememberLazyListState()
    LazyRow(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        itemsIndexed(items) { index, item ->
            Box(
                Modifier
                    .width(itemWidth)
                    .graphicsLayer {
                        val info = state.layoutInfo
                        val v = info.visibleItemsInfo.firstOrNull { it.index == index }
                        if (v != null) {
                            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val f = ((v.offset + v.size / 2f - center) / v.size).coerceIn(-2f, 2f)
                            rotationY = -f * 24f
                            val sc = 1f - abs(f) * 0.08f
                            scaleX = sc
                            scaleY = sc
                        }
                        cameraDistance = 12f * density
                    },
            ) { content(item) }
        }
    }
}
