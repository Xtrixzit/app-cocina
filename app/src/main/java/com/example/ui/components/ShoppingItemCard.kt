package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PantryItem
import com.example.data.model.ShoppingItem
import com.example.settings.AppSettingsPreferences
import com.example.settings.CurrencyOption
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.LocalKitchenTheme
import com.example.ui.theme.PatrickHandFontFamily
import com.example.ui.theme.StockGreen
import com.example.ui.theme.scaledDisplaySize
import com.example.util.LocalizedLabels
import com.example.util.UnitConverter

@Composable
fun ShoppingItemCard(
    item: ShoppingItem,
    pantryItem: PantryItem? = null,
    currency: CurrencyOption = CurrencyOption.USD,
    onTogglePurchased: (Boolean) -> Unit,
    onAdjustQuantity: (Double) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val containerColor by animateColorAsState(
        targetValue = if (item.isPurchased) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(),
        label = "shoppingCardColor"
    )

    val formattedQty = UnitConverter.formatQuantity(item.quantity)
    val equivHint = UnitConverter.humanEquivalent(item.quantity, item.unit)

    val displayUnit = LocalizedLabels.unit(context, item.unit)

    val step = UnitConverter.quickAdjustStep(item.quantity, item.unit)

    val estimatedRate = UnitConverter.unitCostInTargetUnit(pantryItem, item.unit)
    val estimatedCost = if (estimatedRate > 0.0) estimatedRate * item.quantity else 0.0
    val theme = LocalKitchenTheme.current

    Card(
        shape = theme.cardShape,
        modifier = modifier
            .fillMaxWidth()
            .clip(theme.cardShape)
            .sketchedBorder(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                cornerRadiusDp = theme.defaultCornerRadiusDp
            )
            .testTag("shopping_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isPurchased,
                        onCheckedChange = onTogglePurchased,
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("shopping_checkbox_${item.id}")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Column {
                        Text(
                            text = item.name,
                            fontFamily = CaveatFontFamily,
                            fontSize = scaledDisplaySize(24f),
                            fontWeight = if (item.isPurchased) FontWeight.Normal else FontWeight.Bold,
                            textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.isPurchased) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )

                        if (item.recipeSource.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.shopping_for_source, item.recipeSource),
                                fontFamily = PatrickHandFontFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("shopping_edit_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("shopping_delete_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        shape = theme.chipShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shopping_available_pill),
                                fontFamily = PatrickHandFontFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AnimatedContent(
                                targetState = "$formattedQty $displayUnit",
                                transitionSpec = {
                                    slideInVertically { height -> height } + fadeIn() togetherWith
                                        slideOutVertically { height -> -height } + fadeOut()
                                },
                                label = "shoppingQtyAnimation"
                            ) { text ->
                                Text(
                                    text = text,
                                    fontFamily = CaveatFontFamily,
                                    fontSize = scaledDisplaySize(19f),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (equivHint != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "(" + stringResource(
                                        R.string.recipe_detail_equiv_stock,
                                        UnitConverter.formatQuantity(equivHint.first),
                                        LocalizedLabels.unit(context, equivHint.second)
                                    ) + ")",
                                    fontFamily = PatrickHandFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (estimatedCost > 0.0) {
                        Text(
                            text = stringResource(
                                R.string.shopping_item_est_cost,
                                AppSettingsPreferences.formatMoney(estimatedCost, currency)
                            ),
                            fontFamily = PatrickHandFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .padding(start = 2.dp, top = 2.dp)
                                .testTag("shopping_item_est_cost_${item.id}")
                        )
                    }

                    if (pantryItem != null) {
                        val pQty = UnitConverter.formatQuantity(pantryItem.quantity)
                        Text(
                            text = stringResource(
                                R.string.shopping_in_pantry_pill,
                                pQty,
                                LocalizedLabels.unit(context, pantryItem.unit)
                            ),
                            fontFamily = PatrickHandFontFamily,
                            fontSize = 13.sp,
                            color = StockGreen,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onAdjustQuantity(-step) },
                        shape = theme.buttonShape,
                        modifier = Modifier
                            .size(36.dp)
                            .stampClickable { onAdjustQuantity(-step) }
                            .testTag("shopping_dec_${item.id}"),
                        enabled = item.quantity > 0.0,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = stringResource(R.string.action_less),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { onAdjustQuantity(step) },
                        shape = theme.buttonShape,
                        modifier = Modifier
                            .size(36.dp)
                            .stampClickable { onAdjustQuantity(step) }
                            .testTag("shopping_inc_${item.id}"),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.action_more),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
