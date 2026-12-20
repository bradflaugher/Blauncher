package app.olauncher.data

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import app.olauncher.R

/**
 * [color] is the pastel tuned for Blauncher's dark theme (at least 4.5:1 contrast on black).
 */
enum class AppCategory(
    val displayName: String,
    @DrawableRes val iconRes: Int,
    @ColorInt val color: Int,
) {
    AI_AGENTS("Agents", R.drawable.ic_category_ai, 0xFFA78BFA.toInt()),
    COMMUNICATION("Chat", R.drawable.ic_category_people, 0xFF569CD6.toInt()),
    MAIL("Mail", R.drawable.ic_category_mail, 0xFF64B5F6.toInt()),
    SOCIAL("Social", R.drawable.ic_category_social, 0xFFBA68C8.toInt()),
    FAMILY("Family", R.drawable.ic_category_family, 0xFFFFAB91.toInt()),
    PRODUCTIVITY("Focus", R.drawable.ic_category_focus, 0xFF4EC9B0.toInt()),
    NEWS("News", R.drawable.ic_category_news, 0xFFE8A87C.toInt()),
    MEDIA("Video", R.drawable.ic_category_media, 0xFFC586C0.toInt()),
    AUDIO("Audio", R.drawable.ic_category_audio, 0xFFF48FB1.toInt()),
    BOOKS("Books", R.drawable.ic_category_books, 0xFF81C784.toInt()),
    GAMES("Games", R.drawable.ic_category_games, 0xFFF48771.toInt()),
    FINANCE("Money", R.drawable.ic_category_money, 0xFFB5CEA8.toInt()),
    SHOPPING("Shopping", R.drawable.ic_category_shopping, 0xFFDCB45F.toInt()),
    TRAVEL("Travel", R.drawable.ic_category_places, 0xFF4FC1FF.toInt()),
    DINING("Dining", R.drawable.ic_category_dining, 0xFFFFB74D.toInt()),
    EVENTS("Events", R.drawable.ic_category_events, 0xFFEF9A9A.toInt()),
    HEALTH("Health", R.drawable.ic_category_health, 0xFFCE9178.toInt()),
    SLEEP("Sleep", R.drawable.ic_category_sleep, 0xFF8C9EFF.toInt()),
    TOOLS("Tools", R.drawable.ic_category_tools, 0xFF9CDCFE.toInt()),
    OTHER("Other", R.drawable.ic_category_other, 0xFF969696.toInt()),
}
