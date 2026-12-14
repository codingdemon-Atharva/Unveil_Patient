package com.example.unveilpatient.ai.model

enum class FeedbackRating {
    HELPFUL,
    NOT_RELEVANT,
    INCORRECT,
    NEEDS_CLARIFICATION
}

data class AiFeedback(
    val insightId: String,
    val rating: FeedbackRating,
    val correctionNote: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
