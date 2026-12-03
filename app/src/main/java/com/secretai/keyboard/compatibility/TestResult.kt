package com.secretai.keyboard.compatibility

import kotlinx.serialization.Serializable

enum class TestStatus {
    ALLOWED,
    BLOCKED,
    NOT_TESTED,
    INCONCLUSIVE
}

@Serializable
data class TestRecord(
    val timestamp: Long,
    val androidVersion: String,
    val appVersion: String,
    val targetPackage: String,
    val testType: String,
    val status: TestStatus,
    val message: String
)
