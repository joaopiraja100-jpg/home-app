package app.ourhome.tasks.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ourhome.resources.Res
import app.ourhome.resources.months
import app.ourhome.resources.task_complete
import app.ourhome.resources.task_done_by
import app.ourhome.resources.task_done_by_you
import app.ourhome.resources.task_once
import app.ourhome.resources.task_undo
import app.ourhome.resources.today_add
import app.ourhome.resources.today_all_done
import app.ourhome.resources.today_date
import app.ourhome.resources.today_empty
import app.ourhome.resources.today_left
import app.ourhome.resources.today_title
import app.ourhome.resources.today_window
import app.ourhome.resources.weekdays
import app.ourhome.resources.window_sunset
import app.ourhome.shared.screens.AccentButton
import app.ourhome.shared.screens.HomeColors
import app.ourhome.shared.screens.HomeType
import app.ourhome.shared.screens.minTouch
import app.ourhome.tasks.domain.Task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onAdd: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDate()
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize().background(HomeColors.surface)) {
        // Stays when the header scrolls away: the clock and the battery are always light.
        Box(Modifier.fillMaxWidth().background(HomeColors.primary).windowInsetsTopHeight(WindowInsets.statusBars))
        LazyColumn(Modifier.weight(1f)) {
            item { Header(state.date) }
            item { Summary(state, onAdd) }
            items(state.tasks.orEmpty(), key = { it.routineId }) { task ->
                TaskRow(task, onToggle = { viewModel.toggle(task) })
            }
            item { Box(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

@Composable
private fun Header(date: LocalDate) {
    Box(Modifier.fillMaxWidth().background(HomeColors.primary)) {
        Image(
            painterResource(Res.drawable.window_sunset),
            contentDescription = stringResource(Res.string.today_window),
            modifier = Modifier.fillMaxWidth().aspectRatio(WINDOW_RATIO),
            contentScale = ContentScale.FillWidth,
        )
        Column(
            Modifier.padding(start = 24.dp, top = 32.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(Res.string.today_title),
                Modifier.semantics { heading() },
                color = HomeColors.onPrimary,
                style = HomeType.display,
            )
            Text(dayText(date), color = HomeColors.onPrimary, style = HomeType.small)
        }
    }
}

@Composable
private fun Summary(
    state: TodayState,
    onAdd: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 2.dp).heightIn(min = minTouch),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            summaryText(state),
            Modifier.weight(1f).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = HomeType.section,
        )
        AccentButton(stringResource(Res.string.today_add), onAdd)
    }
}

@Composable
private fun TaskRow(
    task: Task,
    onToggle: () -> Unit,
) {
    val done = task.completedAt != null
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp).heightIn(min = 54.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(task.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                task.name,
                color = if (done) HomeColors.secondaryText else HomeColors.text,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                style = HomeType.rowTitle,
            )
            Text(
                detailText(task),
                color = HomeColors.secondaryText,
                style = HomeType.rowDetail,
            )
        }
        CompletionControl(
            done = done,
            description = stringResource(if (done) Res.string.task_undo else Res.string.task_complete, task.name),
            onClick = onToggle,
        )
    }
}

@Composable
private fun detailText(task: Task): String {
    val time = clockText(task.completedAt ?: return stringResource(Res.string.task_once))
    return task.completedByOther?.let { stringResource(Res.string.task_done_by, it, time) }
        ?: stringResource(Res.string.task_done_by_you, time)
}

@Composable
private fun summaryText(state: TodayState): String {
    val left = state.left ?: return ""
    return when {
        state.tasks.isNullOrEmpty() -> stringResource(Res.string.today_empty)
        left == 0 -> stringResource(Res.string.today_all_done)
        else -> pluralStringResource(Res.plurals.today_left, left, left)
    }
}

@Composable
private fun dayText(date: LocalDate): String {
    val weekdays = stringArrayResource(Res.array.weekdays)
    val months = stringArrayResource(Res.array.months)
    // Both lists are empty for an instant, until the app reads its texts.
    if (weekdays.isEmpty() || months.isEmpty()) return ""
    return stringResource(Res.string.today_date, weekdays[date.dayOfWeek.ordinal], months[date.month.ordinal], date.day)
}

private fun clockText(time: LocalTime) = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

private const val WINDOW_RATIO = 390f / 264f
