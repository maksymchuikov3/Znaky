package com.znaky.core.domain.exam

import com.znaky.core.model.ExamBlock
import com.znaky.core.model.LicenseCategory

/**
 * Format of the theory exam. Kept as data so a rule change at the service centre
 * means changing one value here, not hunting through the UI.
 */
data class ExamRules(
    val questionCount: Int,
    val durationSeconds: Int,
    /** Highest number of mistakes that still passes. */
    val maxMistakes: Int,
    /** How many questions each block contributes to a ticket. */
    val blockDistribution: Map<ExamBlock, Int>,
    /** One mistake too many ends the exam at once; otherwise every question is asked. */
    val endsOnMistakes: Boolean = true,
    /** Only a part of the real exam can be asked, so it is called a test, never an exam. */
    val partial: Boolean = false,
) {
    init {
        require(blockDistribution.values.sum() == questionCount) {
            "Block distribution must add up to $questionCount questions"
        }
    }

    val minCorrectToPass: Int get() = questionCount - maxMistakes

    companion object {
        /** Theory exam at a service centre of the MIA: 20 questions, 20 minutes, up to 2 mistakes. */
        val Default = ExamRules(
            questionCount = 20,
            durationSeconds = 20 * 60,
            maxMistakes = 2,
            blockDistribution = mapOf(
                ExamBlock.TRAFFIC_RULES to 10,
                ExamBlock.ROAD_SAFETY to 4,
                ExamBlock.VEHICLE to 4,
                ExamBlock.FIRST_AID to 2,
            ),
        )

        /**
         * Test for boat skippers in the format of their exam: 10 questions, 20 minutes, 7 right answers (order № 8 of the
         * Ministry of Infrastructure of 07.01.2023). The official list has no key, so the ticket draws only from the
         * questions whose answer is proven by a clause: no pilot charts, weather or first aid.
         */
        val Boat = ExamRules(
            questionCount = 10,
            durationSeconds = 20 * 60,
            maxMistakes = 3,
            blockDistribution = mapOf(ExamBlock.TRAFFIC_RULES to 10),
            endsOnMistakes = false,
            partial = true,
        )

        fun of(category: LicenseCategory): ExamRules = if (category.isWater) Boat else Default
    }
}
