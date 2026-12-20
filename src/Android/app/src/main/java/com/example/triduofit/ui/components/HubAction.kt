package com.example.triduofit.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.triduofit.R

@Composable
internal fun HubAction(title: String, @DrawableRes icon: Int, primary: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        onClick = onClick, shape = RoundedCornerShape(16.dp),
        color = if (primary) colors.primary else colors.surface,
        contentColor = if (primary) colors.onPrimary else colors.onSurface
    ) {
        Row(
            Modifier.heightIn(min = if (primary) 62.dp else 54.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(painterResource(icon), null, tint = if (primary) colors.onPrimary else colors.primary)
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                style = if (primary) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
            Icon(painterResource(R.drawable.ic_hub_next), null, Modifier.size(16.dp),
                tint = if (primary) colors.onPrimary else colors.onSurfaceVariant)
        }
    }
}
