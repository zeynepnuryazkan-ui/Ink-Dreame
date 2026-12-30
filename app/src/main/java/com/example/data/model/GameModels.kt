package com.example.data.model

import kotlin.math.min
import kotlin.math.roundToInt

enum class LiteraryBackground(
    val label: String,
    val description: String,
    val startMoney: Long,
    val startReputation: Int,
    val qualityBonus: Int
) {
    ROMANCI("Romancı", "Moda'da ilk romanını bitirmeye kararlı bağımsız yazar.", 9500L, 12, 8),
    SAIR("Şair & Denemeci", "Edebiyat dergilerinde tanınan lirik kalem.", 7500L, 20, 10),
    EDITOR("Eski Editör", "Yayınevi koridorlarını bilen, güçlü sektör bağlantılı.", 14000L, 28, 6),
    GAZETECI("Kültür Gazetecisi", "Geniş okur çevresi ve hızlı gözlem yeteneği.", 11500L, 22, 5)
}

enum class PublishingStage(
    val label: String,
    val shortLabel: String,
    val durationSec: Int,
    val description: String
) {
    DRAFT("Taslak Yazımı", "Taslak", 0, "Masana oturup bölümleri kaleme al."),
    BETA_READER("Beta Okur Turu", "Beta", 22, "İlk okurlar tempo ve karakter derinliğini inceliyor."),
    BOARD_REVIEW("Sinopsis & Yayın Kurulu", "Kurul", 26, "Yayınevi kurulu ticari ve edebi potansiyeli tartışıyor."),
    CONTRACT("Sözleşme Pazarlığı", "Sözleşme", 16, "Telif oranı, avans ve baskı hakları müzakere ediliyor."),
    EDITING("Redaksiyon & Son Okuma", "Redaksiyon", 24, "Editör dil, ritim ve noktalama düzeltmelerini tamamlıyor."),
    COVER_LAYOUT("Kapak & Mizanpaj", "Kapak", 22, "Sanat yönetmeni kapak tasarımı ve sayfa düzenini hazırlıyor."),
    PRINT_SPEC("Kâğıt & Cilt Seçimi", "Kâğıt", 14, "Enzo/İvory kâğıt, karton veya bez cilt ve tiraj belirlenir."),
    ISBN_BANDROL("ISBN & Bandrol", "Bandrol", 18, "Kültür ve Turizm Bakanlığı bandrol ve ISBN kaydı alınıyor."),
    PRINTING("Cağaloğlu Matbaası Baskı", "Matbaa", 30, "Ofset baskı, kırım ve ciltleme süreci işliyor."),
    PUBLISHED("Yayımlandı & Vitrinde", "Yayında", 0, "Kitapçı raflarında ve online vitrinde satışta.");

    fun nextStage(): PublishingStage? {
        val all = entries
        return if (ordinal + 1 < all.size) all[ordinal + 1] else null
    }
}

enum class PublisherMode(val label: String) {
    TRADITIONAL("Türk Yayınevi"),
    SELF("Kendi Yayınevim"),
    SIGNED_AUTHOR("İmzalı Yazarım")
}

enum class IstanbulDistrict(
    val title: String,
    val subtitle: String,
    val shortTitle: String,
    val accentHex: String,
    val groundHex: String
) {
    MODA_BAHARIYE(
        "Moda & Bahariye",
        "Sanat, Kahve & Edebiyat Sokakları",
        "Moda",
        "#A84A35",
        "#E5D8C0"
    ),
    KADIKOY_SAHIL(
        "Kadıköy Sahil",
        "Vapur İskelesi & Marmara Rıhtımı",
        "Sahil",
        "#2F6E7E",
        "#DDD2BD"
    ),
    CAGALOGLU(
        "Cağaloğlu",
        "Tarihi Basın & Matbaa Meydanı",
        "Cağaloğlu",
        "#6E3B33",
        "#CFC6B8"
    ),
    GALATA_KARAKOY(
        "Galata & Karaköy",
        "Kule, Sahaflar & Tramvay Hattı",
        "Galata",
        "#C99A4E",
        "#D8D2C5"
    )
}

