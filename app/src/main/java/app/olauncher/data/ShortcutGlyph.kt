package app.olauncher.data

import androidx.annotation.DrawableRes
import app.olauncher.R

/**
 * Monochrome vector icons a home-screen dock button can wear.
 *
 * Powered by open-source icon sets: Lucide (ISC), Simple Icons (CC0-1.0), and LobeHub Icons (MIT).
 * Stored by enum name so adding or reordering entries never changes a user's existing choice.
 */
enum class GlyphGroup(val label: String) {
    CORE("Launcher & Core"),
    AGENTS("AI & Agents"),
    APPS("Popular Apps"),
    COMMUNICATION("Communication"),
    WORK("Work & Dev"),
    MEDIA("Media & Reading"),
    LIFE("Travel & Daily"),
}

enum class ShortcutGlyph(
    @param:DrawableRes val icon: Int,
    val label: String,
    val group: GlyphGroup,
    val keywords: String = "",
) {
    // CORE
    SEARCH(R.drawable.ic_search, "Search", GlyphGroup.CORE, "apps drawer find web"),
    APPS(R.drawable.ic_glyph_apps, "Apps", GlyphGroup.CORE, "drawer grid launcher"),
    KEY(R.drawable.ic_key, "Key", GlyphGroup.CORE, "password bitwarden 1password pass vault"),
    LOCK(R.drawable.ic_glyph_lock, "Lock", GlyphGroup.CORE, "password security private vault"),
    SHIELD(R.drawable.ic_glyph_shield, "Shield", GlyphGroup.CORE, "security vpn authenticator 2fa"),
    TERMINAL(R.drawable.ic_glyph_terminal, "Terminal", GlyphGroup.CORE, "ssh shell connectbot termux cli console"),
    SSH(R.drawable.ic_glyph_ssh, "SSH", GlyphGroup.CORE, "connectbot remote server terminal linux"),
    SPARKLE(R.drawable.ic_glyph_sparkle, "Sparkle", GlyphGroup.CORE, "ai magic assistant"),
    STAR(R.drawable.ic_glyph_star, "Star", GlyphGroup.CORE, "favorite bookmark"),
    BOLT(R.drawable.ic_glyph_bolt, "Bolt", GlyphGroup.CORE, "fast quick action power"),
    FINGERPRINT(R.drawable.ic_glyph_fingerprint, "Fingerprint", GlyphGroup.CORE, "biometric auth passkey security"),
    KEY_ROUND(R.drawable.ic_glyph_key_round, "Passkey", GlyphGroup.CORE, "password auth vault"),
    SHIELD_CHECK(R.drawable.ic_glyph_shield_check, "Authenticator", GlyphGroup.CORE, "2fa totp security verified"),
    COMMAND(R.drawable.ic_glyph_command, "Command", GlyphGroup.CORE, "shortcut launcher quick"),
    LAYERS(R.drawable.ic_glyph_layers, "Layers", GlyphGroup.CORE, "stack workspace apps"),
    POWER(R.drawable.ic_glyph_power, "Power", GlyphGroup.CORE, "system control switch"),
    EYE(R.drawable.ic_glyph_eye, "Focus View", GlyphGroup.CORE, "watch preview monitor"),
    EYE_OFF(R.drawable.ic_glyph_eye_off, "Private", GlyphGroup.CORE, "hidden incognito privacy"),
    ROCKET(R.drawable.ic_glyph_rocket, "Launch", GlyphGroup.CORE, "fast boost startup"),
    CROWN(R.drawable.ic_glyph_crown, "Favorite", GlyphGroup.CORE, "top vip priority"),

    // AGENTS
    GEMINI(R.drawable.ic_glyph_gemini, "Gemini", GlyphGroup.AGENTS, "google bard ai assistant"),
    CHATGPT(R.drawable.ic_glyph_chatgpt, "ChatGPT", GlyphGroup.AGENTS, "openai gpt ai assistant"),
    CLAUDE(R.drawable.ic_glyph_claude, "Claude", GlyphGroup.AGENTS, "anthropic ai assistant"),
    CLAUDE_CODE(R.drawable.ic_glyph_claude_code, "Claude Code", GlyphGroup.AGENTS, "anthropic coding cli agent"),
    ANTIGRAVITY(R.drawable.ic_glyph_antigravity, "Antigravity", GlyphGroup.AGENTS, "agy google coding agent"),
    GROK(R.drawable.ic_glyph_grok, "Grok", GlyphGroup.AGENTS, "xai x ai assistant"),
    CODEX(R.drawable.ic_glyph_codex, "Codex", GlyphGroup.AGENTS, "openai cli coding agent"),
    OPENCODE(R.drawable.ic_glyph_opencode, "OpenCode", GlyphGroup.AGENTS, "coding cli agent terminal"),
    CURSOR(R.drawable.ic_glyph_cursor, "Cursor", GlyphGroup.AGENTS, "editor coding ide ai"),
    CRUSH(R.drawable.ic_glyph_crush, "Crush", GlyphGroup.AGENTS, "charm cli coding agent"),
    PI(R.drawable.ic_glyph_pi, "Pi", GlyphGroup.AGENTS, "coding agent ai cli"),
    HERMES(R.drawable.ic_glyph_hermes, "Hermes", GlyphGroup.AGENTS, "agent assistant cli"),
    HERDR(R.drawable.ic_glyph_herdr, "Herdr", GlyphGroup.AGENTS, "terminal multiplexer ssh coding agents ram"),
    GEMINI_CLI(R.drawable.ic_glyph_gemini_cli, "Gemini CLI", GlyphGroup.AGENTS, "google terminal coding agent"),
    PERPLEXITY(R.drawable.ic_glyph_perplexity, "Perplexity", GlyphGroup.AGENTS, "search ai research"),
    DEEPSEEK(R.drawable.ic_glyph_deepseek, "DeepSeek", GlyphGroup.AGENTS, "ai chat model"),
    COPILOT(R.drawable.ic_glyph_copilot, "Copilot", GlyphGroup.AGENTS, "github microsoft ai coding"),
    MS_COPILOT(R.drawable.ic_glyph_ms_copilot, "MS Copilot", GlyphGroup.AGENTS, "microsoft ai assistant"),
    OLLAMA(R.drawable.ic_glyph_ollama, "Ollama", GlyphGroup.AGENTS, "local llm model"),
    MISTRAL(R.drawable.ic_glyph_mistral, "Mistral", GlyphGroup.AGENTS, "le chat ai"),
    KIMI(R.drawable.ic_glyph_kimi, "Kimi", GlyphGroup.AGENTS, "moonshot ai assistant"),
    QWEN(R.drawable.ic_glyph_qwen, "Qwen", GlyphGroup.AGENTS, "alibaba ai assistant"),
    DEVIN(R.drawable.ic_glyph_devin, "Devin", GlyphGroup.AGENTS, "cognition coding agent"),
    ANTHROPIC(R.drawable.ic_glyph_anthropic, "Anthropic", GlyphGroup.AGENTS, "claude ai lab"),
    WINDSURF(R.drawable.ic_glyph_windsurf, "Windsurf", GlyphGroup.AGENTS, "codeium ide coding ai"),
    CLINE(R.drawable.ic_glyph_cline, "Cline", GlyphGroup.AGENTS, "coding agent vscode"),
    AMP(R.drawable.ic_glyph_amp, "Amp", GlyphGroup.AGENTS, "sourcegraph coding agent"),
    REPLIT(R.drawable.ic_glyph_replit, "Replit", GlyphGroup.AGENTS, "coding cloud agent"),
    V0(R.drawable.ic_glyph_v0, "v0", GlyphGroup.AGENTS, "vercel ui ai"),
    LOVABLE(R.drawable.ic_glyph_lovable, "Lovable", GlyphGroup.AGENTS, "app builder ai"),
    MANUS(R.drawable.ic_glyph_manus, "Manus", GlyphGroup.AGENTS, "autonomous agent ai"),
    MCP(R.drawable.ic_glyph_mcp, "MCP", GlyphGroup.AGENTS, "model context protocol tools"),
    HUGGINGFACE(R.drawable.ic_glyph_huggingface, "Hugging Face", GlyphGroup.AGENTS, "models open source ai"),
    META_AI(R.drawable.ic_glyph_meta_ai, "Meta AI", GlyphGroup.AGENTS, "llama assistant"),
    NOTEBOOKLM(R.drawable.ic_glyph_notebooklm, "NotebookLM", GlyphGroup.AGENTS, "google notes research podcast"),
    LMSTUDIO(R.drawable.ic_glyph_lmstudio, "LM Studio", GlyphGroup.AGENTS, "local llm model"),
    OPENROUTER(R.drawable.ic_glyph_openrouter, "OpenRouter", GlyphGroup.AGENTS, "llm api models"),
    POE(R.drawable.ic_glyph_poe, "Poe", GlyphGroup.AGENTS, "quora ai chat bots"),
    MIDJOURNEY(R.drawable.ic_glyph_midjourney, "Midjourney", GlyphGroup.AGENTS, "image art generation ai"),
    SUNO(R.drawable.ic_glyph_suno, "Suno", GlyphGroup.AGENTS, "music audio generation ai"),
    ELEVENLABS(R.drawable.ic_glyph_elevenlabs, "ElevenLabs", GlyphGroup.AGENTS, "voice speech tts ai"),
    RUNWAY(R.drawable.ic_glyph_runway, "Runway", GlyphGroup.AGENTS, "video generation ai"),
    SORA(R.drawable.ic_glyph_sora, "Sora", GlyphGroup.AGENTS, "openai video ai"),
    GROQ(R.drawable.ic_glyph_groq, "Groq", GlyphGroup.AGENTS, "fast inference llm"),
    COHERE(R.drawable.ic_glyph_cohere, "Cohere", GlyphGroup.AGENTS, "command ai"),
    AI(R.drawable.ic_category_ai, "Agents", GlyphGroup.AGENTS, "ai assistant sparkle"),
    BOT(R.drawable.ic_glyph_bot, "Bot", GlyphGroup.AGENTS, "robot agent automation"),
    BRAIN(R.drawable.ic_glyph_brain, "Brain", GlyphGroup.AGENTS, "ai intelligence think memory"),
    CPU(R.drawable.ic_glyph_cpu, "Compute", GlyphGroup.AGENTS, "chip gpu model ai"),

    // APPS
    BITWARDEN(R.drawable.ic_glyph_bitwarden, "Bitwarden", GlyphGroup.APPS, "password manager vault security"),
    ONEPASSWORD(R.drawable.ic_glyph_1password, "1Password", GlyphGroup.APPS, "password manager vault security"),
    KEEPASSXC(R.drawable.ic_glyph_keepassxc, "KeePass", GlyphGroup.APPS, "keepassdx keepass2android password vault"),
    PROTONMAIL(R.drawable.ic_glyph_protonmail, "Proton Mail", GlyphGroup.APPS, "email encrypted privacy"),
    PROTONVPN(R.drawable.ic_glyph_protonvpn, "Proton VPN", GlyphGroup.APPS, "vpn privacy security"),
    GMAIL(R.drawable.ic_glyph_gmail, "Gmail", GlyphGroup.APPS, "google mail email"),
    THUNDERBIRD(R.drawable.ic_glyph_thunderbird, "Thunderbird", GlyphGroup.APPS, "email k9 mail"),
    WHATSAPP(R.drawable.ic_glyph_whatsapp, "WhatsApp", GlyphGroup.APPS, "chat messages sms meta"),
    SIGNAL(R.drawable.ic_glyph_signal, "Signal", GlyphGroup.APPS, "private encrypted messages chat"),
    TELEGRAM(R.drawable.ic_glyph_telegram, "Telegram", GlyphGroup.APPS, "messages chat channels"),
    DISCORD(R.drawable.ic_glyph_discord, "Discord", GlyphGroup.APPS, "chat voice gaming community"),
    ZOOM(R.drawable.ic_glyph_zoom, "Zoom", GlyphGroup.APPS, "video call meeting work"),
    GOOGLEMEET(R.drawable.ic_glyph_googlemeet, "Google Meet", GlyphGroup.APPS, "video call meeting"),
    X_BRAND(R.drawable.ic_glyph_x_brand, "X", GlyphGroup.APPS, "twitter social feed"),
    REDDIT(R.drawable.ic_glyph_reddit, "Reddit", GlyphGroup.APPS, "forum social news"),
    BLUESKY(R.drawable.ic_glyph_bluesky, "Bluesky", GlyphGroup.APPS, "bsky social microblog"),
    MASTODON(R.drawable.ic_glyph_mastodon, "Mastodon", GlyphGroup.APPS, "fediverse social"),
    INSTAGRAM(R.drawable.ic_glyph_instagram, "Instagram", GlyphGroup.APPS, "photos reels social"),
    THREADS(R.drawable.ic_glyph_threads, "Threads", GlyphGroup.APPS, "meta social chat"),
    TIKTOK(R.drawable.ic_glyph_tiktok, "TikTok", GlyphGroup.APPS, "video short social"),
    FACEBOOK(R.drawable.ic_glyph_facebook, "Facebook", GlyphGroup.APPS, "meta social"),
    SNAPCHAT(R.drawable.ic_glyph_snapchat, "Snapchat", GlyphGroup.APPS, "chat camera social"),
    PINTEREST(R.drawable.ic_glyph_pinterest, "Pinterest", GlyphGroup.APPS, "boards ideas design"),
    OBSIDIAN(R.drawable.ic_glyph_obsidian, "Obsidian", GlyphGroup.APPS, "notes markdown knowledge pkm"),
    NOTION(R.drawable.ic_glyph_notion, "Notion", GlyphGroup.APPS, "notes wiki docs workspace"),
    TODOIST(R.drawable.ic_glyph_todoist, "Todoist", GlyphGroup.APPS, "tasks checklist productivity"),
    LINEAR(R.drawable.ic_glyph_linear, "Linear", GlyphGroup.APPS, "issues project dev"),
    GOOGLECALENDAR(R.drawable.ic_glyph_googlecalendar, "Google Calendar", GlyphGroup.APPS, "schedule events"),
    GOOGLEDRIVE(R.drawable.ic_glyph_googledrive, "Google Drive", GlyphGroup.APPS, "cloud files docs"),
    GOOGLEPHOTOS(R.drawable.ic_glyph_googlephotos, "Google Photos", GlyphGroup.APPS, "gallery pictures"),
    DROPBOX(R.drawable.ic_glyph_dropbox, "Dropbox", GlyphGroup.APPS, "cloud files sync"),
    ICLOUD(R.drawable.ic_glyph_icloud, "iCloud", GlyphGroup.APPS, "apple cloud sync"),
    NEXTCLOUD(R.drawable.ic_glyph_nextcloud, "Nextcloud", GlyphGroup.APPS, "selfhosted cloud files"),
    GITHUB(R.drawable.ic_glyph_github, "GitHub", GlyphGroup.APPS, "git code repo pr"),
    GITLAB(R.drawable.ic_glyph_gitlab, "GitLab", GlyphGroup.APPS, "git code repo ci"),
    DOCKER(R.drawable.ic_glyph_docker, "Docker", GlyphGroup.APPS, "containers devops"),
    KUBERNETES(R.drawable.ic_glyph_kubernetes, "Kubernetes", GlyphGroup.APPS, "k8s cluster devops"),
    TAILSCALE(R.drawable.ic_glyph_tailscale, "Tailscale", GlyphGroup.APPS, "vpn mesh network ssh"),
    WIREGUARD(R.drawable.ic_glyph_wireguard, "WireGuard", GlyphGroup.APPS, "vpn tunnel network"),
    LINUX(R.drawable.ic_glyph_linux, "Linux", GlyphGroup.APPS, "tux server ssh terminal"),
    ARCHLINUX(R.drawable.ic_glyph_archlinux, "Arch Linux", GlyphGroup.APPS, "linux desktop terminal"),
    NEOVIM(R.drawable.ic_glyph_neovim, "Neovim", GlyphGroup.APPS, "nvim vim editor code"),
    VERCEL(R.drawable.ic_glyph_vercel, "Vercel", GlyphGroup.APPS, "deploy web cloud"),
    CLOUDFLARE(R.drawable.ic_glyph_cloudflare, "Cloudflare", GlyphGroup.APPS, "dns warp cdn"),
    FIREFOX(R.drawable.ic_glyph_firefox, "Firefox", GlyphGroup.APPS, "browser web mozilla"),
    CHROME(R.drawable.ic_glyph_chrome, "Chrome", GlyphGroup.APPS, "google browser web"),
    BRAVE(R.drawable.ic_glyph_brave, "Brave", GlyphGroup.APPS, "browser privacy web"),
    DUCKDUCKGO(R.drawable.ic_glyph_duckduckgo, "DuckDuckGo", GlyphGroup.APPS, "search browser privacy"),
    ARC(R.drawable.ic_glyph_arc, "Arc", GlyphGroup.APPS, "browser web search"),
    VIVALDI(R.drawable.ic_glyph_vivaldi, "Vivaldi", GlyphGroup.APPS, "browser web"),
    KAGI(R.drawable.ic_glyph_kagi, "Kagi", GlyphGroup.APPS, "search web private"),
    SPOTIFY(R.drawable.ic_glyph_spotify, "Spotify", GlyphGroup.APPS, "music audio podcasts"),
    YOUTUBE(R.drawable.ic_glyph_youtube, "YouTube", GlyphGroup.APPS, "video streaming"),
    YOUTUBEMUSIC(R.drawable.ic_glyph_youtubemusic, "YouTube Music", GlyphGroup.APPS, "music audio"),
    APPLEMUSIC(R.drawable.ic_glyph_applemusic, "Apple Music", GlyphGroup.APPS, "music audio"),
    TIDAL(R.drawable.ic_glyph_tidal, "Tidal", GlyphGroup.APPS, "music hifi audio"),
    SOUNDCLOUD(R.drawable.ic_glyph_soundcloud, "SoundCloud", GlyphGroup.APPS, "music audio tracks"),
    NETFLIX(R.drawable.ic_glyph_netflix, "Netflix", GlyphGroup.APPS, "movies tv streaming"),
    PLEX(R.drawable.ic_glyph_plex, "Plex", GlyphGroup.APPS, "movies tv media server"),
    JELLYFIN(R.drawable.ic_glyph_jellyfin, "Jellyfin", GlyphGroup.APPS, "movies media selfhosted"),
    POCKETCASTS(R.drawable.ic_glyph_pocketcasts, "Pocket Casts", GlyphGroup.APPS, "podcasts audio"),
    AUDIBLE(R.drawable.ic_glyph_audible, "Audible", GlyphGroup.APPS, "audiobooks books"),
    TWITCH(R.drawable.ic_glyph_twitch, "Twitch", GlyphGroup.APPS, "live stream gaming"),
    STEAM(R.drawable.ic_glyph_steam, "Steam", GlyphGroup.APPS, "games gaming valve"),
    CHESSCOM(R.drawable.ic_glyph_chesscom, "Chess.com", GlyphGroup.APPS, "chess board game"),
    LICHESS(R.drawable.ic_glyph_lichess, "Lichess", GlyphGroup.APPS, "chess open source game"),
    GOODREADS(R.drawable.ic_glyph_goodreads, "Goodreads", GlyphGroup.APPS, "books reading"),
    LETTERBOXD(R.drawable.ic_glyph_letterboxd, "Letterboxd", GlyphGroup.APPS, "movies film diary"),
    IMDB(R.drawable.ic_glyph_imdb, "IMDb", GlyphGroup.APPS, "movies tv ratings"),
    WIKIPEDIA(R.drawable.ic_glyph_wikipedia, "Wikipedia", GlyphGroup.APPS, "encyclopedia reference"),
    SUBSTACK(R.drawable.ic_glyph_substack, "Substack", GlyphGroup.APPS, "newsletters reading news"),
    MEDIUM(R.drawable.ic_glyph_medium, "Medium", GlyphGroup.APPS, "articles reading blog"),
    INSTAPAPER(R.drawable.ic_glyph_instapaper, "Instapaper", GlyphGroup.APPS, "read later bookmarks"),
    FEEDLY(R.drawable.ic_glyph_feedly, "Feedly", GlyphGroup.APPS, "rss feeds news"),
    HACKERNEWS(R.drawable.ic_glyph_hackernews, "Hacker News", GlyphGroup.APPS, "yc tech news"),
    DUOLINGO(R.drawable.ic_glyph_duolingo, "Duolingo", GlyphGroup.APPS, "language learning streak"),
    ANKI(R.drawable.ic_glyph_anki, "Anki", GlyphGroup.APPS, "flashcards study spaced repetition"),
    GOOGLEMAPS(R.drawable.ic_glyph_googlemaps, "Google Maps", GlyphGroup.APPS, "navigation directions"),
    WAZE(R.drawable.ic_glyph_waze, "Waze", GlyphGroup.APPS, "navigation traffic driving"),
    UBER(R.drawable.ic_glyph_uber, "Uber", GlyphGroup.APPS, "rideshare taxi eats"),
    LYFT(R.drawable.ic_glyph_lyft, "Lyft", GlyphGroup.APPS, "rideshare taxi"),
    AIRBNB(R.drawable.ic_glyph_airbnb, "Airbnb", GlyphGroup.APPS, "travel stays hotel"),
    TESLA(R.drawable.ic_glyph_tesla, "Tesla", GlyphGroup.APPS, "ev car driving"),
    STRAVA(R.drawable.ic_glyph_strava, "Strava", GlyphGroup.APPS, "running cycling fitness"),
    GARMIN(R.drawable.ic_glyph_garmin, "Garmin", GlyphGroup.APPS, "watch running fitness"),
    PELOTON(R.drawable.ic_glyph_peloton, "Peloton", GlyphGroup.APPS, "cycling workout fitness"),
    FITBIT(R.drawable.ic_glyph_fitbit, "Fitbit", GlyphGroup.APPS, "steps sleep health"),
    HOMEASSISTANT(R.drawable.ic_glyph_homeassistant, "Home Assistant", GlyphGroup.APPS, "smart home automation"),
    PHILIPSHUE(R.drawable.ic_glyph_philipshue, "Philips Hue", GlyphGroup.APPS, "smart lights home"),
    SONOS(R.drawable.ic_glyph_sonos, "Sonos", GlyphGroup.APPS, "speakers audio home"),
    PAYPAL(R.drawable.ic_glyph_paypal, "PayPal", GlyphGroup.APPS, "payments money"),
    VENMO(R.drawable.ic_glyph_venmo, "Venmo", GlyphGroup.APPS, "payments money split"),
    CASHAPP(R.drawable.ic_glyph_cashapp, "Cash App", GlyphGroup.APPS, "payments money"),
    COINBASE(R.drawable.ic_glyph_coinbase, "Coinbase", GlyphGroup.APPS, "crypto bitcoin finance"),
    ROBINHOOD(R.drawable.ic_glyph_robinhood, "Robinhood", GlyphGroup.APPS, "stocks investing finance"),
    STRIPE(R.drawable.ic_glyph_stripe, "Stripe", GlyphGroup.APPS, "payments business dashboard"),
    EBAY(R.drawable.ic_glyph_ebay, "eBay", GlyphGroup.APPS, "shopping auctions"),
    SHOPIFY(R.drawable.ic_glyph_shopify, "Shopify", GlyphGroup.APPS, "store ecommerce shop"),
    PYTHON(R.drawable.ic_glyph_python, "Python", GlyphGroup.APPS, "code dev script"),
    RUST(R.drawable.ic_glyph_rust, "Rust", GlyphGroup.APPS, "code dev cargo"),
    GOLANG(R.drawable.ic_glyph_golang, "Go", GlyphGroup.APPS, "golang code dev"),
    ANDROID(R.drawable.ic_glyph_android, "Android", GlyphGroup.APPS, "phone mobile dev"),
    APPLE(R.drawable.ic_glyph_apple, "Apple", GlyphGroup.APPS, "mac ios"),

    // COMMUNICATION
    PHONE(R.drawable.ic_glyph_phone, "Phone", GlyphGroup.COMMUNICATION, "call dialer"),
    MESSAGES(R.drawable.ic_glyph_messages, "Messages", GlyphGroup.COMMUNICATION, "sms text whatsapp signal telegram"),
    CHAT(R.drawable.ic_glyph_chat, "Chat", GlyphGroup.COMMUNICATION, "message discord slack teams"),
    PEOPLE(R.drawable.ic_category_people, "People", GlyphGroup.COMMUNICATION, "chat group"),
    MAIL(R.drawable.ic_glyph_mail, "Mail", GlyphGroup.COMMUNICATION, "email gmail outlook proton fastmail hey"),
    INBOX(R.drawable.ic_glyph_inbox, "Inbox", GlyphGroup.COMMUNICATION, "email messages tray"),
    SEND(R.drawable.ic_glyph_send, "Send", GlyphGroup.COMMUNICATION, "telegram share message"),
    VIDEO_CALL(R.drawable.ic_glyph_video_call, "Video call", GlyphGroup.COMMUNICATION, "meet zoom facetime teams"),
    CONTACTS(R.drawable.ic_glyph_contacts, "Contacts", GlyphGroup.COMMUNICATION, "address book person"),
    USERS(R.drawable.ic_glyph_users, "Group", GlyphGroup.COMMUNICATION, "team family contacts"),
    SOCIAL(R.drawable.ic_category_social, "Social", GlyphGroup.COMMUNICATION, "bluesky mastodon instagram threads"),
    FAMILY(R.drawable.ic_category_family, "Family", GlyphGroup.COMMUNICATION, "kids school parent"),
    MIC(R.drawable.ic_glyph_mic, "Voice", GlyphGroup.COMMUNICATION, "microphone recorder memo"),
    BELL(R.drawable.ic_glyph_bell, "Alerts", GlyphGroup.COMMUNICATION, "notification reminder"),
    BROADCAST(R.drawable.ic_glyph_broadcast, "Broadcast", GlyphGroup.COMMUNICATION, "live stream signal"),
    AT_SIGN(R.drawable.ic_glyph_at, "Mention", GlyphGroup.COMMUNICATION, "threads email social"),
    HASH(R.drawable.ic_glyph_hash, "Channels", GlyphGroup.COMMUNICATION, "slack irc tag"),
    FORUM(R.drawable.ic_glyph_forum, "Forum", GlyphGroup.COMMUNICATION, "reddit hacker news community"),
    MEGAPHONE(R.drawable.ic_glyph_megaphone, "Announcements", GlyphGroup.COMMUNICATION, "news updates"),
    VOICEMAIL(R.drawable.ic_glyph_voicemail, "Voicemail", GlyphGroup.COMMUNICATION, "phone messages"),
    SHARE(R.drawable.ic_glyph_share, "Share", GlyphGroup.COMMUNICATION, "social network link"),
    PHONE_CALL(R.drawable.ic_glyph_phone_call, "Dial", GlyphGroup.COMMUNICATION, "voice ring"),
    GLOBE_CHAT(R.drawable.ic_glyph_languages, "Translate", GlyphGroup.COMMUNICATION, "language dictionary"),

    // WORK
    CALENDAR(R.drawable.ic_glyph_calendar, "Calendar", GlyphGroup.WORK, "schedule events date"),
    CALENDAR_DAYS(R.drawable.ic_glyph_calendar_days, "Schedule", GlyphGroup.WORK, "agenda planner"),
    NOTES(R.drawable.ic_glyph_notes, "Notes", GlyphGroup.WORK, "keep obsidian notion docs memo"),
    STICKY_NOTE(R.drawable.ic_glyph_sticky_note, "Quick Note", GlyphGroup.WORK, "keep postit memo"),
    TASKS(R.drawable.ic_glyph_tasks, "Tasks", GlyphGroup.WORK, "todoist ticktick checklist reminders"),
    CHECK_CIRCLE(R.drawable.ic_glyph_check_circle, "Done", GlyphGroup.WORK, "tasks habits goals"),
    PENCIL(R.drawable.ic_glyph_pencil, "Write", GlyphGroup.WORK, "journal edit draft"),
    PEN_TOOL(R.drawable.ic_glyph_pen_tool, "Design", GlyphGroup.WORK, "figma vector draw"),
    FOCUS(R.drawable.ic_category_focus, "Focus", GlyphGroup.WORK, "productivity work"),
    FOLDER(R.drawable.ic_glyph_folder, "Files", GlyphGroup.WORK, "documents drive dropbox"),
    FILE_TEXT(R.drawable.ic_glyph_file_text, "Docs", GlyphGroup.WORK, "word pdf document"),
    FILE_CODE(R.drawable.ic_glyph_file_code, "Source", GlyphGroup.WORK, "script editor code"),
    SPREADSHEET(R.drawable.ic_glyph_spreadsheet, "Sheets", GlyphGroup.WORK, "excel table data"),
    CODE(R.drawable.ic_glyph_code, "Code", GlyphGroup.WORK, "dev ide programming"),
    BRACES(R.drawable.ic_glyph_braces, "JSON", GlyphGroup.WORK, "api dev code"),
    GIT(R.drawable.ic_glyph_git, "Git", GlyphGroup.WORK, "github gitlab repo branch"),
    GIT_PR(R.drawable.ic_glyph_git_pr, "Pull Request", GlyphGroup.WORK, "github code review"),
    BUG(R.drawable.ic_glyph_bug, "Issues", GlyphGroup.WORK, "debug tracker"),
    SERVER(R.drawable.ic_glyph_server, "Server", GlyphGroup.WORK, "homelab ssh host linux"),
    DATABASE(R.drawable.ic_glyph_database, "Database", GlyphGroup.WORK, "sql storage data"),
    HARD_DRIVE(R.drawable.ic_glyph_hard_drive, "Storage", GlyphGroup.WORK, "nas backup disk"),
    CLOUD(R.drawable.ic_glyph_cloud, "Cloud", GlyphGroup.WORK, "drive sync storage"),
    LAPTOP(R.drawable.ic_glyph_laptop, "Laptop", GlyphGroup.WORK, "remote desktop ssh computer"),
    MONITOR(R.drawable.ic_glyph_monitor, "Desktop", GlyphGroup.WORK, "screen remote workstation"),
    KEYBOARD(R.drawable.ic_glyph_keyboard, "Keyboard", GlyphGroup.WORK, "typing input"),
    CALCULATOR(R.drawable.ic_glyph_calculator, "Calculator", GlyphGroup.WORK, "math numbers"),
    CLOCK(R.drawable.ic_glyph_clock, "Clock", GlyphGroup.WORK, "time alarm world"),
    ALARM(R.drawable.ic_glyph_alarm, "Alarm", GlyphGroup.WORK, "wake morning clock"),
    TIMER(R.drawable.ic_glyph_timer, "Timer", GlyphGroup.WORK, "stopwatch pomodoro"),
    HOURGLASS(R.drawable.ic_glyph_hourglass, "Pomodoro", GlyphGroup.WORK, "focus countdown"),
    BRIEFCASE(R.drawable.ic_glyph_briefcase, "Work", GlyphGroup.WORK, "office business"),
    BUILDING(R.drawable.ic_glyph_building, "Office", GlyphGroup.WORK, "company enterprise"),
    GLOBE(R.drawable.ic_glyph_globe, "Browser", GlyphGroup.WORK, "web chrome firefox brave safari internet"),
    LINK(R.drawable.ic_glyph_link, "Web link", GlyphGroup.WORK, "url site bookmark"),
    NEWS(R.drawable.ic_category_news, "News", GlyphGroup.WORK, "nyt wsj substack reader"),
    NEWSPAPER(R.drawable.ic_glyph_newspaper, "Reader", GlyphGroup.WORK, "press news articles"),
    RSS(R.drawable.ic_glyph_rss, "Feeds", GlyphGroup.WORK, "rss feedly blog"),
    BOOKMARK(R.drawable.ic_glyph_bookmark, "Bookmark", GlyphGroup.WORK, "save read later"),
    ARCHIVE(R.drawable.ic_glyph_archive, "Archive", GlyphGroup.WORK, "box storage"),
    CLIPBOARD(R.drawable.ic_glyph_clipboard, "Clipboard", GlyphGroup.WORK, "copy paste list"),
    QR(R.drawable.ic_glyph_qr, "Scanner", GlyphGroup.WORK, "qr barcode"),
    SCAN(R.drawable.ic_glyph_scan, "Scan Doc", GlyphGroup.WORK, "ocr pdf camera"),
    PRINTER(R.drawable.ic_glyph_printer, "Print", GlyphGroup.WORK, "document scanner"),
    PRINTER_3D(R.drawable.ic_glyph_printer3d, "3D printer", GlyphGroup.WORK, "3d print maker filament bambu prusa creality octoprint"),
    WORKFLOW(R.drawable.ic_glyph_workflow, "Automation", GlyphGroup.WORK, "shortcuts n8n zapier"),
    KANBAN(R.drawable.ic_glyph_kanban, "Board", GlyphGroup.WORK, "trello linear jira"),
    TARGET(R.drawable.ic_glyph_target, "Goals", GlyphGroup.WORK, "habits okr focus"),
    GRADUATION(R.drawable.ic_glyph_graduation, "Study", GlyphGroup.WORK, "school university course"),
    LIGHT_IDEA(R.drawable.ic_glyph_flask, "Lab", GlyphGroup.WORK, "experiments science test"),

    // MEDIA
    CAMERA(R.drawable.ic_glyph_camera, "Camera", GlyphGroup.MEDIA, "photo snap lens"),
    APERTURE(R.drawable.ic_glyph_aperture, "Pro Camera", GlyphGroup.MEDIA, "lens raw photography"),
    PHOTOS(R.drawable.ic_glyph_photos, "Photos", GlyphGroup.MEDIA, "gallery images pictures"),
    MUSIC(R.drawable.ic_glyph_music, "Music", GlyphGroup.MEDIA, "spotify apple tidal youtube music"),
    HEADPHONES(R.drawable.ic_glyph_headphones, "Listen", GlyphGroup.MEDIA, "audio music headphones"),
    AUDIO(R.drawable.ic_category_audio, "Audio", GlyphGroup.MEDIA, "sound music"),
    SPEAKER(R.drawable.ic_glyph_speaker, "Audio Out", GlyphGroup.MEDIA, "sound speaker cast"),
    DISC(R.drawable.ic_glyph_disc, "Albums", GlyphGroup.MEDIA, "vinyl records music"),
    GUITAR(R.drawable.ic_glyph_guitar, "Instrument", GlyphGroup.MEDIA, "music tabs tuner"),
    PODCAST(R.drawable.ic_glyph_podcast, "Podcasts", GlyphGroup.MEDIA, "pocket casts audible overcast"),
    RADIO(R.drawable.ic_glyph_radio, "Radio", GlyphGroup.MEDIA, "fm tuner live"),
    MEDIA(R.drawable.ic_category_media, "Video", GlyphGroup.MEDIA, "youtube netflix twitch play"),
    PLAY(R.drawable.ic_glyph_play, "Play", GlyphGroup.MEDIA, "stream video player"),
    FILM(R.drawable.ic_glyph_film, "Movies", GlyphGroup.MEDIA, "cinema plex jellyfin"),
    CLAPPER(R.drawable.ic_glyph_clapper, "Cinema", GlyphGroup.MEDIA, "films video edit"),
    TV(R.drawable.ic_glyph_tv, "TV", GlyphGroup.MEDIA, "stream hulu disney"),
    BOOK(R.drawable.ic_glyph_book, "Book", GlyphGroup.MEDIA, "kindle libby read"),
    BOOKS(R.drawable.ic_category_books, "Books", GlyphGroup.MEDIA, "library ereader audible"),
    LIBRARY(R.drawable.ic_glyph_library, "Library", GlyphGroup.MEDIA, "libby books archive"),
    GAMES(R.drawable.ic_category_games, "Games", GlyphGroup.MEDIA, "play controller"),
    GAMEPAD(R.drawable.ic_glyph_gamepad, "Controller", GlyphGroup.MEDIA, "gaming steam xbox playstation"),
    DICE(R.drawable.ic_glyph_dice, "Tabletop", GlyphGroup.MEDIA, "board games rpg"),
    CHESS(R.drawable.ic_glyph_chess, "Chess", GlyphGroup.MEDIA, "board game strategy"),
    PUZZLE(R.drawable.ic_glyph_puzzle, "Puzzle", GlyphGroup.MEDIA, "crossword wordle sudoku"),
    TROPHY(R.drawable.ic_glyph_trophy, "Sports", GlyphGroup.MEDIA, "scores league games"),
    TICKET(R.drawable.ic_glyph_ticket, "Tickets", GlyphGroup.MEDIA, "concert theater movie"),
    EVENTS(R.drawable.ic_category_events, "Events", GlyphGroup.MEDIA, "shows concerts"),
    PALETTE(R.drawable.ic_glyph_palette, "Art", GlyphGroup.MEDIA, "design draw color"),
    BRUSH(R.drawable.ic_glyph_brush, "Paint", GlyphGroup.MEDIA, "sketch draw studio"),
    SCISSORS(R.drawable.ic_glyph_scissors, "Edit", GlyphGroup.MEDIA, "cut clip video photo"),

    // LIFE
    PIN(R.drawable.ic_glyph_pin, "Pin", GlyphGroup.LIFE, "location maps place"),
    MAP(R.drawable.ic_glyph_map, "Maps", GlyphGroup.LIFE, "google maps waze navigation"),
    NAVIGATION(R.drawable.ic_glyph_navigation, "Navigate", GlyphGroup.LIFE, "gps directions drive"),
    COMPASS(R.drawable.ic_glyph_compass, "Explore", GlyphGroup.LIFE, "direction travel"),
    PLACES(R.drawable.ic_category_places, "Travel", GlyphGroup.LIFE, "trip navigation"),
    CAR(R.drawable.ic_glyph_car, "Car", GlyphGroup.LIFE, "uber lyft tesla rivian driving"),
    FUEL(R.drawable.ic_glyph_fuel, "Fuel & EV", GlyphGroup.LIFE, "gas charge station"),
    TRANSIT(R.drawable.ic_glyph_transit, "Transit", GlyphGroup.LIFE, "train subway bus"),
    BUS(R.drawable.ic_glyph_bus, "Bus", GlyphGroup.LIFE, "commute transit"),
    BIKE(R.drawable.ic_glyph_bike, "Bike", GlyphGroup.LIFE, "cycling strava"),
    PLANE(R.drawable.ic_glyph_plane, "Flights", GlyphGroup.LIFE, "airline airport trip"),
    LUGGAGE(R.drawable.ic_glyph_luggage, "Trips", GlyphGroup.LIFE, "travel hotel itinerary"),
    HOTEL(R.drawable.ic_glyph_hotel, "Hotel", GlyphGroup.LIFE, "stays airbnb travel"),
    MOUNTAIN(R.drawable.ic_glyph_mountain, "Outdoors", GlyphGroup.LIFE, "hiking alltrails camping"),
    TENT(R.drawable.ic_glyph_tent, "Camping", GlyphGroup.LIFE, "outdoors parks"),
    DINING(R.drawable.ic_category_dining, "Dining", GlyphGroup.LIFE, "restaurant resy opentable"),
    UTENSILS(R.drawable.ic_glyph_utensils, "Food", GlyphGroup.LIFE, "restaurants delivery recipes"),
    COFFEE(R.drawable.ic_glyph_coffee, "Coffee", GlyphGroup.LIFE, "cafe starbucks drink"),
    CHEF(R.drawable.ic_glyph_chef, "Recipes", GlyphGroup.LIFE, "cooking kitchen"),
    WINE(R.drawable.ic_glyph_wine, "Drinks", GlyphGroup.LIFE, "bar dining"),
    SHOPPING(R.drawable.ic_category_shopping, "Shopping", GlyphGroup.LIFE, "amazon store cart"),
    CART(R.drawable.ic_glyph_cart, "Groceries", GlyphGroup.LIFE, "cart instacart market"),
    BAG(R.drawable.ic_glyph_bag, "Store", GlyphGroup.LIFE, "buy retail delivery"),
    PACKAGE(R.drawable.ic_glyph_package, "Deliveries", GlyphGroup.LIFE, "tracking ups fedex amazon"),
    GIFT(R.drawable.ic_glyph_gift, "Gifts", GlyphGroup.LIFE, "wishlist rewards"),
    TAG(R.drawable.ic_glyph_tag, "Deals", GlyphGroup.LIFE, "coupons price"),
    CARD(R.drawable.ic_glyph_card, "Card", GlyphGroup.LIFE, "credit pay wallet"),
    WALLET(R.drawable.ic_glyph_wallet, "Wallet", GlyphGroup.LIFE, "google wallet pay cash"),
    BANK(R.drawable.ic_glyph_bank, "Bank", GlyphGroup.LIFE, "chase fidelity schwab finance"),
    MONEY(R.drawable.ic_category_money, "Money", GlyphGroup.LIFE, "venmo paypal zelle budget"),
    RECEIPT(R.drawable.ic_glyph_receipt, "Expenses", GlyphGroup.LIFE, "budget bills splitwise"),
    PIGGY(R.drawable.ic_glyph_piggy, "Savings", GlyphGroup.LIFE, "budget ynab finance"),
    CHART(R.drawable.ic_glyph_chart, "Stocks", GlyphGroup.LIFE, "invest robinhood trading"),
    BITCOIN(R.drawable.ic_glyph_bitcoin, "Crypto", GlyphGroup.LIFE, "wallet finance"),
    HOUSE(R.drawable.ic_glyph_house, "Home", GlyphGroup.LIFE, "smart home nest"),
    LIGHTBULB(R.drawable.ic_glyph_lightbulb, "Lights", GlyphGroup.LIFE, "hue smart home idea"),
    THERMOMETER(R.drawable.ic_glyph_thermometer, "Climate", GlyphGroup.LIFE, "nest ecobee thermostat"),
    DOOR(R.drawable.ic_glyph_door, "Smart Lock", GlyphGroup.LIFE, "home security ring"),
    WEATHER(R.drawable.ic_glyph_weather, "Weather", GlyphGroup.LIFE, "forecast rain"),
    SUN(R.drawable.ic_glyph_sun, "Day", GlyphGroup.LIFE, "weather bright"),
    MOON(R.drawable.ic_glyph_moon, "Night", GlyphGroup.LIFE, "dark sleep dnd"),
    UMBRELLA(R.drawable.ic_glyph_umbrella, "Rain", GlyphGroup.LIFE, "weather radar"),
    SLEEP(R.drawable.ic_category_sleep, "Sleep", GlyphGroup.LIFE, "calm headspace meditate night"),
    HEART(R.drawable.ic_glyph_heart, "Heart", GlyphGroup.LIFE, "health favorite wellness"),
    HEART_PULSE(R.drawable.ic_glyph_heart_pulse, "Vitals", GlyphGroup.LIFE, "health monitor watch"),
    HEALTH(R.drawable.ic_category_health, "Health", GlyphGroup.LIFE, "medical mychart"),
    FITNESS(R.drawable.ic_glyph_fitness, "Fitness", GlyphGroup.LIFE, "gym workout peloton"),
    RUN(R.drawable.ic_glyph_run, "Steps", GlyphGroup.LIFE, "strava walking run exercise"),
    ACTIVITY(R.drawable.ic_glyph_activity, "Activity", GlyphGroup.LIFE, "fitness pulse tracker"),
    PILL(R.drawable.ic_glyph_pill, "Pharmacy", GlyphGroup.LIFE, "medicine health"),
    STETHOSCOPE(R.drawable.ic_glyph_stethoscope, "Doctor", GlyphGroup.LIFE, "medical mychart clinic"),
    WATER(R.drawable.ic_glyph_water, "Hydration", GlyphGroup.LIFE, "water track health"),
    APPLE_FRUIT(R.drawable.ic_glyph_nutrition, "Nutrition", GlyphGroup.LIFE, "calories diet food"),
    PAW(R.drawable.ic_glyph_paw, "Pets", GlyphGroup.LIFE, "dog cat vet"),
    BABY(R.drawable.ic_glyph_baby, "Kids", GlyphGroup.LIFE, "family daycare"),
    FLAME(R.drawable.ic_glyph_flame, "Streak", GlyphGroup.LIFE, "hot fire habits"),
    LEAF(R.drawable.ic_glyph_leaf, "Nature", GlyphGroup.LIFE, "trails outdoors"),
    FLOWER(R.drawable.ic_glyph_flower, "Mindful", GlyphGroup.LIFE, "meditation calm"),
    TOOLS(R.drawable.ic_category_tools, "Tools", GlyphGroup.LIFE, "utility settings"),
    WRENCH(R.drawable.ic_glyph_wrench, "Fix", GlyphGroup.LIFE, "repair utility"),
    HAMMER(R.drawable.ic_glyph_hammer, "Build", GlyphGroup.LIFE, "diy tools"),
    SLIDERS(R.drawable.ic_glyph_sliders, "Settings", GlyphGroup.LIFE, "preferences controls"),
    COG(R.drawable.ic_glyph_cog, "Gear", GlyphGroup.LIFE, "system preferences"),
    WIFI(R.drawable.ic_glyph_wifi, "Network", GlyphGroup.LIFE, "wifi hotspot tailscale"),
    BLUETOOTH(R.drawable.ic_glyph_bluetooth, "Bluetooth", GlyphGroup.LIFE, "devices audio"),
    BATTERY(R.drawable.ic_glyph_battery, "Battery", GlyphGroup.LIFE, "power charge"),
    FLASHLIGHT(R.drawable.ic_glyph_flashlight, "Torch", GlyphGroup.LIFE, "light flashlight"),
    RULER(R.drawable.ic_glyph_ruler, "Measure", GlyphGroup.LIFE, "level tape utility"),
    DOWNLOAD(R.drawable.ic_glyph_download, "Downloads", GlyphGroup.LIFE, "files saves");

    fun matchesQuery(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return label.lowercase().contains(q) ||
            name.lowercase().contains(q) ||
            group.label.lowercase().contains(q) ||
            keywords.contains(q)
    }

    companion object {
        fun fromName(name: String?, fallback: ShortcutGlyph = KEY): ShortcutGlyph =
            entries.firstOrNull { it.name == name } ?: fallback

        /** Best built-in glyph for an installed Android app, or null when nothing matches specifically. */
        fun suggestForPackage(packageName: String, label: String): ShortcutGlyph? {
            val pkg = packageName.lowercase()
            val lbl = label.lowercase()
            return when {
                pkg == "com.x8bit.bitwarden" || "bitwarden" in lbl -> BITWARDEN
                pkg.contains("1password") || "1password" in lbl -> ONEPASSWORD
                pkg.contains("keepass") || "keepass" in lbl -> KEEPASSXC
                pkg in Constants.KNOWN_PASSWORD_MANAGERS -> KEY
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
                "herdr" in lbl || pkg.contains("herdr") -> HERDR
                "codex" in lbl -> CODEX
                "opencode" in lbl -> OPENCODE
                "cursor" in lbl -> CURSOR
                "crush" in lbl -> CRUSH
                "ollama" in lbl -> OLLAMA
                pkg == "com.whatsapp" -> WHATSAPP
                pkg == "org.thoughtcrime.securesms" || "signal" in lbl -> SIGNAL
                pkg == "org.telegram.messenger" || "telegram" in lbl -> TELEGRAM
                pkg == "com.discord" || "discord" in lbl -> DISCORD
                pkg == "com.google.android.gm" || "gmail" in lbl -> GMAIL
                pkg.contains("proton") && pkg.contains("mail") -> PROTONMAIL
                pkg.contains("proton") && pkg.contains("vpn") -> PROTONVPN
                pkg.contains("thunderbird") || pkg.contains("k9") -> THUNDERBIRD
                pkg == "com.twitter.android" || lbl == "x" -> X_BRAND
                pkg.contains("reddit") -> REDDIT
                pkg.contains("bsky") || "bluesky" in lbl -> BLUESKY
                pkg.contains("mastodon") -> MASTODON
                pkg == "com.instagram.android" -> INSTAGRAM
                pkg == "com.instagram.barcelona" || "threads" in lbl -> THREADS
                pkg.contains("tiktok") || pkg.contains("musically") -> TIKTOK
                pkg == "com.facebook.katana" -> FACEBOOK
                pkg == "com.snapchat.android" -> SNAPCHAT
                pkg == "com.pinterest" -> PINTEREST
                pkg.contains("obsidian") -> OBSIDIAN
                pkg.contains("notion") -> NOTION
                pkg.contains("todoist") -> TODOIST
                pkg.contains("linear") -> LINEAR
                pkg == "com.google.android.calendar" -> GOOGLECALENDAR
                pkg == "com.google.android.apps.docs" -> GOOGLEDRIVE
                pkg == "com.google.android.apps.photos" -> GOOGLEPHOTOS
                pkg.contains("dropbox") -> DROPBOX
                pkg.contains("nextcloud") -> NEXTCLOUD
                pkg.contains("github") -> GITHUB
                pkg.contains("gitlab") -> GITLAB
                pkg.contains("tailscale") -> TAILSCALE
                pkg.contains("wireguard") -> WIREGUARD
                pkg.contains("firefox") -> FIREFOX
                pkg.contains("chrome") -> CHROME
                pkg.contains("brave") -> BRAVE
                pkg.contains("duckduckgo") -> DUCKDUCKGO
                pkg.contains("vivaldi") -> VIVALDI
                pkg.contains("spotify") -> SPOTIFY
                pkg == "com.google.android.apps.youtube.music" -> YOUTUBEMUSIC
                pkg.contains("youtube") -> YOUTUBE
                pkg.contains("apple.android.music") -> APPLEMUSIC
                pkg.contains("tidal") -> TIDAL
                pkg.contains("soundcloud") -> SOUNDCLOUD
                pkg.contains("netflix") -> NETFLIX
                pkg.contains("plex") -> PLEX
                pkg.contains("jellyfin") -> JELLYFIN
                pkg.contains("pocketcasts") || pkg.contains("shiftyjelly") -> POCKETCASTS
                pkg.contains("audible") -> AUDIBLE
                pkg.contains("twitch") -> TWITCH
                pkg.contains("valvesoftware") || "steam" in lbl -> STEAM
                pkg.contains("chess") -> CHESSCOM
                pkg.contains("lichess") -> LICHESS
                pkg.contains("goodreads") -> GOODREADS
                pkg.contains("letterboxd") -> LETTERBOXD
                pkg.contains("imdb") -> IMDB
                pkg.contains("wikipedia") -> WIKIPEDIA
                pkg.contains("substack") -> SUBSTACK
                pkg.contains("medium") -> MEDIUM
                pkg.contains("instapaper") -> INSTAPAPER
                pkg.contains("feedly") -> FEEDLY
                pkg.contains("duolingo") -> DUOLINGO
                pkg.contains("anki") -> ANKI
                pkg == "com.google.android.apps.maps" -> GOOGLEMAPS
                pkg.contains("waze") -> WAZE
                pkg.contains("ubercab") -> UBER
                pkg.contains("lyft") -> LYFT
                pkg.contains("airbnb") -> AIRBNB
                pkg.contains("tesla") -> TESLA
                pkg.contains("strava") -> STRAVA
                pkg.contains("garmin") -> GARMIN
                pkg.contains("peloton") -> PELOTON
                pkg.contains("fitbit") -> FITBIT
                pkg.contains("homeassistant") -> HOMEASSISTANT
                pkg.contains("hue") -> PHILIPSHUE
                pkg.contains("sonos") -> SONOS
                pkg.contains("paypal") -> PAYPAL
                pkg.contains("venmo") -> VENMO
                pkg.contains("squareup.cash") -> CASHAPP
                pkg.contains("coinbase") -> COINBASE
                pkg.contains("robinhood") -> ROBINHOOD
                pkg.contains("ebay") -> EBAY
                pkg.contains("shopify") -> SHOPIFY
                pkg.contains("zoom") -> ZOOM
                pkg.contains("tachyon") || pkg.contains("meetings") -> GOOGLEMEET
                pkg.contains("dialer") || lbl == "phone" -> PHONE
                pkg.contains("messaging") || "messages" in lbl -> MESSAGES
                pkg == "com.slack" || pkg == "com.microsoft.teams" -> CHAT
                pkg.contains("mail") || pkg.contains("outlook") || pkg.contains("hey") || "mail" in lbl -> MAIL
                pkg.contains("camera") || "camera" in lbl -> CAMERA
                "photos" in lbl || "gallery" in lbl -> PHOTOS
                pkg.contains("music") || "music" in lbl -> MUSIC
                pkg.contains("podcast") || "podcast" in lbl -> PODCAST
                pkg.contains("kindle") || pkg.contains("libby") -> BOOK
                pkg.contains("maps") || "maps" in lbl -> MAP
                pkg.contains("rivian") -> CAR
                pkg.contains("calendar") || "calendar" in lbl -> CALENDAR
                pkg.contains("keep") || "notes" in lbl -> NOTES
                pkg.contains("todo") || pkg.contains("tasks") || pkg.contains("ticktick") -> TASKS
                pkg.contains("wallet") -> WALLET
                listOf("bambu", "prusa", "octoprint", "3d print").any { it in lbl } -> PRINTER_3D
                pkg.contains("amazon") -> SHOPPING
                pkg.contains("weather") || "weather" in lbl -> WEATHER
                pkg.contains("clock") || "clock" in lbl -> CLOCK
                pkg.contains("calculator") || "calculator" in lbl -> CALCULATOR
                pkg.contains("calm") || pkg.contains("headspace") -> SLEEP
                pkg.contains("nytimes") -> NEWS
                else -> null
            }
        }

        /** Best built-in glyph for an SSH session link based on its nickname/URI/label. */
        fun suggestForSsh(url: String, label: String): ShortcutGlyph {
            val text = "$label $url".lowercase()
            return when {
                "antigravity" in text || "agy" in text -> ANTIGRAVITY
                "herdr" in text -> HERDR
                "claude" in text -> CLAUDE_CODE
                "codex" in text -> CODEX
                "opencode" in text -> OPENCODE
                "cursor" in text -> CURSOR
                "crush" in text -> CRUSH
                "hermes" in text -> HERMES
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
                "github.com" in text -> GITHUB
                "gitlab.com" in text -> GITLAB
                "reddit.com" in text -> REDDIT
                "news.ycombinator.com" in text -> HACKERNEWS
                "wikipedia.org" in text -> WIKIPEDIA
                "substack.com" in text -> SUBSTACK
                "mail." in text || "gmail" in text -> GMAIL
                "youtube.com" in text -> YOUTUBE
                "news." in text || "nytimes" in text -> NEWS
                else -> GLOBE
            }
        }
    }
}
