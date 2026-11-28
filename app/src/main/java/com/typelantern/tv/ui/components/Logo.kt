package com.typelantern.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Amber
import com.typelantern.tv.ui.theme.OnBackground

private val wordmark = buildAnnotatedString {
    withStyle(SpanStyle(color = OnBackground)) { append("Type") }
    withStyle(SpanStyle(color = Amber)) { append("Lantern") }
}

/** TypeLantern logo: a glowing lantern beside the two-tone wordmark. */
@Composable
fun Logo(modifier: Modifier = Modifier, height: Dp = 56.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ArtIcon(Art.LANTERN, Modifier.size(height * 1.15f))
        Text(wordmark, fontSize = (height.value * 0.78f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
