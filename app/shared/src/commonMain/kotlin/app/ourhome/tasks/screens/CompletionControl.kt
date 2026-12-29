package app.ourhome.tasks.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.ourhome.shared.screens.HomeColors
import app.ourhome.shared.screens.minTouch

@Composable
fun CompletionControl(
    done: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(minTouch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .drawBehind { drawControl(done) },
    )
}

private fun DrawScope.drawControl(done: Boolean) {
    val radius = 14.dp.toPx()
    if (!done) {
        drawCircle(HomeColors.outline, radius, style = Stroke(2.5.dp.toPx()))
        return
    }
    drawCircle(HomeColors.done, radius + 1.dp.toPx())
    val start = center + Offset((-6.5).dp.toPx(), 0.5.dp.toPx())
    val check =
        Path().apply {
            moveTo(start.x, start.y)
            relativeLineTo(4.5.dp.toPx(), 4.5.dp.toPx())
            relativeLineTo(8.5.dp.toPx(), (-9.5).dp.toPx())
        }
    drawPath(check, HomeColors.onPrimary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
