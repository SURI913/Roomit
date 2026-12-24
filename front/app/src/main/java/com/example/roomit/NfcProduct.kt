package com.example.roomit

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter

@Suppress("DEPRECATION")
internal fun Intent.nfcProductId(): Long? {
    dataString?.let(::productIdFromTagUri)?.let { return it }
    val messages = getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        ?.filterIsInstance<NdefMessage>().orEmpty()
    return messages.firstNotNullOfOrNull { message ->
        message.records.firstNotNullOfOrNull(::textProductId)
    }
}

private fun textProductId(record: NdefRecord): Long? {
    return when (record.tnf) {
        NdefRecord.TNF_WELL_KNOWN ->
            if (record.type.contentEquals(NdefRecord.RTD_TEXT)) parseTagId(record.payload) else null
        NdefRecord.TNF_MIME_MEDIA ->
            if (record.toMimeType() == "text/plain") parseTagId(record.payload, plain = true) else null
        else -> null
    }
}

private val productUri = Regex("roomit://product/([0-9]+)")

internal fun productIdFromTagUri(uri: String): Long? =
    productUri.matchEntire(uri)?.groupValues?.get(1)?.toLongOrNull()?.takeIf { it > 0 }

internal fun parseTagId(payload: ByteArray, plain: Boolean = false): Long? {
    if (payload.isEmpty()) return null
    // NDEF Text status encodes the character set and language code length.
    val status = payload[0].toInt()
    val start = if (plain) 0 else 1 + (status and 0x3f)
    if (start >= payload.size) return null
    val charset = if (!plain && status and 0x80 != 0) Charsets.UTF_16 else Charsets.UTF_8
    val digits = String(payload, start, payload.size - start, charset).trim()
    if (digits.any { it !in '0'..'9' }) return null
    return digits.toLongOrNull()?.takeIf { it > 0 }
}
