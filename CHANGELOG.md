# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html)

## [Unreleased]

### Added

### Changed

### Deprecated

### Removed

### Fixed

### Security

## 5.13.0

### Added

- Support MSC4095 bundled URL previews
- Added `UserService.getLastKnownPresence` to observe the latest stored presence report
- `MediaService.isMediaCached`, `MediaService.isEncryptedMediaCached` and `MediaService.isThumbnailCached` to check
  whether media is stored locally without downloading it.
- `FileBasedInfoWithThumbnail` as a shared interface for the thumbnail fields of `FileInfo`, `ImageInfo` and
  `VideoInfo`.

### Changed

- Added missing indexes and fixed primary key ordering for exposed and room databases. Room does auto migrations.
  Exposed based databases may need manual migrations!
- Integration test speedup

### Fixed

- Set a distinct Android namespace for `trixnity-client-media-okio`
- Made the `trixnity-vodozemac-binaries` archive tasks compatible with the configuration cache
- Re-enabled debug builds of `trixnity-vodozemac-binaries`, which are needed for Android tests
- Close registered AutoCloseable singletons on explicit MatrixClient shutdown

## 5.12.2

### Changed

- Removed `MatrixClientConfiguration.storeTimelineEventContentUnencrypted`, because there is no use case in skip storing
  the decryption result while the key lies next to it.

### Fixed

- Fixed wrong transaction scope on chunking
- Only update keys for 25 user ids in parallel
- Fixed concurrency issue leading to stuck timeline loading
- Fixed race condition in bootstrap process

### Security

- Addressed critical Trivy findings.

## 5.12.1

### Fixed

- Isolate the Yarn cache per CI job
- Fixed `getTimelineEvent` does not emit decryption error when called in parallel

## 5.12.0

### Added

- Introduced `CustomEventContentSerializerMappings` to register custom event types in the DI
- Added `RoomKeyWithheldEventContent`
- Store and use withheld inbound megolm keys
- Added `excludeUntrustedDevices` feature flag (enabled by default) to exclude non-cross-signed devices from encrypted
  to-device messages and send `m.room_key.withheld` (`m.unverified`) for untrusted devices

### Changed

- Report media transfer progress through callbacks in `MediaApiClient` and `MediaService`.
- Changed `RoomEventEncryptionService::decrypt` to return a `Flow` and retry decryption on missing or withheld keys
- Replaced `OlmEncryptionService.EncryptOlmError.DehydratedDeviceNotCrossSigned` with
  `DeviceNotTrusted(trustLevel, dehydrated)` and allow to reject untrusted devices (`Blocked`, `Invalid`, `Unknown`)
  during Olm encryption

### Deprecated

- `Flow<TimelineEvent?>.firstWithContent()` and replaced with `Flow<TimelineEvent?>.firstWithKeys()`

### Fixed

- Fix `retryFlow` did loop instead of following existing flow-function behavior

## 5.11.1

### Added

- Add `MatrixUri` and related utils
- Add `MxcUri` and related utils
- Support MSC4027 custom image reaction shortcodes and sending helpers
- Add support for additionally deserializing `ImagePackEventContent` by type `im.ponies.room_emotes`

### Changed

- Tighten `RoomId.isReasonable()` localpart validation; use `isValid()` for broad legacy ID support.
- Unexpected exceptions are now bubbled up in `MatrixClient` and `MatrixClientServerApiClient` as per expected
  structured concurrency rules
- New sticky event implementation for better reliability regarding decryption, replacements and redactions
- Moved `MatrixClientServerApiClientFactory` into the DI
- Update libvodozemac to 0.2.0

### Fixed

- Fix Kotlin/JS validation of legacy room/event IDs and server names with IPv4-like prefixes
- Crypto drivers leaking `OlmLibraryException` and `VodozemacException` by consistently wrapping them into
  `CryptoDriverException`
- Fix OPFS media downloads hanging when encrypted downloads exceed their size limit or fail hash validation
- Wait for client completion before closing the Room database
- Fix verification and Olm session creation on homeservers omitting `failures` in key upload/claim responses

## 5.10.1

### Changed

