package app.thoughtsdrafts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.thoughtsdrafts.ui.ThoughtsDraftsApp
import app.thoughtsdrafts.ui.theme.ThoughtsDraftsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThoughtsDraftsTheme {
                ThoughtsDraftsApp()
            }
        }
    }
}
