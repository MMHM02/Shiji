package com.shiji.app.navigation

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.theme.LocalNavigationColor
import com.shiji.app.ui.components.pressScale
import kotlin.math.abs
import kotlin.math.sin

private val barHeight = 64.dp
internal val TabBarClearance = barHeight + 20.dp
internal val supportsGlassBackdrop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
internal fun GlassTabBar(
    pager: PagerState,
    dark: Boolean,
    backdrop: GraphicsLayer,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var origin by remember { mutableStateOf(Offset.Zero) }
    var lensSize by remember { mutableStateOf(IntSize.Zero) }
    val inset = 5.dp
    val density = LocalDensity.current
    val blur = with(density) { 3.dp.toPx() }
    val rim = with(density) { 12.dp.toPx() }
    val bend = with(density) { 12.dp.toPx() }
    val effect = remember(lensSize, blur, rim, bend) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lensSize != IntSize.Zero) {
            glassEffect(lensSize, blur, rim, bend)
        } else null
    }
    val tint = colors.surface.copy(alpha = when {
        effect == null -> .95f
        dark -> .36f
        else -> .25f
    })
    val navigationColor = LocalNavigationColor.current ?: colors.primary
    val selectedInk = remember(navigationColor, colors.onSurface, colors.surface) {
        tabInk(navigationColor, colors.onSurface, colors.surface)
    }
    val labelStyle = MaterialTheme.typography.labelMedium.copy(shadow = if (effect == null) null else Shadow(
        color = (if (dark) Color.Black else Color.White).copy(alpha = .82f),
        blurRadius = with(density) { 3.dp.toPx() }
    ))
    val specular = remember(dark) {
        Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (dark) .07f else .16f),
            Color.Transparent,
            Color.Black.copy(alpha = if (dark) .055f else .025f)
        ))
    }
    val rimLight = remember(dark) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = if (dark) .49f else .97f),
            .38f to Color.White.copy(alpha = if (dark) .23f else .64f),
            .72f to Color.Black.copy(alpha = if (dark) .35f else .10f),
            1f to Color.White.copy(alpha = if (dark) .34f else .83f)
        )
    }
    Box(
        modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = if (bottomNavTabs.size > 3) 350.dp else 320.dp)
            .fillMaxWidth().height(barHeight)
            .shadow(4.dp, CircleShape).clip(CircleShape)
            .onGloballyPositioned {
                origin = it.positionInRoot()
                lensSize = it.size
            }
    ) {
        if (effect != null) {
            Spacer(Modifier.matchParentSize().graphicsLayer { renderEffect = effect }.drawBehind {
                translate(-origin.x, -origin.y) { drawLayer(backdrop) }
            })
        }
        Spacer(Modifier.matchParentSize().background(tint).background(specular)
            .border(1.dp, rimLight, CircleShape))

        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val lensTint = Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (dark) .10f else .22f),
            navigationColor.copy(alpha = if (dark) .17f else .12f)
        ))
        Box(Modifier.matchParentSize().padding(inset)) {
            Spacer(
                Modifier.fillMaxHeight().fillMaxWidth(1f / bottomNavTabs.size)
                    .graphicsLayer {
                        val page = pager.currentPage + pager.currentPageOffsetFraction
                        val travel = sin(Math.PI * abs(pager.currentPageOffsetFraction)).toFloat()
                        val direction = if (rtl) -1 else 1
                        translationX = size.width * page * direction
                        scaleX = 1f + travel * .19f
                        scaleY = 1f - travel * .13f
                    }
                    .padding(horizontal = 2.dp)
                    .background(lensTint, CircleShape)
                    .border(1.dp, Color.White.copy(alpha = if (dark) .35f else .79f), CircleShape)
            )
        }
        Row(Modifier.matchParentSize().padding(inset).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            bottomNavTabs.forEachIndexed { index, tab ->
                val selected = pager.targetPage == index
                val ink by animateColorAsState(if (selected) selectedInk else colors.onSurface,
                    animationSpec = tween(145), label = "导航颜色")
                val press = remember { MutableInteractionSource() }

                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).pressScale(press)
                        .selectable(selected, interactionSource = press, indication = LocalIndication.current,
                            role = Role.Tab, onClick = feedbackClick { onSelect(index) }),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null,
                        modifier = Modifier.size(22.dp), tint = ink)
                    Text(
                        text = tab.localizedLabel(),
                        style = labelStyle,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavTab.localizedLabel(): String = when (route) {
    "home" -> t("首页", "首頁", "Home", "ホーム", "Inicio", "Accueil")
    "data" -> t("数据", "數據", "Data", "データ", "Datos", "Données")
    "health_journal" -> t("健康", "健康", "Health", "健康", "Salud", "Santé")
    "profile" -> t("我的", "我的", "Profile", "マイページ", "Perfil", "Profil")
    else -> label
}

private fun tabInk(accent: Color, ink: Color, background: Color): Color {
    val base = background.luminance()
    fun contrast(color: Color): Float {
        val foreground = color.luminance()
        return (maxOf(foreground, base) + .05f) / (minOf(foreground, base) + .05f)
    }
    if (contrast(accent) >= 4.5f) return accent

    var low = 0f
    var high = 1f
    repeat(9) {
        val mid = (low + high) / 2f
        if (contrast(lerp(accent, ink, mid)) >= 4.5f) high = mid else low = mid
    }
    return lerp(accent, ink, high)
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun glassEffect(size: IntSize, blur: Float, rim: Float, bend: Float): RenderEffect {
    val base = android.graphics.RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return base.asComposeRenderEffect()
    val refraction = capsuleRefraction(size, rim, bend)
    return android.graphics.RenderEffect.createChainEffect(refraction, base).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun capsuleRefraction(size: IntSize, rim: Float, bend: Float): android.graphics.RenderEffect {
    val shader = RuntimeShader("""
        uniform shader backdrop;
        uniform float2 dimensions;
        uniform float rim;
        uniform float bend;

        half4 main(float2 p) {
            float radius = min(dimensions.x, dimensions.y) * 0.5;
            float2 axis = float2(clamp(p.x, radius, dimensions.x - radius), dimensions.y * 0.5);
            float2 outward = p - axis;
            float distance = length(outward);
            float depth = radius - distance;
            float band = 1.0 - smoothstep(0.0, rim, depth);
            float2 normal = outward / max(distance, 1.0);
            float2 samplePoint = p - normal * bend * band * band;
            half4 scene = backdrop.eval(samplePoint);
            float lightFacing = clamp(dot(normal, float2(-0.55, -0.83)), -1.0, 1.0);
            float edge = band * band * band;
            half3 reflected = mix(scene.rgb, half3(scene.a), half(max(lightFacing, 0.0) * edge * 0.23));
            reflected *= half(1.0 - max(-lightFacing, 0.0) * edge * 0.15);
            return half4(reflected, scene.a);
        }
    """.trimIndent()).apply {
        setFloatUniform("dimensions", size.width.toFloat(), size.height.toFloat())
        setFloatUniform("rim", rim)
        setFloatUniform("bend", bend)
    }
    return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
}
