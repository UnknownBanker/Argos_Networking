package com.argos.networking

import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions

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
    ipAddressField: Boolean = false,
    removeTrailingIconSpace: Boolean = false,
    textStyle: TextStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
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
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.MaterialTheme.shapes.medium,
    colors: androidx.compose.material3.TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        cursorColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    )
) {
    val fieldInteraction = interactionSource ?: remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by fieldInteraction.collectIsFocusedAsState()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val customKeypadEnabled = ipAddressField && context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE).getBoolean("custom_ip_keypad", false)

    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        readOnly = readOnly || customKeypadEnabled,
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
    if (customKeypadEnabled && focused && enabled) {
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "⌫")
        Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            keys.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { key ->
                        TextButton(
                            onClick = {
                                val next = when (key) {
                                    "⌫" -> value.dropLast(1)
                                    "." -> if (value.isNotBlank() && value.count { it == '.' } < 3 && !value.endsWith(".")) value + "." else value
                                    else -> {
                                        val currentOctet = value.substringAfterLast(".")
                                        val candidate = (currentOctet + key).toIntOrNull()
                                        if (currentOctet.length >= 3 || candidate == null || candidate > 255 || value.length >= 15) value
                                        else value + key
                                    }
                                }
                                onValueChange(next)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(key) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onValueChange(""); focusManager.clearFocus(force = true) }) { Text("Clear") }
                TextButton(onClick = { focusManager.clearFocus(force = true); keyboardController?.hide() }) { Text("Done") }
            }
        }
    }
}
