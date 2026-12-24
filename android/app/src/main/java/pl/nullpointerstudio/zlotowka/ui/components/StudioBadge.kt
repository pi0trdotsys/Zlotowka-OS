package pl.nullpointerstudio.zlotowka.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.nullpointerstudio.zlotowka.R
import pl.nullpointerstudio.zlotowka.ui.theme.TextMuted

/** Znak i nazwa studia, na końcu ustawień. */
@Composable
fun StudioBadge(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.ic_studio_mark),
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(width = 32.dp, height = 24.dp),
        )
        Text(text = "NullPointer Studio", color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
