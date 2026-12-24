package com.example.roomit

import android.Manifest
import android.app.PendingIntent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.widget.Toast
import com.example.roomit.data.NotificationInbox
import com.example.roomit.data.markRead
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.roomit.ui.RoomitApp
import com.example.roomit.ui.theme.RoomitTheme

class MainActivity : ComponentActivity() {
    private val requestPermissionsAtLaunch =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    internal val pendingOrders = androidx.compose.runtime.mutableStateOf(false)
    internal val pendingProduct = androidx.compose.runtime.mutableStateOf<Long?>(null)

    private val nfc by lazy { NfcAdapter.getDefaultAdapter(this) }

    override fun onResume() {
        super.onResume()
        nfc?.let { adapter ->
            val target = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val dispatch = PendingIntent.getActivity(this, 0, target, PendingIntent.FLAG_MUTABLE)
            val text = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED, "text/plain")
            val product = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply {
                addDataScheme("roomit")
                addDataAuthority("product", null)
            }
            val applicationRecord = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply {
                addDataScheme("vnd.android.nfc")
                addDataAuthority("ext", null)
                addDataPath("/android.com:pkg", android.os.PatternMatcher.PATTERN_LITERAL)
            }
            adapter.enableForegroundDispatch(this, dispatch, arrayOf(text, product, applicationRecord), null)
        }
    }

    override fun onPause() {
        nfc?.disableForegroundDispatch(this)
        super.onPause()
    }

    private fun receiveProduct(source: Intent) {
        if (source.action == NfcAdapter.ACTION_NDEF_DISCOVERED ||
            source.hasExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)) {
            val id = source.nfcProductId()
            // Keep the task's next launcher entry independent of the scanned tag.
            setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
            if (id != null) pendingProduct.value = id
            else Toast.makeText(this, "NFC 태그에 올바른 상품 번호가 없습니다.", Toast.LENGTH_SHORT).show()
            return
        }
        if (source.hasExtra("orderId") && source.getStringExtra("orderId") != null) {
            pendingOrders.value = true
            source.removeExtra("orderId")
        } else pendingProduct.value = stockProductId(source.getStringExtra("type"), source.getStringExtra("productId")) ?: return
        source.getStringExtra("inboxId")?.let { id ->
            lifecycleScope.launch(Dispatchers.IO) {
                NotificationInbox.update(applicationContext) { it.markRead(id) }
            }
        }
        source.removeExtra("productId")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveProduct(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StockMessagingService.createChannel(this)
        receiveProduct(intent)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            val missing = buildList {
                if (!hasPermission(Manifest.permission.CAMERA)) add(Manifest.permission.CAMERA)
                if (!hasLocationPermission()) {
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                }
                if (Build.VERSION.SDK_INT >= 33 && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (missing.isNotEmpty()) requestPermissionsAtLaunch.launch(missing.toTypedArray())
        }
        setContent {
            RoomitTheme(dynamicColor = false) {
                RoomitApp()
            }
        }
    }
}