- Chunk transactions to prevent too big transactions

## 5.10.0

### Added

- Support room repositories in web
- Content block `relatesTo` for extensible events
- Support Matrix 1.19
- Allow to get all valid sticky events
- Added RtcService
- Added RtcSlotMembership and per member encryption

### Changed

- Update from room to room3
- Made Capability.DelayedEvents fields mandatory as per MSC4140
- Deduplicate saving state events
- Getting a sticky event doesn't exposed internal data structure anymore
- Remove messages with duplicate annotation send error from outbox
- Allow "redaction" and serialization for sticky events
- Add current Element flavor of MSC4143, MSC4196 and MSC4195 (multiple times)
- Update MSC4354, MSC4143, MSC4195 and MSC4196

### Removed

- Removed ability to send sticky state events as per MSC4354

### Fixed

- Chunk receipts to reduce the transaction duration
- Sticky events expiration checked in a loop now to prevent wrong calculations on CPU standby

## 5.9.2

### Fixed

- Set empty instead of null displayname and avatarUrl when deleting profile fields in old Matrix specs
- Outbox did not retry on network error
- Secrets were accidentally removed

## 5.9.1

### Fixed

- Fixed EventContentSerializerMappings.default fails on Wasm runtime

## 5.9.0

### Added

- Support MSC4140 (Cancellable delayed events)
- Added events and endpoints for MSC4195 (LiveKit Transport for MatrixRTC)
- Added events and endpoints for MSC4196 (Voice and video calling application for MatrixRTC)

### Changed

- Updated MSC4143 (MatrixRTC) events and endpoints

### Removed

- Removed experimental sticky duration from outbox

### Fixed

- Finish cache (especially ConcurrentObservableMap) updates on cancellation to prevent the cache gets out of sync with
  the database

## 5.8.1

### Fixed

- Use manually signed own device keys when stored keys do not contain signatures due to the json bug fixed in 5.8.0

## 5.8.0

### Changed

- Refactored E2EE to be more clean, testable and support clearly scoped database transactions
- Refactored database transaction management to be more clean and safe

### Fixed

- Fixed E2EE bug, where a network error can prevent sending outbound megolm sessions
- Fixed E2EE bug, where possibly new outbound megolm session are created without a need
- Fixed serializing of Signed object may not contain signatures when signedRaw is present
- Fixed key backup upload reacting to key backup version changes
- Fixed MatrixClient::closeSuspending not waiting for ApiClient
- When server does not support profile fields, delete displayname and avatarurl by setting it to null instead of empty
  string
- Fixed wrong endpoint used when `MatrixClient::deleteProfileField` is used in old specs

## 5.7.1

### Added

- `expectedSize` parameter to `MediaService` download functions

### Changed

- bump c2x-settings-plugin version

### Deprecated

- `MediaService`: `getMedia`, `getEncryptedMedia` and `getThumbnail` without required `expectedSize` parameter

### Fixed

- Fixed when a RoomState or RoomUser was based on a stripped event, loading members did not replace them
- Fixed check when re-authenticating in `MatrixClient::create`

## 5.7.0

### Added

- Added automatic cleanup of media, when canceling outbox message
- Added UriExtractor to `EventContentMediaMappings` (previously `OutboxMessageMediaUploaderMappings`)
- download size limit for media service methods

### Changed

- Renamed `OutboxMessageMediaUploaderMappings` and related classes to `EventContentMediaMappings`
- Updated to Kotlin 2.3.21
- Migrate to build-logic
- Update c2x-conventions to support fine grained dependency configuration
- Use withAndroidLibrary from c2x-conventions
- Update c2x-conventions
- Use internal mac arm gitlab runner

### Deprecated

- `SignedPersistentDataUnit<T>` type alias
- `SignedPersistentStateDataUnit<T>` type alias
- `SignedPersistentMessageDataUnit<T>` type alias
- `MediaService`: `getMedia`, `getEncryptedMedia` and `getThumbnail` without required `maxSize` parameter

### Fixed

