package com.laion.minimalcam

import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun shareItems(context: Context, items: List<GalleryItem>): Boolean {
    if (items.isEmpty()) return false
    val uris = items.map { it.uri }
    val multi = uris.size > 1
    val type = when {
        items.all { !it.isVideo } -> "image/*"
        items.all { it.isVideo } -> "video/*"
        else -> "*/*"
    }
    val intent = Intent(
        if (multi) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND,
    ).apply {
        this.type = type
        if (multi) {
            @Suppress("DEPRECATION")
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        } else {
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
    }
    return runCatching {
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.gallery_share))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }.isSuccess
}

sealed interface DeleteOutcome {
    data class Done(val deleted: Int) : DeleteOutcome

    data class NeedsPermission(
        val deleted: Int,
        val remaining: List<GalleryItem>,
        val sender: IntentSender,
    ) : DeleteOutcome

    data class Failed(
        val deleted: Int,
        val remaining: List<GalleryItem>,
    ) : DeleteOutcome
}

suspend fun deleteItems(
    resolver: ContentResolver,
    items: List<GalleryItem>,
): DeleteOutcome = withContext(Dispatchers.IO) {
    val remaining = mutableListOf<GalleryItem>()
    var deleted = 0
    var recovery: RecoverableSecurityException? = null

    for (item in items) {
        try {
            if (resolver.delete(item.uri, null, null) > 0) {
                deleted++
            } else {
                remaining += item
            }
        } catch (exception: RecoverableSecurityException) {
            remaining += item
            if (recovery == null) recovery = exception
        } catch (_: SecurityException) {
            remaining += item
        }
    }

    when {
        remaining.isEmpty() -> DeleteOutcome.Done(deleted)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(
                    resolver,
                    remaining.map { it.uri },
                )
                DeleteOutcome.NeedsPermission(
                    deleted = deleted,
                    remaining = remaining,
                    sender = pendingIntent.intentSender,
                )
            }.getOrElse {
                DeleteOutcome.Failed(deleted, remaining)
            }
        }

        recovery != null -> DeleteOutcome.NeedsPermission(
            deleted = deleted,
            remaining = remaining,
            sender = recovery.userAction.actionIntent.intentSender,
        )

        else -> DeleteOutcome.Failed(deleted, remaining)
    }
}
