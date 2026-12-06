package com.example.flactis.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

enum class FileCategory(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    DOCUMENTS("Documents"),
    DOWNLOADS("Downloads")
}

data class ManagedFileItem(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val category: FileCategory
)

class FilesGalleryManager(context: Context) {
    private val appContext = context.applicationContext

    fun listFilesInTree(treeUri: Uri, category: FileCategory = FileCategory.ALL): List<ManagedFileItem> {
        val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return emptyList()
        return root.listFiles().mapNotNull { doc ->
            val name = doc.name ?: return@mapNotNull null
            val mime = doc.type.orEmpty()
            val inferred = inferCategory(name, mime)
            if (category != FileCategory.ALL && category != FileCategory.DOWNLOADS && !doc.isDirectory && inferred != category) {
                return@mapNotNull null
            }
            ManagedFileItem(
                uri = doc.uri,
                name = name,
                mimeType = mime,
                isDirectory = doc.isDirectory,
                sizeBytes = doc.length(),
                lastModified = doc.lastModified(),
                category = inferred
            )
        }.sortedWith(compareByDescending<ManagedFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    private fun inferCategory(name: String, mime: String): FileCategory {
        return when {
            mime.startsWith("image/") || name.endsWith(".jpg", true) || name.endsWith(".png", true) || name.endsWith(".webp", true) -> FileCategory.IMAGES
            mime.startsWith("video/") || name.endsWith(".mp4", true) || name.endsWith(".mkv", true) -> FileCategory.VIDEOS
            else -> FileCategory.DOCUMENTS
        }
    }

    fun createFolder(parentTreeUri: Uri, folderName: String): Pair<Boolean, String> {
        val root = DocumentFile.fromTreeUri(appContext, parentTreeUri)
            ?: return false to "Select a workspace folder first."
        val clean = folderName.trim()
        if (clean.isEmpty()) return false to "Folder name cannot be empty."
        val created = root.createDirectory(clean)
        return if (created != null) {
            true to "Created folder \"$clean\"."
        } else {
            false to "Could not create folder \"$clean\"."
        }
    }

    fun renameItem(itemUri: Uri, newName: String): Pair<Boolean, String> {
        val doc = DocumentFile.fromSingleUri(appContext, itemUri)
            ?: return false to "File reference invalid."
        val ok = runCatching { doc.renameTo(newName.trim()) }.getOrDefault(false)
        return if (ok) true to "Renamed to \"$newName\"." else false to "Rename not supported by this document provider."
    }

    fun copyOrMoveItem(
        sourceUri: Uri,
        targetFolderTreeUri: Uri,
        deleteSourceAfterCopy: Boolean
    ): Pair<Boolean, String> {
        val src = DocumentFile.fromSingleUri(appContext, sourceUri) ?: return false to "Source file unavailable."
        val destDir = DocumentFile.fromTreeUri(appContext, targetFolderTreeUri) ?: return false to "Destination folder invalid."
        val fileName = src.name ?: "copied_file"
        val mime = src.type ?: "application/octet-stream"
        val target = destDir.createFile(mime, fileName) ?: return false to "Could not create target file."
        return runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                appContext.contentResolver.openOutputStream(target.uri)?.use { output ->
                    input.copyTo(output)
                }
            }
            if (deleteSourceAfterCopy) {
                src.delete()
                true to "Moved \"$fileName\"."
            } else {
                true to "Copied \"$fileName\"."
            }
        }.getOrElse {
            false to "File transfer failed: ${it.localizedMessage}"
        }
    }

    fun deleteItem(itemUri: Uri, name: String): Pair<Boolean, String> {
        val doc = DocumentFile.fromSingleUri(appContext, itemUri) ?: return false to "File unavailable."
        val ok = runCatching { doc.delete() }.getOrDefault(false)
        return if (ok) true to "Deleted \"$name\"." else false to "Could not delete \"$name\"."
    }

    fun openFile(itemUri: Uri, mimeType: String): Pair<Boolean, String> {
        val effectiveMime = mimeType.ifBlank { appContext.contentResolver.getType(itemUri) ?: "*/*" }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(itemUri, effectiveMime)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened file."
        }.getOrElse {
            false to "No installed app can open this file type ($effectiveMime)."
        }
    }

    fun openSystemDownloads(): Pair<Boolean, String> {
        val intent = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Android Downloads."
        }.getOrElse {
            false to "Could not open Downloads app."
        }
    }

    fun openSystemDocuments(): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Documents picker."
        }.getOrElse {
            false to "Could not open Documents."
        }
    }

    fun persistTreePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(uri, flags)
        }
    }

    fun getDocumentId(uri: Uri): String? = runCatching {
        DocumentsContract.getDocumentId(uri)
    }.getOrNull()
}
