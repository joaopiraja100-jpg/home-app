package app.ourhome.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.ourhome.resources.Res
import app.ourhome.resources.back
import app.ourhome.resources.ic_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val minTouch = 44.dp
private val fieldShape = RoundedCornerShape(12.dp)
private val buttonShape = RoundedCornerShape(14.dp)

@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(HomeColors.primary)
            .statusBarsPadding()
            .heightIn(min = 72.dp)
            .padding(start = 10.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(minTouch).clip(CircleShape).clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Res.drawable.ic_back), stringResource(Res.string.back), Modifier.size(26.dp), HomeColors.onPrimary)
        }
        Text(title, Modifier.semantics { heading() }, color = HomeColors.onPrimary, style = HomeType.screenTitle)
    }
}

@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
) = Pill(text, HomeColors.accent, HomeType.label, Modifier.clickable(role = Role.Button, onClick = onClick))

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) = Pill(
    text,
    if (selected) HomeColors.primary else HomeColors.chip,
    HomeType.button,
    Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
    if (selected) HomeColors.onPrimary else HomeColors.text,
)

@Composable
fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(buttonShape)
            .background(HomeColors.primary)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = HomeColors.onPrimary, style = HomeType.mainButton)
    }
}

@Composable
fun LabelledField(
    label: String,
    example: String,
    text: TextFieldState,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, style = HomeType.label)
        BasicTextField(
            text,
            Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = HomeType.field.copy(color = HomeColors.text),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(HomeColors.primary),
            decorator = { field ->
                Box(
                    Modifier.heightIn(min = 48.dp).border(2.dp, HomeColors.outline, fieldShape).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.text.isEmpty()) Text(example, color = HomeColors.secondaryText, style = HomeType.field)
                    field()
                }
            },
        )
    }
}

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

@Composable
private fun Pill(
    text: String,
    background: Color,
    style: TextStyle,
    action: Modifier,
    color: Color = HomeColors.text,
) {
    Box(
        Modifier
            .heightIn(min = minTouch)
            .clip(CircleShape)
            .background(background)
            .then(action)
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, style = style)
    }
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
