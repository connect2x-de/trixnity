package de.connect2x.trixnity.core.model.events.block.m

import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.model.events.block.EventContentBlock
import de.connect2x.trixnity.core.model.events.m.UrlPreview
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@MSC4095
@Serializable
@JvmInline
value class UrlPreviewsContentBlock(val urlPreviews: List<UrlPreview>) : EventContentBlock.Mixin {
    override val type: EventContentBlock.Type<UrlPreviewsContentBlock>
        get() = Type

    companion object Type : EventContentBlock.Type<UrlPreviewsContentBlock> {
        override val value: String = "m.url_previews"

        override fun toString(): String = value
    }
}
