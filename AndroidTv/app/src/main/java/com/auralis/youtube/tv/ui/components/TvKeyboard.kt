package com.auralis.youtube.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.auralis.youtube.tv.ui.theme.TvColors

private val KEY_ROWS = listOf(
    listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "1", "2", "3"),
    listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", "4", "5", "6"),
    listOf("Z", "X", "C", "V", "B", "N", "M", "7", "8", "9", "0")
)

@Composable
fun TvKeyboard(
    onChar: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KEY_ROWS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    KeyButton(label = key, onClick = { onChar(key.lowercase()) })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyButton(label = "SPACE", minWidth = 104.dp, onClick = onSpace)
            KeyButton(label = "⌫ DEL", minWidth = 92.dp, onClick = onBackspace)
            KeyButton(label = "CLEAR", minWidth = 86.dp, onClick = onClear)
            Button(
                onClick = onSearch,
                colors = ButtonDefaults.colors(
                    containerColor = TvColors.PrimaryRed,
                    focusedContainerColor = TvColors.FocusBorder,
                    contentColor = TvColors.TextPrimary,
                    focusedContentColor = TvColors.Background
                ),
                shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                modifier = Modifier.height(38.dp)
            ) {
                Text("SEARCH", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    minWidth: androidx.compose.ui.unit.Dp = 42.dp,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.colors(
            containerColor = TvColors.Surface,
            focusedContainerColor = TvColors.FocusBorder,
            contentColor = TvColors.TextPrimary,
            focusedContentColor = TvColors.Background
        ),
        border = ButtonDefaults.border(
            border = Border(BorderStroke(1.dp, TvColors.Border)),
            focusedBorder = Border(BorderStroke(2.dp, TvColors.AccentAmber))
        ),
        shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
        modifier = Modifier
            .height(38.dp)
            .widthIn(min = minWidth)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

