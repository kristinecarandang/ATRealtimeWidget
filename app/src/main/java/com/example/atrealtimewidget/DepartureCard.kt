package com.example.atrealtimewidget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.atrealtimewidget.ui.theme.ATRealtimeWidgetTheme
import com.example.atrealtimewidget.ui.theme.StatusAmber
import com.example.atrealtimewidget.ui.theme.StatusGreen
import com.example.atrealtimewidget.ui.theme.StatusRed

// Column widths are in sp so they grow with the phone's font size setting.
private val TIME_COLUMN_WIDTH = 56.sp
private val PLATFORM_COLUMN_WIDTH = 60.sp

// Makes every digit equally wide, so the times line up from card to card.
private const val TABULAR_NUMBERS = "tnum"

// One departure: time | destination with its status below | platform.
@Composable
fun DepartureCard(row: DepartureRow, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(all = 16.dp)) {
            Text(
                text = row.time,
                modifier = Modifier.width(TIME_COLUMN_WIDTH.asDp()),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                maxLines = 1
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(space = 4.dp)
            ) {
                Text(
                    text = destinationText(row),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusLine(status = row.status, color = statusColor(row.statusLevel))
            }
            // Fixed width, even when empty, so the platforms line up.
            Box(
                modifier = Modifier
                    .width(PLATFORM_COLUMN_WIDTH.asDp())
                    .align(Alignment.Bottom),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (row.platform != null) PlatformPill(platformLabel(row.platform))
            }
        }
    }
}

// A coloured dot and the status, e.g. "● 1 min late".
@Composable
private fun StatusLine(status: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = color, shape = CircleShape)
        )
        Text(
            text = status,
            color = color,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlatformPill(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun statusColor(level: StatusLevel): Color = when (level) {
    StatusLevel.OnTime -> StatusGreen
    StatusLevel.Minor -> StatusAmber
    StatusLevel.Major -> StatusRed
    StatusLevel.NoLiveData -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun TextUnit.asDp(): Dp = with(LocalDensity.current) { toDp() }

@Preview(showBackground = true)
@Composable
fun DepartureCardPreview() {
    ATRealtimeWidgetTheme {
        Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
            DepartureCard(
                DepartureRow("14:01", "Manukau via City Centre", "1 min late", "1", statusLevel = StatusLevel.Minor)
            )
            DepartureCard(
                DepartureRow("14:07", "Swanson", "On time", "2", statusLevel = StatusLevel.OnTime)
            )
            DepartureCard(
                DepartureRow("14:11", "ONEHUNGA", "Cancelled", route = "38", statusLevel = StatusLevel.Major)
            )
        }
    }
}
