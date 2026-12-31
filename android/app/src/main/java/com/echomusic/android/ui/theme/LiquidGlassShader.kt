/*
 * EchoMusic 液态玻璃「超光学」材质（AppStyle.LIQUID 的 1.17.0 升级）。
 *
 * 着色器来源：ref/CurrentMusicX/liquid_glass.agsl —— chen08209 上游项目
 * shaders/liquid_glass.frag @ 7fd417fb9a9a277c6a9339a8ac87f907df7c25f7，
 * 经 CurrentMusicX 适配为 Android RuntimeShader。
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * 下面的 ECHO_ULTRA_GLASS_SHADER 是那份 AGSL 的副本，只有一处改动：面板 SDF 从单一半径改成
 * 四角各自的半径（`uRadii`，因为 Compose 形状可能只圆上面两角，见 `roundedBoxDistance4`）。
 * 通过 Kyant backdrop 的 `effect(RenderEffect)` 插到「饱和度 → 模糊」之后，一次光学处理完成：
 * 圆角 SDF → 边缘斜面折射（bevel + rise）→ 边缘色散 → 自适应 tint → 定向轮廓高光（rim）
 * → 描边细线（hairline）→ 内发光。
 */
package com.echomusic.android.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.effect
import kotlin.math.hypot

/**
 * 照搬自 chen08209 上游 / CurrentMusicX 的 `liquid_glass.agsl`（GPL-3.0-only），仅把面板 SDF 改成逐角半径。
 * uniform 约定（按 Kyant backdrop 的坐标重算，见 [applyEchoUltraGlass]）：
 * `point` 单位是 dp、原点在玻璃元素左上角；`content.eval` 的坐标是捕获缓冲 px（含 padding）。
 */
