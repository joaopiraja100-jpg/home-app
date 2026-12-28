package app.ourhome.tasks.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.ourhome.resources.Res
import app.ourhome.resources.category_home
import app.ourhome.resources.category_personal
import app.ourhome.resources.category_pets
import app.ourhome.resources.category_plants
import app.ourhome.resources.ic_category_home
import app.ourhome.resources.ic_category_personal
import app.ourhome.resources.ic_category_pets
import app.ourhome.resources.ic_category_plants
import app.ourhome.tasks.domain.Category
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

class CategoryLook(
    val label: StringResource,
    val icon: DrawableResource,
    val background: Color,
    val tint: Color,
)

val Category.look: CategoryLook
    get() =
        when (this) {
            Category.HOME -> {
                CategoryLook(Res.string.category_home, Res.drawable.ic_category_home, Color(0xFFDCE9F2), Color(0xFF2F6C8F))
            }

            Category.PLANTS -> {
                CategoryLook(
                    Res.string.category_plants,
                    Res.drawable.ic_category_plants,
                    Color(0xFFDDF0E3),
                    Color(0xFF2B7A4B),
                )
            }

            Category.PETS -> {
                CategoryLook(Res.string.category_pets, Res.drawable.ic_category_pets, Color(0xFFFFE6CC), Color(0xFFA84E12))
            }

            Category.PERSONAL -> {
                CategoryLook(
                    Res.string.category_personal,
                    Res.drawable.ic_category_personal,
                    Color(0xFFEFE3F3),
                    Color(0xFF7A3F8C),
                )
            }
        }

@Composable
fun CategoryIcon(category: Category) {
    val look = category.look
    Box(Modifier.size(38.dp).background(look.background, CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(look.icon),
            contentDescription = stringResource(look.label),
            modifier = Modifier.size(22.dp),
            tint = look.tint,
        )
    }
}
