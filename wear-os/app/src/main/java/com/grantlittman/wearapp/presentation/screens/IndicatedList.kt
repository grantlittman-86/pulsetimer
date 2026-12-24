package com.grantlittman.wearapp.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScrollIndicator

@Composable
internal fun IndicatedList(
    modifier: Modifier,
    verticalArrangement: Arrangement.Vertical,
    state: ScalingLazyListState = rememberScalingLazyListState(),
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: ScalingLazyListScope.() -> Unit
) {
    // Keep the indicator on the watch edge, outside any content padding.
    Box(Modifier.fillMaxSize()) {
        ScalingLazyColumn(
            modifier = modifier,
            state = state,
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = verticalArrangement,
            content = content
        )
        ScrollIndicator(state = state, modifier = Modifier.align(Alignment.CenterEnd))
    }
}
