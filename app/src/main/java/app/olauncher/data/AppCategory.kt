package app.olauncher.data

import androidx.annotation.DrawableRes
import app.olauncher.R

/**
 * Categories shown in the app drawer, each with a monochrome vector glyph.
 */
enum class AppCategory(
    val displayName: String,
    @param:DrawableRes val iconRes: Int,
) {
    AI_AGENTS("Agents", R.drawable.ic_category_ai),
    COMMUNICATION("Chat", R.drawable.ic_category_people),
    MAIL("Mail", R.drawable.ic_category_mail),
    SOCIAL("Social", R.drawable.ic_category_social),
    FAMILY("Family", R.drawable.ic_category_family),
    PRODUCTIVITY("Focus", R.drawable.ic_category_focus),
    NEWS("News", R.drawable.ic_category_news),
    MEDIA("Video", R.drawable.ic_category_media),
    AUDIO("Audio", R.drawable.ic_category_audio),
    BOOKS("Books", R.drawable.ic_category_books),
    GAMES("Games", R.drawable.ic_category_games),
    FINANCE("Money", R.drawable.ic_category_money),
    SHOPPING("Shopping", R.drawable.ic_category_shopping),
    TRAVEL("Travel", R.drawable.ic_category_places),
    DINING("Dining", R.drawable.ic_category_dining),
    EVENTS("Events", R.drawable.ic_category_events),
    HEALTH("Health", R.drawable.ic_category_health),
    SLEEP("Sleep", R.drawable.ic_category_sleep),
    TOOLS("Tools", R.drawable.ic_category_tools),
    OTHER("Other", R.drawable.ic_category_other),
}
