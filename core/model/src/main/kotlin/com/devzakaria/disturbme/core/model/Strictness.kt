package com.devzakaria.disturbme.core.model

import kotlinx.serialization.Serializable

/** How hard a rule is to dismiss. See the strictness table in the feature plan. */
@Serializable
enum class Strictness { EASY, NORMAL, STRICT }
