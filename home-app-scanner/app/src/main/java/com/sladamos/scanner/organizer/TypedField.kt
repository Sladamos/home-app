package com.sladamos.scanner.organizer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

class TypedField(private val label: Int, private val example: Int) {

    private val fieldShape = RoundedCornerShape(14.dp)

    @Composable
    fun <T : Any> Content(typedText: TypedText<T>, onChange: (TypedText<T>) -> Unit, onDone: () -> Unit) {
        OutlinedTextField(
            value = typedText.text,
            onValueChange = { written -> onChange(typedText.type(written)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(label)) },
            placeholder = { Text(stringResource(example)) },
            isError = typedText.wrong,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            singleLine = true,
            shape = fieldShape,
        )
    }
}