- Fixed getTimelineEventReactionAggregation to also check if reaction has ReactionEventContent
- Fixed grammar in Timeline logging
- Fixed logout not enforced when refresh token expired (due to non-spec compliant homeserver)
- Fixed c2x-conventions update requiring GitLab token
- Fixed display name computation: `otherUsersCount` counts everyone excluding us and heroes of the room

### Security

- prevent resource exhaustion risk by adding download limit parameters to `MediaService`

## 5.6.0

### Added

- Added MatrixClient::deleteProfileField
- Added update loop for own profile data
- Support Matrix 1.18

### Changed

- Updated to Lognity 2.1.0

### Fixed

- Fix appservice registration to send the login `type` as a string when `isAppservice` is true
- Removed unnecessary println
- Fix that a network exception while encrypting an event could lead to a sendError in the outbox
- Fixed a cache race where an old database value could be reloaded into the cache during deletion, causing a deleted
  value to remain cached.

## 5.5.2

### Fixed

- Fix missing transaction when redacting sticky event

## 5.5.1

### Added

- Added setPresence argument to NotificationService's processPending

### Changed

- Made an API internal, that was not intended to be public.

### Fixed

- Skip notification processing when no read receipt is set
- Restart notification processing for a room when the read receipt event is in a future sync

## 5.5.0

### Added

- Added MSC4354 sticky event support
- Allow for setting the `login_hint` query-parameter for OAuth2 login requests

### Changed

- Commonized PlatformMedia.TemporaryFile
- Wrapped forget room in a transaction and make it NonCancellable

### Fixed

- Room not being marked as unread properly, when notifications for a room are turned off
- Remove notifications of upgraded rooms
- Draft removal could lead to infinite waiting when no drafts were to be deleted

## 5.4.0

### Added

- Added draftMessages to RoomService
- Automatically join upgraded rooms when using timeline APIs

### Fixed

- Join without via parameter (e.g. for invites)
- Fixed sync is blocked by room upgrade joins (possible rate limited)
- Outbox retries not working
- Exceptions, that are not MatrixServerExceptions being treated as such

## 5.3.1

### Fixed

- Downgrade lognity due to performance regression and bugs

## 5.3.0

### Added

- Added MSC4143 typed event content for `m.rtc.slot` and `m.rtc.member` with stable/unstable mappings

### Changed

- Skip unnecessary notification updates for redaction if the original notification does not exist.
- Allow overriding existing mappings in EventContentSerializerMappings by type String.
- Updated dependencies

## 5.2.0

### Added

- Kotlin/WasmJs Support

### Changed

- Implement IndexedDB Repositories without juullabs indexeddb

### Removed

- Completely remove juullabs dependency

### Fixed

- Fixed `DirectRoomEventHandler` processing multiple membership events for the same room and user in a single batch

## 5.1.2

### Changed

- Update vodozemac bindings to 0.1.3

## 5.1.1

### Added

### Changed

- Delete old notification state when everything is processed and read
- Internal: Added the Kotlin abi checker to the CI
- Update Kotlin to 2.3.10

## 5.1.0

### Added

- Added missing animated parameter in MediaService.getThumbnail
- Added NotificationService::isUnread calculation

### Changed

- Updated notification calculation

## 5.0.4

### Changed

- Update sync filter when EventContentSerializerMappings change

### Fixed

- Fixed database migration to Matrix 1.16 profiles

## 5.0.3

### Fixed

- Fixed usage of stateAfter in room list and notification calculations

## 5.0.2

### Changed

- Upgrade dependencies including Lognity to re-allow Android API level 24

## 5.0.1

### Fixed

- Fixed serialization of unknown event content blocks failed

## 5.0.0

### Added

- Add Migration interface to run repository migrations registered in DI
- Add new module trixnity-crypto-driver to allow for multiple crypto implementations (libolm, vodozemac, ...)
- Add new module trixnity-crypto-driver-libolm for a driver based on libolm
- Add new module trixnity-crypto-driver-vodozemac for a driver based on vodozemac
- Add extensible authentication including OAuth2 support
- Completely new NotificationService
- Support for Matrix 1.14, 1.15, 1.16, 1.17
- Support extensible events
- Check IndexedDB Schema with Tests
- Support dehydrated devices as specified in MSC3814 additionally to the already existing compatibility mode for libolm

