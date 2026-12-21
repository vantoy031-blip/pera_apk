package com.example.data.export

import androidx.compose.ui.graphics.Color
import com.example.ui.components.BuddyMood

enum class CardTemplate(
    val id: String,
    val labelBn: String,
    val defaultHeadline: String,
    val defaultMessage: String,
    val defaultMood: BuddyMood,
    val defaultBg: CardBgTheme,
    val badgeText: String
) {
    FUNNY_REMINDER(
        id = "FUNNY_REMINDER",
        labelBn = "ফানি রিমাইন্ডার",
        defaultHeadline = "ভাই, আপনার প্যারা এখনো বাকি! 😂",
        defaultMessage = "একটু মনে করিয়ে দিচ্ছি—হিসাবটা ক্লিয়ার করলে দুজনেরই শান্তি!",
        defaultMood = BuddyMood.CONFUSED,
        defaultBg = CardBgTheme.SUNNY_YELLOW,
        badgeText = "মজার তাগাদা"
    ),
    FRIENDLY_NOTICE(
        id = "FRIENDLY_NOTICE",
        labelBn = "বন্ধুত্বপূর্ণ নোটিশ",
        defaultHeadline = "প্রিয় বন্ধু, পাওনাটা মনে আছে তো?",
        defaultMessage = "তাড়া নেই, তবে সুবিধামতো ফেরত দিলে খুব উপকার হয়! ধন্যবাদ বন্ধু!",
        defaultMood = BuddyMood.HAPPY,
        defaultBg = CardBgTheme.CRYSTAL_AQUA,
        badgeText = "বন্ধুর বার্তা"
    ),
    MONEY_RECOVERY(
        id = "MONEY_RECOVERY",
        labelBn = "টাকা রিকভারি",
        defaultHeadline = "টাকা ফেরত দিন, প্যারা কমান!",
        defaultMessage = "বাকি টাকাটা পরিশোধ হলে হিসাব একদম ঝকঝকে হয়ে যাবে!",
        defaultMood = BuddyMood.THINKING,
        defaultBg = CardBgTheme.MINT_FRESH,
        badgeText = "স্মার্ট রিকভারি"
    ),
    COMIC_NOTICE(
        id = "COMIC_NOTICE",
        labelBn = "কমিক নিউজ",
        defaultHeadline = "BREAKING NEWS: টাকা এখনো ফেরত আসেনি!",
        defaultMessage = "প্যারা টিভির বিশেষ বুলেটিন—বন্ধুর পকেট থেকে আপডেট অপেক্ষমাণ!",
        defaultMood = BuddyMood.WORRIED,
        defaultBg = CardBgTheme.SUNSET_CORAL,
        badgeText = "ব্রেকিং নিউজ!"
    ),
    HAPPY_REPAYMENT(
        id = "HAPPY_REPAYMENT",
        labelBn = "অভিনন্দন কার্ড",
        defaultHeadline = "অভিনন্দন! সব হিসাব ক্লিয়ার!",
        defaultMessage = "সময়মতো সব টাকা ফেরত দেওয়ার জন্য অসংখ্য ধন্যবাদ! তুমি দারুণ!",
        defaultMood = BuddyMood.CELEBRATING,
        defaultBg = CardBgTheme.ROYAL_PURPLE,
        badgeText = "১০০% ক্লিয়ার!"
    ),
    CUSTOM(
        id = "CUSTOM",
        labelBn = "কাস্টম কার্ড",
        defaultHeadline = "হিসাবের প্যারা, এবার কন্ট্রোলে!",
        defaultMessage = "আপনার নিজের মতো মজার ও ভদ্র মেসেজ এখানে লিখুন।",
        defaultMood = BuddyMood.COOL,
        defaultBg = CardBgTheme.COMIC_LIGHT,
        badgeText = "স্পেশাল কার্ড"
    )
}

enum class CardBgTheme(
    val id: String,
    val labelBn: String,
    val topHex: String,
    val bottomHex: String,
    val accentHex: String,
    val inkHex: String,
    val isLight: Boolean
) {
    SUNNY_YELLOW("SUNNY_YELLOW", "হলুদ", "#FFE066", "#FFB703", "#F08C00", "#0B1F3A", true),
    CRYSTAL_AQUA("CRYSTAL_AQUA", "অ্যাকুয়া", "#72EFDD", "#0096C7", "#0077B6", "#052036", true),
    MINT_FRESH("MINT_FRESH", "মিন্ট", "#B7F7D4", "#16B856", "#087F5B", "#052E1A", true),
    SUNSET_CORAL("SUNSET_CORAL", "কোরাল", "#FFD166", "#FF6B6B", "#D62828", "#2B0D0D", true),
    ROYAL_PURPLE("ROYAL_PURPLE", "বেগুনি", "#A78BFA", "#5F3DC4", "#3B1E8A", "#FFFFFF", false),
    COMIC_LIGHT("COMIC_LIGHT", "ক্রিস্টাল", "#E0F7FF", "#E9D8FD", "#00A6D6", "#0B1F3A", true);

    val topColor: Color get() = Color(android.graphics.Color.parseColor(topHex))
    val bottomColor: Color get() = Color(android.graphics.Color.parseColor(bottomHex))
    val accentColor: Color get() = Color(android.graphics.Color.parseColor(accentHex))
    val inkColor: Color get() = Color(android.graphics.Color.parseColor(inkHex))
}

enum class CardGlassStyle(
    val id: String,
    val labelBn: String
) {
    FROSTED("FROSTED", "ফ্রস্টেড গ্লাস"),
    COMIC_POP("COMIC_POP", "কমিক পপ"),
    NEON_CRYSTAL("NEON_CRYSTAL", "নিয়ন ক্রিস্টাল")
}

enum class CardAspectMode(
    val id: String,
    val labelBn: String,
    val widthPx: Int,
    val heightPx: Int
) {
    PORTRAIT("PORTRAIT_1080_1350", "পোস্ট (1080×1350)", 1080, 1350),
    SQUARE("SQUARE_1080_1080", "স্কয়ার (1080×1080)", 1080, 1080)
}

data class DebtCardConfig(
    val personId: Long,
    val template: CardTemplate = CardTemplate.FUNNY_REMINDER,
    val headline: String = CardTemplate.FUNNY_REMINDER.defaultHeadline,
    val message: String = CardTemplate.FUNNY_REMINDER.defaultMessage,
    val mood: BuddyMood = CardTemplate.FUNNY_REMINDER.defaultMood,
    val bgTheme: CardBgTheme = CardTemplate.FUNNY_REMINDER.defaultBg,
    val glassStyle: CardGlassStyle = CardGlassStyle.FROSTED,
    val aspectMode: CardAspectMode = CardAspectMode.PORTRAIT,
    val showPhone: Boolean = false,
    val showNotes: Boolean = false,
    val showDueDate: Boolean = true,
    val showNoteDetails: Boolean = false
)

data class IndividualReportOptions(
    val showPhone: Boolean = true,
    val showNotes: Boolean = true,
    val showTxDescriptions: Boolean = true,
    val periodLabelBn: String = "সব সময়",
    val dateRangeText: String = "সব লেনদেন"
)
