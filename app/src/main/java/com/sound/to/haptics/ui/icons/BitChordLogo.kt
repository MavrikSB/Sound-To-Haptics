package com.sound.to.haptics.ui.icons

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sound.to.haptics.R
import androidx.compose.material3.Icon

@Composable
fun BitChordLogo(
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    @Suppress("UNUSED_PARAMETER") waveTint: Color = LocalContentColor.current,
) {
    Icon(
        painter = painterResource(R.drawable.bitchord_logo),
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}
