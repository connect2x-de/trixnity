package de.connect2x.trixnity.client.media

import de.connect2x.lognity.api.logger.Logger
import de.connect2x.trixnity.client.store.MediaCacheMapping
import de.connect2x.trixnity.client.store.MediaCacheMappingStore
import de.connect2x.trixnity.client.store.ServerDataStore
import de.connect2x.trixnity.client.store.StoreTransactionManager
import de.connect2x.trixnity.clientserverapi.client.MatrixClientServerApiClient
import de.connect2x.trixnity.clientserverapi.client.MediaApiClient
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.clientserverapi.model.media.Media
import de.connect2x.trixnity.clientserverapi.model.media.ThumbnailResizingMethod
import de.connect2x.trixnity.clientserverapi.model.media.ThumbnailResizingMethod.CROP
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.crypto.core.SecureRandom
import de.connect2x.trixnity.crypto.core.decryptAes256Ctr
import de.connect2x.trixnity.crypto.core.encryptAes256Ctr
import de.connect2x.trixnity.crypto.core.sha256
import de.connect2x.trixnity.utils.ByteArrayFlow
import de.connect2x.trixnity.utils.decodeUnpaddedBase64Bytes
import de.connect2x.trixnity.utils.encodeUnpaddedBase64
import de.connect2x.trixnity.utils.nextString
import de.connect2x.trixnity.utils.toByteArrayFlow
import de.connect2x.trixnity.utils.toByteReadChannel
import io.ktor.http.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonPrimitive

private val log = Logger("de.connect2x.trixnity.client.media.MediaService")

interface MediaService {

