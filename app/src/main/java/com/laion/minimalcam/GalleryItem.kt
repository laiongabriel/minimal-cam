package com.laion.minimalcam

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore

data class GalleryItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val dateAdded: Long,
    val durationMs: Long = 0L,
)

val GalleryItem.key: String
    get() = if (isVideo) "v$id" else "i$id"

fun loadGalleryItems(contentResolver: ContentResolver): List<GalleryItem> {
    val photos = queryMedia(
        contentResolver = contentResolver,
        collection = MediaStore.Images.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY,
        ),
        relativePath = "${Environment.DIRECTORY_PICTURES}/MinimalCam/",
        isVideo = false,
    )
    val videos = queryMedia(
        contentResolver = contentResolver,
        collection = MediaStore.Video.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY,
        ),
        relativePath = "${Environment.DIRECTORY_MOVIES}/MinimalCam/",
        isVideo = true,
    )
    return (photos + videos).sortedWith(
        compareByDescending<GalleryItem> { it.dateAdded }.thenByDescending { it.id },
    )
}

@Suppress("DEPRECATION")
private fun queryMedia(
    contentResolver: ContentResolver,
    collection: Uri,
    relativePath: String,
    isVideo: Boolean,
): List<GalleryItem> {
    val projection = if (isVideo) {
        arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.Video.Media.DURATION,
        )
    } else {
        arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_ADDED,
        )
    }
    val selection = "(${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
        "${MediaStore.MediaColumns.RELATIVE_PATH} = ?) AND " +
        "${MediaStore.MediaColumns.IS_PENDING} = 0"
    val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC, " +
        "${MediaStore.MediaColumns._ID} DESC"
    val items = mutableListOf<GalleryItem>()

    contentResolver.query(
        collection,
        projection,
        selection,
        arrayOf(relativePath, relativePath.removeSuffix("/")),
        sortOrder,
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
        val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
        val durationColumn = if (isVideo) {
            cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        } else {
            -1
        }
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            items += GalleryItem(
                id = id,
                uri = ContentUris.withAppendedId(collection, id),
                isVideo = isVideo,
                dateAdded = cursor.getLong(dateColumn),
                durationMs = if (durationColumn >= 0) {
                    cursor.getLong(durationColumn)
                } else {
                    0L
                },
            )
        }
    }

    return items
}
