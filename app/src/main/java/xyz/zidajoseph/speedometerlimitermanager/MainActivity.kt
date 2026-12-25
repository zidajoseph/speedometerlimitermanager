package xyz.zidajoseph.speedometerlimitermanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SetupPlaceholder() }
    }
}

/** Écran provisoire, remplacé par l'écran de conduite une fois le design validé. */
@Composable
private fun SetupPlaceholder() {
    val ink = if (isSystemInDarkTheme()) Color.White else Color(0xFF16191C)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BasicText(stringResource(R.string.setup_placeholder), style = TextStyle(color = ink, fontSize = 24.sp))
    }
}
