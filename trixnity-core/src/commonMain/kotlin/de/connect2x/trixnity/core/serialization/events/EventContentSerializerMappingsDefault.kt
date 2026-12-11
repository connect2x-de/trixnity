package de.connect2x.trixnity.core.serialization.events

import de.connect2x.trixnity.core.MSC3644
import de.connect2x.trixnity.core.MSC3814
import de.connect2x.trixnity.core.MSC4095
import de.connect2x.trixnity.core.MSC4143
import de.connect2x.trixnity.core.MSC4193
import de.connect2x.trixnity.core.MSC4195
import de.connect2x.trixnity.core.model.events.block.m.RelatesToContentBlock
import de.connect2x.trixnity.core.model.events.block.m.TextContentBlock
import de.connect2x.trixnity.core.model.events.block.m.TopicContentBlock
import de.connect2x.trixnity.core.model.events.block.m.UrlPreviewsContentBlock
import de.connect2x.trixnity.core.model.events.m.DehydratedDeviceEventContent
import de.connect2x.trixnity.core.model.events.m.DirectEventContent
import de.connect2x.trixnity.core.model.events.m.DummyEventContent
import de.connect2x.trixnity.core.model.events.m.ForwardedRoomKeyEventContent
import de.connect2x.trixnity.core.model.events.m.FullyReadEventContent
import de.connect2x.trixnity.core.model.events.m.IdentityServerEventContent
import de.connect2x.trixnity.core.model.events.m.IgnoredUserListEventContent
import de.connect2x.trixnity.core.model.events.m.ImagePackRoomsEventContent
import de.connect2x.trixnity.core.model.events.m.InvitePermissionConfigEventContent
import de.connect2x.trixnity.core.model.events.m.KeyBackupEventContent
import de.connect2x.trixnity.core.model.events.m.MarkedUnreadEventContent
import de.connect2x.trixnity.core.model.events.m.MegolmBackupV1EventContent
import de.connect2x.trixnity.core.model.events.m.PresenceEventContent
import de.connect2x.trixnity.core.model.events.m.PushRulesEventContent
import de.connect2x.trixnity.core.model.events.m.ReactionEventContent
import de.connect2x.trixnity.core.model.events.m.ReceiptEventContent
import de.connect2x.trixnity.core.model.events.m.RecentEmojiEventContent
import de.connect2x.trixnity.core.model.events.m.RoomKeyBundleEventContent
import de.connect2x.trixnity.core.model.events.m.RoomKeyEventContent
import de.connect2x.trixnity.core.model.events.m.RoomKeyRequestEventContent
import de.connect2x.trixnity.core.model.events.m.RoomKeyWithheldEventContent
import de.connect2x.trixnity.core.model.events.m.StickerEventContent
import de.connect2x.trixnity.core.model.events.m.TagEventContent
import de.connect2x.trixnity.core.model.events.m.TypingEventContent
import de.connect2x.trixnity.core.model.events.m.call.CallEventContent
import de.connect2x.trixnity.core.model.events.m.crosssigning.MasterKeyEventContent
import de.connect2x.trixnity.core.model.events.m.crosssigning.SelfSigningKeyEventContent
import de.connect2x.trixnity.core.model.events.m.crosssigning.UserSigningKeyEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.SasAcceptEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.SasKeyEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.SasMacEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationCancelEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationDoneEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationReadyEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationRequestToDeviceEventContent
import de.connect2x.trixnity.core.model.events.m.key.verification.VerificationStartEventContent
import de.connect2x.trixnity.core.model.events.m.policy.RoomRuleEventContent
import de.connect2x.trixnity.core.model.events.m.policy.ServerRuleEventContent
import de.connect2x.trixnity.core.model.events.m.policy.UserRuleEventContent
import de.connect2x.trixnity.core.model.events.m.room.AvatarEventContent
import de.connect2x.trixnity.core.model.events.m.room.CanonicalAliasEventContent
import de.connect2x.trixnity.core.model.events.m.room.CreateEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptedMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptedToDeviceEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptionEventContent
import de.connect2x.trixnity.core.model.events.m.room.GuestAccessEventContent
import de.connect2x.trixnity.core.model.events.m.room.HistoryVisibilityEventContent
import de.connect2x.trixnity.core.model.events.m.room.ImagePackEventContent
import de.connect2x.trixnity.core.model.events.m.room.JoinRulesEventContent
import de.connect2x.trixnity.core.model.events.m.room.MemberEventContent
import de.connect2x.trixnity.core.model.events.m.room.NameEventContent
import de.connect2x.trixnity.core.model.events.m.room.PinnedEventsEventContent
import de.connect2x.trixnity.core.model.events.m.room.PolicyEventContent
import de.connect2x.trixnity.core.model.events.m.room.PowerLevelsEventContent
import de.connect2x.trixnity.core.model.events.m.room.RedactionEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent
import de.connect2x.trixnity.core.model.events.m.room.ServerACLEventContent
import de.connect2x.trixnity.core.model.events.m.room.ThirdPartyInviteEventContent
import de.connect2x.trixnity.core.model.events.m.room.TombstoneEventContent
import de.connect2x.trixnity.core.model.events.m.room.TopicEventContent
import de.connect2x.trixnity.core.model.events.m.rtc.CallRtcApplication
import de.connect2x.trixnity.core.model.events.m.rtc.LiveKitRtcTransport
import de.connect2x.trixnity.core.model.events.m.rtc.PerMemberRtcEncryption
import de.connect2x.trixnity.core.model.events.m.rtc.RtcEncryptionKeyEventContent
import de.connect2x.trixnity.core.model.events.m.rtc.RtcMemberEventContent
import de.connect2x.trixnity.core.model.events.m.rtc.RtcSlotEventContent
import de.connect2x.trixnity.core.model.events.m.secret.SecretKeyRequestEventContent
import de.connect2x.trixnity.core.model.events.m.secret.SecretKeySendEventContent
import de.connect2x.trixnity.core.model.events.m.secretstorage.DefaultSecretKeyEventContent
import de.connect2x.trixnity.core.model.events.m.secretstorage.SecretKeyEventContent
import de.connect2x.trixnity.core.model.events.m.space.ChildEventContent
import de.connect2x.trixnity.core.model.events.m.space.ParentEventContent

