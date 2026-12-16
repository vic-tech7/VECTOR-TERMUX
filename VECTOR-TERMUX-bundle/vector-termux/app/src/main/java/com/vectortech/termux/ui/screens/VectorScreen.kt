package com.vectortech.termux.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vectortech.termux.ui.components.VectorScreenHeader

/**
 * Shared vertical-scroll wrapper every screen uses: header on top, content below,
 * consistent padding. Keeps all screens visually uniform.
 */
@Composable
fun VectorScreen(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        VectorScreenHeader(title = title, subtitle = subtitle)
        Spacer(Modifier.height(18.dp))
        content()
    }
}
