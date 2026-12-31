package labs.vestacore.kohai

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer

/**
 * "Motion: reduced" in the accessibility settings (a_rm, the same choice as on the site). Every animation of the screens
 * asks this for its length: at 0 it is at its end at once. Without the choice, the phone's own setting decides, as before.
 */
object Motion : MotionDurationScale {
    @Volatile var reduced = false
    @Volatile private var phone = 1f
    override val scaleFactor: Float get() = if (reduced) 0f else phone

    fun read(a: ComponentActivity) { phone = try { Settings.Global.getFloat(a.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) } catch (e: Exception) { 1f } }

    /** The screens of this activity run by this scale. Called before setContent. */
    @OptIn(ExperimentalComposeUiApi::class)
    fun attach(a: ComponentActivity) {
        reduced = Prefs(KohaiApp.ctx).still; read(a)
        a.window.decorView.let { v -> v.compositionContext = v.createLifecycleAwareWindowRecomposer(this, a.lifecycle) }
    }
}