### Changed

- Moved from net.folivo to de.connect2x
- New API for creating a MatrixCLient
- Bump Dependencies
- Implement IndexedDBMediaStore without juullabs indexeddb
- Various refactorings, code cleanups and improvements
- Migrate from kotlin-logging to lognity
- Internal: Use c2x conventions for configuration and publishing

### Removed

- Remove trixnity-applicationservice due to lack of usage and support

### Fixed

- Fixed cache timing issues (full or mapping cache)
- Fixed cache cancellation issues (full or mapping cache)
- Fix joining upgraded room, when not invited to it

## 4.22.7

### Fixed

- Fixed cache timing issues (full or mapping cache)
- Fixed cache cancellation issues (full or mapping cache)

## 4.22.6

### Fixed

- Fixed cache did invalidate entry, because subscriptions were increased too late (full or mapping cache)

## 4.22.5

### Added

### Changed

- Bump versions

### Deprecated

### Removed

### Fixed

- Fixed cache did not persist values when there were no cache entry but subscribers for an index (very rare case)
- Fix dokka documentation generation
- retryFlow now correctly retries on catching a Throwable

## 4.22.4

### Changed

- Retry rehydrate or dehydrate device on network issues
- Dehydrate device on second bootstrap
- Dehydrate device when missing or untrusted

### Fixed

- Fix crash when parsing plain IP to reference

## 4.22.3

### Added

- Added inceptionYear based on LICENSE file and developer name tag for developers in POM to allow Gradle plugins like
  gradle-license-plugin or aboutLibraries to automatically fetch the correct Copyright information.
- Add support for non suspend sha256 hashing

### Changed

- Delete read receipts on non-join
- Use kotlin Unpadded Base64 instead of ktor
- Don't close DI, because garbage collector can handle it

### Fixed

- Fixed that FullRepositoryObservableCacheIndex may forget fully loaded state
- One more updateOutdatedKeys in bootstrap to be sure, that keys are present

## 4.22.2

### Fixed

- Fixed custom events not correctly (de)serialized in Sync.Response

## 4.22.1

### Changed

- Readded Room::unreadMessageCount until NotificationService is updated

### Fixed

- Fixed Room::isUnread and Room::name calculation

## 4.22.0

### Added

- Introduce TimelineEvent::mergedEvent

### Changed

- Internal: refactor out subcomponents
- Replace relation in TimelineEvent::content to match the specified value (needed a breaking change in
  MessageEventContent)
- Less database read operations on room list updates

## 4.21.1

### Added

- Added support for blurhash (MSC2448)

### Fixed

- Always calculate room displayname

## 4.21.0

### Added

- Add missing unread_thread_notifications in sync
- Add Room.isUnread with exact calculation depending on read markers

### Fixed

- Fix OOM during initial sync due to sync response parsing
- Fix DNS regex
- Fixed issues with Reference/Link parsing

## 4.20.0

### Fixed

- Fix OOM gradle dependencies tasks

### Security

- Support room version 12

## 4.19.0

### Changed

- Move remaining link matching and filtering functions from trixnity-messenger
- Refactor Mentions (now named References) and made MatrixRegex internal
- Upgrade olm binaries to support Android 16 KB page size
- Improved membership power level calculations

### Fixed

- Do not suspend infinitely LoadMembersService on MatrixServerException
- Fix withReentrantLock did not use unique context
- Check for permissions when sending an event
- Fix wrong effectless filter for timeline gap filling

## 4.18.0

### Changed

- New mention matcher & parser (small API break in MatrixRegex and Mentions, removing `match` and `label`)

### Fixed

- Fix Verification getting stuck

## 4.17.1

### Fixed

- Use json for /messages filter instead of filter id

## 4.17.0

### Added

- Added exponential retry for sync loop

### Changed

- Use event filter when filling timeline gaps
- Retry operations are not stopped when sync is not running

### Deprecated

- Deprecated old RoomId scheme (MSC4291)

### Fixed