internal val ECHO_ULTRA_GLASS_SHADER: String = """
// SPDX-License-Identifier: GPL-3.0-only
// chen08209's upstream project shaders/liquid_glass.frag, commit 7fd417fb9a9a277c6a9339a8ac87f907df7c25f7.
// Flutter sampler mapped to an Android RuntimeShader child. Gaussian frost is supplied by
// the backdrop capture. Circular Compose corners replace Flutter rounded superellipses.
// The ultra optical profile, smooth-min goo normals, adaptive tint and rim lighting remain.
uniform shader content;
uniform float4 uFrame;
uniform float4 uSample;
uniform float4 uPane;
uniform float4 uDrop;
uniform float4 uExtra; // optional third pill of a toolbar's GooSurface
uniform float uExtraBlend;
uniform float4 uGeometry; // radius, goo blend, has droplet, dp per pixel
uniform float uHalfMinor; // optical envelope, including the returning droplet
uniform float4 uOptics; // refraction, saturation, brightness, bevel
uniform float4 uTint;
uniform float4 uLight; // rim, width, tail, added
uniform float4 uEdge; // hairline, side hairline, menu shine, adaptive tint
uniform float4 uGlow;
uniform float3 uRimColor; // EchoMusic: 主题化轮廓高光颜色
uniform float3 uGlowColor; // EchoMusic: 主题化内发光颜色
uniform float3 uLens; // ultra dispersion, rim frost, rounded-end shade
uniform float2 uBounds;
uniform float4 uShineTurns0;
uniform float4 uShineTurns1;
// EchoMusic: 四角半径（左上、右上、右下、左下，dp）——Compose 形状有的只圆了上面两角（如评论输入条），
// 用单一半径会在没圆角的两个角裁出缺口，所以面板 SDF 改成逐角半径。
uniform float4 uRadii;
const float3 kLuma=float3(.2126,.7152,.0722);
const float kLine=.67;
const float kLineCap=.298;
const float kRimTail=4.5;

float roundedBoxDistance(float2 p,float2 halfSize,float radius) {
    float2 q=abs(p)-halfSize+radius;
    return length(max(q,0.0))+min(max(q.x,q.y),0.0)-radius;
}
float2 roundedBoxNormal(float2 p,float2 halfSize,float radius) {
    float2 q=abs(p)-halfSize+radius;
    float2 n=q.x>0.0&&q.y>0.0?normalize(q):(q.x>q.y?float2(1,0):float2(0,1));
    return n*float2(p.x<0.0?-1:1,p.y<0.0?-1:1);
}
// EchoMusic: per-corner radii variant of the rounded-box SDF (same math, radius chosen by quadrant).
float cornerRadiusAt(float2 p,float4 radii) {
    return p.x>=0.0?(p.y<=0.0?radii.y:radii.z):(p.y<=0.0?radii.x:radii.w);
}
float roundedBoxDistance4(float2 p,float2 halfSize,float4 radii) {
    float r=cornerRadiusAt(p,radii);
    float2 q=abs(p)-halfSize+r;
    return length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;
}
float2 roundedBoxNormal4(float2 p,float2 halfSize,float4 radii) {
    float r=cornerRadiusAt(p,radii);
    float2 q=abs(p)-halfSize+r;
    float2 n=q.x>0.0&&q.y>0.0?normalize(q):(q.x>q.y?float2(1,0):float2(0,1));
    return n*float2(p.x<0.0?-1:1,p.y<0.0?-1:1);
}
// upstream gooGeometry: polynomial smooth minimum and the same blended normals.
float3 gooGeometry(float2 point) {
    float2 p=point-uPane.xy;
    float d=roundedBoxDistance4(p,uPane.zw,uRadii);
    float2 normal=roundedBoxNormal4(p,uPane.zw,uRadii);
    if(uGeometry.z>.5) {
        float2 q=point-uDrop.xy;
        float di=roundedBoxDistance(q,uDrop.zw,min(uDrop.z,uDrop.w));
        float2 ni=roundedBoxNormal(q,uDrop.zw,min(uDrop.z,uDrop.w));
        float k=max(uGeometry.y,1e-3);
        float h=clamp(.5+.5*(di-d)/k,0.0,1.0);
        d=mix(di,d,h)-k*h*(1.0-h);
        float2 m=mix(ni,normal,h);
        normal=dot(m,m)>1e-8?normalize(m):normal;
    }
    if(min(uExtra.z,uExtra.w)>.05) {
        float2 q=point-uExtra.xy;
        float di=roundedBoxDistance(q,uExtra.zw,min(uExtra.z,uExtra.w));
        float2 ni=roundedBoxNormal(q,uExtra.zw,min(uExtra.z,uExtra.w));
        float k=max(uExtraBlend,1e-3);
        float h=clamp(.5+.5*(di-d)/k,0.0,1.0);
        d=mix(di,d,h)-k*h*(1.0-h);
        float2 m=mix(ni,normal,h);
        normal=dot(m,m)>1e-8?normalize(m):normal;
    }
    return float3(d,normal);
}
float4 sampleGlass(float2 point) {
    return content.eval(clamp((point-uSample.xy)/uSample.zw,float2(.5),uBounds-.5));
}
// A five-point mean matches the upstream adaptive tint's sampling, independent of rim refraction.
float4 sampleBehind(float2 point) {return sampleGlass(point);}
float4 sampleFrosted(float2 point,float sigma) {
    if(sigma<=.01)return sampleGlass(point);
    float4 sum=sampleGlass(point)*.4;
    // Additional rim frost; the capture already holds the pane's Gaussian frost.
    sum+=(sampleGlass(point+float2(sigma,0))+sampleGlass(point-float2(sigma,0))
        +sampleGlass(point+float2(0,sigma))+sampleGlass(point-float2(0,sigma)))*.15;
    return sum;
}

// LiquidGlassRim._turns / shineAround: light fades by position around the
// actual pane, rather than staying uniformly white along its straight sides.
float menuShineAround(float turn) {
    float4 firstEnds=float4(uShineTurns0.yzw,uShineTurns1.x);
    float3 lastEnds=uShineTurns1.yzw;
    float4 startLit=float4(1.0,.68,.48,.38);
    float4 lastLit=float4(.17,.07,.03,0.0);
    return startLit.x+dot(float4(startLit.yzw,lastLit.x)-startLit,
        clamp((turn-uShineTurns0)/max(firstEnds-uShineTurns0,float4(1e-5)),0.0,1.0))
        +dot(lastLit.yzw-lastLit.xyz,
        clamp((turn-uShineTurns1.xyz)/max(lastEnds-uShineTurns1.xyz,float3(1e-5)),0.0,1.0));
}
float shineShare(float a,float b,float start,float end,float share) {
    return max(min(b,end)-max(a,start),0.0)*share;
}
// Integrate the nine inward bands over a device pixel, as upstream does.
float menuShineAcross(float edge) {
    float a=max(edge-uGeometry.w*.5,0.0);
    float b=edge+uGeometry.w*.5;
    return (shineShare(a,b,0.0,1.0/3.0,1.0)+shineShare(a,b,1.0/3.0,2.0/3.0,.7)
        +shineShare(a,b,2.0/3.0,1.0,.47)+shineShare(a,b,1.0,5.0/3.0,.18)
        +shineShare(a,b,5.0/3.0,7.0/3.0,.12)+shineShare(a,b,7.0/3.0,3.0,.085)
        +shineShare(a,b,3.0,11.0/3.0,.065)+shineShare(a,b,11.0/3.0,13.0/3.0,.045)
        +shineShare(a,b,13.0/3.0,5.0,.035))/max(b-a,1e-4);
}

half4 main(float2 fragCoord) {
    float2 point=uFrame.xy+fragCoord*uFrame.zw;
    float3 geometry=gooGeometry(point);
    float coverageMask=clamp(.5-geometry.x/uGeometry.w,0.0,1.0);
    if(coverageMask<=0.0)return half4(0);
    float inset=max(-geometry.x,0.0);
    float edge=inset;
    float2 normal=geometry.yz;
    float halfMinor=uHalfMinor;
    float bevel=max(min(uOptics.w,halfMinor*.5),1e-3);
    float rise=1.0-clamp(inset/bevel,0.0,1.0);
    // The original circular bevel reads far inside at the rim, squeezing and mirroring content.
    float depth=min(uOptics.x,halfMinor)*(1.0-sqrt(1.0-rise*rise));
    bool lens=uOptics.x<0.0;
    float2 shift=lens?normal*-uOptics.x*smoothstep(0.0,bevel,inset)
        *(1.0-smoothstep(bevel,halfMinor,inset)):-normal*depth;
    float frost=uLens.y*rise*rise;
    float4 base=sampleFrosted(point+shift,frost);
    if(uLens.x>0.0&&inset<10.0) {
        float2 part=normal.yx*.5*uLens.x
            *(.6+.4*abs(normal.y)*max(1.0-inset/7.0,0.0))*(1.0-smoothstep(7.0,10.0,inset));
        float4 red=sampleFrosted(point+shift+part,frost);
        float4 blue=sampleFrosted(point+shift-part,frost);
        base=float4(red.r,base.g,blue.b,max(base.a,max(red.a,blue.a)));
    }
    float alpha=base.a;
    float3 color=base.rgb/max(alpha,1e-4);
    color=mix(float3(dot(color,kLuma)),color,uOptics.y)*uOptics.z;
    color*=1.0-uLens.z*abs(normal.x)*exp(-inset/3.0);
    float4 behind=sampleBehind(uPane.xy)
        +sampleBehind(uPane.xy+uPane.zw*float2(-.6,-.4))
        +sampleBehind(uPane.xy+uPane.zw*float2(.6,-.4))
        +sampleBehind(uPane.xy+uPane.zw*float2(-.6,.4))
        +sampleBehind(uPane.xy+uPane.zw*float2(.6,.4));
    behind*=.2;
    float behindLuma=dot(behind.rgb/max(behind.a,1e-4),kLuma);
    float clash=clamp((sign(uEdge.w)*(dot(uTint.rgb,kLuma)-behindLuma)-.3)/.5,0.0,1.0);
    float cover=uTint.a+(1.0-uTint.a)*clash*abs(uEdge.w);
    float coverage=alpha*(1.0-cover)+cover;
    float3 glass=color*alpha*(1.0-cover)+uTint.rgb*cover;
    float within=max(edge-kLine,0.0);
    float rise2=normal.y*normal.y;
    float rise4=rise2*rise2;
    float rise16=rise4*rise4*rise4*rise4;
    float facing=lens?smoothstep(.65,.95,abs(normal.y)):.5*rise2*abs(normal.y)*(1.0+rise16);
    float band=clamp(1.0-within/max(uLight.y,1e-3),0.0,1.0);
    float tail=clamp(1.0-max(inset-kLine,0.0)/kRimTail,0.0,1.0);
    float shine=min(uLight.x*facing*mix(band,tail,uLight.z),1.0);
    glass+=(uRimColor*coverage-(1.0-uLight.w)*glass)*shine;
    float line=clamp((kLine-edge)/uGeometry.w+.5,0.0,1.0);
    float across=abs(normal.x);
    float darken=mix(uEdge.x,uEdge.y,across*across*across);
    // The whole hairline is enabled by its style, including where its directional
    // darkening is zero. Skipping just those pixels leaves a raised straight rim.
    if((uEdge.x>0.0||uEdge.y>0.0)&&line>0.0) {
        float4 under=sampleGlass(point);
        float3 dark=max(under.rgb-kLineCap*under.a,.22*under.rgb);
        glass=mix(glass,mix(under.rgb,dark,darken),line);
        coverage=mix(coverage,under.a,line);
    }
    float2 toGlow=point-uGlow.xy;
    glass+=uGlowColor*uGlow.z*coverage*mix(exp(-dot(toGlow,toGlow)/max(uGlow.w*uGlow.w,1.0)),1.0,1.0/3.0);
    if(uEdge.z>0.0&&edge<5.0+uGeometry.w) {
        float2 centered=point-uPane.xy;
        float turn=atan(abs(centered.x),abs(centered.y));
        glass+=coverage*uEdge.z*menuShineAround(turn)*menuShineAcross(edge);
    }
    return half4(min(glass,float3(coverage)),coverage)*half(coverageMask);
}
""".trimIndent()