private val eventContentSerializerMappingsDefault = EventContentSerializerMappings {
    messageOf<RoomMessageEventContent>("m.room.message")
    messageOf<ReactionEventContent>("m.reaction")
    messageOf<RedactionEventContent>("m.room.redaction")
    messageOf<EncryptedMessageEventContent>("m.room.encrypted")
    messageOf<VerificationStartEventContent>("m.key.verification.start")
    messageOf<VerificationReadyEventContent>("m.key.verification.ready")
    messageOf<VerificationDoneEventContent>("m.key.verification.done")
    messageOf<VerificationCancelEventContent>("m.key.verification.cancel")
    messageOf<SasAcceptEventContent>("m.key.verification.accept")
    messageOf<SasKeyEventContent>("m.key.verification.key")
    messageOf<SasMacEventContent>("m.key.verification.mac")
    messageOf<CallEventContent.Invite>("m.call.invite")
    messageOf<CallEventContent.Candidates>("m.call.candidates")
    messageOf<CallEventContent.Answer>("m.call.answer")
    messageOf<CallEventContent.Hangup>("m.call.hangup")
    messageOf<CallEventContent.Negotiate>("m.call.negotiate")
    messageOf<CallEventContent.Reject>("m.call.reject")
    messageOf<CallEventContent.SelectAnswer>("m.call.select_answer")
    messageOf<CallEventContent.SdpStreamMetadataChanged>("m.call.sdp_stream_metadata_changed")
    messageOf<StickerEventContent>("m.sticker")
    // Needs explicit serializer. Otherwise, fails in Wasm production builds at runtime.
    @OptIn(MSC4143::class)
    messageOf<RtcMemberEventContent>("org.matrix.msc4143.rtc.member", RtcMemberEventContent.Serializer)
    // Needs explicit serializer. Otherwise, fails in Wasm production builds at runtime.
    @OptIn(MSC4143::class) messageOf<RtcMemberEventContent>("m.rtc.member", RtcMemberEventContent.Serializer)

    stateOf<AvatarEventContent>("m.room.avatar")
    stateOf<CanonicalAliasEventContent>("m.room.canonical_alias")
    stateOf<CreateEventContent>("m.room.create")
    stateOf<JoinRulesEventContent>("m.room.join_rules")
    stateOf<MemberEventContent>("m.room.member")
    stateOf<NameEventContent>("m.room.name")
    stateOf<PinnedEventsEventContent>("m.room.pinned_events")
    stateOf<PowerLevelsEventContent>("m.room.power_levels")
    stateOf<TopicEventContent>("m.room.topic")
    stateOf<EncryptionEventContent>("m.room.encryption")
    stateOf<HistoryVisibilityEventContent>("m.room.history_visibility")
    stateOf<ThirdPartyInviteEventContent>("m.room.third_party_invite")
    stateOf<GuestAccessEventContent>("m.room.guest_access")
    stateOf<ServerACLEventContent>("m.room.server_acl")
    stateOf<TombstoneEventContent>("m.room.tombstone")
    stateOf<UserRuleEventContent>("m.policy.rule.user")
    stateOf<RoomRuleEventContent>("m.policy.rule.room")
    stateOf<ServerRuleEventContent>("m.policy.rule.server")
    stateOf<ParentEventContent>("m.space.parent")
    stateOf<ChildEventContent>("m.space.child")
    stateOf<PolicyEventContent>("m.room.policy")
    stateOf<ImagePackEventContent>("m.room.image_pack")
    stateOf<ImagePackEventContent>("im.ponies.room_emotes")
    // Needs explicit serializer. Otherwise, fails in Wasm production builds at runtime.
    @OptIn(MSC4143::class) stateOf<RtcSlotEventContent>("org.matrix.msc4143.rtc.slot", RtcSlotEventContent.Serializer)
    // Needs explicit serializer. Otherwise, fails in Wasm production builds at runtime.
    @OptIn(MSC4143::class) stateOf<RtcSlotEventContent>("m.rtc.slot", RtcSlotEventContent.Serializer)

    ephemeralOf<PresenceEventContent>("m.presence")
    ephemeralOf<TypingEventContent>("m.typing")
    ephemeralOf<ReceiptEventContent>("m.receipt")

    toDeviceOf<EncryptedToDeviceEventContent>("m.room.encrypted")
    toDeviceOf<RoomKeyEventContent>("m.room_key")
    toDeviceOf<RoomKeyWithheldEventContent>("m.room_key.withheld")
    toDeviceOf<RoomKeyRequestEventContent>("m.room_key_request")
    toDeviceOf<ForwardedRoomKeyEventContent>("m.forwarded_room_key")
    toDeviceOf<DummyEventContent>("m.dummy")
    toDeviceOf<VerificationRequestToDeviceEventContent>("m.key.verification.request")
    toDeviceOf<VerificationStartEventContent>("m.key.verification.start")
    toDeviceOf<VerificationReadyEventContent>("m.key.verification.ready")
    toDeviceOf<VerificationDoneEventContent>("m.key.verification.done")
    toDeviceOf<VerificationCancelEventContent>("m.key.verification.cancel")
    toDeviceOf<SasAcceptEventContent>("m.key.verification.accept")
    toDeviceOf<SasKeyEventContent>("m.key.verification.key")
    toDeviceOf<SasMacEventContent>("m.key.verification.mac")
    toDeviceOf<SecretKeyRequestEventContent>("m.secret.request")
    toDeviceOf<SecretKeySendEventContent>("m.secret.send")
    toDeviceOf<RoomKeyBundleEventContent>("m.room_key_bundle")
    @OptIn(MSC4143::class) toDeviceOf<RtcEncryptionKeyEventContent>("io.element.call.encryption_keys")
    @OptIn(MSC4143::class) toDeviceOf<RtcEncryptionKeyEventContent>("m.rtc.encryption_key")

    globalAccountDataOf<IdentityServerEventContent>("m.identity_server")
    globalAccountDataOf<DirectEventContent>("m.direct")
    globalAccountDataOf<PushRulesEventContent>("m.push_rules")
    globalAccountDataOf<DefaultSecretKeyEventContent>("m.secret_storage.default_key")
    globalAccountDataOf<SecretKeyEventContent>("m.secret_storage.key.*")
    globalAccountDataOf<MasterKeyEventContent>("m.cross_signing.master")
    globalAccountDataOf<SelfSigningKeyEventContent>("m.cross_signing.self_signing")
    globalAccountDataOf<UserSigningKeyEventContent>("m.cross_signing.user_signing")
    globalAccountDataOf<MegolmBackupV1EventContent>("m.megolm_backup.v1")
    @OptIn(MSC3814::class) globalAccountDataOf<DehydratedDeviceEventContent>("org.matrix.msc3814")
    globalAccountDataOf<IgnoredUserListEventContent>("m.ignored_user_list")
    globalAccountDataOf<RecentEmojiEventContent>("m.recent_emoji")
    globalAccountDataOf<InvitePermissionConfigEventContent>("m.invite_permission_config")
    globalAccountDataOf<KeyBackupEventContent>("m.key_backup")
    globalAccountDataOf<ImagePackRoomsEventContent>("m.image_pack.rooms")

    roomAccountDataOf<FullyReadEventContent>("m.fully_read")
    roomAccountDataOf<MarkedUnreadEventContent>("m.marked_unread")
    roomAccountDataOf<TagEventContent>("m.tag")

    @OptIn(MSC4193::class, MSC4143::class)
    rtcApplicationOf<CallRtcApplication.Slot, CallRtcApplication.Member>(CallRtcApplication.APPLICATION_TYPE)
    @OptIn(MSC4143::class) rtcEncryptionOf<PerMemberRtcEncryption>("org.matrix.msc4143.per_member")
    @OptIn(MSC4143::class) rtcEncryptionOf<PerMemberRtcEncryption>("m.per_member")
    // TODO remove Element flavor: livekit
    @OptIn(MSC4195::class, MSC4143::class) rtcTransportOf<LiveKitRtcTransport>("livekit")
    @OptIn(MSC4195::class, MSC4143::class) rtcTransportOf<LiveKitRtcTransport>("m.livekit")

    blockOf(TextContentBlock)
    blockOf(TopicContentBlock)
    @OptIn(MSC3644::class) blockOf(RelatesToContentBlock)
    @OptIn(MSC4095::class) blockOf(UrlPreviewsContentBlock)
}

val EventContentSerializerMappings.Companion.default
    get() = eventContentSerializerMappingsDefault

fun EventContentSerializerMappings.Companion.default(
    customMappings: EventContentSerializerMappings
): EventContentSerializerMappings = EventContentSerializerMappings.default + customMappings
