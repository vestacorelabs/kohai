package labs.vestacore.kohai

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Notifications from the organization's own server: GET /api/notes?after=<n>. No Google push service:
 * every organization runs its own server, and a push service would need an account per organization.
 * While the app is open: every 15 seconds. In the background: WorkManager, at most every 15 minutes
 * (and Android may wait longer to save the battery).
 */
object Notes {
    const val CH_POSTS = "posts"
    const val CH_ONB = "onboarding"
    private val ONB = setOf("taskWait", "taskOk", "taskBack")

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_POSTS, T["ch.posts"], NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_ONB, T["ch.onb"], NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<Worker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("notes", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun allowed(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun list(): List<JSONObject> {
        val r = Net.get("/api/notes?after=0")
        val a = r.json?.optJSONArray("items") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    /** What is new since last time. Shows it on the phone when [showNew]. Returns the number of unread. */
    fun poll(showNew: Boolean = true): Int {
        val prefs = Prefs(KohaiApp.ctx)
        val from = Net.base
        val r = Net.get("/api/notes?after=${prefs.lastNote}")
        if (Net.base != from) return 0  // the person moved to their other account meanwhile
        if (!r.ok) return 0
        val j = r.json ?: return 0
        val items = j.optJSONArray("items")
        if (showNew && items != null) for (i in 0 until items.length()) {
            val n = items.getJSONObject(i)
            if (!n.optBoolean("read")) show(KohaiApp.ctx, n)
        }
        if (j.has("last")) prefs.lastNote = maxOf(prefs.lastNote, j.optInt("last"))
        return j.optInt("unread")
    }

    private fun show(ctx: Context, n: JSONObject) {
        if (!allowed(ctx)) return
        val host = Uri.parse(Net.base).let { it.host + (if (it.port > 0) ":${it.port}" else "") }
        val link = n.optString("link").trimStart('/')
        val open = Intent(Intent.ACTION_VIEW, Uri.parse("kohai://$host/$link"), ctx, MainActivity::class.java)
            .putExtra("note", n.optString("id")).putExtra("noteJson", n.toString())
        val pi = PendingIntent.getActivity(ctx, n.optInt("n"), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val nb = NotificationCompat.Builder(ctx, if (n.optString("k") in ONB) CH_ONB else CH_POSTS)
            .setSmallIcon(R.drawable.ic_note).setContentTitle("Kohai").setContentText(n.optString("text"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.optString("text")))
            .setContentIntent(pi).setAutoCancel(true).setNumber(1)
        try { NotificationManagerCompat.from(ctx).notify(n.optInt("n"), nb.build()) } catch (_: SecurityException) {}
    }

    class Worker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
        override suspend fun doWork(): Result {
            if (Net.base.isEmpty() || !Repo.signedIn) return Result.success()
            return try {
                poll(showNew = true)
                Repo.flush()  // posts written without signal go out with the next connection
                Result.success()
            } catch (e: Exception) { Result.retry() }
        }
    }
}