/**
 * 进程级探测：这套超光学着色器能不能在本机编译。
 * Android 13（API 33）以下没有 `RuntimeShader`，直接 false；33+ 用 `RuntimeShader(着色器)` 试编译一次
 * 并缓存结果（成功 true / 失败 false）。放在普通单例里，不需要 `remember`。
 */
object EchoUltraGlass {

    @Volatile
    private var cached: Boolean? = null

    fun isAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        cached?.let { return it }
        return synchronized(this) {
            cached ?: probe()
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun probe(): Boolean =
        runCatching { RuntimeShader(ECHO_ULTRA_GLASS_SHADER) }
            .isSuccess
            .also { cached = it }
}

/**
 * 液态玻璃超光学材质的配方（dp / 0..1 强度）。字段与 `liquid_glass.agsl` 的 uniform 一一对应：
 * `tint`/`tintAlpha` → `uTint`，`saturation`/`brightness`/`refractionDp`/`bevelDp` → `uOptics`，
 * `rim*` → `uLight`，`hairline`/`sideHairline`/`adaptiveTint` → `uEdge`，
 * `dispersion`/`rimFrost` → `uLens`。`frostSigmaDp` 是喂给着色器之前的模糊半径（dp），
 * `fallback*` 是着色器抛异常时退回 Kyant `lens()` 折射的参数（dp）。
 */
data class UltraGlassSpec(
    val tint: Color = Color.White,
    val saturation: Float,
    val brightness: Float = 1f,
    val tintAlpha: Float,
    val refractionDp: Float,
    val bevelDp: Float,
    val dispersion: Float,
    val rimFrost: Float,
    val rim: Float,
    val rimWidthDp: Float,
    val rimTail: Float,
    val rimAdded: Float,
    val hairline: Float,
    val sideHairline: Float,
    val adaptiveTint: Float,
    val frostSigmaDp: Float,
    val fallbackRefractionHeightDp: Float = 14f,
    val fallbackRefractionAmountDp: Float = 24f,
    /** 主题化轮廓高光（uRimColor）；默认白色保持旧配方兼容。 */
    val rimColor: Color = Color.White,
    /** 主题化内发光颜色（uGlowColor）。 */
    val glowColor: Color = Color.White,
    /** 按压 / 悬停时叠加的主题色高光，供交互层使用。 */
    val highlightColor: Color = Color.White,
)

// 三档强度：0 = 小胶囊 / 小 chip（light），1 = 普通卡片，2 = 强卡片（strong）。
// 2.2.0：向 CurrentMusicX 液态底栏的「清透薄玻璃」配方靠拢 —— 约 1.8–3dp 霜化、24–44dp 镜片折射、
// 40% 左右的表面着色、0.56–0.60 的高亮轮廓；比旧版更通透、亮边更清晰，同时保留主题色自适应。
private val SaturationLight = floatArrayOf(1.70f, 1.95f, 2.15f)
private val SaturationDark = floatArrayOf(2.10f, 2.40f, 2.60f)
private val TintAlphaLight = floatArrayOf(0.16f, 0.26f, 0.34f)
private val TintAlphaDark = floatArrayOf(0.10f, 0.16f, 0.22f)
private val RimLight = floatArrayOf(0.60f, 0.58f, 0.56f)
private val RimDark = floatArrayOf(0.44f, 0.42f, 0.40f)
private val RefractionDp = floatArrayOf(24f, 34f, 44f)
private val BevelDp = floatArrayOf(16f, 20f, 24f)
private val Dispersion = floatArrayOf(1.4f, 3.2f, 5.0f)
private val RimFrost = floatArrayOf(0.5f, 0.9f, 1.0f)
private val RimWidthDp = floatArrayOf(1.2f, 1.3f, 1.3f)
// 2.2.0 再降一档模糊：玻璃本体更清透，底下的列表 / 封面细节更容易辨认，折射与亮边仍然保留
private val FrostSigmaDp = floatArrayOf(1.8f, 2.4f, 3.0f)
private val FallbackRefractionAmountDp = floatArrayOf(24f, 26f, 30f)
// 玻璃整体略提亮（与底栏胶囊白色底层的提亮感一致）
private const val GlassBrightness = 1.03f

/**
 * 按「强/普通/小胶囊」+「浅色/深色」给出这套着色器的配方。
 * 数值参照 CurrentMusicX 的超光学档位（saturation 2.08/1.75 一带、refraction 60、bevel 20、
 * dispersion 2.5–4.5、rim .40–.45、hairline .25/.75、adaptive ±.40），按本应用的浅色粉蓝紫背景
 * 与深色背景微调：浅色更透（tintAlpha 低、rim 略高），深色更薄（tintAlpha 0.07–0.17、hairline 更轻）。
 * 提亮/压暗只在这套参数上动，不改着色器。
 */
fun echoUltraGlassSpec(
    strong: Boolean,
    light: Boolean,
    dark: Boolean,
    theme: LiquidGlassTheme? = null,
): UltraGlassSpec {
    val tier = when {
        strong -> 2
        light -> 0
        else -> 1
    }
    val spec = UltraGlassSpec(
        tint = Color.White,
        saturation = (if (dark) SaturationDark else SaturationLight)[tier],
        brightness = GlassBrightness,
        tintAlpha = (if (dark) TintAlphaDark else TintAlphaLight)[tier],
        refractionDp = RefractionDp[tier],
        bevelDp = BevelDp[tier],
        dispersion = Dispersion[tier],
        rimFrost = RimFrost[tier],
        rim = (if (dark) RimDark else RimLight)[tier],
        rimWidthDp = RimWidthDp[tier],
        rimTail = 0.17f,
        rimAdded = 0.38f,
        hairline = if (dark) 0.14f else 0.25f,
        sideHairline = if (dark) 0.40f else 0.75f,
        adaptiveTint = if (dark) -0.40f else 0.40f,
        frostSigmaDp = FrostSigmaDp[tier],
        fallbackRefractionHeightDp = 14f,
        fallbackRefractionAmountDp = FallbackRefractionAmountDp[tier],
    )
    if (theme == null) return spec.sanitized()
    // 主题色不只换背景：玻璃 tint、亮边 / 辉光的色相、饱和度、折射与色散一起自适应。
    return spec.copy(
        tint = theme.tint,
        saturation = spec.saturation + theme.saturationBoost,
        refractionDp = spec.refractionDp * theme.refractionScale,
        dispersion = spec.dispersion + theme.dispersionBoost,
        rim = spec.rim * theme.rimStrength,
        rimColor = theme.rim,
        glowColor = theme.glow,
        highlightColor = theme.highlight,
    ).sanitized()
}

/** 把所有会写进 uniform 的数值夹到着色器能接受的区间。 */
private fun UltraGlassSpec.sanitized(): UltraGlassSpec = copy(
    saturation = saturation.coerceAtLeast(1f),
    brightness = brightness.coerceAtLeast(0f),
    tintAlpha = tintAlpha.coerceIn(0f, 1f),
    refractionDp = refractionDp.coerceAtLeast(0f),
    bevelDp = bevelDp.coerceAtLeast(0f),
    dispersion = dispersion.coerceAtLeast(0f),
    rimFrost = rimFrost.coerceAtLeast(0f),
    rim = rim.coerceIn(0f, 1f),
    rimWidthDp = rimWidthDp.coerceAtLeast(0f),
    rimTail = rimTail.coerceIn(0f, 1f),
    rimAdded = rimAdded.coerceIn(0f, 1f),
    hairline = hairline.coerceIn(0f, 1f),
    sideHairline = sideHairline.coerceIn(0f, 1f),
    adaptiveTint = adaptiveTint.coerceIn(-1f, 1f),
    frostSigmaDp = frostSigmaDp.coerceAtLeast(0f),
    fallbackRefractionHeightDp = fallbackRefractionHeightDp.coerceAtLeast(0f),
    fallbackRefractionAmountDp = fallbackRefractionAmountDp.coerceAtLeast(0f),
    tint = tint.copy(alpha = 1f),
    rimColor = rimColor.copy(alpha = 1f),
    glowColor = glowColor.copy(alpha = 1f),
    highlightColor = highlightColor.copy(alpha = 1f),
)

/**
 * 把超光学着色器接到 Kyant backdrop 的效果链上（外层）：饱和度 → 模糊 → 本着色器。
 * 必须在 `padding` 设好之后调用 —— 着色器的采样坐标 / `uBounds` 都依赖 padding。
 *
 * 坐标换算（Kyant 的约定，与参考项目自己的 `downscaleFactor` 写法不同）：
 * - 离屏层尺寸 = (W + 2P, H + 2P) px，元素原点在层内 (P, P)；
 * - 着色器 `point` 单位 dp、原点在元素左上角 → `point = uFrame.xy + fragCoord * uFrame.zw`
 *   = (fragCoord - P) / d；
 * - `content.eval` 吃的是捕获缓冲 px → `(point - uSample.xy) / uSample.zw` = point * d + P；
 * - `uGeometry.w` = 每像素多少 dp = 1/d（没有降采样）；`uBounds` 是含 padding 的层尺寸 px。
 * 画布尺寸非法（<=0 / non-finite）时直接返回，不设 effect。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun BackdropEffectScope.applyEchoUltraGlass(shape: Shape, spec: UltraGlassSpec) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || !w.isFinite() || !h.isFinite()) return
    val d = density
    if (d <= 0f || !d.isFinite()) return

    val s = spec.sanitized()
    val p = padding
    val radii = cornerRadiiPx(shape, size, layoutDirection, this)
    val radius = radii.min()
    val shader = obtainRuntimeShader(ULTRA_GLASS_SHADER_KEY, ECHO_ULTRA_GLASS_SHADER)
    shader.setFloatUniform("uFrame", -p / d, -p / d, 1f / d, 1f / d)
    shader.setFloatUniform("uSample", -p / d, -p / d, 1f / d, 1f / d)
    shader.setFloatUniform("uPane", w / 2f / d, h / 2f / d, w / 2f / d, h / 2f / d)
    shader.setFloatUniform("uDrop", 0f, 0f, 0f, 0f)
    shader.setFloatUniform("uExtra", 0f, 0f, 0f, 0f)
    shader.setFloatUniform("uExtraBlend", 0f)
    shader.setFloatUniform("uGeometry", radius / d, 0f, 0f, 1f / d)
    shader.setFloatUniform("uHalfMinor", minOf(w, h) / 2f / d)
    shader.setFloatUniform("uOptics", s.refractionDp, s.saturation, s.brightness, s.bevelDp)
    shader.setFloatUniform("uTint", s.tint.red, s.tint.green, s.tint.blue, s.tintAlpha)
    shader.setFloatUniform("uLight", s.rim, s.rimWidthDp, s.rimTail, s.rimAdded)
    shader.setFloatUniform("uEdge", s.hairline, s.sideHairline, 0f, s.adaptiveTint)
    shader.setFloatUniform("uLens", s.dispersion, s.rimFrost, 0f)
    shader.setFloatUniform("uGlow", w / 2f / d, h / 2f / d, 0f, hypot(w, h) / 2f / d)
    shader.setFloatUniform("uRimColor", s.rimColor.red, s.rimColor.green, s.rimColor.blue)
    shader.setFloatUniform("uGlowColor", s.glowColor.red, s.glowColor.green, s.glowColor.blue)
    shader.setFloatUniform("uBounds", w + 2f * p, h + 2f * p)
    shader.setFloatUniform("uShineTurns0", 0f, 0.5f, 1f, 1.5f)
    shader.setFloatUniform("uShineTurns1", 2f, 2.5f, 3f, 1.5708f)
    shader.setFloatUniform(
        "uRadii",
        radii[0] / d, radii[1] / d, radii[2] / d, radii[3] / d,
    )
    effect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
}

private const val ULTRA_GLASS_SHADER_KEY = "EchoUltraGlass"

/**
 * 形状四角圆角半径（px）：`[左上, 右上, 右下, 左下]`，每个都夹到 ≤ 半短边。
 * 圆角形状从 outline 的 `roundRect` 逐角取（只圆上面两角的底部面板 / 只圆某些角的卡片都能正确贴合）；
 * 非圆角形状按半短边（胶囊 / 圆形）处理。
 */
private fun cornerRadiiPx(
    shape: Shape,
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
): FloatArray {
    val halfMinor = minOf(size.width, size.height) / 2f
    val outline = shape.createOutline(size, layoutDirection, density)
    if (outline !is Outline.Rounded) return FloatArray(4) { halfMinor }
    val rr = outline.roundRect
    return floatArrayOf(
        rr.topLeftCornerRadius.x,
        rr.topRightCornerRadius.x,
        rr.bottomRightCornerRadius.x,
        rr.bottomLeftCornerRadius.x,
    ).also { arr -> for (i in arr.indices) arr[i] = arr[i].coerceIn(0f, halfMinor) }
}
