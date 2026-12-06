package com.shampoe.remote.core

// Payload that phone cameras recognize as "join this network".
// Format: WIFI:T:WPA;S:<ssid>;P:<password>;; with \ ; , : " escaped.
fun wifiQrPayload(ssid: String, password: String): String {
    fun esc(s: String) = s.replace(Regex("""([\\;,:"])"""), """\\$1""")
    return if (password.isEmpty()) "WIFI:T:nopass;S:${esc(ssid)};;"
    else "WIFI:T:WPA;S:${esc(ssid)};P:${esc(password)};;"
}
