package com.znaky.core.model

/**
 * A study topic, usually a section of the road rules (e.g. "12" for speed).
 * [number] is what the user sees; [id] is a stable key used for storage.
 */
data class Topic(
    val id: String,
    val number: String,
    val title: String,
    val block: ExamBlock,
    val questionCount: Int = 0,
)

/**
 * Whether learners of [category] study this topic. Topic ids carry their audience:
 * «mo-…» are the extra motorcycle topics (A, A1), «bt-…» the boat topics (BOAT),
 * every other topic belongs to the road programme that all driving categories share.
 */
fun Topic.isFor(category: LicenseCategory): Boolean = topicIsFor(id, category)

/** The same by the topic [id] alone. */
fun topicIsFor(id: String, category: LicenseCategory): Boolean = when {
    id.startsWith(BOAT_TOPIC_PREFIX) -> category.isWater
    id.startsWith(MOTO_TOPIC_PREFIX) -> category.isMoto
    id.startsWith(CATEGORY_TOPIC_PREFIX) -> category in categoryGroup(id.removePrefix(CATEGORY_TOPIC_PREFIX).substringBefore('-'))
    else -> !category.isWater
}

const val MOTO_TOPIC_PREFIX = "mo-"
const val BOAT_TOPIC_PREFIX = "bt-"

/**
 * Official sections 40–63: extra questions for one group of categories, «cat-<group>-<section>»
 * (group a = A1/A, b = B1/B, c = C1/C, d = D1/D, e = trailers, t = tractors).
 */
const val CATEGORY_TOPIC_PREFIX = "cat-"

private fun categoryGroup(group: String): Set<LicenseCategory> = when (group) {
    "a" -> setOf(LicenseCategory.A1, LicenseCategory.A)
    "b" -> setOf(LicenseCategory.B1, LicenseCategory.B)
    "c" -> setOf(LicenseCategory.C1, LicenseCategory.C)
    "d" -> setOf(LicenseCategory.D1, LicenseCategory.D)
    "e" -> setOf(LicenseCategory.BE, LicenseCategory.C1E, LicenseCategory.CE, LicenseCategory.D1E, LicenseCategory.DE)
    "t" -> setOf(LicenseCategory.T)
    else -> emptySet()
}
