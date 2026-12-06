package app.roll.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.roll.calculator.ui.CalculatorApp
import app.roll.calculator.ui.theme.CalculatorTheme

/**
 * The app's only screen holder; everything inside it is drawn by [CalculatorApp]. It draws edge
 * to edge, so the wallpaper's colours run behind the status and gesture bars.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CalculatorTheme {
                CalculatorApp()
            }
        }
    }
}
