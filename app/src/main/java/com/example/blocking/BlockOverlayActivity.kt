package com.example.blocking

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessTheme

class BlockOverlayActivity : ComponentActivity() {
    private var blockedName by mutableStateOf("Distraction")
    private var reason by mutableStateOf("Focus Lock is active")
    private var isStrict by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readExtras(intent)

        setContent {
            ObsessTheme(darkTheme = true) {
                BlockOverlayScreen(
                    blockedName = blockedName,
                    reason = reason,
                    isStrict = isStrict,
                    onReturnToObsess = { returnToObsess() },
                    onEmergencyDial = {
                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:"))
                        runCatching { startActivity(dial) }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        isVisible = true
    }

    override fun onPause() {
        isVisible = false
        super.onPause()
    }

    private fun readExtras(intent: Intent?) {
        blockedName = intent?.getStringExtra(EXTRA_BLOCKED_NAME) ?: "Distraction"
        reason = intent?.getStringExtra(EXTRA_REASON) ?: "Focus Lock is active"
        isStrict = intent?.getBooleanExtra(EXTRA_STRICT, false) ?: false
    }

    private fun returnToObsess() {
        val home = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(home)
        finish()
    }

    companion object {
        @Volatile
        var isVisible: Boolean = false

        const val EXTRA_BLOCKED_NAME = "extra_blocked_name"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_STRICT = "extra_strict"
        const val HOME_SCREEN_LABEL = "Home Screen"
    }
}

@Composable
private fun BlockOverlayScreen(
    blockedName: String,
    reason: String,
    isStrict: Boolean,
    onReturnToObsess: () -> Unit,
    onEmergencyDial: () -> Unit
) {
    val isHomeLocked = blockedName == BlockOverlayActivity.HOME_SCREEN_LABEL

    // Prevent Back button from slipping back to the blocked app or locked home screen
    BackHandler {
        onReturnToObsess()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(ObsessGradientBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isHomeLocked) Icons.Rounded.Home else Icons.Rounded.Lock,
                    contentDescription = "Blocked",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Stay Obsessed",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isHomeLocked) "Home Screen is locked" else "$blockedName is paused",
                style = MaterialTheme.typography.titleLarge,
                color = ObsessOrange,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isStrict) "$reason • Strict mode is locked until finished." else reason,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = onReturnToObsess,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ObsessOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("overlay_return_button")
            ) {
                Text("Return to Obsess", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onEmergencyDial,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("overlay_emergency_call_button")
            ) {
                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Phone / Emergency Call", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Calls and emergency contacts are never blocked.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
