package de.connect2x.trixnity.core.model.events.m.room

/**
 * A [FileBasedInfo] that may reference a thumbnail of the media. Encrypted media should use [thumbnailFile],
 * unencrypted media [thumbnailUrl].
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#sending-encrypted-attachments">Sending encrypted
 *   attachments</a>
 */
interface FileBasedInfoWithThumbnail : FileBasedInfo {
    val thumbnailUrl: String?
    val thumbnailFile: EncryptedFile?
    val thumbnailInfo: ThumbnailInfo?
}
