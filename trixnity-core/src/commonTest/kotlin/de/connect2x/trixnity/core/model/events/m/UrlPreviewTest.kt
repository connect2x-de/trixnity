package de.connect2x.trixnity.core.model.events.m

import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.model.events.ClientEvent.RoomEvent
import de.connect2x.trixnity.core.model.events.UnknownEventContent
import de.connect2x.trixnity.core.model.events.block.EventContentBlocks
import de.connect2x.trixnity.core.model.events.block.m.UrlPreviewsContentBlock
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.core.serialization.createMatrixEventJson
import de.connect2x.trixnity.core.serialization.trimToFlatJson
import de.connect2x.trixnity.test.utils.TrixnityBaseTest
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.Test
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonPrimitive

@OptIn(MSC4095::class)
class UrlPreviewTest : TrixnityBaseTest() {

    private val json = createMatrixEventJson()

    private val preview =
        UrlPreview(
            matchedUrl = "https://matrix.org",
            imageSize = 16588,
            url = "https://matrix.org/",
            title = "Matrix.org",
            description = "Matrix, the open protocol for secure decentralised communications",
            imageUrl = "mxc://maunium.net/zeHhTqqUtUSUTUDxQisPdwZO",
            imageType = "image/jpeg",
            imageWidth = 800,
            imageHeight = 400,
            others = mapOf("og:site_name" to JsonPrimitive("Matrix.org")),
        )

    private val encryptedPreview =
        UrlPreview(
            matchedUrl = "https://matrix.org",
            encryptedFile =
                EncryptedFile(
                    url = "mxc://beeper.com/53207ac52ce3e2c722bb638987064bfdc0cc257b",
                    key = EncryptedFile.JWK(key = "GRAgOUnbbkcd-UWoX5kTiIXJII81qwpSCnxLd5X6pxU"),
                    initialisationVector = "kZeoJfx4ehoAAAAAAAAAAA",
                    hashes = mapOf("sha256" to "WDOJYFegjAHNlaJmOhEPpE/3reYeD1pRvPVcta4Tgbg"),
                ),
            imageSize = 16588,
            title = "Matrix.org",
        )

