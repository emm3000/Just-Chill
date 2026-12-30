package com.emm.drivetry

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult

class MainActivity : ComponentActivity() {

    private val lab: Lab by lazy { (application as DriveTryApp).lab }

    private val permissionScreen: ActivityResultLauncher<IntentSenderRequest> =
        registerForActivityResult(StartIntentSenderForResult()) { lab.screenAnswered(it.data) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TryScreen(lab = lab, onConnect = { lab.connect(::askPermission) }, onShare = ::share)
        }
    }

    override fun onResume() {
        super.onResume()
        lab.ownScreenClosed()
    }

    private fun askPermission(screen: PendingIntent) {
        lab.ownScreenOpens()
        permissionScreen.launch(IntentSenderRequest.Builder(screen.intentSender).build())
    }

    private fun share() {
        lab.ownScreenOpens()
        val text: Intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, lab.summary())
        startActivity(Intent.createChooser(text, "Compartir el resumen"))
    }
}
