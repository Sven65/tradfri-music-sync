package xyz.mackan.tradfrimusicsync

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    companion object {
        private const val REQUEST_RECORD_AUDIO = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val startButton = findViewById<Button>(R.id.startButton)
        startButton.setOnClickListener {
            checkAudioPermissionAndStart()
        }

        // Optional: auto-discover gateway on startup
        lifecycleScope.launch(Dispatchers.IO) {
            TradfriController.discoverGateway { ip ->
                Log.d("Tradfri", "Gateway found: $ip")
                TradfriController.gatewayIp = ip
            }
        }
    }

    private fun checkAudioPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startMusicSync()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startMusicSync()
            } else {
                Log.w("Audio", "🚫 Microphone permission denied by user")
            }
        }
    }

    private fun startMusicSync() {
        val lightId = "1" // Replace after discovery
        lifecycleScope.launch(Dispatchers.IO) {
            AudioSync.startAudioAnalysis(this@MainActivity) { strength ->
                val brightness = (strength * 255).toInt().coerceIn(0, 255)
                TradfriController.setLightBrightness(this@MainActivity, lightId, brightness)
            }
        }
    }
}