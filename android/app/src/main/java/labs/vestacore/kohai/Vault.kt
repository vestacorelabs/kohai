package labs.vestacore.kohai

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * What the app keeps on the phone (the last copy of the server's content, posts written without signal, pictures and
 * the session cookie) is encrypted with a key that lives in the phone's security chip (Android Keystore: StrongBox
 * when the phone has one, otherwise the processor's secure area). The key cannot be copied out of the phone, so a
 * copy of the app's files is unreadable elsewhere.
 *
 * A phone where the Keystore does not work: nothing is written to storage at all. The content stays in memory while
 * the app runs, and the person signs in again after the app is closed.
 *
 * File format: "KV2" + 12-byte IV + AES-256-GCM ciphertext with its tag (the data key). Only the data key's own file
 * (vault.key) is "KV1", sealed by the chip's key. Anything else is unreadable and deleted.
 */
object Vault {
    private const val ALIAS = "kohai-data-v1"
    private val MARK = byteArrayOf('K'.code.toByte(), 'V'.code.toByte(), '1'.code.toByte())
    private val mem = ConcurrentHashMap<String, ByteArray>()

    /** true: encryption works on this phone and files are written; false: memory only. Checked once. */
    // checked by opening (or making) the data key: one operation in the chip, not three (a test seal and open came
    // first, on the main thread when the app opened: StrongBox is slow, and the app took 2-3 seconds to open)
    val ok: Boolean by lazy { dataKey != null }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        fun make(strongBox: Boolean): SecretKey {
            val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val b = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
            if (strongBox && Build.VERSION.SDK_INT >= 28) b.setIsStrongBoxBacked(true)
            g.init(b.build())
            return g.generateKey()
        }
        // no StrongBox (most phones, StrongBoxUnavailableException): the key is made in the processor's secure area
        return try { make(strongBox = true) } catch (e: Exception) { make(strongBox = false) }
    }

    private val cachedKey: SecretKey? by lazy { try { key() } catch (e: Exception) { null } }

    /* The data itself is encrypted with a key of its own in the app's memory (AES-256-GCM in software), and only that
       key is sealed by the chip's key, once, in a small file. Before, every write and read went through the chip: the
       whole saved content after every change, every picture, and the session cookie on every request. The chip is
       slow (StrongBox most of all) and does one thing at a time, so pictures came after a minute or two and posting
       waited. The chip's key still guards everything: without it the data key cannot be opened. */
    private val MARK2 = byteArrayOf('K'.code.toByte(), 'V'.code.toByte(), '2'.code.toByte())
    private val dataKey: SecretKey? by lazy {
        val k = cachedKey ?: return@lazy null
        try {
            val f = File(KohaiApp.ctx.noBackupFilesDir, "vault.key")
            val raw = if (f.exists()) try { open(f.readBytes(), k) } catch (e: Exception) { null } else null
            val key = raw?.takeIf { it.size == 32 } ?: ByteArray(32).also { n -> java.security.SecureRandom().nextBytes(n)
                val sealed = seal(n, k); if (!open(sealed, k).contentEquals(n)) error("keystore"); f.parentFile?.mkdirs(); f.writeBytes(sealed) }
            javax.crypto.spec.SecretKeySpec(key, "AES")
        } catch (e: Exception) { null }
    }
    private fun seal2(plain: ByteArray, k: SecretKey): ByteArray {
        val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, iv))
        return MARK2 + iv + c.doFinal(plain)
    }
    private fun open2(data: ByteArray, k: SecretKey): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, data.copyOfRange(MARK2.size, MARK2.size + 12)))
        return c.doFinal(data, MARK2.size + 12, data.size - MARK2.size - 12)
    }
    private fun marked2(d: ByteArray) = d.size > MARK2.size + 12 && d.copyOfRange(0, MARK2.size).contentEquals(MARK2)

    private fun seal(plain: ByteArray, k: SecretKey): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k)
        return MARK + c.iv + c.doFinal(plain)
    }

    private fun open(data: ByteArray, k: SecretKey): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, data.copyOfRange(MARK.size, MARK.size + 12)))
        return c.doFinal(data, MARK.size + 12, data.size - MARK.size - 12)
    }

    /** Bytes for storage, or null when this phone keeps nothing on storage. */
    fun encrypt(plain: ByteArray): ByteArray? = dataKey?.let { k -> try { seal2(plain, k) } catch (e: Exception) { null } }

    /** The plain bytes of stored data. null: unreadable. */
    fun decrypt(data: ByteArray): ByteArray? =
        if (marked2(data)) dataKey?.let { k -> try { open2(data, k) } catch (e: Exception) { null } } else null

    fun write(f: File, plain: ByteArray) {
        val sealed = encrypt(plain)
        if (sealed != null) { f.parentFile?.mkdirs(); f.writeBytes(sealed); mem.remove(f.path) }
        else { mem[f.path] = plain; f.delete() }
    }

    fun read(f: File): ByteArray? {
        mem[f.path]?.let { return it }
        if (!f.exists()) return null
        val raw = try { f.readBytes() } catch (e: Exception) { return null }
        val plain = decrypt(raw)
        if (plain == null) { f.delete(); return null }  // a key that is gone (the phone was reset): the copy is useless
        return plain
    }

    fun writeText(f: File, s: String) = write(f, s.toByteArray(Charsets.UTF_8))
    fun readText(f: File): String? = read(f)?.toString(Charsets.UTF_8)
    fun exists(f: File): Boolean = mem.containsKey(f.path) || f.exists()
    fun delete(f: File) { mem.remove(f.path); f.delete() }
    fun deleteUnder(dir: File) { val p = dir.path + File.separator; mem.keys.removeIf { it.startsWith(p) }; dir.deleteRecursively() }

    /** The session cookie, for SharedPreferences: "v1:" + base64 of the encrypted value. */
    private var memCookie = ""
    fun sealString(s: String): String? = if (s.isEmpty()) "" else encrypt(s.toByteArray())?.let { "v1:" + android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP) }
    // the cookie is read for every request: opened once per stored value, not each time
    @Volatile private var lastStored = ""; @Volatile private var lastPlain = ""
    fun openString(stored: String): String { if (stored.isNotEmpty() && stored == lastStored) return lastPlain
        val v = openString0(stored); lastStored = stored; lastPlain = v; return v }
    /** The same, without taking the place of the session kept open above. */
    fun openOther(stored: String): String = openString0(stored)
    private fun openString0(stored: String): String = when {
        stored.isEmpty() -> ""
        stored.startsWith("v1:") -> try { decrypt(android.util.Base64.decode(stored.substring(3), android.util.Base64.NO_WRAP))?.toString(Charsets.UTF_8) ?: "" } catch (e: Exception) { "" }
        else -> ""
    }
    fun keepCookie(v: String): String? { memCookie = v; return sealString(v) }
    fun cookieInMemory() = memCookie
}
