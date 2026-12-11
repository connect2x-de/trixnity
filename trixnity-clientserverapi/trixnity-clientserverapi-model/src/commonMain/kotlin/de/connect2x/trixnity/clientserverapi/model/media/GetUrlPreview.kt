package de.connect2x.trixnity.clientserverapi.model.media

import de.connect2x.trixnity.core.HttpMethod
import de.connect2x.trixnity.core.HttpMethodType.GET
import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.MatrixEndpoint
import de.connect2x.trixnity.core.model.events.m.UrlPreview
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import io.ktor.resources.*
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/** @see <a href="https://spec.matrix.org/v1.10/client-server-api/#get_matrixmediav3preview_url">matrix spec</a> */
@Serializable
@Resource("/_matrix/client/v1/media/preview_url")
@HttpMethod(GET)
data class GetUrlPreview(@SerialName("url") val url: String, @SerialName("ts") val timestamp: Long? = null) :
    MatrixEndpoint<Unit, GetUrlPreview.Response> {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable(with = Response.Serializer::class)
    @KeepGeneratedSerializer
    data class Response(
        @SerialName("matrix:image:size") val size: Long? = null,
        @SerialName("og:image") val imageUrl: String? = null,
        @SerialName("others") val others: Map<String, JsonElement>? = null,
    ) {
        object Serializer : JsonTransformingSerializer<Response>(Response.generatedSerializer()) {
            override fun transformDeserialize(element: JsonElement): JsonElement {
                return JsonObject(
                    buildMap {
                        element.jsonObject["matrix:image:size"]?.let { put("matrix:image:size", it) }
                        element.jsonObject["og:image"]?.let { put("og:image", it) }
                        JsonObject(element.jsonObject - "matrix:image:size" - "og:image")
                            .takeIf { it.isNotEmpty() }
                            ?.let { put("others", it) }
                    }
                )
            }

            override fun transformSerialize(element: JsonElement): JsonElement {
                return JsonObject(
                    buildMap {
                        putAll(element.jsonObject - "others")
                        putAll(element.jsonObject["others"]?.jsonObject ?: emptyMap())
                    }
                )
            }
        }
    }
}

/** Turn a homeserver preview into data to bundle in a message for [matchedUrl], which must be part of the body. */
@MSC4095
fun GetUrlPreview.Response.toUrlPreview(matchedUrl: String, encryptedFile: EncryptedFile? = null): UrlPreview {
    val fields = others.orEmpty()
    return UrlPreview(
        matchedUrl = matchedUrl,
        encryptedFile = encryptedFile,
        imageSize = size,
        url = fields.string("og:url"),
        title = fields.string("og:title"),
        description = fields.string("og:description"),
        imageUrl = if (encryptedFile == null) imageUrl else null,
        imageType = fields.string("og:image:type"),
        imageWidth = fields.long("og:image:width"),
        imageHeight = fields.long("og:image:height"),
        imageBlurhash = fields.string("og:image:blurhash"),
        others = fields,
    )
}

private fun Map<String, JsonElement>?.string(field: String): String? =
    (this?.get(field) as? JsonPrimitive)?.contentOrNull

private fun Map<String, JsonElement>?.long(field: String): Long? = (this?.get(field) as? JsonPrimitive)?.longOrNull
