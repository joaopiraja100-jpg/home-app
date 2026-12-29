package app.ourhome.tasks.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.ourhome.resources.Res
import app.ourhome.resources.routine_name
import app.ourhome.resources.routine_name_example
import app.ourhome.resources.routine_name_missing
import app.ourhome.resources.routine_new_title
import app.ourhome.resources.routine_save
import app.ourhome.resources.routine_type
import app.ourhome.shared.screens.Chip
import app.ourhome.shared.screens.HomeColors
import app.ourhome.shared.screens.HomeType
import app.ourhome.shared.screens.LabelledField
import app.ourhome.shared.screens.MainButton
import app.ourhome.shared.screens.TopBar
import app.ourhome.tasks.domain.Category
import org.jetbrains.compose.resources.stringResource

@Composable
fun NewRoutineScreen(
    viewModel: NewRoutineViewModel,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(HomeColors.surface)) {
        TopBar(stringResource(Res.string.routine_new_title), onBack = onClose)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                LabelledField(
                    label = stringResource(Res.string.routine_name),
                    example = stringResource(Res.string.routine_name_example),
                    text = viewModel.name,
                )
                if (viewModel.nameMissing) {
                    Text(
                        stringResource(Res.string.routine_name_missing),
                        Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Assertive },
                        color = HomeColors.alert,
                        style = HomeType.button,
                    )
                }
            }
            CategoryChoice(viewModel.category, onChoose = { viewModel.category = it })
        }
        MainButton(
            stringResource(Res.string.routine_save),
            onClick = { viewModel.save(onSaved = onClose) },
            modifier = Modifier.padding(20.dp).navigationBarsPadding().imePadding(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChoice(
    chosen: Category,
    onChoose: (Category) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(stringResource(Res.string.routine_type), style = HomeType.label)
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Category.entries.forEach { category ->
                Chip(stringResource(category.look.label), selected = category == chosen, onClick = { onChoose(category) })
            }
        }
    }
}
