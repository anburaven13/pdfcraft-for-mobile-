package com.storytold.pdfcraft.core

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Data class representing a document outline bookmark item.
 */
data class BookmarkItem(
    val title: String,
    val page: Int?,
    val depth: Int
)

/**
 * Data class representing comprehensive document metadata.
 */
data class DocumentMetadata(
    val title: String?,
    val author: String?,
    val subject: String?,
    val keywords: String?,
    val creator: String?,
    val producer: String?,
    val pdfVersion: String,
    val pageCount: Int,
    val fileSize: Long,
    val encrypted: Boolean,
    val tagged: Boolean,
    val hasJavascript: Boolean,
    val isPortfolio: Boolean = false,
    val openPage: Int,
    val attachments: List<String>,
    val customProperties: List<Pair<String, String>> = emptyList()
)

/**
 * High-level Kotlin wrapper managing the native PDF document handle and memory lifecycle.
 */
class PdfDocument private constructor(
    private var handle: Long,
    val name: String,
    val initialBytes: ByteArray
) : AutoCloseable {

    val pageCount: Int
        get() {
            checkNotClosed()
            return PdfCraftBridge.nativeGetPageCount(handle)
        }

    fun getPageDimensions(pageIndex: Int): Pair<Float, Float> {
        checkNotClosed()
        val dims = PdfCraftBridge.nativeGetPageDimensions(handle, pageIndex)
            ?: floatArrayOf(612f, 792f)
        return Pair(dims[0], dims[1])
    }

    suspend fun renderPage(pageIndex: Int, scale: Float = 1.5f, nightMode: Boolean = false): Bitmap? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.renderPageToBitmap(handle, pageIndex, scale, nightMode)
        }

    suspend fun renderThumbnail(pageIndex: Int, maxDimension: Int = 320): Bitmap? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.renderThumbnailToBitmap(handle, pageIndex, maxDimension)
        }

    suspend fun rotatePages(pageIndices: IntArray, degrees: Int): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeRotatePages(handle, pageIndices, degrees)
        }

    suspend fun deletePages(pageIndices: IntArray): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeDeletePages(handle, pageIndices)
        }

    suspend fun movePage(fromIndex: Int, toIndex: Int): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeMovePage(handle, fromIndex, toIndex)
        }

    suspend fun extractPages(pageIndices: IntArray): ByteArray? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeExtractPages(handle, pageIndices)
        }

    suspend fun save(): ByteArray? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeSaveDocument(handle)
        }

    suspend fun encrypt(userPassword: String, ownerPassword: String = userPassword): ByteArray? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeEncryptDocument(handle, userPassword, ownerPassword)
        }

    suspend fun getPageText(pageIndex: Int): String =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeGetPageText(handle, pageIndex) ?: ""
        }

    suspend fun getMetadata(): DocumentMetadata? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            val jsonStr = PdfCraftBridge.nativeGetDocumentMetadata(handle) ?: return@withContext null
            try {
                val obj = org.json.JSONObject(jsonStr)
                val attsArray = obj.optJSONArray("attachments")
                val attsList = mutableListOf<String>()
                if (attsArray != null) {
                    for (i in 0 until attsArray.length()) {
                        attsList.add(attsArray.getString(i))
                    }
                }
                val customArray = obj.optJSONArray("custom_properties")
                val customList = mutableListOf<Pair<String, String>>()
                if (customArray != null) {
                    for (i in 0 until customArray.length()) {
                        val entry = customArray.optJSONObject(i) ?: continue
                        val k = entry.optString("key", "")
                        val v = entry.optString("value", "")
                        if (k.isNotEmpty()) {
                            customList.add(Pair(k, v))
                        }
                    }
                }
                DocumentMetadata(
                    title = if (obj.has("title") && !obj.isNull("title")) obj.getString("title") else null,
                    author = if (obj.has("author") && !obj.isNull("author")) obj.getString("author") else null,
                    subject = if (obj.has("subject") && !obj.isNull("subject")) obj.getString("subject") else null,
                    keywords = if (obj.has("keywords") && !obj.isNull("keywords")) obj.getString("keywords") else null,
                    creator = if (obj.has("creator") && !obj.isNull("creator")) obj.getString("creator") else null,
                    producer = if (obj.has("producer") && !obj.isNull("producer")) obj.getString("producer") else null,
                    pdfVersion = obj.optString("pdf_version", "1.7"),
                    pageCount = obj.optInt("page_count", 0),
                    fileSize = obj.optLong("file_size", 0L),
                    encrypted = obj.optBoolean("encrypted", false),
                    tagged = obj.optBoolean("tagged", false),
                    hasJavascript = obj.optBoolean("has_javascript", false),
                    isPortfolio = obj.optBoolean("is_portfolio", false),
                    openPage = obj.optInt("open_page", -1),
                    attachments = attsList,
                    customProperties = customList
                )
            } catch (e: Exception) {
                null
            }
        }

    suspend fun getOpenActionPage(): Int =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeGetOpenActionPage(handle)
        }

    suspend fun getAttachments(): List<String> =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeGetAttachments(handle)?.toList() ?: emptyList()
        }

    suspend fun addAttachment(name: String, data: ByteArray): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeAddAttachment(handle, name, data)
        }

    suspend fun deleteAttachment(key: String): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeDeleteAttachment(handle, key)
        }

    suspend fun getAttachmentData(key: String): ByteArray? =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeGetAttachmentData(handle, key)
        }

    suspend fun reversePages(pageIndices: IntArray): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeReversePages(handle, pageIndices)
        }

    suspend fun duplicatePages(pageIndices: IntArray, insertAt: Int = -1): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeDuplicatePages(handle, pageIndices, insertAt)
        }

    suspend fun insertBlankPage(insertAt: Int, width: Float = 612f, height: Float = 792f): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeInsertBlankPage(handle, insertAt, width, height)
        }

    suspend fun setInfo(key: String, value: String): Boolean =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            PdfCraftBridge.nativeSetDocumentInfo(handle, key, value)
        }

    suspend fun getBookmarks(): List<BookmarkItem> =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            val jsonStr = PdfCraftBridge.nativeGetBookmarks(handle) ?: return@withContext emptyList()
            try {
                val arr = org.json.JSONArray(jsonStr)
                val out = mutableListOf<BookmarkItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val page = if (obj.has("page") && !obj.isNull("page")) obj.optInt("page") else null
                    out.add(
                        BookmarkItem(
                            title = obj.optString("title", ""),
                            page = page,
                            depth = obj.optInt("depth", 0)
                        )
                    )
                }
                out
            } catch (e: Exception) {
                emptyList()
            }
        }

    suspend fun splitDocument(pagesPerChunk: Int): List<ByteArray> =
        withContext(Dispatchers.Default) {
            checkNotClosed()
            val safeChunk = pagesPerChunk.coerceAtLeast(1)
            PdfCraftBridge.nativeSplitDocument(handle, safeChunk)?.toList() ?: emptyList()
        }

    override fun close() {
        if (handle != 0L) {
            PdfCraftBridge.nativeCloseDocument(handle)
            handle = 0L
        }
    }

    private fun checkNotClosed() {
        if (handle == 0L) {
            throw IllegalStateException("PdfDocument has already been closed")
        }
    }

    companion object {
        suspend fun open(bytes: ByteArray, name: String = "document.pdf", password: String? = null): PdfDocument? =
            withContext(Dispatchers.Default) {
                val h = PdfCraftBridge.nativeOpenDocument(bytes, password)
                if (h != 0L) {
                    PdfDocument(h, name, bytes)
                } else {
                    null
                }
            }

        suspend fun merge(documents: List<ByteArray>): ByteArray? =
            withContext(Dispatchers.Default) {
                PdfCraftBridge.nativeMergeDocuments(documents.toTypedArray())
            }
    }
}