fun districtAt(x: Float, z: Float): IstanbulDistrict = when {
    z < -18.5f -> IstanbulDistrict.GALATA_KARAKOY
    x >= 21f -> IstanbulDistrict.CAGALOGLU
    z >= 2.2f && x >= -31f && x < 21f -> IstanbulDistrict.KADIKOY_SAHIL
    else -> IstanbulDistrict.MODA_BAHARIYE
}

enum class VenueId(
    val title: String,
    val subtitle: String,
    val district: IstanbulDistrict,
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val roofHex: String,
    val wallHex: String,
    val qualityBonus: Int = 0,
    val hasDesk: Boolean = false
) {
    STUDIO("Moda Evim", "Kişisel evin & inşa alanı", IstanbulDistrict.MODA_BAHARIYE, -23f, -11.5f, 12.6f, 9.6f, 6.2f, "#9F4D3A", "#F2E6D0", 12, true),
    LIBRARY("Moda Halk Kütüphanesi", "+%25 yazı kalite bonusu", IstanbulDistrict.MODA_BAHARIYE, -7f, -13f, 10.5f, 7.5f, 8.6f, "#3A5A6B", "#ECE5D5", 25, true),
    COFFEE("Bahariye Kahve Evi", "+%12 kalite & sıcak kahve", IstanbulDistrict.MODA_BAHARIYE, 14f, -12f, 8.5f, 7f, 5.8f, "#B96A42", "#F5E9D6", 12, true),
    BOOKSTALL("Selin Hanım'ın Tezgâhı", "İmzalı satış & kitapçılık", IstanbulDistrict.MODA_BAHARIYE, -19f, 6.8f, 6.5f, 4.5f, 3.6f, "#2F6E7E", "#E9D9BA"),
    GALLERY("Bahariye Sanat Galerisi", "İmza günü & lansman", IstanbulDistrict.MODA_BAHARIYE, -39f, -11f, 8.5f, 7f, 6.8f, "#4F6F61", "#EFEBE2"),
    MODA_PARK("Moda Çay Bahçesi", "Deniz manzaralı çay & enerji", IstanbulDistrict.MODA_BAHARIYE, -39f, 7f, 9f, 6f, 3.4f, "#567D5C", "#F0E6D2"),

    PUBLISHERS("Türk Yayınevleri Merkezi", "Dosya gönderim & kurul", IstanbulDistrict.CAGALOGLU, 31f, -12f, 11f, 8.5f, 11.2f, "#2A3E4C", "#DFD7C8"),
    PRINT_PRESS("Cağaloğlu Matbaası", "ISBN, bandrol & baskı", IstanbulDistrict.CAGALOGLU, 31f, 7.5f, 11f, 7.5f, 7.4f, "#6E3B33", "#D8C5B0"),
    AGENCY("Edebiyat Ajansı", "Yeni yazarlarla anlaş", IstanbulDistrict.CAGALOGLU, 47f, 7.5f, 8.5f, 6f, 6.8f, "#435364", "#ECE3D3"),

    JEWELER("Lale Kuyumculuk", "Nişan & evlilik yüzükleri", IstanbulDistrict.KADIKOY_SAHIL, 12f, 7.5f, 6.5f, 5.5f, 5.8f, "#C99A4E", "#F8F0DF"),
    MARRIAGE_HALL("Kadıköy Nikâh Dairesi", "Resmî nikâh törenleri", IstanbulDistrict.KADIKOY_SAHIL, -6f, 7.5f, 9f, 6.5f, 7.8f, "#D4C6AE", "#FAF5EC"),
    PIER("Evlilik İskelesi", "Marmara'ya karşı teklif", IstanbulDistrict.KADIKOY_SAHIL, 0f, 22f, 7.5f, 11f, 0.8f, "#8A6240", "#A67C52"),
    FERRY_TERMINAL("Kadıköy Vapur İskelesi", "Boğaz turu & hızlı geçiş", IstanbulDistrict.KADIKOY_SAHIL, -26f, 20f, 8.5f, 10f, 4.4f, "#2F6E7E", "#EFE8DA"),
    SIMIT("Sahil Simitçisi", "Sıcak simit & enerji", IstanbulDistrict.KADIKOY_SAHIL, -15f, 11.6f, 3.2f, 2.4f, 2.8f, "#B33B2E", "#F3E4CE"),

    GALATA_TOWER("Galata Kültür Kulesi", "Panoramik ilham & itibar", IstanbulDistrict.GALATA_KARAKOY, -16f, -32f, 8.2f, 8.2f, 18.5f, "#5C6873", "#CFC3B0"),
    SAHAF_CARSI("Aslıhan Sahaflar Çarşısı", "+%18 nadir kitap ilhamı", IstanbulDistrict.GALATA_KARAKOY, 26f, -31f, 11f, 7.5f, 7.2f, "#7C3E4F", "#ECE1CC", 18, true)
}

