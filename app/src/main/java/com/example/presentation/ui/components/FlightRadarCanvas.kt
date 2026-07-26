package com.example.presentation.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Flight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlightRadarCanvas(
    flight: Flight,
    modifier: Modifier = Modifier
) {
    val radarSweepTransition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by radarSweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    val progress = flight.liveCoordinates?.progressPercent ?: 0.5f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF091422),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Radar Top Bar Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RADAR EN TIEMPO REAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF4FD8EB),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${flight.flightIata} • ${flight.airline.name}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Canvas Radar Visualization
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(190.dp)) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val maxRadius = size.width / 2

                    // Concentric Radar Rings
                    val gridColor = Color(0xFF1E3E62).copy(alpha = 0.6f)
                    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    drawCircle(
                        color = gridColor,
                        radius = maxRadius,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = gridColor,
                        radius = maxRadius * 0.66f,
                        center = center,
                        style = Stroke(width = 1.2f, pathEffect = dashedEffect)
                    )
                    drawCircle(
                        color = gridColor,
                        radius = maxRadius * 0.33f,
                        center = center,
                        style = Stroke(width = 1.2f, pathEffect = dashedEffect)
                    )

                    // Crosshair Axes
                    drawLine(
                        color = gridColor,
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1f
                    )

                    // Radar Sweep Line
                    val sweepRad = (sweepAngle * PI / 180).toFloat()
                    val sweepEnd = Offset(
                        center.x + maxRadius * cos(sweepRad),
                        center.y + maxRadius * sin(sweepRad)
                    )
                    drawLine(
                        color = Color(0xFF4FD8EB).copy(alpha = 0.7f),
                        start = center,
                        end = sweepEnd,
                        strokeWidth = 2f
                    )

                    // Waypoints (Departure -> Arrival Arc)
                    val depPos = Offset(maxRadius * 0.25f, maxRadius * 1.5f)
                    val arrPos = Offset(maxRadius * 1.75f, maxRadius * 0.5f)

                    // Flight Path Curved Arc
                    val controlPoint = Offset(maxRadius * 1.0f, maxRadius * 0.2f)
                    val path = Path().apply {
                        moveTo(depPos.x, depPos.y)
                        quadraticTo(controlPoint.x, controlPoint.y, arrPos.x, arrPos.y)
                    }

                    drawPath(
                        path = path,
                        color = Color(0xFF82B1FF).copy(alpha = 0.8f),
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
                    )

                    // Departure Waypoint
                    drawCircle(color = Color(0xFF00E676), radius = 6f, center = depPos)
                    // Arrival Waypoint
                    drawCircle(color = Color(0xFFFF5252), radius = 6f, center = arrPos)

                    // Current Aircraft Position on Arc
                    val t = progress
                    val curX = (1 - t) * (1 - t) * depPos.x + 2 * (1 - t) * t * controlPoint.x + t * t * arrPos.x
                    val curY = (1 - t) * (1 - t) * depPos.y + 2 * (1 - t) * t * controlPoint.y + t * t * arrPos.y
                    val planePos = Offset(curX, curY)

                    // Pulse effect around aircraft
                    drawCircle(
                        color = Color(0xFF4FD8EB).copy(alpha = 0.35f),
                        radius = 16f,
                        center = planePos
                    )
                    drawCircle(
                        color = Color(0xFF4FD8EB),
                        radius = 7f,
                        center = planePos
                    )

                    // Airplane Vector Symbol
                    val planeSymbolPath = Path().apply {
                        moveTo(planePos.x, planePos.y - 12f)
                        lineTo(planePos.x + 8f, planePos.y + 8f)
                        lineTo(planePos.x, planePos.y + 4f)
                        lineTo(planePos.x - 8f, planePos.y + 8f)
                        close()
                    }
                    drawPath(path = planeSymbolPath, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Telemetry Readout Box
            flight.liveCoordinates?.let { coords ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF132338), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryStatItem(
                        label = "ALTITUD",
                        value = "${coords.altitudeMeters.toInt()} m",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatItem(
                        label = "VELOCIDAD",
                        value = "${coords.speedKmh.toInt()} km/h",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatItem(
                        label = "RUMBO",
                        value = "${coords.headingDegrees.toInt()}°",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatItem(
                        label = "PROGRESO",
                        value = "${(coords.progressPercent * 100).toInt()}%",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color(0xFF4FD8EB),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        )
    }
}
