package com.example.domain

enum class BadgeCategory {
    STREAK,
    URGE
}

data class BadgeDefinition(
    val id: String,
    val title: String,
    val requirementLabel: String,
    val category: BadgeCategory,
    val threshold: Int
)

data class BadgeStatus(
    val definition: BadgeDefinition,
    val isUnlocked: Boolean,
    val unlockedDateIso: String?,
    val currentValue: Int,
    val remaining: Int
)

data class RecoveryPhase(
    val index: Int,
    val rangeLabel: String,
    val title: String,
    val summary: String,
    val commonTriggers: String,
    val routineAdvice: String
)

object BadgesAndPhases {

    val STREAK_BADGES: List<BadgeDefinition> = listOf(
        BadgeDefinition("streak_1", "1. Gün", "1 temiz gün", BadgeCategory.STREAK, 1),
        BadgeDefinition("streak_3", "3. Gün", "3 temiz gün", BadgeCategory.STREAK, 3),
        BadgeDefinition("streak_7", "7. Gün", "7 temiz gün", BadgeCategory.STREAK, 7),
        BadgeDefinition("streak_14", "14. Gün", "14 temiz gün", BadgeCategory.STREAK, 14),
        BadgeDefinition("streak_30", "30. Gün", "30 temiz gün", BadgeCategory.STREAK, 30),
        BadgeDefinition("streak_45", "45. Gün", "45 temiz gün", BadgeCategory.STREAK, 45),
        BadgeDefinition("streak_60", "60. Gün", "60 temiz gün", BadgeCategory.STREAK, 60),
        BadgeDefinition("streak_75", "75. Gün", "75 temiz gün", BadgeCategory.STREAK, 75),
        BadgeDefinition("streak_90", "90. Gün", "90 temiz gün", BadgeCategory.STREAK, 90),
        BadgeDefinition("streak_180", "180. Gün", "180 temiz gün", BadgeCategory.STREAK, 180),
        BadgeDefinition("streak_365", "365. Gün", "365 temiz gün", BadgeCategory.STREAK, 365)
    )

    val URGE_BADGES: List<BadgeDefinition> = listOf(
        BadgeDefinition("urge_1", "İlk Dürtü", "1 dürtü atlat", BadgeCategory.URGE, 1),
        BadgeDefinition("urge_10", "10 Dürtü", "10 dürtü atlat", BadgeCategory.URGE, 10),
        BadgeDefinition("urge_25", "25 Dürtü", "25 dürtü atlat", BadgeCategory.URGE, 25),
        BadgeDefinition("urge_50", "50 Dürtü", "50 dürtü atlat", BadgeCategory.URGE, 50)
    )

    val ALL_BADGES: List<BadgeDefinition> = STREAK_BADGES + URGE_BADGES

    private val PHASE_ZERO = RecoveryPhase(
        index = 0,
        rangeLabel = "Başlangıç",
        title = "1. Evreye Hazırlık",
        summary = "İlk temiz gününü tamamlayarak yeni rutininin temelini atabilirsin. Küçük ve net bir niyetle başlamak yeterlidir.",
        commonTriggers = "Gece geç saatte yatakta telefon kullanmak, can sıkıntısı, yalnızlık ve anlık stres.",
        routineAdvice = "Bugün için tek bir somut sınır belirle: telefonu uyumadan önce başka bir odaya bırakmak gibi."
    )

