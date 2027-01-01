package com.quickin.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.Tan

/**
 * A listing's cover photo at the size the host's booking cards and earnings rows use, so a host
 * can see at a glance which place a request or a payment is for. Shows a spinner over the photo
 * while [isOpening] (the listing is being fetched after a tap). Decorative: the title beside it
 * already names the listing.
 */
@Composable
internal fun HostListingThumb(image: String?, isOpening: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(modifier = modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Surface(shape = shape, color = Tan, modifier = Modifier.fillMaxSize()) {
            if (image != null) {
                DataUrlAwareImage(
                    url = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(shape)
                )
            } else {
                PhotoPlaceholder(modifier = Modifier.fillMaxSize(), iconSize = 22.dp, showCaption = false)
            }
        }
        if (isOpening) {
            CircularProgressIndicator(color = Burgundy, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        }
    }
}
