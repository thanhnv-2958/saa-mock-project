package com.thanhdnv.saa.auth

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import java.io.IOException

/**
 * Keeps the encrypted session in the app-private prefs file `saa_secure_session` (backup is disabled app-wide).
 * Writes use commit(): a sign-in only counts once the session is on disk.
 */
// ApplySharedPref: synchronous on purpose, callers are already on Dispatchers.IO.
// UseKtx: the KTX edit {} discards commit()'s result, which is checked here.
@SuppressLint("ApplySharedPref", "UseKtx")
class SharedPreferencesSessionBlobStore(context: Context) : SessionBlobStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_SESSION, null)

    override fun write(blob: String) {
        if (!prefs.edit().putString(KEY_SESSION, blob).commit()) throw IOException("Could not persist the session")
    }

    override fun remove() {
        // A leftover blob after a failed removal is re-checked by the server on the next launch.
        if (!prefs.edit().remove(KEY_SESSION).commit()) Log.w(TAG, "Could not remove the stored session")
    }

    companion object {
        const val FILE_NAME = "saa_secure_session"
        private const val KEY_SESSION = "session"
        private const val TAG = "SessionBlobStore"
    }
}
