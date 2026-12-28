package com.moneytrack.features.savings.domain

data class SavingsProgress(val current: Long, val target: Long) {
    val percentage: Double get() = if (target <= 0) 0.0 else current * 100.0 / target
    val isAchieved: Boolean get() = target > 0 && current >= target
    val remaining: Long get() = (target - current).coerceAtLeast(0)

    companion object {
        /** Milestone tertinggi (25/50/75/100) yang baru saja dilewati, atau null. */
        fun crossedMilestone(before: Long, after: Long, target: Long): Int? {
            val old = SavingsProgress(before, target).percentage
            val new = SavingsProgress(after, target).percentage
            return listOf(100, 75, 50, 25).firstOrNull { old < it && new >= it }
        }
    }
}
