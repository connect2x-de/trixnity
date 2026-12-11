package de.connect2x.trixnity.client.room.message

import de.connect2x.trixnity.clientserverapi.model.media.GetUrlPreview
import de.connect2x.trixnity.clientserverapi.model.media.toUrlPreview
import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.model.events.m.UrlPreview
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.test.utils.TrixnityBaseTest
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlinx.serialization.json.JsonPrimitive

@OptIn(MSC4095::class)
class UrlPreviewsTest : TrixnityBaseTest() {

    private val response =
        GetUrlPreview.Response(
            size = 16588,
            imageUrl = "mxc://matrix.org/previewThumbnail",
            others =
                mapOf(
                    "og:url" to JsonPrimitive("https://matrix.org/"),
                    "og:title" to JsonPrimitive("Matrix.org"),
                    "og:description" to JsonPrimitive("The Matrix home room"),
                    "og:image:width" to JsonPrimitive(800),
                    "og:image:height" to JsonPrimitive(400),
                    "og:site_name" to JsonPrimitive("Matrix.org"),
                ),
        )

    private val encryptedFile =
        EncryptedFile(
            url = "mxc://matrix.org/encryptedThumbnail",
            key = EncryptedFile.JWK(key = "GRAgOUnbbkcd-UWoX5kTiIXJII81qwpSCnxLd5X6pxU"),
            initialisationVector = "kZeoJfx4ehoAAAAAAAAAAA",
            hashes = mapOf("sha256" to "WDOJYFegjAHNlaJmOhEPpE/3reYeD1pRvPVcta4Tgbg"),
        )

    @Test
    fun `toUrlPreview » map a preview of the homeserver to bundled preview data`() {
        response.toUrlPreview("https://matrix.org") shouldBe
            UrlPreview(
                matchedUrl = "https://matrix.org",
                imageSize = 16588,
                url = "https://matrix.org/",
                title = "Matrix.org",
                description = "The Matrix home room",
                imageUrl = "mxc://matrix.org/previewThumbnail",
                imageWidth = 800,
                imageHeight = 400,
                others = response.others.orEmpty(),
            )
    }

    @Test
    fun `toUrlPreview » drop the unencrypted thumbnail of an encrypted preview`() {
        val preview = response.toUrlPreview("https://matrix.org", encryptedFile)

        preview.encryptedFile shouldBe encryptedFile
        preview.imageUrl shouldBe null
    }
}
