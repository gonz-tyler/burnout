package com.burnout.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Equipment(val displayName: String) {
    BODYWEIGHT("Bodyweight"),
    FREE_WEIGHTS("Free Weights"),
    CABLE_MACHINE("Cable Machine"),
    PLATE_LOADED_MACHINE("Plate-Loaded Machine"),
    SMITH_MACHINE("Smith Machine"),
    BAND("Band")
}
