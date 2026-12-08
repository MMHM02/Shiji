package com.shiji.app.ui.export

import android.content.Context

internal object EditionBackupBridge {
    val supportsHealthJournalBackup: Boolean = false

    fun hasHealthJournalData(context: Context): Boolean = false

    fun exportPlainHealthJournalJson(context: Context): String? = null

    fun exportEncryptedHealthJournal(context: Context, password: CharArray): String? = null

    fun restorePlainHealthJournalJson(context: Context, jsonText: String): Boolean = false

    fun restoreEncryptedHealthJournal(context: Context, payloadBase64: String, password: CharArray): Boolean = false

    fun isStandaloneHealthBackup(bytes: ByteArray): Boolean = false

    fun restoreStandaloneHealthBackup(context: Context, bytes: ByteArray, password: CharArray): Boolean = false
}
