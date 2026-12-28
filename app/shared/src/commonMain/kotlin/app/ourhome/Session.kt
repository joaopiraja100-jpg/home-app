package app.ourhome

import app.ourhome.homes.domain.Person
import app.ourhome.sync.domain.HomeApi

/** Who signed in on this phone, and the way to their home. */
class Session(
    val person: Person,
    val api: HomeApi,
)
