package de.connect2x.trixnity.core.model.events.m

import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable(with = UrlPreview.Serializer::class)
@KeepGeneratedSerializer
data class UrlPreview(
    /** The url present in [RoomMessageEventContent.body] this preview belongs to. */
    @SerialName("matrix:matched_url") val matchedUrl: String? = null,
    @SerialName("matrix:image:encrypted") val encryptedFile: EncryptedFile? = null,
    @SerialName("matrix:image:size") val imageSize: Long? = null,
    @SerialName("og:url") val url: String? = null,
    @SerialName("og:title") val title: String? = null,
    @SerialName("og:description") val description: String? = null,
    /** Not set if [encryptedFile] is set. */
    @SerialName("og:image") val imageUrl: String? = null,
    @SerialName("og:image:type") val imageType: String? = null,
    @SerialName("og:image:width") val imageWidth: Long? = null,
    @SerialName("og:image:height") val imageHeight: Long? = null,
    /** Added by MSC2448. */
    @SerialName("og:image:blurhash") val imageBlurhash: String? = null,
    /**
     * All further fields, like other OpenGraph tags, keyed by their field name, typed fields of [UrlPreview] winning.
     */
    @Transient val others: Map<String, JsonElement> = emptyMap(),
) {
    object Serializer : KSerializer<UrlPreview> {
        private val generated: KSerializer<UrlPreview> = UrlPreview.generatedSerializer()

        override val descriptor: SerialDescriptor = generated.descriptor

        override fun deserialize(decoder: Decoder): UrlPreview {
            require(decoder is JsonDecoder)
            val jsonObject = decoder.decodeJsonElement().jsonObject
            val knownFields = generated.descriptor.elementNames.toSet()
            val others = jsonObject.filterKeys { it !in knownFields }
            val knownJson = JsonObject(jsonObject - others.keys)
            return decoder.json.decodeFromJsonElement(generated, knownJson).copy(others = others)
        }

        override fun serialize(encoder: Encoder, value: UrlPreview) {
            require(encoder is JsonEncoder)
            val jsonElement = mergeOthers(encoder.json.encodeToJsonElement(generated, value), value.others)
            encoder.encodeJsonElement(jsonElement)
        }

        private fun mergeOthers(element: JsonElement, others: Map<String, JsonElement>): JsonObject {
            require(element is JsonObject)
            return JsonObject(
                buildMap {
                    putAll(element)
                    others.forEach { (field, value) -> if (field !in element) put(field, value) }
                }
            )
        }
    }
}
