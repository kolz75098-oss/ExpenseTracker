package com.example.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.expensetracker.domain.model.Category

object CategoryIcons {
    val all: Map<String, ImageVector> = linkedMapOf(
        "food" to Icons.Filled.ShoppingBasket,
        "cafe" to Icons.Filled.Restaurant,
        "transport" to Icons.Filled.DirectionsBus,
        "car" to Icons.Filled.DirectionsCar,
        "home" to Icons.Filled.Home,
        "shopping" to Icons.Filled.ShoppingBag,
        "health" to Icons.Filled.LocalHospital,
        "fun" to Icons.Filled.Movie,
        "education" to Icons.Filled.School,
        "sport" to Icons.Filled.FitnessCenter,
        "travel" to Icons.Filled.Flight,
        "pets" to Icons.Filled.Pets,
        "phone" to Icons.Filled.PhoneAndroid,
        "salary" to Icons.Filled.Payments,
        "gift" to Icons.Filled.CardGiftcard,
        "savings" to Icons.Filled.Savings,
        "other" to Icons.Filled.MoreHoriz
    )

    fun iconFor(key: String): ImageVector = all[key] ?: Icons.Filled.Category
}

// Круглая иконка категории в её цвете
@Composable
fun CategoryAvatar(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val color = Color(category.color)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryIcons.iconFor(category.iconKey),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}