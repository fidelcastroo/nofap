package com.example.domain

data class RankTier(
    val minDays: Int,
    val maxDays: Int?,
    val title: String
)

/**
 * Single source of truth for Filiz rank progression.
 * Derived deterministically from currentStreak and never stored separately in Firestore.
 */
object RankSystem {

    val TIERS: List<RankTier> = listOf(
        RankTier(0, 0, "Yeni Tohum"),
        RankTier(1, 2, "İlk Kıvılcım"),
        RankTier(3, 6, "Uyanan Filiz"),
        RankTier(7, 13, "Genç Dal"),
        RankTier(14, 29, "Kök Salan"),
        RankTier(30, 44, "Çelik Gövde"),
        RankTier(45, 59, "Güçlü Çınar"),
        RankTier(60, 89, "Yıkılmaz Titan"),
        RankTier(90, 179, "Zirve Muhafızı"),
        RankTier(180, 364, "Efsanevi Meşe"),
        RankTier(365, null, "Ölümsüz Çınar")
    )

    fun rankForStreak(currentStreak: Int): RankTier {
        val safe = currentStreak.coerceAtLeast(0)
        return TIERS.lastOrNull { safe >= it.minDays } ?: TIERS.first()
    }

    fun rankTitleForStreak(currentStreak: Int): String = rankForStreak(currentStreak).title
}
