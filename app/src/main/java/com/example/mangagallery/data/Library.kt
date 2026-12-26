package com.example.mangagallery.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

data class Entry(val name: String, val uri: Uri, val docId: String, val isDir: Boolean)

object Library {
    private val imageExt = setOf("jpg", "jpeg", "png", "webp")

    private fun isImage(name: String, mime: String?): Boolean =
        (mime?.startsWith("image/") == true && mime != "image/gif") ||
            name.substringAfterLast('.', "").lowercase() in imageExt

    /** The card shown on the main screen for an imported folder. */
    fun rootEntry(ctx: Context, tree: Uri): Entry {
        val id = DocumentsContract.getTreeDocumentId(tree)
        val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
        // Fails if the folder was moved or deleted; still show a card so it can be removed.
        val name = runCatching {
            ctx.contentResolver.query(uri, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: id.substringAfterLast(':').substringAfterLast('/').ifEmpty { "Folder" }
        return Entry(name, uri, id, true)
    }

    /** Lists subfolders (first) and images of one folder, naturally sorted. Uses fast raw SAF queries. */
    fun list(ctx: Context, tree: Uri, parentDocId: String): List<Entry> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentDocId)
        val out = ArrayList<Entry>()
        ctx.contentResolver.query(
            children,
            arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
            null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val mime = c.getString(2)
                if (name.startsWith(".")) continue
                val dir = mime == Document.MIME_TYPE_DIR
                if (dir || isImage(name, mime)) {
                    out += Entry(name, DocumentsContract.buildDocumentUriUsingTree(tree, id), id, dir)
                }
            }
        }
        return out.sortedWith(
            compareBy<Entry> { !it.isDir }.thenComparator { a, b -> naturalCompare(a.name, b.name) }
        )
    }

    /** First image found in this folder or (depth-limited) its subfolders, used as folder cover. */
    fun findCover(ctx: Context, tree: Uri, docId: String, hidden: Set<String>, depth: Int = 4): Uri? {
        val items = list(ctx, tree, docId).filterNot { it.isDir && it.uri.toString() in hidden }
        items.firstOrNull { !it.isDir }?.let { return it.uri }
        if (depth <= 0) return null
        for (d in items.filter { it.isDir }) {
            findCover(ctx, tree, d.docId, hidden, depth - 1)?.let { return it }
        }
        return null
    }

    private val chunk = Regex("(\\d+|\\D+)")

    fun naturalCompare(a: String, b: String): Int {
        val x = chunk.findAll(a.lowercase()).map { it.value }.toList()
        val y = chunk.findAll(b.lowercase()).map { it.value }.toList()
        for (i in 0 until minOf(x.size, y.size)) {
            val p = x[i]; val q = y[i]
            val c = if (p[0].isDigit() && q[0].isDigit()) {
                val pp = p.trimStart('0'); val qq = q.trimStart('0')
                if (pp.length != qq.length) pp.length - qq.length else pp.compareTo(qq)
            } else p.compareTo(q)
            if (c != 0) return c
        }
        return x.size - y.size
    }
}
