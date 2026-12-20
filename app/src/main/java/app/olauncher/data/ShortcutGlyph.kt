package app.olauncher.data

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import app.olauncher.R

/**
 * The monochrome vector glyphs a home-screen dock button can wear.
 *
 * All entries share a clean 24dp monochrome style tinted to the theme (or subtly tinted with
 * Blauncher's drawer category palette when soft tint is enabled). Stored by enum name so
 * adding or reordering entries never changes a user's existing choice.
 */
enum class GlyphGroup(val label: String, val accentCategory: AppCategory) {
    CORE("Launcher & Core", AppCategory.TOOLS),
    AGENTS("AI & Omarchy", AppCategory.AI_AGENTS),
    COMMUNICATION("Communication", AppCategory.COMMUNICATION),
    WORK("Work & Dev", AppCategory.PRODUCTIVITY),
    MEDIA("Media & Reading", AppCategory.MEDIA),
    LIFE("Travel & Daily", AppCategory.TRAVEL),
}

enum class ShortcutGlyph(
    @param:DrawableRes val icon: Int,
    val label: String,
    val group: GlyphGroup,
    val keywords: String = "",
) {
    // Launcher & Core
    SEARCH(R.drawable.ic_search, "Search", GlyphGroup.CORE, "apps drawer find web"),
    APPS(R.drawable.ic_glyph_apps, "Apps", GlyphGroup.CORE, "drawer grid launcher"),
    KEY(R.drawable.ic_key, "Key", GlyphGroup.CORE, "password bitwarden 1password pass vault"),
    LOCK(R.drawable.ic_glyph_lock, "Lock", GlyphGroup.CORE, "password security private vault"),
    SHIELD(R.drawable.ic_glyph_shield, "Shield", GlyphGroup.CORE, "security vpn authenticator 2fa"),
    TERMINAL(R.drawable.ic_glyph_terminal, "Terminal", GlyphGroup.CORE, "ssh shell connectbot termux cli console omarchy"),
    SSH(R.drawable.ic_glyph_ssh, "SSH", GlyphGroup.CORE, "connectbot remote server terminal omarchy linux"),
    SPARKLE(R.drawable.ic_glyph_sparkle, "Sparkle", GlyphGroup.CORE, "ai magic assistant"),
    STAR(R.drawable.ic_glyph_star, "Star", GlyphGroup.CORE, "favorite bookmark"),
    BOLT(R.drawable.ic_glyph_bolt, "Bolt", GlyphGroup.CORE, "fast quick action power"),

    // AI & Omarchy Agents
    GEMINI(R.drawable.ic_glyph_gemini, "Gemini", GlyphGroup.AGENTS, "google bard ai assistant"),
    ANTIGRAVITY(R.drawable.ic_glyph_antigravity, "Antigravity", GlyphGroup.AGENTS, "agy omarchy ssh agent coding"),
    CLAUDE(R.drawable.ic_glyph_claude, "Claude", GlyphGroup.AGENTS, "anthropic claude code ai omarchy"),
    CHATGPT(R.drawable.ic_glyph_chatgpt, "ChatGPT", GlyphGroup.AGENTS, "openai gpt ai assistant"),
    GROK(R.drawable.ic_glyph_grok, "Grok", GlyphGroup.AGENTS, "xai x ai omarchy"),
    CODEX(R.drawable.ic_glyph_codex, "Codex", GlyphGroup.AGENTS, "openai cli coding omarchy"),
    OPENCODE(R.drawable.ic_glyph_opencode, "OpenCode", GlyphGroup.AGENTS, "coding cli agent omarchy"),
    CURSOR(R.drawable.ic_glyph_cursor, "Cursor", GlyphGroup.AGENTS, "editor coding agent omarchy"),
    CRUSH(R.drawable.ic_glyph_crush, "Crush", GlyphGroup.AGENTS, "charm cli agent omarchy"),
    PI(R.drawable.ic_glyph_pi, "Pi", GlyphGroup.AGENTS, "coding agent cli omarchy"),
    PERPLEXITY(R.drawable.ic_glyph_perplexity, "Perplexity", GlyphGroup.AGENTS, "search ai research"),
    DEEPSEEK(R.drawable.ic_glyph_deepseek, "DeepSeek", GlyphGroup.AGENTS, "ai chat model"),
    COPILOT(R.drawable.ic_glyph_copilot, "Copilot", GlyphGroup.AGENTS, "github microsoft ai"),
    OLLAMA(R.drawable.ic_glyph_ollama, "Ollama", GlyphGroup.AGENTS, "local llm model omarchy"),
    MISTRAL(R.drawable.ic_glyph_mistral, "Mistral", GlyphGroup.AGENTS, "le chat ai"),
    KIMI(R.drawable.ic_glyph_kimi, "Kimi", GlyphGroup.AGENTS, "moonshot ai omarchy"),
    QWEN(R.drawable.ic_glyph_qwen, "Qwen", GlyphGroup.AGENTS, "alibaba ai omarchy"),
    DEVIN(R.drawable.ic_glyph_devin, "Devin", GlyphGroup.AGENTS, "cognition agent coding"),
    AI(R.drawable.ic_category_ai, "Agents", GlyphGroup.AGENTS, "ai assistant sparkle"),
    BOT(R.drawable.ic_glyph_bot, "Bot", GlyphGroup.AGENTS, "robot agent automation"),

    // Communication & Social
    PHONE(R.drawable.ic_glyph_phone, "Phone", GlyphGroup.COMMUNICATION, "call dialer"),
    MESSAGES(R.drawable.ic_glyph_messages, "Messages", GlyphGroup.COMMUNICATION, "sms text whatsapp signal telegram"),
    CHAT(R.drawable.ic_glyph_chat, "Chat", GlyphGroup.COMMUNICATION, "message discord slack teams"),
    PEOPLE(R.drawable.ic_category_people, "People", GlyphGroup.COMMUNICATION, "chat group"),
    MAIL(R.drawable.ic_glyph_mail, "Mail", GlyphGroup.COMMUNICATION, "email gmail outlook proton fastmail hey"),
    VIDEO_CALL(R.drawable.ic_glyph_video_call, "Video call", GlyphGroup.COMMUNICATION, "meet zoom facetime teams"),
    CONTACTS(R.drawable.ic_glyph_contacts, "Contacts", GlyphGroup.COMMUNICATION, "address book person"),
    SOCIAL(R.drawable.ic_category_social, "Social", GlyphGroup.COMMUNICATION, "bluesky mastodon instagram threads"),
    FAMILY(R.drawable.ic_category_family, "Family", GlyphGroup.COMMUNICATION, "kids school parent"),
    MIC(R.drawable.ic_glyph_mic, "Voice", GlyphGroup.COMMUNICATION, "microphone recorder memo"),
    BELL(R.drawable.ic_glyph_bell, "Alerts", GlyphGroup.COMMUNICATION, "notification reminder"),
    BROADCAST(R.drawable.ic_glyph_broadcast, "Signal", GlyphGroup.COMMUNICATION, "live stream radio"),
    AT_SIGN(R.drawable.ic_glyph_at, "Threads", GlyphGroup.COMMUNICATION, "mention email social"),
    FORUM(R.drawable.ic_glyph_forum, "Forum", GlyphGroup.COMMUNICATION, "reddit hacker news community"),

    // Work, Dev & Productivity
    CALENDAR(R.drawable.ic_glyph_calendar, "Calendar", GlyphGroup.WORK, "schedule events date"),
    NOTES(R.drawable.ic_glyph_notes, "Notes", GlyphGroup.WORK, "keep obsidian notion docs memo"),
    TASKS(R.drawable.ic_glyph_tasks, "Tasks", GlyphGroup.WORK, "todoist ticktick checklist reminders"),
    PENCIL(R.drawable.ic_glyph_pencil, "Write", GlyphGroup.WORK, "journal edit draft"),
    FOCUS(R.drawable.ic_category_focus, "Focus", GlyphGroup.WORK, "productivity work"),
    FOLDER(R.drawable.ic_glyph_folder, "Files", GlyphGroup.WORK, "documents drive dropbox"),
    CODE(R.drawable.ic_glyph_code, "Code", GlyphGroup.WORK, "dev ide programming"),
    GIT(R.drawable.ic_glyph_git, "Git", GlyphGroup.WORK, "github gitlab repo branch"),
    SERVER(R.drawable.ic_glyph_server, "Server", GlyphGroup.WORK, "homelab ssh host linux"),
    DATABASE(R.drawable.ic_glyph_database, "Database", GlyphGroup.WORK, "sql storage data"),
    CLOUD(R.drawable.ic_glyph_cloud, "Cloud", GlyphGroup.WORK, "drive sync storage"),
    CALCULATOR(R.drawable.ic_glyph_calculator, "Calculator", GlyphGroup.WORK, "math numbers"),
    CLOCK(R.drawable.ic_glyph_clock, "Clock", GlyphGroup.WORK, "time alarm world"),
    TIMER(R.drawable.ic_glyph_timer, "Timer", GlyphGroup.WORK, "stopwatch pomodoro"),
    BRIEFCASE(R.drawable.ic_glyph_briefcase, "Work", GlyphGroup.WORK, "office business"),
    GLOBE(R.drawable.ic_glyph_globe, "Browser", GlyphGroup.WORK, "web chrome firefox brave safari internet"),
    LINK(R.drawable.ic_glyph_link, "Web link", GlyphGroup.WORK, "url site bookmark"),
    NEWS(R.drawable.ic_category_news, "News", GlyphGroup.WORK, "nyt wsj substack reader"),
    RSS(R.drawable.ic_glyph_rss, "Feeds", GlyphGroup.WORK, "rss feedly blog"),
    BOOKMARK(R.drawable.ic_glyph_bookmark, "Bookmark", GlyphGroup.WORK, "save read later"),
    ARCHIVE(R.drawable.ic_glyph_archive, "Archive", GlyphGroup.WORK, "box storage"),
    CLIPBOARD(R.drawable.ic_glyph_clipboard, "Clipboard", GlyphGroup.WORK, "copy paste list"),
    QR(R.drawable.ic_glyph_qr, "Scanner", GlyphGroup.WORK, "qr barcode"),

    // Media & Entertainment
    CAMERA(R.drawable.ic_glyph_camera, "Camera", GlyphGroup.MEDIA, "photo snap lens"),
    PHOTOS(R.drawable.ic_glyph_photos, "Photos", GlyphGroup.MEDIA, "gallery images pictures"),
    MUSIC(R.drawable.ic_glyph_music, "Music", GlyphGroup.MEDIA, "spotify apple tidal youtube music"),
    HEADPHONES(R.drawable.ic_glyph_headphones, "Listen", GlyphGroup.MEDIA, "audio music headphones"),
    AUDIO(R.drawable.ic_category_audio, "Audio", GlyphGroup.MEDIA, "sound music"),
    PODCAST(R.drawable.ic_glyph_podcast, "Podcasts", GlyphGroup.MEDIA, "pocket casts audible overcast"),
    RADIO(R.drawable.ic_glyph_radio, "Radio", GlyphGroup.MEDIA, "fm tuner"),
    MEDIA(R.drawable.ic_category_media, "Video", GlyphGroup.MEDIA, "youtube netflix twitch play"),
    FILM(R.drawable.ic_glyph_film, "Movies", GlyphGroup.MEDIA, "cinema plex jellyfin"),
    TV(R.drawable.ic_glyph_tv, "TV", GlyphGroup.MEDIA, "stream hulu disney"),
    BOOK(R.drawable.ic_glyph_book, "Book", GlyphGroup.MEDIA, "kindle libby read"),
    BOOKS(R.drawable.ic_category_books, "Books", GlyphGroup.MEDIA, "library ereader audible"),
    GAMES(R.drawable.ic_category_games, "Games", GlyphGroup.MEDIA, "play controller"),
    CHESS(R.drawable.ic_glyph_chess, "Chess", GlyphGroup.MEDIA, "board game strategy"),
    PUZZLE(R.drawable.ic_glyph_puzzle, "Puzzle", GlyphGroup.MEDIA, "crossword wordle sudoku"),
    TICKET(R.drawable.ic_glyph_ticket, "Tickets", GlyphGroup.MEDIA, "concert theater movie"),
    EVENTS(R.drawable.ic_category_events, "Events", GlyphGroup.MEDIA, "shows concerts"),
    PALETTE(R.drawable.ic_glyph_palette, "Art", GlyphGroup.MEDIA, "design draw color"),

    // Travel, Daily Life & Finance
    PIN(R.drawable.ic_glyph_pin, "Pin", GlyphGroup.LIFE, "location maps place"),
    MAP(R.drawable.ic_glyph_map, "Maps", GlyphGroup.LIFE, "google maps waze navigation"),
    COMPASS(R.drawable.ic_glyph_compass, "Explore", GlyphGroup.LIFE, "direction travel"),
    PLACES(R.drawable.ic_category_places, "Travel", GlyphGroup.LIFE, "trip navigation"),
    CAR(R.drawable.ic_glyph_car, "Car", GlyphGroup.LIFE, "uber lyft tesla rivian driving"),
    TRANSIT(R.drawable.ic_glyph_transit, "Transit", GlyphGroup.LIFE, "train subway bus"),
    BIKE(R.drawable.ic_glyph_bike, "Bike", GlyphGroup.LIFE, "cycling strava"),
    PLANE(R.drawable.ic_glyph_plane, "Flights", GlyphGroup.LIFE, "airline airport trip"),
    DINING(R.drawable.ic_category_dining, "Dining", GlyphGroup.LIFE, "restaurant resy opentable"),
    COFFEE(R.drawable.ic_glyph_coffee, "Coffee", GlyphGroup.LIFE, "cafe starbucks drink"),
    SHOPPING(R.drawable.ic_category_shopping, "Shopping", GlyphGroup.LIFE, "amazon store cart"),
    BAG(R.drawable.ic_glyph_bag, "Store", GlyphGroup.LIFE, "buy retail delivery"),
    CARD(R.drawable.ic_glyph_card, "Card", GlyphGroup.LIFE, "credit pay wallet"),
    WALLET(R.drawable.ic_glyph_wallet, "Wallet", GlyphGroup.LIFE, "google wallet pay cash"),
    BANK(R.drawable.ic_glyph_bank, "Bank", GlyphGroup.LIFE, "chase fidelity schwab finance"),
    MONEY(R.drawable.ic_category_money, "Money", GlyphGroup.LIFE, "venmo paypal zelle budget"),
    CHART(R.drawable.ic_glyph_chart, "Stocks", GlyphGroup.LIFE, "invest robinhood trading"),
    HOUSE(R.drawable.ic_glyph_house, "Home", GlyphGroup.LIFE, "smart home nest"),
    LIGHTBULB(R.drawable.ic_glyph_lightbulb, "Lights", GlyphGroup.LIFE, "hue smart home idea"),
    WEATHER(R.drawable.ic_glyph_weather, "Weather", GlyphGroup.LIFE, "forecast rain"),
    SUN(R.drawable.ic_glyph_sun, "Day", GlyphGroup.LIFE, "weather bright"),
    SLEEP(R.drawable.ic_category_sleep, "Sleep", GlyphGroup.LIFE, "calm headspace meditate night"),
    HEART(R.drawable.ic_glyph_heart, "Heart", GlyphGroup.LIFE, "health favorite wellness"),
    HEALTH(R.drawable.ic_category_health, "Health", GlyphGroup.LIFE, "medical mychart"),
    FITNESS(R.drawable.ic_glyph_fitness, "Fitness", GlyphGroup.LIFE, "gym workout peloton"),
    RUN(R.drawable.ic_glyph_run, "Run", GlyphGroup.LIFE, "strava steps exercise"),
    PILL(R.drawable.ic_glyph_pill, "Pharmacy", GlyphGroup.LIFE, "medicine health"),
    PAW(R.drawable.ic_glyph_paw, "Pets", GlyphGroup.LIFE, "dog cat vet"),
    FLAME(R.drawable.ic_glyph_flame, "Streak", GlyphGroup.LIFE, "hot fire"),
    LEAF(R.drawable.ic_glyph_leaf, "Nature", GlyphGroup.LIFE, "trails outdoors"),
    TOOLS(R.drawable.ic_category_tools, "Tools", GlyphGroup.LIFE, "utility settings"),
    WRENCH(R.drawable.ic_glyph_wrench, "Fix", GlyphGroup.LIFE, "repair utility"),
    SLIDERS(R.drawable.ic_glyph_sliders, "Settings", GlyphGroup.LIFE, "preferences controls"),
    WIFI(R.drawable.ic_glyph_wifi, "Network", GlyphGroup.LIFE, "wifi hotspot tailscale"),
    FLASHLIGHT(R.drawable.ic_glyph_flashlight, "Torch", GlyphGroup.LIFE, "light flashlight");

    @ColorInt
    fun accentColor(isDark: Boolean): Int = group.accentCategory.colorFor(isDark)

    fun matchesQuery(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return label.lowercase().contains(q) ||
            name.lowercase().contains(q) ||
            group.label.lowercase().contains(q) ||
            keywords.contains(q)
    }

    companion object {
        fun fromName(name: String?): ShortcutGlyph = entries.firstOrNull { it.name == name } ?: KEY

        /** Best built-in glyph for an installed Android app, or null when nothing matches specifically. */
        fun suggestForPackage(packageName: String, label: String): ShortcutGlyph? {
            val pkg = packageName.lowercase()
            val lbl = label.lowercase()
            return when {
                pkg in Constants.KNOWN_PASSWORD_MANAGERS || "bitwarden" in lbl || "1password" in lbl || "keepass" in lbl -> KEY
                pkg.startsWith("com.google.android.apps.bard") || "gemini" in lbl -> GEMINI
                pkg.startsWith("com.openai.chatgpt") || "chatgpt" in lbl -> CHATGPT
                pkg.startsWith("com.anthropic.claude") || "claude" in lbl -> CLAUDE
                pkg.startsWith("ai.x.grok") || "grok" in lbl -> GROK
                pkg.startsWith("ai.perplexity") || "perplexity" in lbl -> PERPLEXITY
                pkg.startsWith("com.deepseek") || "deepseek" in lbl -> DEEPSEEK
                pkg.startsWith("com.microsoft.copilot") || "copilot" in lbl -> COPILOT
                pkg.startsWith("ai.mistral") || "mistral" in lbl -> MISTRAL
                pkg.startsWith("org.connectbot") || "connectbot" in lbl || "termius" in lbl || "juicessh" in lbl -> SSH
                pkg.startsWith("com.termux") || "termux" in lbl || "terminal" in lbl -> TERMINAL
                "antigravity" in lbl || lbl == "agy" -> ANTIGRAVITY
                "codex" in lbl -> CODEX
                "opencode" in lbl -> OPENCODE
                "cursor" in lbl -> CURSOR
                "crush" in lbl -> CRUSH
                "ollama" in lbl -> OLLAMA
                pkg.contains("dialer") || lbl == "phone" -> PHONE
                pkg.contains("messaging") || pkg == "com.whatsapp" || pkg == "org.thoughtcrime.securesms" ||
                    pkg == "org.telegram.messenger" || "messages" in lbl -> MESSAGES
                pkg == "com.slack" || pkg == "com.discord" || pkg == "com.microsoft.teams" -> CHAT
                pkg == "com.google.android.gm" || pkg.contains("mail") || pkg.contains("outlook") ||
                    pkg.contains("hey") || "mail" in lbl -> MAIL
                pkg.contains("camera") || "camera" in lbl -> CAMERA
                pkg == "com.google.android.apps.photos" || "photos" in lbl || "gallery" in lbl -> PHOTOS
                pkg.contains("spotify") || pkg.contains("music") || "music" in lbl -> MUSIC
                pkg.contains("podcast") || "podcast" in lbl -> PODCAST
                pkg.contains("youtube") || pkg.contains("netflix") || pkg.contains("plex") -> MEDIA
                pkg.contains("kindle") || pkg.contains("audible") || pkg.contains("libby") -> BOOK
                pkg.contains("maps") || pkg.contains("waze") || "maps" in lbl -> MAP
                pkg.contains("uber") || pkg.contains("lyft") || pkg.contains("tesla") || pkg.contains("rivian") -> CAR
                pkg.contains("calendar") || "calendar" in lbl -> CALENDAR
                pkg.contains("keep") || pkg.contains("obsidian") || pkg.contains("notion") || "notes" in lbl -> NOTES
                pkg.contains("todo") || pkg.contains("tasks") || pkg.contains("ticktick") -> TASKS
                pkg.contains("github") -> GIT
                pkg.contains("chrome") || pkg.contains("firefox") || pkg.contains("brave") || pkg.contains("duckduckgo") -> GLOBE
                pkg.contains("wallet") || pkg.contains("venmo") || pkg.contains("paypal") -> WALLET
                pkg.contains("amazon") || pkg.contains("ebay") -> SHOPPING
                pkg.contains("weather") || "weather" in lbl -> WEATHER
                pkg.contains("clock") || "clock" in lbl -> CLOCK
                pkg.contains("calculator") || "calculator" in lbl -> CALCULATOR
                pkg.contains("calm") || pkg.contains("headspace") -> SLEEP
                pkg.contains("strava") || pkg.contains("peloton") || pkg.contains("fitbit") -> RUN
                pkg.contains("nytimes") || pkg.contains("substack") || pkg.contains("reddit") -> NEWS
                pkg.contains("chess") -> CHESS
                else -> null
            }
        }

        /** Best built-in glyph for an SSH session link based on its nickname/URI/label. */
        fun suggestForSsh(url: String, label: String): ShortcutGlyph {
            val text = "$label $url".lowercase()
            return when {
                "antigravity" in text || "agy" in text -> ANTIGRAVITY
                "claude" in text -> CLAUDE
                "codex" in text -> CODEX
                "opencode" in text -> OPENCODE
                "cursor" in text -> CURSOR
                "crush" in text -> CRUSH
                "grok" in text -> GROK
                "ollama" in text -> OLLAMA
                "kimi" in text -> KIMI
                "qwen" in text -> QWEN
                "devin" in text -> DEVIN
                Regex("""\bpi\b""").containsMatchIn(text) -> PI
                else -> SSH
            }
        }

        /** Best built-in glyph for a web link based on its host/label. */
        fun suggestForWebUrl(url: String, label: String): ShortcutGlyph {
            val text = "$label $url".lowercase()
            return when {
                "gemini.google" in text || "gemini" in text -> GEMINI
                "chatgpt.com" in text || "openai.com" in text -> CHATGPT
                "claude.ai" in text -> CLAUDE
                "grok.com" in text || "x.ai" in text -> GROK
                "perplexity.ai" in text -> PERPLEXITY
                "deepseek.com" in text -> DEEPSEEK
                "github.com" in text -> GIT
                "mail." in text || "gmail" in text -> MAIL
                "youtube.com" in text -> MEDIA
                "news." in text || "nytimes" in text || "substack" in text -> NEWS
                else -> GLOBE
            }
        }
    }
}
