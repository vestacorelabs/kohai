package org.vestacorelabs.kohai

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import java.net.Inet4Address

/**
 * What the server's log keeps about the phone an action came from.
 * Sent with every request; the organization settings decide what the log
 * keeps (logDev, logDevIp), and there is no switch for it in the app.
 *  - id: Android's id for this app on this phone (Settings.Secure.ANDROID_ID). It stays the same until the phone is
 *    reset, and it is different for every app, so it says nothing outside Kohai.
 *  - ip: the phone's own address on the network it uses now. A VPN, when one is on, wins, as Android routes through it.
 */
object Device {
    @SuppressLint("HardwareIds")
    fun id(): String = try {
        Settings.Secure.getString(KohaiApp.ctx.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
    } catch (e: Exception) { "" }

    fun ip(): String = try {
        val cm = KohaiApp.ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        @Suppress("DEPRECATION")
        val nets = cm.allNetworks.toList()
        val vpn = nets.firstOrNull { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
        val net = vpn ?: cm.activeNetwork
        val addrs = net?.let { cm.getLinkProperties(it)?.linkAddresses }.orEmpty().map { it.address }
            .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
        (addrs.firstOrNull { it is Inet4Address } ?: addrs.firstOrNull())?.hostAddress?.substringBefore('%').orEmpty()
    } catch (e: Exception) { "" }

    /** The two headers, for a connection of the app and for the requests of a page shown inside it. */
    fun headers(): List<Pair<String, String>> = buildList {
        id().takeIf { it.isNotEmpty() }?.let { add("X-Kohai-Device" to it) }
        ip().takeIf { it.isNotEmpty() }?.let { add("X-Kohai-Device-IP" to it) }
    }
}
