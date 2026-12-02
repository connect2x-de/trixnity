package de.connect2x.trixnity.client.store.repository.exposed

import de.connect2x.trixnity.client.store.KeyChainLink
import de.connect2x.trixnity.client.store.repository.KeyChainLinkRepository
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.keys.Key
import de.connect2x.trixnity.utils.ReadTransaction
import de.connect2x.trixnity.utils.WriteTransaction
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toSet
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.deleteAll
import org.jetbrains.exposed.v1.r2dbc.deleteWhere
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.upsert

internal object ExposedKeyChainLink : Table("key_chain_link") {
    val signingUserId = varchar("signing_user_id", length = 128)
    val signingKeyId = varchar("signing_key_id", length = 128)
    val signingKeyValue = varchar("signing_key_value", length = 128)
    val signedUserId = varchar("signed_user_id", length = 128)
    val signedKeyId = varchar("signed_key_id", length = 128)
    val signedKeyValue = varchar("signed_key_value", length = 128)
    override val primaryKey =
        PrimaryKey(signingUserId, signingKeyId, signingKeyValue, signedUserId, signedKeyId, signedKeyValue)

    init {
        index(isUnique = false, signedUserId, signedKeyId, signedKeyValue)
    }
}

internal class ExposedKeyChainLinkRepository : KeyChainLinkRepository {
    context(transaction: WriteTransaction)
    override suspend fun save(keyChainLink: KeyChainLink) {
        ExposedKeyChainLink.upsert {
            it[signingUserId] = keyChainLink.signingUserId.full
            it[signingKeyId] = keyChainLink.signingKey.id ?: ""
            it[signingKeyValue] = keyChainLink.signingKey.value.value
            it[signedUserId] = keyChainLink.signedUserId.full
            it[signedKeyId] = keyChainLink.signedKey.id ?: ""
            it[signedKeyValue] = keyChainLink.signedKey.value.value
        }
    }

    context(transaction: ReadTransaction)
    override suspend fun getBySigningKey(signingUserId: UserId, signingKey: Key.Ed25519Key): Set<KeyChainLink> {
        return ExposedKeyChainLink.selectAll()
            .where {
                ExposedKeyChainLink.signingUserId.eq(signingUserId.full) and
                    ExposedKeyChainLink.signingKeyId.eq(signingKey.id ?: "") and
                    ExposedKeyChainLink.signingKeyValue.eq(signingKey.value.value)
            }
            .map {
                KeyChainLink(
                    signingUserId = UserId(it[ExposedKeyChainLink.signingUserId]),
                    signingKey =
                        Key.Ed25519Key(it[ExposedKeyChainLink.signingKeyId], it[ExposedKeyChainLink.signingKeyValue]),
                    signedUserId = UserId(it[ExposedKeyChainLink.signedUserId]),
                    signedKey =
                        Key.Ed25519Key(it[ExposedKeyChainLink.signedKeyId], it[ExposedKeyChainLink.signedKeyValue]),
                )
            }
            .toSet()
    }

    context(transaction: WriteTransaction)
    override suspend fun deleteBySignedKey(signedUserId: UserId, signedKey: Key.Ed25519Key) {
        ExposedKeyChainLink.deleteWhere {
            ExposedKeyChainLink.signedUserId.eq(signedUserId.full) and
                signedKeyId.eq(signedKey.id ?: "") and
                signedKeyValue.eq(signedKey.value.value)
        }
    }

    context(transaction: WriteTransaction)
    override suspend fun deleteAll() {
        ExposedKeyChainLink.deleteAll()
    }
}
