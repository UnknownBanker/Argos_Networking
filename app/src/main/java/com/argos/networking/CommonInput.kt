package com.argos.networking

import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * App-wide input component. Every screen in the com.argos.networking package
 * resolves OutlinedTextField to this wrapper, so clear/focus behaviour stays
 * consistent across calculators, tools, and network screens.
 */
@Composable
internal fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    clearable: Boolean = true,
    removeTrailingIconSpace: Boolean = false,
    textStyle: TextStyle = TextStyle(
        color = RefText,
        fontSize = 16.sp,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center
    ),
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    shape: Shape = RoundedCornerShape(9.dp),
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = RefText,
        unfocusedTextColor = RefText,
        disabledTextColor = RefText,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = RefBlue,
        unfocusedBorderColor = RefBlue,
        disabledBorderColor = RefBlue,
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLabelColor = RefBlue,
        unfocusedLabelColor = RefMuted,
        disabledLabelColor = RefMuted,
        focusedPlaceholderColor = RefMuted,
        unfocusedPlaceholderColor = RefMuted,
        disabledPlaceholderColor = RefMuted,
        cursorColor = RefPink
    )
) {
    val fieldInteraction = interactionSource ?: remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by fieldInteraction.collectIsFocusedAsState()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder?.let { content ->
            {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        },
        leadingIcon = leadingIcon,
        trailingIcon = if (removeTrailingIconSpace) null else {
            {
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingIcon?.invoke()
                if (clearable && focused && enabled && !readOnly) {
                    IconButton(onClick = {
                        onValueChange("")
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    }) {
                        AppIcon("close", "Clear input and dismiss keyboard")
                    }
                }
            }
        }
        },
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = fieldInteraction,
        shape = shape,
        colors = colors
    )
}
