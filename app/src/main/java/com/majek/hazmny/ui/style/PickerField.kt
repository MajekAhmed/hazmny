package com.majek.hazmny.ui.style

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.majek.hazmny.theme.HazmnyColors

/**
 * A field that opens a list instead of taking typing, drawn as the same filled field
 * as the text fields around it. The chevron on the trailing edge is what says it opens
 * a list, and an empty one reads as a prompt rather than as blank space.
 */
@Composable
fun PickerField(
    value: String,
    onSelect: (String) -> Unit,
    label: String,
    emptyLabel: String,
    options: List<String>,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextField(
            value = value,
            onValueChange = {},
            modifier = modifier.fillMaxWidth(),
            readOnly = true,
            singleLine = true,
            shape = RoundedCornerShape(HazmnyStyle.CardRadius),
            // Empty, the field reads as the prompt for the list; filled, it shows the field name.
            label = { Text(if (value.isBlank()) emptyLabel else label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = HazmnyColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedContainerColor = HazmnyColors.AppBackground,
                unfocusedContainerColor = HazmnyColors.AppBackground,
                disabledContainerColor = HazmnyColors.AppBackground,
                focusedTextColor = HazmnyColors.TextPrimary,
                unfocusedTextColor = HazmnyColors.TextPrimary,
                disabledTextColor = HazmnyColors.TextPrimary
            )
        )
        // The field itself is read-only, so the tap that opens the list lands on this overlay.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(HazmnyStyle.CardRadius))
                .clickable { expanded = true }
                .testTag(testTag)
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
