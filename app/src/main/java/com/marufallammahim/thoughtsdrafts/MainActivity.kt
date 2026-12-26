package com.marufallammahim.thoughtsdrafts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.marufallammahim.thoughtsdrafts.ui.ThoughtsDraftsApp
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsTheme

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
