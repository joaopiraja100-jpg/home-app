package app.ourhome.shared.domain

import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** UUID version 7: starts with the time, so new records stay together in the database's indexes. */
@OptIn(ExperimentalUuidApi::class)
fun newId(createdAt: Instant): String = Uuid.generateV7NonMonotonicAt(createdAt).toString()
