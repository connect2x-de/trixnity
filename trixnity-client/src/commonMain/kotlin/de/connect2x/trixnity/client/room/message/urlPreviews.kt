package de.connect2x.trixnity.client.room.message

import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.model.events.m.UrlPreview

/** Bundle [urlPreviews] in the message, whitelisting the urls a receiving client may display previews for. */
@MSC4095
fun MessageBuilder.urlPreviews(urlPreviews: List<UrlPreview>?) {
    this.urlPreviews = urlPreviews
}

/** Whitelist [urls] without bundling any preview data: receivers fetch the previews from their own homeserver. */
@MSC4095
fun MessageBuilder.urlPreviewWhitelist(urls: List<String>) {
    urlPreviews = urls.map { UrlPreview(matchedUrl = it) }
}

/** Tell receiving clients that no url of this message should be previewed. */
@MSC4095
fun MessageBuilder.noUrlPreviews() {
    urlPreviews = emptyList()
}
