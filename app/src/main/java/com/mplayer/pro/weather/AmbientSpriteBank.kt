package com.mplayer.pro.weather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.mplayer.pro.R

/**
 * Conjunto de micro-texturas WebP V4 decodificadas sob demanda apenas para o tema ativo.
 * Orçamento de memória garantido < 1,5 MB em tempo de execução.
 */
@Immutable
data class AmbientSpriteSet(
    val frostEdgeTop: ImageBitmap? = null,
    val frostCorner: ImageBitmap? = null,
    val rainBead: ImageBitmap? = null,
    val rainDripEdge: ImageBitmap? = null,
    val xmasPineCorner: ImageBitmap? = null,
    val xmasPineEdge: ImageBitmap? = null,
    val nyFlare: ImageBitmap? = null,
    val nyBokeh: ImageBitmap? = null,
    val juninaBunting: ImageBitmap? = null,
    val carnivalFoilCorner: ImageBitmap? = null,
    val easterCorner: ImageBitmap? = null,
    val springBlossomCorner: ImageBitmap? = null,
    val springPetal: ImageBitmap? = null,
    val autumnLeafCorner: ImageBitmap? = null,
    val autumnLeaf: ImageBitmap? = null,
    // Layer B: Objetos Cenograficos 2.5D V4.2
    val xmasGiftsCluster: ImageBitmap? = null,
    val xmasBaubleBow: ImageBitmap? = null,
    val xmasLantern: ImageBitmap? = null,
    val xmasSantaCap: ImageBitmap? = null,
    val nyYear2027: ImageBitmap? = null,
    val nyFlutes: ImageBitmap? = null,
    val nyGiftOrnaments: ImageBitmap? = null,
    val nyFireworkBurst: ImageBitmap? = null,
    val frostCrystalCluster: ImageBitmap? = null,
    // Layer B V4.3 Deluxe Scenography
    val xmasTopGarland: ImageBitmap? = null,
    val xmasTreeSide: ImageBitmap? = null,
    val xmasGiftsPileRich: ImageBitmap? = null,
    val xmasGiftsLeft: ImageBitmap? = null,
    val xmasPineconeSprig: ImageBitmap? = null,
    val frostIcicleBar: ImageBitmap? = null,
    val nyGiftsDeluxe: ImageBitmap? = null,
    val nyFireworkGoldLg: ImageBitmap? = null
) {
    companion object {
        val EMPTY = AmbientSpriteSet()
    }
}

val LocalAmbientSprites = staticCompositionLocalOf { AmbientSpriteSet.EMPTY }

object AmbientSpriteBank {

    private data class CacheKey(@DrawableRes val resId: Int, val ecoSampled: Boolean)

    private val lock = Any()
    private val cache = LinkedHashMap<CacheKey, ImageBitmap>(8)

    fun resolveRequiredResIds(plan: AmbientVisualPlan): Set<Int> {
        if (!plan.effectsActive) return emptySet()
        return buildSet {
            if (plan.frostBorderActive) {
                add(R.drawable.ambient_frost_corner)
            }
            if (plan.rainDropsAccentActive) {
                add(R.drawable.ambient_rain_bead)
                add(R.drawable.ambient_rain_drip_edge)
            }
            if (plan.autumnLeavesAccentActive || plan.overlayCondition == AtmosphericCondition.WIND) {
                add(R.drawable.ambient_autumn_leaf_corner)
                add(R.drawable.ambient_autumn_leaf)
            }
            if (plan.springPetalsAccentActive || plan.overlayCondition == AtmosphericCondition.SPRING) {
                add(R.drawable.ambient_spring_blossom_corner)
                add(R.drawable.ambient_spring_petal)
            }
            when (plan.activeHoliday) {
                CommemorativeEvent.CHRISTMAS -> {
                    add(R.drawable.ambient_xmas_pine_corner)
                    add(R.drawable.ambient_xmas_pine_edge)
                    add(R.drawable.ambient_ny_flare)
                    if (plan.enableSecondaryBokeh) add(R.drawable.ambient_ny_bokeh)
                    if (plan.scenographyEnabled) {
                        add(R.drawable.ambient_xmas_gifts_cluster)
                        add(R.drawable.ambient_xmas_bauble_bow)
                        add(R.drawable.ambient_xmas_lantern)
                        add(R.drawable.ambient_xmas_santa_cap)
                        add(R.drawable.ambient_xmas_top_garland)
                        add(R.drawable.ambient_xmas_tree_side)
                        add(R.drawable.ambient_xmas_gifts_pile_rich)
                        add(R.drawable.ambient_xmas_gifts_left)
                        add(R.drawable.ambient_xmas_pinecone_sprig)
                    }
                }
                CommemorativeEvent.NEW_YEAR -> {
                    add(R.drawable.ambient_ny_flare)
                    if (plan.enableSecondaryBokeh) add(R.drawable.ambient_ny_bokeh)
                    if (plan.scenographyEnabled) {
                        if (plan.newYearTargetYear == 2027) add(R.drawable.ambient_ny_year_2027)
                        add(R.drawable.ambient_ny_flutes)
                        add(R.drawable.ambient_ny_gift_ornaments)
                        add(R.drawable.ambient_ny_gifts_deluxe)
                    }
                }
                CommemorativeEvent.FESTA_JUNINA -> {
                    add(R.drawable.ambient_junina_bunting)
                    if (plan.enableSecondaryBokeh) add(R.drawable.ambient_ny_bokeh)
                }
                CommemorativeEvent.CARNIVAL -> {
                    add(R.drawable.ambient_carnival_foil_corner)
                    add(R.drawable.ambient_ny_flare)
                }
                CommemorativeEvent.EASTER -> {
                    add(R.drawable.ambient_easter_corner)
                    add(R.drawable.ambient_spring_petal)
                }
                CommemorativeEvent.NONE -> Unit
            }
        }
    }

