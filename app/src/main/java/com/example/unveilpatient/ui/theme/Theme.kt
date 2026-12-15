package com.example.unveilpatient.ui.theme

import androidx.compose.runtime.Composable
import com.unveil.core.theme.UnveilSanctuaryTheme

@Composable
fun UnveilPatientTheme(
    content: @Composable () -> Unit
) {
    UnveilSanctuaryTheme(
        isDoctorApp = false,
        content = content
    )
}