- Fixed timing issue in verification
- Fixed timing issue when creating dehydrated devices
- Fixed timing issue when fetching own device keys directly after login
- Fixed bug, that sending an OutboxMessage into an unknown room leads to an outbox deadlock

## 4.16.9

### Changed

- Added tests
- Introduced `MatrixClient::closeSuspending`
- Introduced `MatrixClientServerApiClient::closeSuspending`
- Update Android target SDK to 36

## 4.16.8

### Changed

- Add force argument to `ForgetRoomService` and optional argument to forgetRoom in `RoomService`

### Fixed

- Fix bug that two MatrixClients are created

## 4.16.7

### Added

### Changed

- Downgrade Kotlin and Ktor

### Deprecated

### Removed

### Fixed

- Only add rollback action on cache value update

## 4.16.6

### Changed

- Only sync supported events (registered in EventContentSerializerMappings)
- Upgrade dependencies

### Fixed

- Prevent that the store and cache get out of sync on a CancellationException

## 4.16.5

### Fixed

- Fixed wrong mac encoding
- Fix exception leaks in ClassicMatrixAuthProvider
- Fix edge cases, where client is logged out accidentally when using a refresh token
- Fix failed device rehydration should not prevent device hydration
- Fix device dehydration should wait for matching self-signing public key

## 4.16.4

### Changed

- Expose list of active user verifications to allow checking if a verification with a user is in progress

### Fixed

- Fix inbound megolm session from dehydrated device not used when a session is already present

## 4.16.3

### Fixed

- Fix another timing issue when creating dehydrated device

## 4.16.2

### Changed

- Internal: add remote caching

### Fixed

- User verification with user we have no direct room with, always creates an encrypted, trusted private, direct room
- Fix timing issue when creating dehydrated device
- Fix that olm sessions from dehydrated device must not be stored
- Fix race condition where the cache does no rollback, when no explicit transaction has been opened

## 4.16.1

### Fixed

- Fix refresh token not being reused when no new is given

## 4.16.0

### Added

- Support Matrix 1.13
- Persist user presence in database
- Forget rooms the user has never joined
- Memory caching for media (when used via `PlatformMedia::toByteArray`)

### Deprecated

- `MatrixClient` creation via `mediaStore` has been changed to `mediaStoreModule`.

### Fixed

- Fix outdated keys not updated on accounts with only on room and invite state

## 4.15.3

### Added

- Added experimental dehydrated devices

### Changed

- Keep isDirect for room with membership leave or ban
- Keep avatarUrl for room with membership leave or ban

### Fixed

- Fix verify of unknown signed json

## 4.15.2

### Changed

- Mostly switch to kotlin test
- When creating Timeline, roomId is used in the init block. This is less error-prone, when working with upgraded rooms

### Deprecated

- Deprecate creating Timeline with roomId

### Removed

- Remove Kotest Runner from most projects
- Removed `@ForceJson` annotation

### Fixed

- Fixed bug, where Media with Content Type Application/Json cannot be downloaded.
- Fix user verification request going into direct rooms, that the other user left
- Fix is direct computation of invitations not triggered on sync
- Only one user should start verification, even if multiple users try to start it

## 4.15.1

### Changed

- Close DI on close

### Fixed

- Upgraded rooms were not filtered when membership LEAVE

## 4.15.0

### Changed

- Allow to remove pusher

## 4.14.4

### Changed

- Restart sync loop when settings change

### Fixed

- fix equality for CrossSignedDeviceVerification in kotlin/js
- Cancel syncOnce subscriber when sync loop is stopped

## 4.14.3

### Fixed

- Fix UIA handling when refresh token is enabled

## 4.14.2

### Changed

- Upgrade dependencies

## 4.14.1

### Fixed

- Fixed MatrixClientServerApiClientFactory ignore parameter

## 4.14.0

### Added

- Matrix 1.11 Federation-Client support

### Changed

- Changed sync loop to allow for once-syncs in between

### Fixed

- Fix redacted messages not being correctly processed during sync

## 4.13.5

### Changed

- Sync filter includeLeave is true, when deleteOnLeave is disabled

## 4.13.4

### Added