data class PublisherHouse(
    val name: String,
    val specialty: String,
    val minQuality: Int,
    val royaltyRate: Int,
    val advanceBase: Int
)

val TURKISH_PUBLISHERS = listOf(
    PublisherHouse("Pera Edebiyat", "Çağdaş Roman & Öykü", 45, 12, 12000),
    PublisherHouse("Bosphorus Kitap", "Tarihi Kurgu & Anı", 60, 15, 22000),
    PublisherHouse("Anadolu Kültür", "Şiir, Deneme & Felsefe", 40, 10, 8500),
    PublisherHouse("Moda Çizgi Yayınları", "Modern Şehir Edebiyatı", 30, 11, 7000),
    PublisherHouse("Marmara Prestige", "Çok Satan & Çeviri Adayı", 72, 18, 38000)
)

data class RingOption(
    val id: String,
    val name: String,
    val price: Long,
    val description: String,
    val hex: String
)

val RING_OPTIONS = listOf(
    RingOption("silver_wave", "Gümüş Dalga Alyans", 3500L, "Sade Marmara dalgası işlemeli.", "#B8C4CC"),
    RingOption("lale_gold", "Lale Altın Tektaş", 9500L, "Klasik İstanbul zarafeti.", "#E2B862"),
    RingOption("sapphire_moda", "Safir Moda Yüzüğü", 18500L, "Gece mavisi safir & beyaz altın.", "#4675A8"),
    RingOption("pera_diamond", "Pera Pırlanta Set", 34000L, "Unutulmaz iskele teklifi için.", "#F0EAE0")
)

val CEREMONY_VENUES = listOf("Evlilik İskelesi", "Kadıköy Nikâh Dairesi", "Moda Sahil Parkı", "Bahariye Sanat Galerisi")

data class SignableAuthor(
    val name: String,
    val bookTitle: String,
    val genre: String,
    val signingCost: Long,
    val quality: Int,
    val synopsis: String,
    val coverHex: String
)

val SIGNABLE_AUTHORS = listOf(
    SignableAuthor(
        "Defne Karahan",
        "Vapur Dumanında Mektuplar",
        "Roman",
        4200L,
        74,
        "1980'lerin Kadıköy'ünde iki sahafta saklanan mektupların peşinde bir yolculuk.",
        "#2F6E7E"
    ),
    SignableAuthor(
        "Mert Özdemir",
        "Çatı Katı Notları",
        "Öykü",
        2800L,
        66,
        "Bahariye'nin yağmurlu akşamlarını anlatan on iki kısa öykü.",
        "#A84A35"
    ),
    SignableAuthor(
        "Zeynep Arslan",
        "Marmara'ya Karşı Uyumak",
        "Şiir",
        2100L,
        71,
        "Deniz feneri, tuz kokusu ve yalnızlık üzerine çağdaş şiirler.",
        "#4F6F61"
    ),
    SignableAuthor(
        "Caner Demirtaş",
        "Cağaloğlu'nun Son Mürettibi",
        "Tarihi Roman",
        5600L,
        82,
        "Kurşun harflerden dijital çağa geçişte direnen bir matbaa ustasının öyküsü.",
        "#6D4C41"
    )
)

