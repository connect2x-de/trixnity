package de.connect2x.trixnity.client.room.message

import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.ThumbnailInfo
import de.connect2x.trixnity.core.model.events.m.room.VideoInfo
import de.connect2x.trixnity.utils.ByteArrayFlow
import io.ktor.http.*
import kotlinx.coroutines.flow.first

@OptIn(MSC4095::class)
suspend fun MessageBuilder.video(
    body: String,
    video: ByteArrayFlow,
    format: String? = null,
    formattedBody: String? = null,
    fileName: String? = null,
    type: ContentType? = null,
    size: Long? = null,
    height: Int? = null,
    width: Int? = null,
    duration: Long? = null,
    thumbnail: ByteArrayFlow? = null,
    thumbnailInfo: ThumbnailInfo? = null,
) {
    val info: VideoInfo?
    val url: String?
    val encryptedFile: EncryptedFile?
    val isEncryptedRoom = roomService.getById(roomId).first()?.encrypted == true
    if (isEncryptedRoom) {
        encryptedFile = mediaService.prepareUploadEncryptedMedia(video)
        val encryptedThumbnailFile = thumbnail?.let { mediaService.prepareUploadEncryptedMedia(it) }

        info =
            VideoInfo(
                duration = duration,
                height = height,
                width = width,
                mimeType = type?.toString(),
                size = size,
                thumbnailUrl = null,
                thumbnailFile = encryptedThumbnailFile,
                thumbnailInfo = thumbnailInfo,
            )
        url = null
    } else {
        url = mediaService.prepareUploadMedia(video, type)
        val thumbnailUrl = thumbnail?.let {
            val thumbnailType =
                thumbnailInfo?.mimeType?.let { mimeType ->
                    try {
                        ContentType.parse(mimeType)
                    } catch (_: Exception) {
                        null
                    }
                }
            mediaService.prepareUploadMedia(thumbnail, thumbnailType)
        }
        info =
            VideoInfo(
                duration = duration,
                height = height,
                width = width,
                mimeType = type?.toString(),
                size = size,
                thumbnailUrl = thumbnailUrl,
                thumbnailFile = null,
                thumbnailInfo = thumbnailInfo,
            )
        encryptedFile = null
    }
    roomMessageBuilder(body, format, formattedBody) {
        RoomMessageEventContent.FileBased.Video(
            body = this.body,
            format = this.format,
            formattedBody = this.formattedBody,
            fileName = fileName,
            info = info,
            url = url,
            file = encryptedFile,
            relatesTo = relatesTo,
            mentions = mentions,
            urlPreviews = urlPreviews,
        )
    }
}
