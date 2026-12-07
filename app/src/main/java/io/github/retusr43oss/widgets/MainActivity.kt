package io.github.retusr43oss.widgets

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.retusr43oss.widgets.WidgetsViewModel
import io.github.retusr43oss.widgets.ui.WidgetsApp

class MainActivity : AppCompatActivity() {

    private val widgetsViewModel: WidgetsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { WidgetsApp(widgetsViewModel) }
    }
}