val COVER_COLORS = listOf("#A84A35", "#2F6E7E", "#1B2A38", "#4F6F61", "#8E5C3E", "#7C3E4F")
val PAPER_TYPES = listOf("İvory 80gr" to 12, "Enzo 70gr" to 9, "Kuşe 115gr" to 18)
val BINDING_TYPES = listOf("Karton Kapak" to 14, "İplik Dikiş" to 26, "Bez Cilt (Özel)" to 48)
val GENRES = listOf("Roman", "Öykü", "Şiir", "Deneme", "Tarihi Kurgu", "Polisiye")

val SKIN_TONES = listOf("#F2D2B6", "#E4B896", "#D29B72", "#B87A52", "#8D5538")
val HAIR_STYLES = listOf("Kısa" to "SHORT", "Uzun" to "LONG", "Topuz" to "BUN", "Dalgalı" to "WAVY", "Kıvırcık" to "CURLY")
val HAIR_COLORS = listOf("#1E1A18", "#3B281E", "#6B432A", "#B27A43", "#7C7D82")
val EYE_COLORS = listOf("#3B2D22", "#5D4631", "#3D6E6B", "#4B6D91")
val OUTFIT_STYLES = listOf("Trençkot" to "TRENCH", "Kazak" to "SWEATER", "Blazer" to "BLAZER", "Ceket" to "JACKET")
val OUTFIT_COLORS = listOf("#A84A35", "#2F6E7E", "#1B2A38", "#4F6F61", "#8A6D4F", "#7A4A5C")

// --- Local Game Data Models ---

data class LocalAccountSummary(
    val userId: String,
    val username: String,
    val displayName: String,
    val penName: String = "",
    val backgroundLabel: String = "",
    val money: Long = 0L,
    val reputation: Int = 0,
    val hasProfile: Boolean = false,
    val isQuickGuest: Boolean = false
)

