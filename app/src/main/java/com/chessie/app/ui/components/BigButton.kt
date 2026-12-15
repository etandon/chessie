package com.chessie.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Sunny

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Sunny,
    contentColor: Color = Cocoa,
    fontSize: Int = 32,
    enabled: Boolean = true,
    description: String? = null,
    onClickLabel: String? = null,
    borderColor: Color? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val fontScale = LocalDensity.current.fontScale
    val renderedFontSize = if (fontScale >= 1.5f) {
        (fontSize * 0.62f).coerceAtLeast(14f)
    } else {
        fontSize.toFloat()
    }
    val horizontalPadding = if (fontScale >= 1.5f) 8.dp else 24.dp
    val verticalPadding = if (fontScale >= 1.5f) 4.dp else 12.dp
    Box(
        modifier = modifier
            .background(containerColor, RoundedCornerShape(32.dp))
            .then(
                when {
                    borderColor != null -> Modifier.border(2.dp, borderColor, RoundedCornerShape(32.dp))
                    pressed -> Modifier.border(2.dp, Cocoa.copy(alpha = 0.55f), RoundedCornerShape(32.dp))
                    else -> Modifier
                }
            )
            .graphicsLayer { alpha = if (pressed) 0.88f else 1f }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                if (!description.isNullOrBlank()) contentDescription = description
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = renderedFontSize.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
