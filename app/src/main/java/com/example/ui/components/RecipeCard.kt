package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Recipe
import com.example.settings.AppSettingsPreferences
import com.example.settings.CurrencyOption
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.KitchenTheme
import com.example.ui.theme.LocalKitchenTheme
import com.example.ui.theme.PatrickHandFontFamily
import com.example.ui.theme.PostItTape
import com.example.ui.theme.StockGreen
import com.example.ui.theme.StockYellow
import com.example.ui.theme.scaledDisplaySize
import com.example.util.ImageUtils
import com.example.util.LocalizedLabels

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeCard(
    recipe: Recipe,
    feasibilityMatchPct: Int?,
    estimatedCost: Double? = null,
    currency: CurrencyOption = CurrencyOption.USD,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = LocalKitchenTheme.current

    Card(
        shape = theme.cardShape,
        modifier = modifier
            .fillMaxWidth()
            .clip(theme.cardShape)
            .sketchedBorder(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                strokeWidthDp = 1.8f,
                cornerRadiusDp = theme.defaultCornerRadiusDp
            )
            .stampClickable(onClick = onClick)
            .testTag("recipe_card_${recipe.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box {
            // Theme-specific card ornament in top corner
            when (theme.theme) {
                KitchenTheme.CLASSIC_NOTEBOOK -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp)
                            .size(width = 36.dp, height = 7.dp)
                            .background(PostItTape, RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                    )
                }
                KitchenTheme.BISTRO_GOURMET -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(width = 48.dp, height = 2.dp)
                            .background(theme.crimsonMarker.copy(alpha = 0.6f))
                    )
                }
                KitchenTheme.PASTRY_BAKERY -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(theme.crimsonMarker.copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(theme.blueprintNavy.copy(alpha = 0.45f), androidx.compose.foundation.shape.CircleShape)
                        )
                    }
                }
                KitchenTheme.CHEF_CHALKBOARD -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 14.dp)
                            .size(width = 22.dp, height = 2.5.dp)
                            .background(theme.crimsonMarker.copy(alpha = 0.85f))
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                // Top row with Category and Feasibility
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (recipe.category.isNotBlank()) {
                        Surface(
                            shape = theme.chipShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = LocalizedLabels.recipeCategory(context, recipe.category).uppercase(),
                                fontFamily = CaveatFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = scaledDisplaySize(15f),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (feasibilityMatchPct != null) {
                        val isFull = feasibilityMatchPct >= 100
                        val statusColor by animateColorAsState(
                            targetValue = if (isFull) StockGreen else StockYellow,
                            animationSpec = spring(),
                            label = "statusColor"
                        )

                        Surface(
                            shape = theme.chipShape,
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFull) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isFull) {
                                        stringResource(R.string.recipe_card_pantry_full)
                                    } else {
                                        stringResource(R.string.recipe_card_pantry_pct, feasibilityMatchPct)
                                    },
                                    fontFamily = PatrickHandFontFamily,
                                    fontSize = 14.sp,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Notebook Layout: Polaroid / Sketched Food Frame + Handwritten Title & Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(2.dp, theme.photoFrameShape)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = theme.photoFrameShape
                            )
                            .sketchedBorder(
                                color = MaterialTheme.colorScheme.onSurface,
                                strokeWidthDp = 1.6f,
                                cornerRadiusDp = theme.defaultCornerRadiusDp
                            )
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val effectivePhotoUri = recipe.imageUrl.ifBlank {
                            ImageUtils.defaultUriForCategory(recipe.category)
                        }
                        val imageModel = remember(effectivePhotoUri) {
                            ImageUtils.toImageModel(effectivePhotoUri)
                        }
                        AsyncImage(
                            model = imageModel,
                            contentDescription = recipe.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(theme.photoFrameShape)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recipe.title,
                            fontFamily = CaveatFontFamily,
                            fontSize = scaledDisplaySize(24f),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            lineHeight = scaledDisplaySize(26f)
                        )

                        if (recipe.difficulty.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = stringResource(
                                    R.string.recipe_card_difficulty,
                                    LocalizedLabels.difficulty(context, recipe.difficulty)
                                ),
                                fontFamily = PatrickHandFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (estimatedCost != null && estimatedCost > 0.0) {
                        val perServing = estimatedCost / recipe.servings.coerceAtLeast(1)
                        val totalFormatted = AppSettingsPreferences.formatMoney(estimatedCost, currency)
                        val perServingFormatted = AppSettingsPreferences.formatMoney(perServing, currency)
                        DetailPill(
                            icon = Icons.Default.MonetizationOn,
                            text = stringResource(R.string.recipe_card_per_serving_fmt, totalFormatted, perServingFormatted)
                        )
                    }

                    DetailPill(
                        icon = Icons.Default.People,
                        text = stringResource(R.string.recipe_card_servings, recipe.servings)
                    )

                    DetailPill(
                        icon = Icons.Default.AccessTime,
                        text = stringResource(R.string.recipe_card_minutes, recipe.totalTimeMinutes)
                    )

                    DetailPill(
                        icon = Icons.Default.LocalDining,
                        text = stringResource(R.string.recipe_card_ingredients, recipe.ingredients.size)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = LocalKitchenTheme.current.chipShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                fontFamily = PatrickHandFontFamily,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