data class PlayerProfile(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val penName: String = "",
    val background: String = LiteraryBackground.ROMANCI.name,
    val money: Long = 9500L,
    val energy: Int = 92,
    val inspiration: Int = 82,
    val hygiene: Int = 88,
    val funNeed: Int = 80,
    val socialNeed: Int = 78,
    val reputation: Int = 12,
    val readers: Int = 25,
    val posX: Double = -23.0,
    val posZ: Double = -5.4,
    val facing: Double = 0.0,
    val skinTone: String = "#E4B896",
    val hairStyle: String = "WAVY",
    val hairColor: String = "#2C1E1A",
    val eyeColor: String = "#3B2D22",
    val outfitStyle: String = "TRENCH",
    val outfitColor: String = "#A84A35",
    val glassesOn: Boolean = false,
    val ownedRing: String = "",
    val spouseName: String = "",
    val spouseUid: String = "",
    val weddingVenue: String = "",
    val homeFloorStyle: String = HomeFloorStyle.OAK_PARQUET.name,
    val homeWallStyle: String = HomeWallStyle.WARM_PLASTER.name,
    val homeTier: Int = 1,
    val lastSeenMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class Manuscript(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val genre: String = "Roman",
    val synopsis: String = "",
    val chapterText: String = "",
    val wordCount: Int = 0,
    val quality: Int = 40,
    val stage: String = PublishingStage.DRAFT.name,
    val stageProgress: Int = 0,
    val publisherMode: String = PublisherMode.TRADITIONAL.name,
    val publisherName: String = "",
    val authorName: String = "",
    val royaltyRate: Int = 12,
    val advanceAmount: Int = 0,
    val paperType: String = "İvory 80gr",
    val bindingType: String = "Karton Kapak",
    val printRun: Int = 1000,
    val unitPrice: Int = 210,
    val isbn: String = "",
    val bandrolCode: String = "",
    val copiesSold: Int = 0,
    val totalRevenue: Int = 0,
    val venueBonus: Int = 8,
    val coverHex: String = "#A84A35",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun stageEnum(): PublishingStage =
        PublishingStage.entries.firstOrNull { it.name == stage } ?: PublishingStage.DRAFT

    fun modeEnum(): PublisherMode =
        PublisherMode.entries.firstOrNull { it.name == publisherMode } ?: PublisherMode.TRADITIONAL
}

data class PlayerPresence(
    val id: String = "",
    val userId: String = "",
    val penName: String = "",
    val onlineActive: Boolean = true,
    val posX: Double = 0.0,
    val posZ: Double = 0.0,
    val facing: Double = 0.0,
    val venueName: String = "Moda Sahil",
    val seatedTyping: Boolean = false,
    val skinTone: String = "#E4B896",
    val hairStyle: String = "WAVY",
    val hairColor: String = "#2C1E1A",
    val outfitStyle: String = "TRENCH",
    val outfitColor: String = "#2F6E7E",
    val glassesOn: Boolean = false,
    val spouseName: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = "",
    val channelId: String = "moda_square",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageKind: String = "CHAT",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class SocialEvent(
    val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val eventType: String = "FRIEND_REQUEST",
    val status: String = "PENDING",
    val ringName: String = "",
    val venueName: String = "",
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ShowcaseBook(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val authorName: String = "",
    val publisherName: String = "",
    val genre: String = "Roman",
    val synopsis: String = "",
    val isbn: String = "",
    val quality: Int = 60,
    val unitPrice: Int = 210,
    val copiesSold: Int = 0,
    val listedActive: Boolean = true,
    val coverHex: String = "#A84A35",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class TextQualityReport(
    val wordCount: Int,
    val lexicalDiversityPct: Int,
    val paragraphCount: Int,
    val dialogueCount: Int,
    val venueBonusPct: Int,
    val totalQuality: Int
)

fun analyzeManuscriptText(text: String, venueBonusPct: Int, backgroundBonus: Int = 0): TextQualityReport {
    val cleanWords = text.lowercase()
        .split(Regex("[^a-zçğıöşü0-9]+"))
        .filter { it.isNotBlank() }
    val wordCount = cleanWords.size
    val uniqueCount = cleanWords.toSet().size
    val diversityPct = if (wordCount > 0) ((uniqueCount.toFloat() / wordCount) * 100f).roundToInt().coerceIn(0, 100) else 0
    val paragraphs = text.split(Regex("\\n\\s*\\n")).count { it.trim().isNotEmpty() }
        .coerceAtLeast(if (text.isNotBlank()) 1 else 0)
    val dialogues = Regex("[\"\u201C\u201D\u2014]").findAll(text).count() / 2 +
        text.lines().count { it.trimStart().startsWith("-") || it.trimStart().startsWith("—") }

    val baseLengthScore = min(38, (wordCount / 3))
    val diversityScore = (diversityPct * 0.28f).roundToInt()
    val structureScore = min(14, paragraphs * 4)
    val dialogueScore = min(14, dialogues * 4)
    val rawQuality = (baseLengthScore + diversityScore + structureScore + dialogueScore + backgroundBonus).coerceIn(0, 90)
    val boosted = (rawQuality * (1f + venueBonusPct / 100f)).roundToInt().coerceIn(10, 100)

    return TextQualityReport(
        wordCount = wordCount,
        lexicalDiversityPct = diversityPct,
        paragraphCount = paragraphs,
        dialogueCount = dialogues,
        venueBonusPct = venueBonusPct,
        totalQuality = boosted
    )
}

data class OfflineSummary(
    val elapsedMinutes: Long,
    val copiesSold: Int,
    val royaltyEarned: Long,
    val advancedStages: List<String>,
    val energyRestored: Int
)

data class PedestrianState(
    val id: Int,
    var x: Float,
    var z: Float,
    val minX: Float,
    val maxX: Float,
    var dir: Float,
    val speed: Float,
    val hairColor: String,
    val outfitColor: String,
    val skinTone: String
)

data class GameToast(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val accentHex: String = "#1B2A38"
)

enum class VehicleKind {
    TAXI, TRAM, VAN, FERRY
}

data class VehicleState(
    val id: Int,
    val kind: VehicleKind,
    var x: Float,
    var z: Float,
    val minX: Float,
    val maxX: Float,
    val dir: Float,
    val speed: Float,
    val bodyHex: String
)

enum class TimeMood(
    val label: String,
    val displayHour: Int
) {
    MORNING("Sabah", 9),
    GOLDEN("Altın Saat", 18),
    NIGHT("Gece", 22);

    fun next(): TimeMood {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

fun reputationToStars(reputation: Int): Int = when {
    reputation >= 160 -> 5
    reputation >= 100 -> 4
    reputation >= 55 -> 3
    reputation >= 25 -> 2
    reputation >= 10 -> 1
    else -> 0
}

// --- Sims 4 Inspired Moods, Needs, Speeds & Buildable Home Models ---

enum class SimMood(
    val label: String,
    val plumbobHex: String,
    val badgeHex: String,
    val subtitle: String
) {
    FOCUSED("Odaklı", "#4675D8", "#2B4C8C", "Yazı masasında tam konsantrasyon"),
    INSPIRED("İlhamlı", "#35B5C4", "#1F6D78", "Yeni cümleler su gibi akıyor"),
    ENERGIZED("Enerjik", "#62C370", "#2E7D43", "Moda'yı keşfetmeye hazır"),
    HAPPY("Mutlu", "#56C24A", "#3B7E34", "Her şey yolunda gidiyor"),
    TIRED("Yorgun / Bakımsız", "#E59535", "#9C5A16", "Evinde dinlenme veya duş zamanı"),
    STRESSED("Tükenmiş", "#D64545", "#8F2626", "İhtiyaçları acilen karşıla")
}

fun computeSimMood(profile: PlayerProfile, isSeated: Boolean): SimMood {
    val lowest = minOf(profile.energy, profile.hygiene, profile.funNeed, profile.socialNeed)
    return when {
        lowest < 15 -> SimMood.STRESSED
        lowest < 32 -> SimMood.TIRED
        isSeated -> SimMood.FOCUSED
        profile.inspiration >= 75 -> SimMood.INSPIRED
        profile.energy >= 78 && profile.funNeed >= 68 -> SimMood.ENERGIZED
        else -> SimMood.HAPPY
    }
}

enum class SimSpeed(val label: String, val multiplier: Float) {
    PAUSED("Duraklat", 0f),
    NORMAL("1x", 1f),
    FAST("2x", 2.2f),
    ULTRA("3x", 4.0f)
}

enum class HomeFloorStyle(
    val label: String,
    val primaryHex: String,
    val altHex: String,
    val price: Long
) {
    OAK_PARQUET("Meşe Parke", "#B98B5A", "#A87B4C", 0L),
    VINTAGE_TILE("Moda Karo", "#DDD3BE", "#C2B49A", 350L),
    MARBLE_MOSAIC("Mermer Mozaik", "#EAE8E3", "#CED6DC", 650L),
    ANATOLIAN_RUG("Kilim Desen", "#9F4D3A", "#C99A4E", 500L)
}

enum class HomeWallStyle(
    val label: String,
    val wallHex: String,
    val trimHex: String,
    val price: Long
) {
    WARM_PLASTER("Krem Alçı", "#F2E6D0", "#D5C5AA", 0L),
    SAGE_PAINT("Adaçayı Duvar", "#C5D4C8", "#94AC99", 300L),
    LOFT_BRICK("Tuğla Loft", "#A85E4C", "#7C4234", 550L),
    NAVY_SALON("Gece Laciverti", "#364A5E", "#C99A4E", 750L)
}

enum class FurnitureKind(
    val label: String,
    val price: Long,
    val actionLabel: String,
    val needHint: String,
    val primaryHex: String,
    val accentHex: String,
    val comfortScore: Int
) {
    DESK("Meşe Yazı Masası", 450L, "Masaya Otur & Yaz", "+14% Kalite, +İlham", "#7A4E2F", "#F5E8CB", 10),
    BED("Rahat Karyola", 900L, "Uyu & Dinlen", "+48 Enerji", "#2F6E7E", "#FBF6EC", 16),
    SOFA("Kadife Koltuk", 700L, "Dinlen & Hayal Kur", "+24 Enerji, +20 Eğlence", "#A84A35", "#E2B862", 14),
    BOOKCASE("Ceviz Kitaplık", 650L, "Kitap Oku", "+26 İlham, +18 Eğlence", "#5C3A21", "#C99A4E", 12),
    ESPRESSO("Espresso Barı", 550L, "Espresso Yap", "+24 Enerji, +18 İlham", "#353C42", "#C99A4E", 11),
    BATHTUB("Klasik Küvet", 800L, "Köpüklü Duş Al", "+55 Hijyen, +14 Eğlence", "#F7F5F0", "#8CD5DE", 15),
    EASEL("Resim Şövalesi", 600L, "Tablo Çiz", "+28 İlham, +22 Eğlence, +₺", "#8C5E3C", "#E89B4E", 12),
    PIANO("Kuyruklu Piyano", 1600L, "Piyano Çal", "+35 Eğlence, +20 İlham, +Şöhret", "#1E2228", "#FBF6EC", 24),
    PLANT("Monstera Bitkisi", 220L, "Bitkiyi Sula", "+12 İlham, Oda Güzelliği", "#4F6F61", "#A84A35", 7),
    LAMP("Pirinç Lambader", 260L, "Işığı Aç/Kıs", "+10 Konfor & Sıcak Işık", "#C99A4E", "#FFF2C2", 6)
}

data class PlacedFurniture(
    val id: String,
    val userId: String,
    val kind: FurnitureKind,
    val gridX: Int,
    val gridZ: Int,
    val rotationQuarter: Int = 0
)

const val HOME_LOT_CENTER_X = -23f
const val HOME_LOT_CENTER_Z = -11.5f
const val HOME_LOT_WIDTH = 12.6f
const val HOME_LOT_DEPTH = 9.6f
const val HOME_GRID_COLS = 6
const val HOME_GRID_ROWS = 4
const val HOME_TILE_W = 1.9f
const val HOME_TILE_D = 2.0f

fun homeGridToWorld(gridX: Int, gridZ: Int): Pair<Float, Float> {
    val wx = HOME_LOT_CENTER_X + (gridX.coerceIn(0, HOME_GRID_COLS - 1) - (HOME_GRID_COLS - 1) * 0.5f) * HOME_TILE_W
    val wz = HOME_LOT_CENTER_Z + (gridZ.coerceIn(0, HOME_GRID_ROWS - 1) - (HOME_GRID_ROWS - 1) * 0.5f) * HOME_TILE_D
    return wx to wz
}

fun worldToHomeGrid(wx: Float, wz: Float): Pair<Int, Int>? {
    val minX = HOME_LOT_CENTER_X - HOME_GRID_COLS * HOME_TILE_W * 0.5f
    val maxX = HOME_LOT_CENTER_X + HOME_GRID_COLS * HOME_TILE_W * 0.5f
    val minZ = HOME_LOT_CENTER_Z - HOME_GRID_ROWS * HOME_TILE_D * 0.5f
    val maxZ = HOME_LOT_CENTER_Z + HOME_GRID_ROWS * HOME_TILE_D * 0.5f
    if (wx < minX || wx > maxX || wz < minZ || wz > maxZ) return null
    val gx = ((wx - minX) / HOME_TILE_W).toInt().coerceIn(0, HOME_GRID_COLS - 1)
    val gz = ((wz - minZ) / HOME_TILE_D).toInt().coerceIn(0, HOME_GRID_ROWS - 1)
    return gx to gz
}

sealed interface WorldTapTarget {
    data class NpcAuthor(val presence: PlayerPresence) : WorldTapTarget
    data class HomeFurniture(val item: PlacedFurniture) : WorldTapTarget
    data class DistrictVenue(val venue: VenueId) : WorldTapTarget
}


