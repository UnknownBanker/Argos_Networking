package com.argos.networking

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

@Composable
private fun skeletonShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "argosSkeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Restart),
        label = "argosSkeletonShimmer"
    )
    val base = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    val startX = -360f + (progress * 720f)
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(startX, 0f),
        end = Offset(startX + 360f, 90f)
    )
}

@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 14.dp) {
    val shimmer = skeletonShimmerBrush()
    Box(
        modifier
            .height(height)
            .clip(MaterialTheme.shapes.small)
            .background(shimmer)
    )
}

@Composable
fun SkeletonDeviceList(count: Int = 3) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            Card(
                Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(Modifier.size(38.dp), 38.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.48f), 14.dp)
                            SkeletonBlock(Modifier.fillMaxWidth(0.72f), 11.dp)
                        }
                    }
                    SkeletonBlock(Modifier.fillMaxWidth(0.88f), 11.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.58f), 11.dp)
                }
            }
        }
    }
}

@Composable
fun SkeletonMetricRow(count: Int = 2) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) {
            Card(
                Modifier.weight(1f)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.58f), 10.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.78f), 24.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.45f), 10.dp)
                }
            }
        }
    }
}

@Composable
fun SkeletonInformationCards(count: Int = 4) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) {
            Card(
                Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.34f), 11.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.76f), 17.dp)
                }
            }
        }
    }
}


@Composable
fun SkeletonStatCard(modifier: Modifier = Modifier) {
    Card(modifier.heightIn(min = 108.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth(0.58f), 10.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.42f), 28.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.68f), 10.dp)
        }
    }
}

@Composable
fun SkeletonHealthCheckRows(count: Int = 3) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.42f), 14.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.78f), 11.dp)
                    }
                    SkeletonBlock(Modifier.width(42.dp), 12.dp)
                }
            }
        }
    }
}

@Composable
fun SkeletonInfoTable(rows: Int = 5) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            repeat(rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.28f), 11.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.42f), 11.dp)
                }
            }
        }
    }
}

@Composable
fun SkeletonSecurityOverview() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth(0.48f), 16.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.72f), 10.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.58f), 22.dp)
                    }
                }
            }
            SkeletonBlock(Modifier.fillMaxWidth(0.94f), 11.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.72f), 11.dp)
        }
    }
}
