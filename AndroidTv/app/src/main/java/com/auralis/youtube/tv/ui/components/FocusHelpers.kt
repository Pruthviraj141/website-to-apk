package com.auralis.youtube.tv.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProvideTvPivotSpec(
    pivotFraction: Float = 0.22f,
    content: @Composable () -> Unit
) {
    val spec = remember(pivotFraction) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                val targetLeading = containerSize * pivotFraction
                val maxLeading = (containerSize - size).coerceAtLeast(0f)
                val clampedTarget = targetLeading.coerceIn(0f, maxLeading)
                return offset - clampedTarget
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        content()
    }
}

