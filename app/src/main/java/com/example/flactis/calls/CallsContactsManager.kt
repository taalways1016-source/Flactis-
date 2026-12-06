package com.example.flactis.calls

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class FlactisContact(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class RecentCallEntry(
    val number: String,
    val cachedName: String?,
    val typeLabel: String,
    val timestamp: Long,
    val durationSec: Long
)

class CallsContactsManager(context: Context) {
    private val appContext = context.applicationContext

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasWriteContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasCallLogPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    fun loadContacts(query: String = ""): List<FlactisContact> {
        if (!hasContactsPermission()) return emptyList()
        val contacts = mutableListOf<FlactisContact>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = if (query.isNotBlank()) {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        } else null
        val selectionArgs = if (query.isNotBlank()) arrayOf("%$query%", "%$query%") else null

        runCatching {
            appContext.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = HashSet<String>()
                while (cursor.moveToNext() && contacts.size < 250) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    val num = cursor.getString(numIdx).orEmpty().trim()
                    val key = "$name|$num"
                    if (num.isNotEmpty() && seen.add(key)) {
                        contacts += FlactisContact(
                            id = cursor.getString(idIdx).orEmpty(),
                            name = name.ifBlank { num },
                            phoneNumber = num
                        )
                    }
                }
            }
        }
        return contacts
    }

    fun findContactByName(spokenName: String): FlactisContact? {
        if (!hasContactsPermission()) return null
        val q = spokenName.trim().lowercase()
        if (q.isEmpty()) return null
        val all = loadContacts(q)
        return all.firstOrNull { it.name.lowercase() == q }
            ?: all.firstOrNull { it.name.lowercase().startsWith(q) }
            ?: all.firstOrNull()
    }

    fun openContactDetails(spokenName: String): Pair<Boolean, String> {
        if (!hasContactsPermission()) {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                appContext.startActivity(intent)
                true to "Opened Contacts app (grant Contacts permission to jump directly to \"$spokenName\")."
            }.getOrElse { false to "Contacts app unavailable." }
        }
        val match = findContactByName(spokenName)
            ?: return false to "No contact named \"$spokenName\" found."
        val contactUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, match.id)
        val intent = Intent(Intent.ACTION_VIEW, contactUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened contact card for ${match.name}."
        }.getOrElse {
            false to "Could not open contact details for ${match.name}."
        }
    }

    fun openAddOrEditContact(name: String = "", phone: String = ""): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
            type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
            if (name.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, name.trim())
            if (phone.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, phone.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to if (name.isBlank()) "Opened Contacts editor." else "Opened Contacts editor for \"$name\"."
        }.getOrElse {
            false to "No Contacts editor available."
        }
    }

    fun loadRecentCalls(limit: Int = 30): List<RecentCallEntry> {
        if (!hasCallLogPermission()) return emptyList()
        val items = mutableListOf<RecentCallEntry>()
        val projection = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )
        runCatching {
            appContext.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                while (cursor.moveToNext() && items.size < limit) {
                    val type = when (cursor.getInt(typeIdx)) {
                        CallLog.Calls.INCOMING_TYPE -> "Incoming"
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                        CallLog.Calls.MISSED_TYPE -> "Missed"
                        CallLog.Calls.REJECTED_TYPE -> "Rejected"
                        else -> "Call"
                    }
                    items += RecentCallEntry(
                        number = cursor.getString(numIdx).orEmpty(),
                        cachedName = cursor.getString(nameIdx),
                        typeLabel = type,
                        timestamp = cursor.getLong(dateIdx),
                        durationSec = cursor.getLong(durIdx)
                    )
                }
            }
        }
        return items
    }

    fun placeCall(number: String, displayName: String? = null, useDirectCallIfPermitted: Boolean = true): Pair<Boolean, String> {
        val clean = number.trim()
        if (clean.isEmpty()) return false to "No phone number provided."
        val useDirect = useDirectCallIfPermitted && hasCallPhonePermission()
        val action = if (useDirect) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(clean)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            val label = displayName ?: clean
            if (useDirect) true to "Calling $label." else true to "Opened system dialer for $label."
        }.getOrElse {
            false to "Unable to open phone dialer."
        }
    }

    fun redialLastNumber(): Pair<Boolean, String> {
        val recent = loadRecentCalls(limit = 5).firstOrNull { it.number.isNotBlank() }
        return if (recent != null) {
            placeCall(recent.number, recent.cachedName)
        } else {
            val intent = Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching {
                appContext.startActivity(intent)
                true to "Call log permission unavailable; opened system dialer."
            }.getOrElse {
                false to "Unable to open dialer."
            }
        }
    }
}
