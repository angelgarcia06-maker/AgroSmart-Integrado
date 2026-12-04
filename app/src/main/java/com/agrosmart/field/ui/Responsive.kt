package com.agrosmart.field.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
fun rememberWidthClass(): WidthClass {
    val width = LocalConfiguration.current.screenWidthDp
    return when {
        width >= 840 -> WidthClass.EXPANDED
        width >= 600 -> WidthClass.MEDIUM
        else -> WidthClass.COMPACT
    }
}

@Composable
fun isCompactWidth(): Boolean = LocalConfiguration.current.screenWidthDp < 600

/** Centra el contenido en tablets/escritorio sin estirar formularios ni tablas. */
@Composable
fun ResponsiveContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 900.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = maxWidth)) {
            content()
        }
    }
}

/** Número de columnas adaptativo para tarjetas y resúmenes. */
@Composable
fun adaptiveColumns(compact: Int = 1, medium: Int = 2, expanded: Int = 3): Int =
    when (rememberWidthClass()) {
        WidthClass.COMPACT -> compact
        WidthClass.MEDIUM -> medium
        WidthClass.EXPANDED -> expanded
    }
