package com.sameerasw.island.ui.modifiers

import androidx.compose.foundation.MarqueeDefaults
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.Modifier
import com.sameerasw.island.ui.state.MarqueeSpeed

fun Modifier.appMarquee(iterations: Int = MarqueeDefaults.Iterations): Modifier =
    basicMarquee(iterations = iterations, velocity = MarqueeDefaults.Velocity * MarqueeSpeed.multiplier)