- Test coverage in GitLab
- Added AuthenticationRequest.Unknown

### Fixed

- Do not remove cache entry again if null

## 4.13.3

### Added

- Extract notifications from a single sync
- Expose base clients

### Fixed

- Fix check for too many olm inbound sessions

## 4.13.2

### Added

- `RoomMessageEventContent` should have `type`

### Changed

- revert changes to KeyedMutex handling

### Fixed

- Removed replace TimelineEvents content by outbox content to prevent upload:// uris in TimelineEvent

## 4.13.1

### Changed

- Improved typing of keys to prevent future signing errors

### Fixed

- Fixed wrong signing of one time keys leading to unencryptable messages

## 4.13.0

### Added

- Event content types for VOIP.

### Changed

- `AccessTokenAuthenticationFunction` now allows servers to set `soft_logout`.

### Removed

- Removed thumbnail creation support (via korge), which never worked reliable.

### Fixed

- Ignore status code for onLogout callback check.
- Logout and LogoutAll should send empty request body.

## 4.12.3

### Added

- Possibility to configure a MatrixClientServerApiClient via MatrixClientConfiguration.

### Fixed

- Send access token to endpoints when server wants to.
- Redacted TimelineEvent should not be replaced by edits.
- Fix error enumerating account registration flows.

## 4.12.2

### Fixed

- Fix ConcurrentModificationException on cache removal.

## 4.12.1

### Fixed

- Fixed use authentication with `GetMediaConfigLegacy`.
- Fixed use authentication with `GetPublicRooms`.

## 4.12.0

### Added

- Reset unread marker on sending own message.
- Expose member counts for Room.
- Allow to init Timeline without explicitly cancel load.
- Allow to listen to state changes in Timeline.
- Rollback of cache on failed transactions additionally to database rollback.
- Support for refresh tokens.

### Changed

- Upgrade dependencies.
- Parameter `from` in `RoomsApiClient::getHierarchy` is nullable.
- Parameter `from` in `RoomsApiClient::getRelations*` is nullable.
- Performance improvements in cache: Skip cache, when an entry is not subscribed by anyone.
- Performance improvements in cache: Don't start coroutine for each cache entry and instead invalidate cache in loop.
- Account for thumbnail file size in upload progress for files, images and videos

### Removed

- Removed Realm repository implementation as it is currently not actively maintained and does not work with current
  Kotlin versions.

### Fixed

- Fixed Androidx Room repository implementation.
- Fixed edge-case, where a one time key is published twice and blocks sync processing.
- Fixed race condition in cache, when cache is skipped.
- Timeline::init returns removed elements in TimelineStateChange.

## 4.11.2

### Fixed

- Fix message replacements not redacted.

## 4.11.1

### Fixed

- Fixed bug where own device keys are removed when leaving all rooms.
- Don't fail when setting read marker fails in outbox.
- Fix outbox may filter elements from cache, that are initial null.

## 4.11.0

### Added

- Allow to create temporary files from media.

### Changed

- Use Blob in media-indexeddb.

### Fixed

- Fixed OPFS streams not closed.
- Catch more MediaStore exceptions.

## 4.10.0

### Added

- Log rate limits.
- Allow to drop elements from `Timeline` to support infinite timelines.

### Changed

- Close HttpClient on stop ().
- Allow to configure HttpClientEngine. This allows to reuse it, which spares a lot of resources when spawning many
  clients.
- Upgrade to Ktor 3
- Upgrade to Kotlin 2.0.21
- More flexible module definitions.

## 4.9.2

### Added

- Log cache statistics to find possibly memory leaks

### Fixed

- Fixed memory leak in cache due not cancelled coroutines

## 4.9.1

### Fixed

- Fix media config fetching when Matrix server does not support 1.11

## 4.9.0

### Added

- Support Matrix 1.12
- Generic return type for downloads in MediaApiClient

### Changed

- internal: Upgrade dependencies

### Fixed

- Don't send content type when there is no body.
- Fixed blocking outbox.

## 4.8.1

### Fixed

- Deprecated modules never loaded

## 4.8.0

### Added

