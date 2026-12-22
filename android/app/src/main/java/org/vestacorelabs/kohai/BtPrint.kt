package org.vestacorelabs.kohai

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/*
 * A sticker straight to a small thermal printer over Bluetooth, the way the site does it (label_block.js): the picture
 * becomes dots at the roll's width and goes out with the common ESC/POS raster command (GS v 0). The site uses the
 * browser's Bluetooth, which the settings window inside the app does not have, so the app sends it itself, to a printer
 * that is already paired with the phone: classic Bluetooth first (a serial channel), then Bluetooth Low Energy.
 */
object BtPrint {
    private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    /**
     * ESC @, the picture as GS v 0 dots, and three line feeds. As on the site (lbRaster): the picture is read at 3 times
     * the dots, and a dot prints when a third of it is dark (below 140), so thin strokes of small letters stay whole.
     */
    fun data(bmp: Bitmap, dots: Int): ByteArray {
        val k = 3
        val w = dots; val h = maxOf(8, Math.round(w.toFloat() * bmp.height / bmp.width))
        val s = Bitmap.createBitmap(w * k, h * k, Bitmap.Config.ARGB_8888)
        Canvas(s).apply { drawColor(Color.WHITE); drawBitmap(bmp, null, RectF(0f, 0f, (w * k).toFloat(), (h * k).toFloat()), Paint(Paint.FILTER_BITMAP_FLAG)) }
        val px = IntArray(w * k * h * k); s.getPixels(px, 0, w * k, 0, 0, w * k, h * k)
        val bw = (w + 7) / 8
        val out = ByteArray(2 + 8 + bw * h + 3)
        out[0] = 0x1b; out[1] = 0x40
        out[2] = 0x1d; out[3] = 0x76; out[4] = 0x30; out[5] = 0; out[6] = (bw and 255).toByte(); out[7] = (bw shr 8).toByte(); out[8] = (h and 255).toByte(); out[9] = (h shr 8).toByte()
        for (y in 0 until h) for (x in 0 until w) {
            var n = 0
            for (a in 0 until k) for (b in 0 until k) {
                val c = px[(y * k + a) * w * k + x * k + b]
                if (.299 * Color.red(c) + .587 * Color.green(c) + .114 * Color.blue(c) < 140) n++
            }
            if (n >= 3) { val i = 10 + y * bw + (x shr 3); out[i] = (out[i].toInt() or (0x80 shr (x and 7))).toByte() }
        }
        out[out.size - 3] = 0x0a; out[out.size - 2] = 0x0a; out[out.size - 1] = 0x0a
        return out
    }

    fun adapter(ctx: Context): BluetoothAdapter? = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    /** The printers (and anything else) paired with the phone, by name. Needs the "nearby devices" permission on Android 12 and up. */
    @SuppressLint("MissingPermission")
    fun paired(ctx: Context): List<BluetoothDevice> = try { adapter(ctx)?.bondedDevices?.sortedBy { it.name ?: it.address } ?: emptyList() } catch (e: SecurityException) { emptyList() }

    /** Sends the bytes. Returns "" when they went out, "noChar" when the printer has no channel to write to, or what failed. */
    @SuppressLint("MissingPermission")
    fun send(ctx: Context, dev: BluetoothDevice, data: ByteArray): String {
        var why = ""
        if (dev.type != BluetoothDevice.DEVICE_TYPE_LE) {
            try {
                adapter(ctx)?.cancelDiscovery()
                dev.createRfcommSocketToServiceRecord(SPP).use { s ->
                    s.connect()
                    val o = s.outputStream
                    var i = 0
                    while (i < data.size) { val n = minOf(512, data.size - i); o.write(data, i, n); o.flush(); i += n; Thread.sleep(8) }
                    Thread.sleep(400)   // some printers drop what is still on the way when the channel closes at once
                }
                return ""
            } catch (e: Exception) { why = e.message ?: "bluetooth" }
            if (dev.type == BluetoothDevice.DEVICE_TYPE_CLASSIC) return why
        }
        return ble(ctx, dev, data).ifEmpty { "" }.let { if (it == "connect" && why.isNotEmpty()) why else it }
    }

    @SuppressLint("MissingPermission")
    private fun ble(ctx: Context, dev: BluetoothDevice, data: ByteArray): String {
        val up = CountDownLatch(1); val found = CountDownLatch(1); val mtuSet = CountDownLatch(1)
        var wrote = CountDownLatch(1); var mtu = 23; var ok = true
        val cb = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, state: Int) { if (state == BluetoothProfile.STATE_CONNECTED) up.countDown() }
            override fun onMtuChanged(g: BluetoothGatt, m: Int, status: Int) { if (status == BluetoothGatt.GATT_SUCCESS) mtu = m; mtuSet.countDown() }
            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) { found.countDown() }
            override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) { if (status != BluetoothGatt.GATT_SUCCESS) ok = false; wrote.countDown() }
        }
        val g = dev.connectGatt(ctx, false, cb, BluetoothDevice.TRANSPORT_LE) ?: return "connect"
        try {
            if (!up.await(8, TimeUnit.SECONDS)) return "connect"
            if (g.requestMtu(185)) mtuSet.await(2, TimeUnit.SECONDS)
            if (!g.discoverServices() || !found.await(6, TimeUnit.SECONDS)) return "connect"
            val ch = g.services.flatMap { it.characteristics }.firstOrNull {
                it.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 } ?: return "noChar"
            val type = if (ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE else BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            val step = (mtu - 3).coerceIn(20, 180)
            var i = 0
            while (i < data.size) {
                val part = data.copyOfRange(i, minOf(data.size, i + step))
                wrote = CountDownLatch(1)
                val sent = if (Build.VERSION.SDK_INT >= 33) g.writeCharacteristic(ch, part, type) == android.bluetooth.BluetoothStatusCodes.SUCCESS
                else { @Suppress("DEPRECATION") ch.writeType = type; @Suppress("DEPRECATION") ch.value = part; @Suppress("DEPRECATION") g.writeCharacteristic(ch) }
                if (!sent || !wrote.await(3, TimeUnit.SECONDS) || !ok) return "write"
                i += part.size; Thread.sleep(12)
            }
            Thread.sleep(300)
            return ""
        } catch (e: Exception) { return e.message ?: "bluetooth" } finally { try { g.disconnect(); g.close() } catch (_: Exception) {} }
    }
}
