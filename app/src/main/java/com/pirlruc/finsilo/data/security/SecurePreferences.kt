package com.pirlruc.finsilo.data.security

import android.content.Context
import android.content.SharedPreferences

internal object CredentialKeys {
    const val FILE = "finsilo_credentials"
}

/**
 * Keystore AES-256-GCM encrypted [SharedPreferences] for SQLCipher wraps, the app lock, and
 * widget NAV.
 *
 * Values are sealed with [AndroidPrefsKeystore.ALIAS]. Existing installs already use this
 * file, so there is no EncryptedSharedPreferences migration.
 */
internal object SecurePreferences {
    fun open(context: Context, fileName: String): SharedPreferences = open(context, fileName, AndroidKeystoreAesGcmAead())

    internal fun open(context: Context, fileName: String, aead: PrefsAead): SharedPreferences =
        KeystoreAesGcmPreferences(context.getSharedPreferences(fileName, Context.MODE_PRIVATE), aead)
}
