package com.example.localmusic

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AudioEngine.init(this)

        setContent {
            AppTheme {
                val activity = this@MainActivity
                var controller by remember { mutableStateOf<MediaController?>(null) }

                // Connect to the background PlaybackService
                DisposableEffect(Unit) {
                    val token = SessionToken(
                        activity, ComponentName(activity, PlaybackService::class.java)
                    )
                    val future = MediaController.Builder(activity, token).buildAsync()
                    future.addListener(
                        { controller = future.get() },
                        ContextCompat.getMainExecutor(activity)
                    )
                    onDispose { MediaController.releaseFuture(future) }
                }

                val c = controller
                if (c != null) {
                    MusicApp(c)
                } else {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}
