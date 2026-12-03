package com.burnout.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Muscle(val svgGroup: String, val displayName: String) {
    CHEST("Chest", "Chest"),
    LATS("Lats", "Lats"),
    TRAPS("Traps", "Traps"),
    LOWER_BACK("Lower_Back", "Lower Back"),
    UPPER_BACK("Upper_Back", "Upper Back"),
    DELTS("Delts", "Delts"),
    DELTOIDS_POSTERIOR("Deltoids_Posterior", "Rear Delts"),
    BICEPS("Biceps", "Biceps"),
    TRICEPS("Triceps", "Triceps"),
    FOREARMS("Forearms", "Forearms"),
    FOREARMS_BACK("Forearms_Back", "Forearms Back"),
    QUADS("Quads", "Quadriceps"),
    HAMSTRINGS("Hamstrings", "Hamstrings"),
    ADDUCTORS("Adductors", "Adductors"),
    ABDUCTORS("Abductors", "Abductors"),
    CALVES("Calves", "Calves"),
    TIBIALIS("Tibialis", "Tibialis"),
    GLUTES("Glutes", "Glutes"),
    ABS("Abs", "Abs"),
    OBLIQUES("Obliques", "Obliques")
}
