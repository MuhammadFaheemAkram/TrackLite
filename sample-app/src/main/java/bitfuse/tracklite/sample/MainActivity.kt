package bitfuse.tracklite.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bitfuse.tracklite.sample.ui.theme.TrackLiteSampleTheme
import bitfuse.tracklite.sdk.TrackLite
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import bitfuse.tracklite.sdk.model.TrackLiteDebugState
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TrackLite.initialize(
            context = applicationContext,
            config = TrackLiteConfig(apiKey = "demo_key", debugMode = true),
        )
        TrackLite.track("home_screen_opened")

        enableEdgeToEdge()
        setContent {
            TrackLiteSampleTheme {
                val debugState by TrackLite.debugState.collectAsState()
                DashboardScreen(
                    state = debugState,
                    onTrackClick = { TrackLite.track("button_clicked") },
                    onTrackPurchase = {
                        TrackLite.track(
                            eventName = "purchase",
                            properties = mapOf("price" to "20", "currency" to "USD"),
                        )
                    },
                    onSetUser = { TrackLite.setUserId("user_123") },
                    onClearUser = TrackLite::clearUser,
                    onFlush = TrackLite::flush,
                )
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    state: TrackLiteDebugState,
    onTrackClick: () -> Unit,
    onTrackPurchase: () -> Unit,
    onSetUser: () -> Unit,
    onClearUser: () -> Unit,
    onFlush: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "TrackLite",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Live analytics SDK dashboard",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            StatusCard(state)

            Text(
                text = "Analytics dashboard",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCard("Tracked", state.totalEvents, Modifier.weight(1f))
                MetricCard("Pending", state.pendingEvents, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCard("Sent", state.sentEvents, Modifier.weight(1f))
                MetricCard("Failed", state.failedEvents, Modifier.weight(1f))
            }

            Text(
                text = "Demo events",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onTrackClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Track click")
                }
                OutlinedButton(
                    onClick = onTrackPurchase,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Track purchase")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onSetUser,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Set user_123")
                }
                OutlinedButton(
                    onClick = onClearUser,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Clear user")
                }
            }
            Button(
                onClick = onFlush,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Flush queued events")
            }
        }
    }
}

@Composable
private fun StatusCard(state: TrackLiteDebugState) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("SDK status", fontWeight = FontWeight.SemiBold)
                StatusPill(isOnline = state.isOnline)
            }
            StatusLine("Current user", state.currentUserId ?: "Anonymous")
            StatusLine("Sending", state.sendingEvents.toString())
            StatusLine("Last upload", formatUploadTime(state.lastUploadTimeMillis))
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MetricCard(label: String, value: Long, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = value.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun StatusPill(isOnline: Boolean) {
    val background = if (isOnline) Color(0xFFDCFCE7) else Color(0xFFFFE4E6)
    val foreground = if (isOnline) Color(0xFF166534) else Color(0xFF9F1239)
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = if (isOnline) "Online" else "Offline",
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun formatUploadTime(timestampMillis: Long?): String =
    timestampMillis?.let { DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it)) } ?: "Never"

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DashboardPreview() {
    TrackLiteSampleTheme {
        DashboardScreen(
            state = TrackLiteDebugState(
                totalEvents = 24,
                pendingEvents = 3,
                sentEvents = 20,
                failedEvents = 1,
                currentUserId = "user_123",
                lastUploadTimeMillis = System.currentTimeMillis(),
                isOnline = true,
                isInitialized = true,
            ),
            onTrackClick = {},
            onTrackPurchase = {},
            onSetUser = {},
            onClearUser = {},
            onFlush = {},
        )
    }
}