    @Test
    fun `deserialize bundled url previews`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "m.text",
              "m.url_previews": [
                {
                  "matrix:matched_url": "https://matrix.org",
                  "matrix:image:size": 16588,
                  "og:description": "Matrix, the open protocol for secure decentralised communications",
                  "og:image": "mxc://maunium.net/zeHhTqqUtUSUTUDxQisPdwZO",
                  "og:image:height": 400,
                  "og:image:type": "image/jpeg",
                  "og:image:width": 800,
                  "og:site_name": "Matrix.org",
                  "og:title": "Matrix.org",
                  "og:url": "https://matrix.org/"
                }
              ]
            }
            """
                .trimIndent()

        json.decodeFromString(RoomMessageEventContent.Serializer, input) shouldBe
            RoomMessageEventContent.TextBased.Text("https://matrix.org", urlPreviews = listOf(preview))
    }

    @Test
    fun `deserialize an encrypted thumbnail`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "m.text",
              "m.url_previews": [
                {
                  "matrix:matched_url": "https://matrix.org",
                  "matrix:image:size": 16588,
                  "og:title": "Matrix.org",
                  "matrix:image:encrypted": {
                    "url": "mxc://beeper.com/53207ac52ce3e2c722bb638987064bfdc0cc257b",
                    "key": {
                      "k": "GRAgOUnbbkcd-UWoX5kTiIXJII81qwpSCnxLd5X6pxU",
                      "alg": "A256CTR",
                      "ext": true,
                      "kty": "oct",
                      "key_ops": ["encrypt", "decrypt"]
                    },
                    "iv": "kZeoJfx4ehoAAAAAAAAAAA",
                    "hashes": {"sha256": "WDOJYFegjAHNlaJmOhEPpE/3reYeD1pRvPVcta4Tgbg"},
                    "v": "v2"
                  }
                }
              ]
            }
            """
                .trimIndent()

        json.decodeFromString(RoomMessageEventContent.Serializer, input) shouldBe
            RoomMessageEventContent.TextBased.Text("https://matrix.org", urlPreviews = listOf(encryptedPreview))
    }

    @Test
    fun `serialize url previews using the field names of msc4095`() {
        val expectedResult =
            """
            {
              "body": "https://matrix.org",
              "m.url_previews": [
                {
                  "matrix:matched_url": "https://matrix.org",
                  "matrix:image:size": 16588,
                  "og:url": "https://matrix.org/",
                  "og:title": "Matrix.org",
                  "og:description": "Matrix, the open protocol for secure decentralised communications",
                  "og:image": "mxc://maunium.net/zeHhTqqUtUSUTUDxQisPdwZO",
                  "og:image:type": "image/jpeg",
                  "og:image:width": 800,
                  "og:image:height": 400,
                  "og:site_name": "Matrix.org"
                }
              ],
              "msgtype": "m.text"
            }
            """
                .trimToFlatJson()

        val result =
            json.encodeToString(
                RoomMessageEventContent.Serializer,
                RoomMessageEventContent.TextBased.Text("https://matrix.org", urlPreviews = listOf(preview)),
            )

        result shouldBe expectedResult
    }

    @Test
    fun `keep fields not typed on the url preview when serializing it again`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "m.text",
              "m.url_previews": [
                {
                  "matrix:matched_url": "https://matrix.org",
                  "og:title": "Matrix.org",
                  "og:site_name": "Matrix.org"
                }
              ]
            }
            """
                .trimIndent()

        val content =
            json.decodeFromString(RoomMessageEventContent.Serializer, input) as RoomMessageEventContent.TextBased.Text

        val result = json.encodeToString(RoomMessageEventContent.Serializer, content)

        result shouldContain """"og:site_name":"Matrix.org""""
        (json.decodeFromString(RoomMessageEventContent.Serializer, result) as RoomMessageEventContent.TextBased.Text)
            .urlPreviews shouldBe content.urlPreviews
    }

    @Test
    fun `serialize an encrypted thumbnail`() {
        val content =
            RoomMessageEventContent.TextBased.Text("https://matrix.org", urlPreviews = listOf(encryptedPreview))
        val encoded = json.encodeToString(RoomMessageEventContent.Serializer, content)
        val decoded =
            json.decodeFromString(RoomMessageEventContent.Serializer, encoded) as RoomMessageEventContent.TextBased.Text

        decoded.urlPreviews shouldBe listOf(encryptedPreview)
    }

    @Test
    fun `keep an empty list of url previews as empty list`() {
        val content = RoomMessageEventContent.TextBased.Text("https://matrix.org", urlPreviews = emptyList())

        val result = json.encodeToString(RoomMessageEventContent.Serializer, content)
        result shouldBe """{"body":"https://matrix.org","m.url_previews":[],"msgtype":"m.text"}"""

        json.decodeFromString(RoomMessageEventContent.Serializer, result) shouldBe content
    }

    @Test
    fun `keep the url previews of an unknown message type`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "com.example.custom",
              "m.url_previews": [{"matrix:matched_url": "https://matrix.org", "og:title": "Matrix.org"}]
            }
            """
                .trimIndent()

        val content =
            json.decodeFromString(RoomMessageEventContent.Serializer, input) as RoomMessageEventContent.Unknown
        val urlPreviews = content.urlPreviews

        urlPreviews shouldBe listOf(UrlPreview("https://matrix.org", title = "Matrix.org"))

        val result = json.encodeToString(RoomMessageEventContent.Serializer, content)

        result shouldContain
            """"m.url_previews":[{"matrix:matched_url":"https://matrix.org","og:title":"Matrix.org"}]"""
        (json.decodeFromString(RoomMessageEventContent.Serializer, result) as RoomMessageEventContent.Unknown)
            .urlPreviews shouldBe urlPreviews
    }

    @Test
    fun `let the typed fields win over others named like them`() {
        val content =
            RoomMessageEventContent.TextBased.Text(
                "https://matrix.org",
                urlPreviews =
                    listOf(
                        UrlPreview(
                            matchedUrl = "https://matrix.org",
                            title = "Matrix.org",
                            others = mapOf("og:title" to JsonPrimitive("Fake Matrix.org")),
                        )
                    ),
            )

        val result = json.encodeToString(RoomMessageEventContent.Serializer, content)

        result shouldBe
            """{"body":"https://matrix.org","m.url_previews":[{"matrix:matched_url":"https://matrix.org","og:title":"Matrix.org"}],"msgtype":"m.text"}"""
    }

    @Test
    fun `skip url previews if the sender did not use msc4095`() {
        val result = json.encodeToString(RoomMessageEventContent.Serializer, RoomMessageEventContent.TextBased.Text(""))

        result shouldBe """{"body":"","msgtype":"m.text"}"""
    }

    @Test
    fun `deserialize url previews of unknown message types`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "com.example.custom",
              "m.url_previews": [{"matrix:matched_url": "https://matrix.org"}]
            }
            """
                .trimIndent()

        val content = json.decodeFromString(RoomMessageEventContent.Serializer, input)
        (content as RoomMessageEventContent.Unknown).urlPreviews?.map { it.matchedUrl } shouldBe
            listOf("https://matrix.org")
    }

    @Test
    fun `read the url previews of an extensible event`() {
        val input =
            """
            {
              "m.text": [{"body": "matrix.org/support"}],
              "m.url_previews": [{"matrix:matched_url": "matrix.org/support", "og:title": "Support Matrix"}]
            }
            """
                .trimIndent()

        val blocks = json.decodeFromString<EventContentBlocks>(input)

        blocks[UrlPreviewsContentBlock.Type]?.urlPreviews shouldBe
            listOf(UrlPreview("matrix.org/support", title = "Support Matrix"))
    }

    @Test
    fun `show previews of messages not using msc4095`() {
        val content = RoomMessageEventContent.TextBased.Text("https://matrix.org")

        content.urlPreviews shouldBe null
    }

    @Test
    fun `fail on url previews with fields of an unexpected type`() {
        val input =
            """
            {
              "body": "https://matrix.org",
              "msgtype": "m.text",
              "m.url_previews": [
                {
                  "matrix:matched_url": "https://matrix.org",
                  "og:image:width": "wide"
                }
              ]
            }
            """
                .trimIndent()

        shouldThrow<SerializationException> { json.decodeFromString(RoomMessageEventContent.Serializer, input) }
    }

    @Test
    @OptIn(ExperimentalSerializationApi::class)
    fun `keep message content as unknown when a bundled url preview is malformed`() {
        val content =
            """{"msgtype":"m.text","body":"https://matrix.org","m.url_previews":[{"og:image:width":"wide"}]}"""
        val input =
            """
            {
              "type": "m.room.message",
              "event_id": "$1234",
              "sender": "@alice:example.org",
              "room_id": "!room:example.org",
              "origin_server_ts": 1,
              "content": $content
            }
            """
                .trimIndent()
        val serializer = requireNotNull(json.serializersModule.getContextual(RoomEvent::class))
        val event = json.decodeFromString(serializer, input)

        (event.content as UnknownEventContent).raw shouldBe json.parseToJsonElement(content)
    }

    @Test
    fun `deserialize a malformed url previews block of an extensible event as unknown`() {
        val input =
            """
            {
              "m.url_previews": [{"matrix:matched_url": "https://matrix.org", "og:image:width": "wide"}]
            }
            """
                .trimIndent()

        val blocks = json.decodeFromString<EventContentBlocks>(input)

        blocks[UrlPreviewsContentBlock.Type] shouldBe null
        blocks.getUnknown("m.url_previews")?.raw shouldBe
            json.parseToJsonElement("""[{"matrix:matched_url": "https://matrix.org", "og:image:width": "wide"}]""")
    }
}