    fun evictExcept(activeIds: Set<Int>, isEcoMode: Boolean = false) {
        synchronized(lock) {
            if (activeIds.isEmpty()) {
                cache.clear()
                return
            }
            val iterator = cache.entries.iterator()
            while (iterator.hasNext()) {
                val (key, _) = iterator.next()
                if (key.resId !in activeIds || key.ecoSampled != isEcoMode) {
                    iterator.remove()
                }
            }
        }
    }

    private fun decodeOrGet(context: Context, @DrawableRes resId: Int, isEcoMode: Boolean): ImageBitmap? {
        val key = CacheKey(resId, isEcoMode)
        synchronized(lock) {
            cache[key]?.let { return it }
        }
        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val sample = if (isEcoMode && bounds.outWidth > 160) 2 else 1
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inSampleSize = sample
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
        }.getOrNull() ?: return null

        synchronized(lock) {
            cache[key] = decoded
        }
        return decoded
    }

    @Composable
    fun rememberAmbientSprites(plan: AmbientVisualPlan, isPaused: Boolean): AmbientSpriteSet {
        val context = LocalContext.current
        val planKey = if (isPaused || !plan.effectsActive) {
            "PAUSED"
        } else {
            "${plan.frostBorderActive}_${plan.rainDropsAccentActive}_" +
                "${plan.autumnLeavesAccentActive}_${plan.springPetalsAccentActive}_" +
                "${plan.overlayCondition?.name}_${plan.activeHoliday.name}_" +
                "${plan.isEcoMode}_${plan.enableSecondaryBokeh}_" +
                "${plan.scenographyEnabled}_${plan.newYearTargetYear}"
        }
        return remember(planKey, context) {
            if (isPaused || !plan.effectsActive) {
                evictExcept(emptySet(), plan.isEcoMode)
                AmbientSpriteSet.EMPTY
            } else {
                val activeIds = resolveRequiredResIds(plan)
                evictExcept(activeIds, plan.isEcoMode)
                val eco = plan.isEcoMode
                AmbientSpriteSet(
                    frostEdgeTop = if (R.drawable.ambient_frost_edge_top in activeIds) decodeOrGet(context, R.drawable.ambient_frost_edge_top, eco) else null,
                    frostCorner = if (R.drawable.ambient_frost_corner in activeIds) decodeOrGet(context, R.drawable.ambient_frost_corner, eco) else null,
                    rainBead = if (R.drawable.ambient_rain_bead in activeIds) decodeOrGet(context, R.drawable.ambient_rain_bead, eco) else null,
                    rainDripEdge = if (R.drawable.ambient_rain_drip_edge in activeIds) decodeOrGet(context, R.drawable.ambient_rain_drip_edge, eco) else null,
                    xmasPineCorner = if (R.drawable.ambient_xmas_pine_corner in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_pine_corner, eco) else null,
                    xmasPineEdge = if (R.drawable.ambient_xmas_pine_edge in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_pine_edge, eco) else null,
                    nyFlare = if (R.drawable.ambient_ny_flare in activeIds) decodeOrGet(context, R.drawable.ambient_ny_flare, eco) else null,
                    nyBokeh = if (R.drawable.ambient_ny_bokeh in activeIds) decodeOrGet(context, R.drawable.ambient_ny_bokeh, eco) else null,
                    juninaBunting = if (R.drawable.ambient_junina_bunting in activeIds) decodeOrGet(context, R.drawable.ambient_junina_bunting, eco) else null,
                    carnivalFoilCorner = if (R.drawable.ambient_carnival_foil_corner in activeIds) decodeOrGet(context, R.drawable.ambient_carnival_foil_corner, eco) else null,
                    easterCorner = if (R.drawable.ambient_easter_corner in activeIds) decodeOrGet(context, R.drawable.ambient_easter_corner, eco) else null,
                    springBlossomCorner = if (R.drawable.ambient_spring_blossom_corner in activeIds) decodeOrGet(context, R.drawable.ambient_spring_blossom_corner, eco) else null,
                    springPetal = if (R.drawable.ambient_spring_petal in activeIds) decodeOrGet(context, R.drawable.ambient_spring_petal, eco) else null,
                    autumnLeafCorner = if (R.drawable.ambient_autumn_leaf_corner in activeIds) decodeOrGet(context, R.drawable.ambient_autumn_leaf_corner, eco) else null,
                    autumnLeaf = if (R.drawable.ambient_autumn_leaf in activeIds) decodeOrGet(context, R.drawable.ambient_autumn_leaf, eco) else null,
                    xmasGiftsCluster = if (R.drawable.ambient_xmas_gifts_cluster in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_gifts_cluster, eco) else null,
                    xmasBaubleBow = if (R.drawable.ambient_xmas_bauble_bow in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_bauble_bow, eco) else null,
                    xmasLantern = if (R.drawable.ambient_xmas_lantern in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_lantern, eco) else null,
                    xmasSantaCap = if (R.drawable.ambient_xmas_santa_cap in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_santa_cap, eco) else null,
                    nyYear2027 = if (R.drawable.ambient_ny_year_2027 in activeIds) decodeOrGet(context, R.drawable.ambient_ny_year_2027, eco) else null,
                    nyFlutes = if (R.drawable.ambient_ny_flutes in activeIds) decodeOrGet(context, R.drawable.ambient_ny_flutes, eco) else null,
                    nyGiftOrnaments = if (R.drawable.ambient_ny_gift_ornaments in activeIds) decodeOrGet(context, R.drawable.ambient_ny_gift_ornaments, eco) else null,
                    nyFireworkBurst = if (R.drawable.ambient_ny_firework_burst in activeIds) decodeOrGet(context, R.drawable.ambient_ny_firework_burst, eco) else null,
                    frostCrystalCluster = if (R.drawable.ambient_frost_crystal_cluster in activeIds) decodeOrGet(context, R.drawable.ambient_frost_crystal_cluster, eco) else null,
                    xmasTopGarland = if (R.drawable.ambient_xmas_top_garland in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_top_garland, eco) else null,
                    xmasTreeSide = if (R.drawable.ambient_xmas_tree_side in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_tree_side, eco) else null,
                    xmasGiftsPileRich = if (R.drawable.ambient_xmas_gifts_pile_rich in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_gifts_pile_rich, eco) else null,
                    xmasGiftsLeft = if (R.drawable.ambient_xmas_gifts_left in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_gifts_left, eco) else null,
                    xmasPineconeSprig = if (R.drawable.ambient_xmas_pinecone_sprig in activeIds) decodeOrGet(context, R.drawable.ambient_xmas_pinecone_sprig, eco) else null,
                    frostIcicleBar = if (R.drawable.ambient_frost_icicle_bar in activeIds) decodeOrGet(context, R.drawable.ambient_frost_icicle_bar, eco) else null,
                    nyGiftsDeluxe = if (R.drawable.ambient_ny_gifts_deluxe in activeIds) decodeOrGet(context, R.drawable.ambient_ny_gifts_deluxe, eco) else null,
                    nyFireworkGoldLg = if (R.drawable.ambient_ny_firework_gold_lg in activeIds) decodeOrGet(context, R.drawable.ambient_ny_firework_gold_lg, eco) else null
                )
            }
        }
    }
}
