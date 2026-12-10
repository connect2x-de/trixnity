package de.connect2x.trixnity.core.model.events.m.room

import de.connect2x.trixnity.core.MSC2448
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class ImageInfo(
    @SerialName("h") val height: Int? = null,
    @SerialName("w") val width: Int? = null,
    @SerialName("mimetype") override val mimeType: String? = null,
    @SerialName("size") override val size: Long? = null,
    @SerialName("thumbnail_url") override val thumbnailUrl: String? = null,
    @SerialName("thumbnail_file") override val thumbnailFile: EncryptedFile? = null,
    @SerialName("thumbnail_info") override val thumbnailInfo: ThumbnailInfo? = null,
    @SerialName("is_animated") val isAnimated: Boolean? = null,
    @MSC2448
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("blurhash")
    @SerialName("xyz.amorgan.blurhash")
    val blurhash: String? = null,
) : FileBasedInfoWithThumbnail
