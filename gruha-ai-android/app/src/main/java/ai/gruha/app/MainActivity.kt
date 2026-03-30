package ai.gruha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ai.gruha.app.ui.GruhaNavHost
import ai.gruha.app.ui.theme.GruhaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GruhaTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    GruhaNavHost()
                }
            }
        }
    }
}
