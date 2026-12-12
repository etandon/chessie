package com.chessie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.chessie.app.ui.ChessieApp
import com.chessie.app.ui.theme.ChessieTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChessieTheme {
                ChessieApp()
            }
        }
    }
}
