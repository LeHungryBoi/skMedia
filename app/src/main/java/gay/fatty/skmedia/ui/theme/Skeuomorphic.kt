package gay.fatty.skmedia.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// Helpers for the "Subtle Skeuomorphic UI" language in design.md:
// low-contrast top-light / bottom-dark gradients, restrained frames, and
// double-line recessed separators.

fun Modifier.skeuoRaised(color: Color, shape: Shape, intensity: Float = 1f): Modifier =
    this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0f to lerp(color, Color.White, 0.10f * intensity),
                0.48f to color,
                1f to lerp(color, Color.Black, 0.12f * intensity),
            ),
            shape,
        )

@Composable
fun Modifier.skeuoAppSurface(): Modifier {
    val base = MaterialTheme.colorScheme.surface
    return this.background(
        Brush.verticalGradient(
            0f to lerp(base, Color.White, 0.045f),
            0.5f to base,
            1f to lerp(base, Color.Black, 0.10f),
        ),
    )
}

@Composable
fun Modifier.skeuoPanel(color: Color = MaterialTheme.colorScheme.surface, intensity: Float = 1f): Modifier =
    this.background(
        Brush.verticalGradient(
            0f to lerp(color, Color.White, 0.04f * intensity),
            0.5f to color,
            1f to lerp(color, Color.Black, 0.07f * intensity),
        ),
    )

@Composable
fun Modifier.skeuoFrame(shape: Shape): Modifier =
    this.border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.12f),
            0.5f to Color.White.copy(alpha = 0.02f),
            1f to Color.Black.copy(alpha = 0.30f),
        ),
        shape = shape,
    )

@Composable
fun RecessedDivider(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.Black.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.07f)),
        )
    }
}
