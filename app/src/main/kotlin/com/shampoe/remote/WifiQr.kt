package com.shampoe.remote

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.shampoe.remote.core.wifiQrPayload

@Composable
fun WifiQrOverlay(onClose: () -> Unit) {
    val ssid = BuildConfig.WIFI_SSID
    Column(
        Modifier.fillMaxSize().background(gradient(WifiColors)).clickable(interactionSource = null, indication = null, onClick = onClose).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (ssid.isEmpty()) {
            Text("Add wifi.ssid and wifi.password to local.properties, then rebuild.", color = Ink, fontSize = 22.sp)
            return@Column
        }
        Text("Join our Wi-Fi", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        QrCode(
            wifiQrPayload(ssid, BuildConfig.WIFI_PASSWORD),
            Modifier.size(308.dp).background(Color.White, RoundedCornerShape(32.dp)).padding(24.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Network", color = TileMuted, fontSize = 15.sp)
            Text(ssid, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        }
        Chip { Text("Point your camera at the code", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        Text("Tap anywhere to close", color = TileMuted, fontSize = 14.sp, modifier = Modifier.padding(top = 30.dp))
    }
}

@Composable
private fun QrCode(payload: String, modifier: Modifier) {
    // Size 0 asks zxing for the natural module grid (with its quiet-zone margin).
    val matrix = remember(payload) { QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0) }
    Canvas(modifier) {
        val cell = size.minDimension / matrix.width
        val left = (size.width - cell * matrix.width) / 2
        val top = (size.height - cell * matrix.height) / 2
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) drawRect(Color.Black, Offset(left + x * cell, top + y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}
