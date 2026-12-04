package io.github.tomio2480.voicememo

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import java.io.IOException

/**
 * 録音 1 件分．
 *
 * @property durationMillis 端末がまだ長さを読み取れていない場合は null．
 */
data class Memo(val uri: Uri, val name: String, val durationMillis: Long?)

/** 録音ファイルを端末の「Recordings/VoiceMemo」フォルダに保存・一覧・削除する． */
class MemoStore(private val resolver: ContentResolver) {

    /** 書き込み中で他のアプリからは見えない状態のファイルを作る． */
    fun createPending(fileName: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        return resolver.insert(collection, values)
            ?: throw IOException("保存先のファイルを作成できませんでした: $fileName")
    }

    fun openForWrite(uri: Uri): ParcelFileDescriptor = resolver.openFileDescriptor(uri, "w")
        ?: throw IOException("保存先のファイルを開けませんでした: $uri")

    /** 書き込み済みのファイルを一覧や他のアプリから見える状態にする． */
    fun publish(uri: Uri) {
        val values = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
        val updatedRows = resolver.update(uri, values, null, null)
        if (updatedRows == 0) {
            throw IOException("録音ファイルを確定できませんでした: $uri")
        }
    }

    /**
     * ファイル名を変える．同じ名前が既にある場合，Android が「名前 (1).m4a」のように番号を付ける．
     */
    fun rename(uri: Uri, fileName: String) {
        val values = ContentValues().apply { put(MediaStore.Audio.Media.DISPLAY_NAME, fileName) }
        val updatedRows = resolver.update(uri, values, null, null)
        if (updatedRows == 0) {
            throw IOException("対象の録音が見つかりませんでした: $uri")
        }
    }

    /** @return 削除できた場合は true． */
    fun delete(uri: Uri): Boolean = resolver.delete(uri, null, null) > 0

    /** このアプリで保存した録音を新しい順に返す． */
    fun list(): List<Memo> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION
        )
        val cursor = resolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.RELATIVE_PATH} = ?",
            arrayOf(RELATIVE_PATH),
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        ) ?: throw IOException("MediaStore への問い合わせに失敗しました")

        return cursor.use { c ->
            val idColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val durationColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            buildList {
                while (c.moveToNext()) {
                    val duration = if (c.isNull(durationColumn)) null else c.getLong(durationColumn)
                    add(
                        Memo(
                            uri = ContentUris.withAppendedId(collection, c.getLong(idColumn)),
                            name = c.getString(nameColumn),
                            durationMillis = duration
                        )
                    )
                }
            }
        }
    }

    companion object {
        /** 端末内の保存先．PC に USB 接続したときもこのフォルダに見える． */
        val RELATIVE_PATH = "${Environment.DIRECTORY_RECORDINGS}/VoiceMemo/"

        private val collection: Uri =
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }
}
