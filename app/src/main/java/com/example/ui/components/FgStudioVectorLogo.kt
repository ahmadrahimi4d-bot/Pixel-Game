package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Official transparent FG Studio brand lockup assembled from the 3 high-resolution
 * alpha-transparent PNG assets provided for the project:
 * - [R.drawable.fg_studio_icon] (2048x2048 emblem)
 * - [R.drawable.fg_studio_text] (2784x288 "FG STUDIO" wordmark)
 * - [R.drawable.fg_studio_tagline] (2784x120 "FUTURE GENERATION STUDIO" tagline)
 */
@Composable
fun FgStudioVectorLogo(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    emblemSize: Dp = 112.dp,
    showSubtitle: Boolean = true,
    @Suppress("UNUSED_PARAMETER") scanGlowProgress: Float = -1f,
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    val lockupWidth = emblemSize * 2.30f

    Column(
        modifier = semanticsModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FgMonogramEmblem(
            size = emblemSize,
            contentDescription = null,
        )

        Spacer(modifier = Modifier.height(emblemSize * 0.16f))

        Image(
            painter = painterResource(id = R.drawable.fg_studio_text),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(lockupWidth)
                .aspectRatio(2784f / 288f),
        )

        if (showSubtitle) {
            Spacer(modifier = Modifier.height(emblemSize * 0.085f))
            Image(
                painter = painterResource(id = R.drawable.fg_studio_tagline),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(lockupWidth)
                    .aspectRatio(2784f / 120f),
            )
        }
    }
}

@Composable
fun FgMonogramEmblem(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    @Suppress("UNUSED_PARAMETER") scanGlowProgress: Float = -1f,
) {
    Image(
        painter = painterResource(id = R.drawable.fg_studio_icon),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
