package org.vestacorelabs.kohai

import android.content.Context
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential

/*
 * Saved passwords, like other apps (on the sign-in screen the phone offers a saved user name and
 * password (Google Password Manager, or whichever password manager the phone uses), and after signing in with a typed
 * password it offers to save it. Nothing is kept by Kohai itself. Every failure (nothing saved, the person closed the
 * sheet, no provider on the phone) ends quietly: signing in by hand always works.
 */
object Creds {
    /** A saved user name and password, chosen by the person; null when there is none or they closed the sheet. */
    suspend fun pick(activity: Context): Pair<String, String>? = try {
        val r = CredentialManager.create(activity).getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(GetPasswordOption()).build())
        (r.credential as? PasswordCredential)?.let { it.id to it.password }
    } catch (e: Exception) { null }

    /** Offers to save the user name and password the person typed; the phone asks before it keeps anything. */
    /** True when the phone's sheet was shown (saved or closed by the person); false when it could not be shown, so the
     *  caller lets the autofill service offer it instead. */
    suspend fun save(context: Context, user: String, password: String): Boolean {
        // the sheet needs the activity itself, not a themed wrapper around it
        var c: Context? = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val activity = (c as? android.app.Activity) ?: return false
        return try {
            CredentialManager.create(activity).createCredential(activity, CreatePasswordRequest(id = user, password = password)); true
        } catch (e: androidx.credentials.exceptions.CreateCredentialCancellationException) { true }
        catch (e: Exception) { android.util.Log.w("Kohai", "password save: ${e.javaClass.simpleName} ${e.message}"); false }
    }
}