- Add utils for converting between Input-/OutputStream and ByteArrayFlow
- Add extensions for creating ByteArrayFlow from ByteBuffer
- Check server media config before uploading any media.

### Changed

- Support files larger than 2.1GB
- Outbox API returns a sorted list
- Keep transaction id for redacted messages
- internal: new Docker images
- updated openssl and libolm (prepare Android 15 support)

### Deprecated

- `modules` replaced by `modulesFactory`

### Fixed

- Delete outbox on room forget
- Missing schema version in Realm prevented automatic migrations

## 4.7.3

### Added

- Add `via` parameter on join and knock requests (MSC4156)

### Changed

- Don't decrypt events when searching for one via `getTimelineEvent`
- Reaction aggregation now exposes the entire timeline event for each reaction, not just the user id
- internal: upgrade Dockerfile (use Adoptium Temurin JDK) and install binutils, fakeroot, flatpak and rpm for compose
  multiplatform

### Deprecated

- Deprecate `server_name` query parameter on join and knock requests in favour of `via` (MSC4156)

### Fixed

- Incorrect handling of reaction redactions and reactions

## 4.7.2

### Changed

- internal: Simplify RoomListHandler

### Fixed

- Corrected an issue deserializing message relationships for annotations
- Deadlock in Timeline loading

## 4.7.1

### Fixed

- Remove own userId from heroes in room name
- Fix server versions not received leading to stuck media downloads

## 4.7.0

### Added

- Add AuthenticationApiClient.getSsoUrl
- Support for Matrix 1.11

### Changed

- Upgraded Kotlin to 2.0.10
- Simplify room name calculation
- internal: precompiled gradle plugins
- Update ErrorResponse to contain non-nullable `error` field

### Deprecated

- AbortSendMessage -> cancelSendMessage

### Removed

- Not usable SSO endpoints in AuthenticationApiClient

### Fixed

- Wrong room name calculation when homeserver does not send complete room summary

## 4.6.2

### Added

- Allow message sending to be cancelled while the message is sent

### Fixed

- if already created a recovery olm session recently, skip creating a new one
- fixed typo in url of GetHierarchy

## 4.6.1

### Changed

- smaller transaction scope on gap filling
- optimized cache to update cache value before persisting into database

### Fixed

- don't encode mimeType null

## 4.6.0

### Changed

- cleaned up `MatrixRegex`
- upgrade gradle to 8.9
- close Okio streams by default
- Make `refresh_token` required
  on [/_matrix/client/v3/refresh](https://spec.matrix.org/v1.11/client-server-api/#post_matrixclientv3refresh).
- [/_matrix/client/v3/register/available](https://spec.matrix.org/v1.11/client-server-api/#get_matrixclientv3registeravailable)
  returns the correct json body on 200.
- Allow to have individual timeouts when calling `getTimelineEvent` in parallel. Previously the first one calling
  defined the timeouts.

### Fixed

- parsing and scanning of mentions
- fixed wrong calculation of canLoadBefore and canLoadAfter in Timeline, when room with upgrades is used
- close JavaScript streams correctly

## 4.5.1

### Changed

- move gradle locks to CI

### Fixed

- fix wrong AES counter increase in Browser

## 4.5.0

### Added

- added Kotlin Multiplatform support to client-repositories-room (JVM based targets for now, Native will be enabled,
  when more stable)

### Changed

- revert: don't filter in load members
- update dependencies (including Kotlin 2.0.0)
- updated AndroidX Room (to an alpha version!)

### Deprecated

### Removed

- Removed Realm repository implementation as it is currently not actively maintained and does not work with current
  Kotlin versions.

### Fixed

### Security

## 4.4.0

### Added

- Streaming support of Media in Kotlin Browser target. This means, that for AES-CTR-256 and SHA-256 media is not loaded
  completely into memory anymore and instead processed sequentially.
- added `trixnity-client-media-opfs`, which implements a store with Origin private file system.

### Changed

- don't filter in load members

### Fixed

- fix download on missing file
- never remove own keys from key tracking, when server says to
- fix typo in encrypted file content

## 4.3.12

### Changed

- only decrypt when decryptionTimeout is larger than ZERO
