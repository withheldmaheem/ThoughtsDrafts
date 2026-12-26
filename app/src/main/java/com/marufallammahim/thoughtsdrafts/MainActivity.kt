package com.marufallammahim.thoughtsdrafts
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import com.marufallammahim.thoughtsdrafts.ui.NotesViewModel
import com.marufallammahim.thoughtsdrafts.ui.ThoughtsDraftsApp
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperTheme
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notesViewModel: NotesViewModel by viewModels()
    private lateinit var userPreferences: UserPreferences
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        userPreferences = UserPreferences(applicationContext)
        setContent {
            val preferences by userPreferences.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            LaunchedEffect(preferences.hidePreviews) {
                if (preferences.hidePreviews) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            val theme = runCatching { PaperTheme.valueOf(preferences.theme.uppercase()) }.getOrDefault(PaperTheme.PAPER)
            ThoughtsDraftsTheme(theme = theme) {
                ThoughtsDraftsApp(notesViewModel, preferences) { next ->
                    lifecycleScope.launch { userPreferences.update { next } }
                }
            }
        }
    }
}