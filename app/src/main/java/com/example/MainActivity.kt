package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.firebase.configureAppCheck
import com.example.ui.StudyFlowMainApp
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.StudyFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            var useDarkTheme by remember { mutableStateOf(true) }
            var appLanguage by remember { mutableStateOf(AppLanguage.EN) }
            StudyFlowTheme(darkTheme = useDarkTheme, language = appLanguage) {
                StudyFlowMainApp(
                    onDarkModeChanged = { useDarkTheme = it },
                    onLanguageChanged = { appLanguage = it }
                )
            }
        }
    }
}
