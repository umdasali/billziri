package com.billziri.ui.lock

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.billziri.R
import com.billziri.security.AppLock
import com.billziri.ui.theme.BrandIndigo
import com.billziri.ui.theme.GradientPrimary

/** Covers the whole app until the phone's screen lock is passed. Opens the system prompt by itself; the button retries. */
@Composable
fun LockScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        AppLock.authenticating = false
        if (result.resultCode == Activity.RESULT_OK) AppLock.unlock()
    }
    fun ask() {
        val intent = AppLock.authIntent(context)
        if (intent == null) { AppLock.unlock(); return } // no screen lock any more: nothing to ask, don't trap the person
        AppLock.authenticating = true
        launcher.launch(intent)
    }
    LaunchedEffect(Unit) { ask() }
    BackHandler { (context as? Activity)?.finish() }

    Column(
        // Consuming taps keeps the screens underneath untouchable.
        modifier.fillMaxSize().background(GradientPrimary).clickable(enabled = false) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(140.dp))
        Spacer(Modifier.height(8.dp))
        Text("BillZiri is locked", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text("Use your phone's screen lock to continue", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(28.dp))
        Text(
            "Unlock",
            Modifier.clip(RoundedCornerShape(50)).background(Color.White).clickable { ask() }.padding(horizontal = 40.dp, vertical = 14.dp),
            style = MaterialTheme.typography.titleSmall, color = BrandIndigo,
        )
    }
}
