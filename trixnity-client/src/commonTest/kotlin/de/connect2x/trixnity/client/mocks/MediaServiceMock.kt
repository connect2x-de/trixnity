package de.connect2x.trixnity.client.mocks

import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.media.PlatformMedia
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.clientserverapi.model.media.ThumbnailResizingMethod
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.utils.ByteArrayFlow
import io.ktor.http.*
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class MediaServiceMock : MediaService {
    override suspend fun getMedia(
        uri: String,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        throw NotImplementedError()
    }

    var returnGetEncryptedMedia: Result<PlatformMedia>? = null

    override suspend fun getEncryptedMedia(
        encryptedFile: EncryptedFile,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        return checkNotNull(returnGetEncryptedMedia)
    }

    override suspend fun getThumbnail(
        uri: String,
        width: Long,
        height: Long,
        maxSize: Long?,
        expectedSize: Long?,
        method: ThumbnailResizingMethod,
        animated: Boolean,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        throw NotImplementedError()
    }

    var returnIsMediaCached: Boolean = false

    override suspend fun isMediaCached(uri: String): Boolean {
        return returnIsMediaCached
    }

    var returnIsThumbnailCached: Boolean = false

    override suspend fun isThumbnailCached(
        uri: String,
        width: Long,
        height: Long,
        method: ThumbnailResizingMethod,
    ): Boolean {
        return returnIsThumbnailCached
    }

    val returnPrepareUploadMedia: MutableList<String> = mutableListOf()

    override suspend fun prepareUploadMedia(content: ByteArrayFlow, contentType: ContentType?): String {
        return returnPrepareUploadMedia.removeFirst()
    }

    val returnPrepareUploadEncryptedMedia: MutableList<EncryptedFile> = mutableListOf()

    override suspend fun prepareUploadEncryptedMedia(content: ByteArrayFlow): EncryptedFile {
        return returnPrepareUploadEncryptedMedia.removeFirst()
    }

    override suspend fun removeCachedMedia(uri: String) {}

    var returnUploadMedia: Result<String> = Result.success("")
    val uploadMediaCalled = MutableStateFlow<String?>(null)
    val uploadTimer = MutableStateFlow(Duration.ZERO)
    val uploadSizes = MutableStateFlow<ArrayList<Long>?>(null)
    var currentUploadSize = 0

    override suspend fun uploadMedia(
        cacheUri: String,
        onProgress: ((FileTransferProgress) -> Unit)?,
        keepMediaInCache: Boolean,
    ): Result<String> {
        uploadMediaCalled.value = cacheUri
        val currentSize = uploadSizes.value?.getOrNull(currentUploadSize)
        onProgress?.invoke(FileTransferProgress(0, currentSize))
        delay(uploadTimer.value)
        onProgress?.invoke(FileTransferProgress(currentSize ?: 0, currentSize))
        delay(uploadTimer.value)
        currentUploadSize++
        return returnUploadMedia
    }
}
