package com.typelantern.tv.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import com.typelantern.tv.ui.theme.Amber
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.OnBackground
import com.typelantern.tv.ui.theme.Surface2

/** The app's button: calm indigo at rest, lit up in lantern amber when focused. Use it instead of tv-material Button. */
@Composable
fun LanternButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = Surface2,
            contentColor = OnBackground,
            focusedContainerColor = Amber,
            focusedContentColor = Background,
            pressedContainerColor = Glow,
            pressedContentColor = Background,
        ),
        content = content,
    )
}
