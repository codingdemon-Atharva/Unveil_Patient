package com.example.unveilpatient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ClinicQuestionnaireScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {

    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var maritalStatus by remember { mutableStateOf("") }

    val ageNumber = age.toIntOrNull()

    val isFormValid =
        name.isNotBlank() && (ageNumber?.let { it in 1..120 } == true)

    val background = Color(0xFF061535)
    val cardColor = Color(0xFF102647)
    val cyan = Color(0xFF19C8E8)
    val lightText = Color(0xFFB8C9DD)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
    ) {

        Text(
            text = "STEP 1 OF 6",
            color = cyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { 1f / 6f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = cyan,
            trackColor = cardColor,
        )

        Spacer(Modifier.height(30.dp))

        Text(
            text = "About You",
            color = Color.White,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Let's begin with a few details about yourself.",
            color = lightText,
            fontSize = 15.sp
        )

        Spacer(Modifier.height(28.dp))

        QuestionnaireField(
            label = "Full Name *",
            value = name,
            onValueChange = { name = it },
            placeholder = "Enter your name",
        )

        QuestionnaireField(
            label = "Age *",
            value = age,
            onValueChange = {
                if (it.all(Char::isDigit)) age = it
            },
            placeholder = "Enter your age"
        )

        Text(
            text = "Gender",
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
        )

        Spacer(Modifier.height(10.dp))

        SelectionGroup(
            options = listOf(
                "Male",
                "Female",
                "Other",
                "Prefer not to say"
            ),
            selected = gender
        ) { gender = it }

        Spacer(Modifier.height(20.dp))

        QuestionnaireField(
            label = "Occupation",
            value = occupation,
            onValueChange = { occupation = it },
            placeholder = "What do you do?"
        )

        QuestionnaireField(
            label = "Address (Optional)",
            value = address,
            onValueChange = { address = it },
            placeholder = "City / Area"
        )

        Text(
            text = "Marital Status",
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(10.dp))

        SelectionGroup(
            options = listOf(
                "Single",
                "Married",
                "Divorced",
                "Widowed",
                "Prefer not to say"
            ),
            selected = maritalStatus,
        ) { maritalStatus = it }

        Spacer(Modifier.height(30.dp))

        Button(
            onClick = onContinue,
            enabled = isFormValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = cyan,
                contentColor = background
            ),
            shape = RoundedCornerShape(15.dp)
        ) {
            Text(
                text = "Continue",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        TextButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Go Back",
                color = lightText
            )
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun QuestionnaireField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {

    Column(
        modifier = Modifier.padding(bottom = 20.dp),
    ) {

        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(9.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    placeholder,
                    color = Color(0xFF899BB4)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF19C8E8),
                unfocusedBorderColor = Color(0xFF49617F),
                cursorColor = Color(0xFF19C8E8)
            )
        )
    }
}

@Composable
fun SelectionGroup(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {

    Column {

        options.chunked(2).forEach { rowOptions ->

            Row(
                modifier = Modifier.fillMaxWidth(),
            ) {

                rowOptions.forEach { option ->

                    val isSelected = selected == option

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp, bottom = 9.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected)
                            Color(0xFF19C8E8).copy(alpha = 0.18f)
                        else
                            Color(0xFF102647),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected)
                                Color(0xFF19C8E8)
                            else
                                Color(0xFF49617F)
                        ),
                        onClick = {
                            onSelect(option)
                        }
                    ) {

                        Text(
                            text = option,
                            color = if (isSelected)
                                Color(0xFF19C8E8)
                            else
                                Color.White,
                            modifier = Modifier.padding(
                                horizontal = 8.dp,
                                vertical = 13.dp
                            ),
                            fontSize = 12.sp
                        )
                    }
                }

                if (rowOptions.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}