    val PHASES: List<RecoveryPhase> = listOf(
        RecoveryPhase(
            index = 1,
            rangeLabel = "1–7. gün",
            title = "İlk Sınırları Kurma",
            summary = "İlk hafta otomatik alışkanlık kalıplarını fark etme dönemidir. Dürtüler sık gelebilir ama her biri birkaç dakika içinde yükselip iner.",
            commonTriggers = "Eski saat rutinleri, yorgunluk, aniden boş kalmak ve sosyal medyada tetikleyici içerikler.",
            routineAdvice = "Dürtü geldiğinde ortam değiştir, 4-4-4 nefes döngüsünü tamamla ve telefonu yatağın uzağında şarj et."
        ),
        RecoveryPhase(
            index = 2,
            rangeLabel = "8–21. gün",
            title = "Ritim Oluşturma",
            summary = "Günlük kontrol alışkanlığı oturmaya başlar. Artık dürtüyü bastırmaktan çok onu önceden görüp yönlendirmek kolaylaşır.",
            commonTriggers = "Özgüven artışı sonrası 'sadece bir kez bakayım' düşüncesi ve geç saat ekran alışkanlığı.",
            routineAdvice = "Haftalık sabit uyku saati belirle ve zorlandığın saatlere 30 dakika önceden hatırlatıcı kur."
        ),
        RecoveryPhase(
            index = 3,
            rangeLabel = "22–45. gün",
            title = "Tetikleyici Yönetimi",
            summary = "Alışkanlık zinciri güçlendikçe duygusal tetikleyiciler (stres, öfke, hayal kırıklığı) daha görünür hale gelir.",
            commonTriggers = "Yoğun iş veya sınav stresi, uykusuzluk ve yalnız geçirilen hafta sonu akşamları.",
            routineAdvice = "Stres anlarında ekrana yönelmek yerine kısa yürüyüş, soğuk su veya birkaç dakikalık not yazma rutini uygula."
        ),
        RecoveryPhase(
            index = 4,
            rangeLabel = "46–75. gün",
            title = "Derinleştirme",
            summary = "Uzun seri kendi kendine güç üretmeye başlar. Enerjini yeni odak alanlarına, spora ve yüz yüze ilişkilere taşımak etkiyi artırır.",
            commonTriggers = "Aşırı rahatlama, rutin gevşemesi ve küçük tavizleri önemsiz görme.",
            routineAdvice = "Günlük niyetini haftalık hedeflere bağla ve kazanılmış serini korumak için basit akşam rutinini sürdür."
        ),
        RecoveryPhase(
            index = 5,
            rangeLabel = "76–90+ gün",
            title = "Kalıcı Denge",
            summary = "Artık odak yalnızca bir davranışı bırakmak değil, seçtiğin yaşam düzenini doğal biçimde korumaktır.",
            commonTriggers = "Büyük yaşam değişiklikleri, seyahat veya rutin dışı yoğun günler.",
            routineAdvice = "Aylık kısa bir değerlendirme yap, seni destekleyen alışkanlıkları sade tut ve zor dönemlerde destek ekranını açık tut."
        )
    )

    fun currentPhase(currentStreak: Int): RecoveryPhase = when {
        currentStreak <= 0 -> PHASE_ZERO
        currentStreak in 1..7 -> PHASES[0]
        currentStreak in 8..21 -> PHASES[1]
        currentStreak in 22..45 -> PHASES[2]
        currentStreak in 46..75 -> PHASES[3]
        else -> PHASES[4]
    }

    /**
     * Returns the next streak milestone (Day 0 -> 1. gün, Day 1..364 -> next, Day 365+ -> null).
     */
    fun nextStreakMilestone(currentStreak: Int): Pair<BadgeDefinition, Int>? {
        val next = STREAK_BADGES.firstOrNull { it.threshold > currentStreak } ?: return null
        return next to (next.threshold - currentStreak).coerceAtLeast(1)
    }

    /**
     * Computes newly unlocked badges WITHOUT re-locking previously earned badges on relapse.
     */
    fun evaluateNewBadges(
        currentStreak: Int,
        urgesOvercomeCount: Int,
        existingUnlocked: Map<String, String>,
        todayIso: String
    ): Pair<Map<String, String>, List<BadgeDefinition>> {
        val updated = existingUnlocked.toMutableMap()
        val newlyUnlocked = mutableListOf<BadgeDefinition>()
        for (badge in ALL_BADGES) {
            if (badge.id in updated) continue
            val value = when (badge.category) {
                BadgeCategory.STREAK -> currentStreak
                BadgeCategory.URGE -> urgesOvercomeCount
            }
            if (value >= badge.threshold) {
                updated[badge.id] = todayIso
                newlyUnlocked.add(badge)
            }
        }
        return updated to newlyUnlocked
    }

    fun buildBadgeStatuses(
        currentStreak: Int,
        longestStreak: Int,
        urgesOvercomeCount: Int,
        unlockedBadges: Map<String, String>
    ): List<BadgeStatus> {
        val effectiveBestStreak = maxOf(currentStreak, longestStreak)
        return ALL_BADGES.map { def ->
            val unlockedDate = unlockedBadges[def.id]
            val currentVal = when (def.category) {
                BadgeCategory.STREAK -> effectiveBestStreak
                BadgeCategory.URGE -> urgesOvercomeCount
            }
            val isUnlocked = unlockedDate != null
            val remaining = if (isUnlocked) 0 else (def.threshold - currentVal).coerceAtLeast(0)
            BadgeStatus(
                definition = def,
                isUnlocked = isUnlocked,
                unlockedDateIso = unlockedDate,
                currentValue = currentVal,
                remaining = remaining
            )
        }
    }
}