    suspend fun getMedia(
        uri: String,
        maxSize: Long?,
        expectedSize: Long? = null,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia>

    @Deprecated("use onProgress instead")
    suspend fun getMedia(
        uri: String,
        maxSize: Long?,
        expectedSize: Long? = null,
        progress: MutableStateFlow<FileTransferProgress?>?,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia> {
        return getMedia(uri, maxSize, expectedSize, progress.asProgressCallback(), saveToCache)
    }

    suspend fun getEncryptedMedia(
        encryptedFile: EncryptedFile,
        maxSize: Long?,
        expectedSize: Long? = null,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia>

    @Deprecated("use onProgress instead")
    suspend fun getEncryptedMedia(
        encryptedFile: EncryptedFile,
        maxSize: Long?,
        expectedSize: Long? = null,
        progress: MutableStateFlow<FileTransferProgress?>?,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia> {
        return getEncryptedMedia(encryptedFile, maxSize, expectedSize, progress.asProgressCallback(), saveToCache)
    }

    suspend fun getThumbnail(
        uri: String,
        width: Long,
        height: Long,
        maxSize: Long?,
        expectedSize: Long? = null,
        method: ThumbnailResizingMethod = CROP,
        animated: Boolean = false,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia>

    @Deprecated("use onProgress instead")
    suspend fun getThumbnail(
        uri: String,
        width: Long,
        height: Long,
        maxSize: Long?,
        expectedSize: Long? = null,
        method: ThumbnailResizingMethod = CROP,
        animated: Boolean = false,
        progress: MutableStateFlow<FileTransferProgress?>?,
        saveToCache: Boolean = true,
    ): Result<PlatformMedia> {
        return getThumbnail(
            uri,
            width,
            height,
            maxSize,
            expectedSize,
            method,
            animated,
            progress.asProgressCallback(),
            saveToCache,
        )
    }

    /**
     * Checks whether the media of an `mxc://` or `upload://` [uri] is stored locally, so that [getMedia] does not need
     * to download it.
     */
    suspend fun isMediaCached(uri: String): Boolean

    /**
     * Checks whether the media of [encryptedFile] is stored locally, so that [getEncryptedMedia] does not need to
     * download it.
     */
    suspend fun isEncryptedMediaCached(encryptedFile: EncryptedFile): Boolean {
        return isMediaCached(encryptedFile.url)
    }

    /**
     * Checks whether the thumbnail of [uri] with the given size and [method] is stored locally, so that [getThumbnail]
     * does not need to download it.
     */
    suspend fun isThumbnailCached(
        uri: String,
        width: Long,
        height: Long,
        method: ThumbnailResizingMethod = CROP,
    ): Boolean

    suspend fun prepareUploadMedia(content: ByteArrayFlow, contentType: ContentType?): String

    suspend fun prepareUploadEncryptedMedia(content: ByteArrayFlow): EncryptedFile

    suspend fun uploadMedia(
        cacheUri: String,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        keepMediaInCache: Boolean = true,
    ): Result<String>

    @Deprecated("use onProgress instead")
    suspend fun uploadMedia(
        cacheUri: String,
        progress: MutableStateFlow<FileTransferProgress?>?,
        keepMediaInCache: Boolean = true,
    ): Result<String> {
        return uploadMedia(cacheUri, progress.asProgressCallback(), keepMediaInCache)
    }

    suspend fun removeCachedMedia(uri: String)
}

private fun MutableStateFlow<FileTransferProgress?>?.asProgressCallback(): ((FileTransferProgress) -> Unit)? {
    val flow = this ?: return null
    return { progress -> flow.value = progress }
}

class MediaServiceImpl(
    private val api: MatrixClientServerApiClient,
    private val mediaStore: MediaStore,
    private val serverDataStore: ServerDataStore,
    private val mediaCacheMappingStore: MediaCacheMappingStore,
    private val tm: StoreTransactionManager,
) : MediaService {
    companion object {
        private const val MATRIX_SPEC_1_11 = "v1.11"
        const val UPLOAD_MEDIA_CACHE_URI_PREFIX = "upload://"
        const val UPLOAD_MEDIA_MXC_URI_PREFIX = "mxc://"
    }

    private suspend fun <T : ByteArrayFlow> Media.saveMedia(uri: String, transform: ByteArrayFlow.() -> T) {
        val media = content.toByteArrayFlow().transform()
        log.debug { "save media to store: $uri" }
        mediaStore.addMedia(uri, media)
        log.debug { "completed save media to store: $uri" }
    }

    private suspend fun MediaApiClient.downloadDependingOnServerVersion(
        mxcUri: String,
        maxSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        downloadHandler: suspend (Media) -> Unit,
    ): Result<Unit> =
        if (serverDataStore.getServerData().versions.versions.contains(MATRIX_SPEC_1_11)) {
            download(mxcUri, onProgress = onProgress, downloadHandler = downloadHandler, maxSize = maxSize)
        } else {
            @Suppress("DEPRECATION")
            downloadLegacy(mxcUri, onProgress = onProgress, downloadHandler = downloadHandler, maxSize = maxSize)
        }

    private suspend fun checkAvailableSpace(expectedSize: Long?) {
        if (expectedSize == null) return
        val availableSpace =
            mediaStore.getAvailableSpace()
                ?: run {
                    log.warn { "skipping storage check because available space could not be determined" }
                    return
                }

        if (expectedSize > availableSpace) {
            throw InsufficientSpaceException(expectedSize, availableSpace)
        }
    }

    private suspend fun getMedia(
        uri: String,
        saveToCache: Boolean,
        maxSize: Long?,
        expectedSize: Long?,
        sha256Hash: String?,
        onProgress: ((FileTransferProgress) -> Unit)?,
    ): Result<PlatformMedia> = kotlin.runCatching {
        when {
            uri.startsWith(UPLOAD_MEDIA_MXC_URI_PREFIX) -> {
                val existingMedia = mediaStore.getMedia(uri)
                if (existingMedia == null) {
                    checkAvailableSpace(expectedSize)
                    log.debug { "download media: $uri" }
                    if (sha256Hash == null) {
                        api.media
                            .downloadDependingOnServerVersion(uri, maxSize = maxSize, onProgress = onProgress) {
                                it.saveMedia(uri) { this }
                            }
                            .getOrThrow()
                    } else {
                        api.media
                            .downloadDependingOnServerVersion(uri, maxSize = maxSize, onProgress = onProgress) {
                                it.saveMedia(uri) {
                                    val sha256ByteFlow = sha256()
                                    sha256ByteFlow.onCompletion { cause ->
                                        if (cause != null) {
                                            mediaStore.deleteMedia(uri)
                                            return@onCompletion
                                        }

                                        val expectedHash = sha256ByteFlow.hash.value
                                        if (expectedHash != sha256Hash) {
                                            mediaStore.deleteMedia(uri)
                                            throw MediaValidationException(expectedHash, sha256Hash)
                                        }
                                    }
                                }
                            }
                            .getOrThrow()
                    }
                    requireNotNull(mediaStore.getMedia(uri)) {
                            "media should not be null, because it has just been saved"
                        }
                        .transformByteArrayFlow { it.onCompletion { if (!saveToCache) mediaStore.deleteMedia(uri) } }
                } else {
                    log.debug { "found media in store: $uri" }
                    existingMedia
                }
            }

            uri.startsWith(UPLOAD_MEDIA_CACHE_URI_PREFIX) ->
                mediaStore.getMedia(uri)
                    ?: mediaCacheMappingStore.getMediaCacheMapping(uri)?.mxcUri?.let {
                        getMedia(it, saveToCache, maxSize, expectedSize, sha256Hash, onProgress).getOrThrow()
                    }
                    ?: throw IllegalArgumentException("cache uri $uri does not exists")

            else -> throw IllegalArgumentException("uri $uri is no valid cache or mxc uri")
        }
    }

    override suspend fun getMedia(
        uri: String,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> = getMedia(uri, saveToCache, maxSize, expectedSize, null, onProgress)

    override suspend fun getEncryptedMedia(
        encryptedFile: EncryptedFile,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> = kotlin.runCatching {
        val originalHash = encryptedFile.hashes["sha256"] ?: throw MediaValidationException(null, null)
        getMedia(encryptedFile.url, saveToCache, maxSize, expectedSize, originalHash, onProgress)
            .getOrThrow()
            .transformByteArrayFlow {
                it.decryptAes256Ctr(
                    initialisationVector = encryptedFile.initialisationVector.decodeUnpaddedBase64Bytes(),
                    // url-safe base64 is given
                    key = encryptedFile.key.key.replace("-", "+").replace("_", "/").decodeUnpaddedBase64Bytes(),
                )
            }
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
    ): Result<PlatformMedia> = kotlin.runCatching {
        val thumbnailUrl = thumbnailCacheUri(uri, width, height, method)
        val existingMedia = mediaStore.getMedia(thumbnailUrl)
        if (existingMedia == null) {
            checkAvailableSpace(expectedSize)
            api.media
                .downloadThumbnailDependingOnServerVersion(
                    mxcUri = uri,
                    width = width,
                    height = height,
                    maxSize = maxSize,
                    method = method,
                    animated = animated,
                    onProgress = onProgress,
                ) {
                    it.saveMedia(thumbnailUrl) { this }
                }
                .getOrThrow()
            requireNotNull(mediaStore.getMedia(thumbnailUrl)) {
                    "media should not be null, because it has just been saved"
                }
                .transformByteArrayFlow { it.onCompletion { if (!saveToCache) mediaStore.deleteMedia(thumbnailUrl) } }
        } else existingMedia
    }

    override suspend fun isMediaCached(uri: String): Boolean {
        if (mediaStore.getMedia(uri) != null) return true
        if (!uri.startsWith(UPLOAD_MEDIA_CACHE_URI_PREFIX)) return false
        val mxcUri = mediaCacheMappingStore.getMediaCacheMapping(uri)?.mxcUri ?: return false
        return mediaStore.getMedia(mxcUri) != null
    }

    override suspend fun isThumbnailCached(
        uri: String,
        width: Long,
        height: Long,
        method: ThumbnailResizingMethod,
    ): Boolean {
        return mediaStore.getMedia(thumbnailCacheUri(uri, width, height, method)) != null
    }

    private fun thumbnailCacheUri(uri: String, width: Long, height: Long, method: ThumbnailResizingMethod): String {
        val methodName = api.json.encodeToJsonElement(method).jsonPrimitive.content
        return "$uri/${width}x$height/$methodName"
    }

    private suspend fun MediaApiClient.downloadThumbnailDependingOnServerVersion(
        mxcUri: String,
        width: Long,
        height: Long,
        maxSize: Long?,
        method: ThumbnailResizingMethod,
        animated: Boolean,
        onProgress: ((FileTransferProgress) -> Unit)? = null,
        downloadHandler: suspend (Media) -> Unit,
    ): Result<Unit> =
        if (serverDataStore.getServerData().versions.versions.contains(MATRIX_SPEC_1_11)) {
            downloadThumbnail(
                mxcUri = mxcUri,
                width = width,
                height = height,
                method = method,
                animated = animated,
                onProgress = onProgress,
                maxSize = maxSize,
                downloadHandler = downloadHandler,
            )
        } else {
            @Suppress("DEPRECATION")
            downloadThumbnailLegacy(
                mxcUri = mxcUri,
                width = width,
                height = height,
                method = method,
                onProgress = onProgress,
                maxSize = maxSize,
                downloadHandler = downloadHandler,
            )
        }

    override suspend fun prepareUploadMedia(content: ByteArrayFlow, contentType: ContentType?): String {
        return "$UPLOAD_MEDIA_CACHE_URI_PREFIX${SecureRandom.nextString(22)}"
            .also { cacheUri ->
                var fileSize = 0L
                mediaStore.addMedia(cacheUri, content.onEach { fileSize += it.size })
                tm.writeTransaction {
                    mediaCacheMappingStore.saveMediaCacheMapping(
                        cacheUri,
                        MediaCacheMapping(cacheUri, size = fileSize, contentType = contentType?.toString()),
                    )
                }
            }
    }

    override suspend fun prepareUploadEncryptedMedia(content: ByteArrayFlow): EncryptedFile {
        val key = SecureRandom.nextBytes(32)
        val nonce = SecureRandom.nextBytes(8)
        val initialisationVector = nonce + ByteArray(8)
        val encrypted = content.encryptAes256Ctr(key = key, initialisationVector = initialisationVector).sha256()
        val cacheUri = prepareUploadMedia(encrypted, ContentType.Application.OctetStream)

        val hash = requireNotNull(encrypted.hash.value) { "hash was null" }

        return EncryptedFile(
            url = cacheUri,
            key =
                EncryptedFile.JWK(
                    // url-safe base64 is required
                    key = key.encodeUnpaddedBase64().replace("+", "-").replace("/", "_")
                ),
            initialisationVector = initialisationVector.encodeUnpaddedBase64(),
            hashes = mapOf("sha256" to hash),
        )
    }

    override suspend fun uploadMedia(
        cacheUri: String,
        onProgress: ((FileTransferProgress) -> Unit)?,
        keepMediaInCache: Boolean,
    ): Result<String> {
        if (!cacheUri.startsWith(UPLOAD_MEDIA_CACHE_URI_PREFIX))
            throw IllegalArgumentException("$cacheUri is no cacheUri")

        val uploadMediaCache = requireNotNull(mediaCacheMappingStore.getMediaCacheMapping(cacheUri))
        val cachedMxcUri = uploadMediaCache.mxcUri
        if (uploadMediaCache.size > (serverDataStore.getServerData().mediaConfig.maxUploadSize ?: Long.MAX_VALUE))
            throw MediaTooLargeException

        return if (cachedMxcUri == null) {
            val content =
                mediaStore.getMedia(cacheUri)
                    ?: throw IllegalArgumentException("content for cacheUri $cacheUri not found")
            api.media
                .upload(
                    Media(
                        content = content.toByteReadChannel(),
                        contentLength = uploadMediaCache.size,
                        contentType =
                            uploadMediaCache.contentType?.let {
                                try {
                                    ContentType.parse(it)
                                } catch (_: Exception) {
                                    null
                                }
                            } ?: ContentType.Application.OctetStream,
                        null,
                    ),
                    onProgress = onProgress,
                )
                .map { response ->
                    response.contentUri.also { mxcUri ->
                        if (keepMediaInCache) {
                            mediaStore.changeMediaUrl(cacheUri, mxcUri)
                            tm.writeTransaction {
                                mediaCacheMappingStore.updateMediaCacheMapping(cacheUri) { it?.copy(mxcUri = mxcUri) }
                            }
                        } else {
                            mediaStore.deleteMedia(cacheUri)
                            tm.writeTransaction { mediaCacheMappingStore.deleteMediaCacheMapping(cacheUri) }
                        }
                    }
                }
        } else Result.success(cachedMxcUri)
    }

    override suspend fun removeCachedMedia(uri: String) {
        if (mediaStore.getMedia(uri) != null) {
            mediaStore.deleteMedia(uri)
            tm.writeTransaction { mediaCacheMappingStore.deleteMediaCacheMapping(uri) }
        } else {
            log.info { "Tried removing media $uri from cache but media was not found locally." }
        }
    }
}
