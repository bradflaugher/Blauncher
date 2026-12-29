package app.olauncher.helper

import android.content.Context
import android.content.pm.ApplicationInfo
import app.olauncher.data.AppCategory
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink

object AppCategorizer {
    /**
     * Known apps by package, for the ones whose names say little ("Chrome", "Venmo"). A key
     * matches its own package and any package under it ("com.ubercab" covers "com.ubercab.x"),
     * and the longest matching key wins, so "com.ubercab.eats" is Shopping while Uber is Travel.
     * Keys are lower case; package names are compared in lower case.
     */
    private val packageCategories: Map<String, AppCategory> = buildMap {
        fun put(category: AppCategory, vararg packages: String) = packages.forEach { put(it, category) }

        put(
            AppCategory.AI_AGENTS,
            "com.openai.chatgpt", "com.anthropic.claude", "com.google.android.apps.bard",
            "ai.perplexity.app.android", "com.microsoft.copilot", "com.deepseek.chat",
            "ai.x.grok", "ai.mistral.chat",
        )
        put(
            AppCategory.COMMUNICATION,
            // Messaging, calling, and contacts
            "com.google.android.apps.messaging", "com.google.android.dialer",
            "com.google.android.contacts", "com.samsung.android.messaging",
            "com.samsung.android.dialer", "com.samsung.android.app.contacts",
            "com.whatsapp", "org.thoughtcrime.securesms", "org.telegram.messenger",
            "com.facebook.orca", "com.discord", "com.google.android.apps.dynamite",
            "com.google.android.apps.tachyon", "com.google.android.apps.photos",
            "com.viber.voip", "jp.naver.line.android", "com.skype.raider", "com.groupme.android",
            // Team chat & meetings
            "com.slack", "com.microsoft.teams", "us.zoom.videomeetings", "com.cisco.wx2.android",
            // Email
            "com.google.android.gm", "com.microsoft.office.outlook", "ch.protonmail.android",
            "com.fastmail.app", "net.thunderbird.android", "com.fsck.k9", "com.readdle.spark",
            "com.yahoo.mobile.client.android.mail", "com.basecamp.hey", "com.superhuman.mail",
            "com.easilydo.mail", "me.bluemail.mail", "de.tutao.tutanota", "com.zoho.mail",
            // Social networks
            "com.facebook.katana", "com.instagram.android", "com.instagram.barcelona",
            "com.snapchat.android", "com.twitter.android", "xyz.blueskyweb.app",
            "org.joinmastodon.android", "com.linkedin.android", "com.nextdoor",
            "com.pinterest", "com.tumblr", "com.bereal.ft",
        )
        put(
            AppCategory.FAMILY,
            "com.classdojo.android", "com.remind101", "com.parentsquare.psapp",
            "seesaw.shadowpuppet.co.classroom", "com.brightwheel.android", "com.schoology.app",
            "com.powerschool.portal", "com.infinitecampus.campusportal",
            "com.instructure.parentapp", "com.instructure.candroid", "net.bloomz",
            "org.talkingpts.parents", "com.teamsnap.teamsnap", "io.gc.android",
            "com.life360.android.safetymapd", "com.google.android.apps.kids.familylink",
            "com.sportsengine.se",
        )
        put(
            AppCategory.NEWS,
            "com.nytimes.android", "wsj.reader_sp", "com.economist.lamarr",
            "com.google.android.apps.magazines", "flipboard.app", "com.devhd.feedly",
            "com.bbc.news", "com.cnn.mobile.android.phone", "com.npr.nprnews", "com.groundnews",
            "com.medium.reader", "com.reddit.frontpage", "com.washingtonpost.rainbow",
            "com.guardian", "com.foxnews.android", "com.substack.app",
        )
        put(
            AppCategory.MEDIA,
            "com.google.android.youtube", "com.netflix.mediaclient", "com.zhiliaoapp.musically",
            "tv.twitch.android.app", "com.hulu.plus", "com.disney.disneyplus", "com.wbd.stream",
            "com.amazon.avod.thirdpartyclient", "com.google.android.videos", "com.plexapp.android",
            "com.peacocktv.peacockandroid", "com.cbs.app", "com.crunchyroll.crunchyroid",
            "com.google.android.apps.youtube.kids", "com.apple.atve.androidtv.appletv",
            "org.jellyfin.mobile", "org.videolan.vlc", "com.vimeo.android.videoapp",
            "com.tubitv", "tv.pluto.android", "com.stremio.one", "org.xbmc.kodi",
            "com.google.android.apps.youtube.tv",
        )
        put(
            AppCategory.AUDIO,
            "com.spotify.music", "com.google.android.apps.youtube.music", "com.pandora.android",
            "com.apple.android.music", "com.soundcloud.android", "au.com.shiftyjelly.pocketcasts",
            "com.bambuna.podcastaddict", "com.shazam.android", "com.aspiro.tidal",
            "deezer.android.app", "com.amazon.mp3", "com.sonos.acr2", "de.danoeh.antennapod",
            "io.snipd.app", "com.bandcamp.android", "tunein.player", "com.sirius",
            "com.clearchannel.iheartradio.controller", "in.krosbits.musicolet",
            "com.maxmpz.audioplayer",
        )
        put(
            AppCategory.BOOKS,
            "com.amazon.kindle", "com.audible.application", "com.overdrive.mobile.android.libby",
            "com.google.android.apps.books", "com.kobobooks.android", "bn.ereader",
            "com.goodreads", "com.thestorygraph.thestorygraph", "com.hoopladigital.android",
            "com.scribd.app.reader0", "com.flyersoft.moonreader", "com.flyersoft.moonreaderp",
            "org.readera", "com.obreey.reader", "org.koreader.launcher", "wp.wattpad",
            "com.librofm.android", "com.blinkslabs.blinkist.android", "co.fable.app",
            "com.cliffweitzman.speechify2", "com.naver.linewebtoon", "com.marvel.unlimited",
            "com.dccomics.comics",
        )
        put(
            AppCategory.GAMES,
            "com.nytimes.crossword", "com.chess", "com.roblox.client", "com.mojang.minecraftpe",
            "com.nianticlabs.pokemongo", "com.king", "com.supercell",
        )
        put(
            AppCategory.FINANCE,
            "com.venmo", "com.squareup.cash", "com.paypal.android.p2pmobile", "com.zellepay.zelle",
            "com.chase.sig.android", "com.wf.wellsfargomobile", "com.infonow.bofa",
            "com.konylabs.capitalone", "com.citi.citimobile", "com.usaa.mobile.android.usaa",
            "com.americanexpress.android.acctsvcs.us", "com.discoverfinancial.mobile",
            "com.robinhood.android", "com.coinbase.android", "com.fidelity.android",
            "com.vanguard", "com.schwab.mobile", "com.google.android.apps.walletnfcrel",
            "com.samsung.android.spay", "com.creditkarma.mobile", "com.youneedabudget.evergreen.app",
        )
        put(
            AppCategory.SHOPPING,
            "com.amazon.mshop.android.shopping", "com.ebay.mobile", "com.walmart.android",
            "com.target.ui", "com.etsy.android", "com.costco.app.android", "com.instacart.client",
            "com.ubercab.eats", "com.dd.doordash", "com.grubhub.android", "com.starbucks.mobilecard",
            "com.mcdonalds.app", "com.alibaba.aliexpresshd", "com.einnovation.temu", "com.zzkko",
            "com.bestbuy.android", "com.shopify.arrive", "com.rfi.sams.android",
        )
        put(
            AppCategory.TRAVEL,
            "com.google.android.apps.maps", "com.waze", "net.osmand", "com.alltrails.alltrails",
            "com.ubercab", "me.lyft.android", "com.citymapper.app.release",
            "com.thetransitapp.droid", "com.limebike", "co.bird.android",
            "com.teslamotors.tesla", "com.rivian.android.consumer", "com.ford.fordpass",
            "com.gm.chevrolet.nomad.ownership", "com.spothero.spothero",
            "net.sharewire.parkmobilev2", "com.parkwhiz.driverapp", "com.paybyphone",
            "com.passportparking.mobile", "com.xatori.plugshare", "com.coulombtech",
            "gbis.gbandroid", "com.airbnb.android", "com.booking", "com.expedia.bookings",
            "com.tripadvisor.tripadvisor", "com.delta.mobile.android", "com.united.mobile.android",
            "com.aa.android", "com.southwestairlines.mobile", "com.alaskaairlines.android",
            "com.jetblue.jetblueandroid", "com.marriott.mrt", "com.hilton.android.hhonors",
            "com.hyatt.hym", "com.vrbo.android", "com.hopper.mountainview.play",
        )
        put(
            AppCategory.DINING,
            "com.opentable", "com.resy.android", "com.yelp.android", "com.exploretock.tock",
            "com.beliapp", "com.inkind.app", "com.sevenrooms.guest", "com.toasttab.consumer",
            "com.thefork.android", "com.foursquare.robin",
        )
        put(
            AppCategory.EVENTS,
            "com.amc", "com.fandango", "com.regalcinemas.regal", "com.cinemark.mobile",
            "com.alamodrafthouse.drafthouse", "com.atomtickets.android", "com.marcustheatres",
            "com.harkins.theatres", "com.showcasecinemas",
            "com.ticketmaster.mobile.android.na", "com.ticketmaster.mobile.android",
            "com.stubhub", "com.seatgeek.android", "com.vividseats.android", "com.axs.android",
            "com.eventbrite.attendee", "com.livenation.mobile.android.na", "fm.dice",
            "com.todaytix.android", "com.gametime.gametime", "com.bandsintown",
            "com.bamnetworks.mobile.android.ballpark",
        )
        put(
            AppCategory.HEALTH,
            "com.fitbit.fitbitmobile", "com.google.android.apps.fitness", "com.myfitnesspal.android",
            "com.nike.plusgps", "com.onepeloton.callisto", "com.sec.android.app.shealth",
            "com.ouraring.oura", "com.whoop.android", "com.garmin.android.apps.connectmobile",
            "epic.mychart.android", "com.strava",
            "com.getsomeheadspace.android", "com.calm.android", "com.spotlightsix.zentimerlite2",
            "com.urbandroid.sleep",
        )
        put(
            AppCategory.TOOLS,
            "com.android.settings", "com.android.vending", "com.android.chrome",
            "org.mozilla.firefox", "com.brave.browser", "com.duckduckgo.mobile.android",
            "com.microsoft.emmx", "com.google.android.googlequicksearchbox",
            "com.google.android.deskclock", "com.google.android.calculator",
            "com.google.android.apps.nbu.files", "com.google.android.documentsui",
            "com.google.android.apps.translate", "com.google.android.apps.authenticator2",
            "com.google.android.apps.chromecast.app", "com.google.android.apps.weather",
            "com.sec.android.app.clockpackage", "com.sec.android.app.popupcalculator",
            "com.sec.android.app.myfiles", "com.google.android.apps.recorder",
            // Former Focus/Productivity apps moved into Tools
            "com.google.android.calendar", "com.samsung.android.calendar",
            "com.google.android.keep", "com.google.android.apps.docs",
            "com.google.android.apps.tasks", "com.microsoft.office.word",
            "com.microsoft.office.excel", "com.microsoft.office.powerpoint",
            "com.microsoft.office.onenote", "com.microsoft.todos", "com.microsoft.office.officehubrow",
            "com.todoist", "com.ticktick.task", "md.obsidian", "com.evernote", "notion.id",
            "com.dropbox.android", "com.github.android", "com.atlassian.android.jira.core",
            "com.trello", "com.asana.app", "com.linear.app", "com.adobe.reader",
            *Constants.KNOWN_PASSWORD_MANAGERS.toTypedArray(),
        )
    }

    private val semanticTerms = linkedMapOf(
        AppCategory.AI_AGENTS to setOf(
            "ai assistant", "chatbot", "chatgpt", "claude", "copilot", "deepseek", "gemini",
            "grok", "mistral", "perplexity", "poe"
        ),
        AppCategory.COMMUNICATION to setOf(
            "bluesky", "call", "camera", "chat", "community", "contact", "dialer", "discord",
            "email", "facebook", "fastmail", "gmail", "groupme", "inbox", "instagram", "linkedin",
            "mail", "mastodon", "meet", "meeting", "message", "messenger", "nextdoor", "outlook",
            "phone", "photo", "pinterest", "portrait", "proton mail", "protonmail", "signal",
            "slack", "sms", "snapchat", "social", "spark mail", "teams", "telegram", "threads",
            "thunderbird", "tumblr", "twitter", "viber", "webex", "webmail", "whatsapp", "zoom"
        ),
        AppCategory.FAMILY to setOf(
            "bloomz", "brightwheel", "childcare", "class", "classdojo", "classroom", "daycare",
            "family", "infinite campus", "kids", "life360", "parent", "parentsquare",
            "powerschool", "preschool", "pta", "remind", "school", "schoology", "seesaw",
            "student", "teacher", "teamsnap"
        ),
        AppCategory.FINANCE to setOf(
            "account", "bank", "banking", "budget", "card", "cash", "coinbase", "credit",
            "crypto", "finance", "insurance", "invest", "money", "mortgage", "pay", "paypal",
            "payroll", "retirement", "robinhood", "stock", "tax", "trading", "venmo", "wallet", "ynab",
            "zelle"
        ),
        AppCategory.HEALTH to setOf(
            "bedtime", "breathe", "calm", "calorie", "doctor", "exercise", "fit", "fitbit",
            "fitness", "gym", "headspace", "health", "insight timer", "medical", "meditate",
            "meditation", "mindful", "mindfulness", "mychart", "nutrition", "peloton", "pharmacy",
            "pilates", "run", "sleep", "steps", "strava", "tennis", "wellness", "white noise",
            "workout", "yoga"
        ),
        AppCategory.TRAVEL to setOf(
            "airbnb", "airline", "airport", "bicycle", "bike", "booking", "car", "chargepoint",
            "charging", "commute", "driving", "expedia", "flight", "fuel", "garage", "gas",
            "hotel", "lyft", "map", "navigation", "parking", "parkmobile", "parkwhiz",
            "paybyphone", "plugshare", "rail", "ranch", "resort", "rideshare", "rivian",
            "scooter", "spa", "spothero", "supercharger", "taxi", "tesla", "toll", "train",
            "transit", "travel", "trip", "uber", "vehicle", "waze"
        ),
        AppCategory.DINING to setOf(
            "bakery", "beli", "bistro", "brewery", "brunch", "diner", "dining", "eatery",
            "opentable", "reservation", "restaurant", "resy", "steakhouse", "sushi", "tavern",
            "tock", "winery", "yelp"
        ),
        AppCategory.EVENTS to setOf(
            "alamo", "amc", "arena", "axs", "ballpark", "box office", "cinema", "cinemark",
            "concert", "drafthouse", "event", "eventbrite", "fandango", "festival", "gametime",
            "imax", "live nation", "movie theater", "movie theatre", "museum", "opera", "regal",
            "seatgeek", "stadium", "stubhub", "theater", "theatre", "ticket", "ticketmaster",
            "venue", "vivid seats"
        ),
        AppCategory.GAMES to setOf(
            "arcade", "casino", "chess", "crossword", "game", "gaming", "minecraft", "poker",
            "puzzle", "roblox", "solitaire", "steam", "sudoku", "wordle"
        ),
        AppCategory.SHOPPING to setOf(
            "aliexpress", "amazon", "cafe", "coffee", "costco", "delivery", "doordash", "ebay",
            "etsy", "food", "grocery", "grubhub", "instacart", "meal", "pizza", "retail", "shop",
            "shopping", "starbucks", "temu", "ubereats", "walmart"
        ),
        AppCategory.NEWS to setOf(
            "ap news", "article", "bbc", "breaking news", "cnn", "daily news", "economist",
            "feedly", "flipboard", "fox news", "ground news", "guardian", "headline", "magazine",
            "medium", "news", "newspaper", "npr", "nyt", "new york times", "pocket", "press",
            "reuters", "rss", "substack", "wsj", "wall street journal"
        ),
        AppCategory.BOOKS to setOf(
            "audible", "audiobook", "audio book", "blinkist", "book", "bookshelf", "bookstore",
            "comic", "e book", "ebook", "epub", "ereader", "fable", "fiction", "goodreads",
            "hoopla", "kindle", "kobo", "libby", "library", "manga", "nook", "novel", "readera",
            "reader", "reading", "scribd", "storygraph", "wattpad"
        ),
        AppCategory.AUDIO to setOf(
            "audio", "bandcamp", "classical", "deezer", "equalizer", "hifi", "metronome", "mp3",
            "music", "now playing", "pandora", "podcast", "radio", "shazam", "sonos", "sound",
            "soundcloud", "spotify", "tidal", "tuner"
        ),
        AppCategory.MEDIA to setOf(
            "anime", "crunchyroll", "disney", "dvr", "gallery", "hulu", "iptv", "jellyfin", "kodi",
            "live tv", "movie", "netflix", "peacock", "plex", "reels", "stream", "streaming",
            "tiktok", "tv", "twitch", "video", "vimeo", "vlc", "youtube"
        ),
        AppCategory.TOOLS to setOf(
            "1password", "authenticator", "backup", "battery", "bitwarden", "bluetooth", "browser",
            "calculator", "calendar", "chrome", "clock", "compass", "credential", "docs", "drive",
            "dropbox", "evernote", "excel", "file", "firefox", "flashlight", "github", "journal",
            "keep", "keepass", "keyboard", "launcher", "magnifier", "notes", "notion", "obsidian",
            "office", "onenote", "password", "pdf", "play store", "powerpoint", "print",
            "qr", "recorder", "remote", "scan", "settings", "sheets", "slides", "smart home",
            "task", "terminal", "todo", "todoist", "torch", "translate", "trello", "utility",
            "vpn", "weather", "wifi", "work", "writer"
        ),
    )

    fun categorize(
        context: Context,
        prefs: Prefs,
        packageName: String,
        label: String,
        declaredCategory: Int? = null,
    ): AppCategory = categories(context, prefs, packageName, label, declaredCategory).first()

    /** All groups this app should appear under (manual multi-select or a single automatic group). */
    fun categories(
        context: Context,
        prefs: Prefs,
        packageName: String,
        label: String,
        declaredCategory: Int? = null,
    ): List<AppCategory> {
        val androidCategory = declaredCategory ?: try {
            context.packageManager.getApplicationInfo(packageName, 0).category
        } catch (_: Exception) {
            ApplicationInfo.CATEGORY_UNDEFINED
        }
        return resolveCategories(
            prefs.getAppCategoryOverrides(packageName),
            packageName,
            label,
            androidCategory,
        )
    }

    /**
     * Picks the best built-in category for an untagged web or SSH link from its visible [label]
     * and [url], using the same keyword + on-device embedding scorer as apps.
     */
    fun categorizeLink(label: String, url: String): AppCategory {
        if (WebLink.isSshUrl(url)) {
            val hint = "${WebLink.shortAddress(url)} ssh terminal"
            return categoryFromEvidence(hint, label, ApplicationInfo.CATEGORY_UNDEFINED)
        }
        val host = extractHost(url)
            .replace(Regex("\\.(com|org|net|io|co|app|dev|edu|gov|uk|de|fr|jp|ca|au)$"), "")
        return categoryFromEvidence(host, label, ApplicationInfo.CATEGORY_UNDEFINED)
    }

    private fun extractHost(url: String): String = url
        .trim()
        .substringAfter("://", url.trim())
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')
        .substringBefore(':')
        .lowercase()
        .removePrefix("www.")

    internal fun resolveCategories(
        overrides: List<AppCategory>?,
        packageName: String,
        label: String,
        declaredCategory: Int,
    ): List<AppCategory> {
        if (!overrides.isNullOrEmpty()) return overrides.distinct()
        return listOf(resolveCategory(null, packageName, label, declaredCategory))
    }

    internal fun resolveCategory(
        override: AppCategory?,
        packageName: String,
        label: String,
        declaredCategory: Int,
    ): AppCategory {
        override?.let { return it }
        packageCategory(packageName)?.let { return it }
        return categoryFromEvidence(packageName, label, declaredCategory)
    }

    private fun categoryFromEvidence(
        packageName: String,
        label: String,
        declaredCategory: Int,
    ): AppCategory {
        val scores = mutableMapOf<AppCategory, Double>()
        val normalizedPackage = normalizeText(packageName)
        val normalizedLabel = normalizeText(label)
        semanticTerms.forEach { (category, terms) ->
            val semanticScore = terms.sumOf { term ->
                val phraseBonus = term.count { it == ' ' }
                maxOf(
                    if (containsTerm(normalizedLabel, term)) LABEL_WEIGHT + phraseBonus else 0,
                    if (containsTerm(normalizedPackage, term)) PACKAGE_WEIGHT + phraseBonus else 0,
                )
            }
            if (semanticScore > 0) scores[category] = scores.getOrDefault(category, 0.0) + semanticScore
        }
        // The category the developer declared beats a stray word in the package name, while a
        // clear word in the app's visible name can still outvote it.
        val hasTermEvidence = scores.isNotEmpty()
        androidCategory(declaredCategory)?.let {
            scores[it] = scores.getOrDefault(it, 0.0) + DECLARED_WEIGHT
        }

        // Small on-device semantic embedding model: classifies unfamiliar apps with no keyword
        // match, rescues apps with only a generic Android category, and breaks keyword ties so
        // every app lands in the closest available category with no catch-all "Other" bucket.
        val embeddingScores = CategoryEmbeddingModel.scores(packageName, label)
        if (scores.isEmpty()) {
            val best = embeddingScores.maxByOrNull { it.value }
            return if (best != null && best.value >= MIN_EMBEDDING_CONFIDENCE) best.key else AppCategory.TOOLS
        }
        if (!hasTermEvidence) {
            embeddingScores.forEach { (category, similarity) ->
                if (similarity > EMBEDDING_FLOOR) {
                    val bonus = (similarity - EMBEDDING_FLOOR) * EMBEDDING_RESCUE_WEIGHT
                    scores[category] = scores.getOrDefault(category, 0.0) + bonus
                }
            }
            return scores.maxByOrNull { it.value }?.key ?: AppCategory.TOOLS
        }
        val topScore = scores.values.max()
        val tied = scores.filterValues { it == topScore }.keys
        if (tied.size == 1) return tied.first()
        return tied.maxByOrNull { embeddingScores[it] ?: Float.NEGATIVE_INFINITY } ?: tied.first()
    }

    private const val LABEL_WEIGHT = 4
    private const val DECLARED_WEIGHT = 3
    private const val PACKAGE_WEIGHT = 2
    private const val EMBEDDING_FLOOR = 0.20f
    private const val MIN_EMBEDDING_CONFIDENCE = 0.15f
    private const val EMBEDDING_RESCUE_WEIGHT = 7.5

    private fun androidCategory(declaredCategory: Int): AppCategory? =
        when (declaredCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> AppCategory.TOOLS
            else -> null
        }

    /** "package Label" in one string, as the tests write apps. */
    internal fun categoryFromText(text: String): AppCategory {
        val packageName = text.substringBefore(' ')
        packageCategory(packageName)?.let { return it }
        return categoryFromEvidence(packageName, text.substringAfter(' ', ""), -1)
    }

    private fun packageCategory(packageName: String): AppCategory? {
        val name = packageName.lowercase()
        return packageCategories.entries
            .filter { (key, _) -> name == key || name.startsWith("$key.") }
            .maxByOrNull { it.key.length }
            ?.value
    }

    private fun normalizeText(text: String): String = text
        .replace(Regex("([a-z])([A-Z])"), "$1 $2")
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

    private fun containsTerm(normalizedText: String, term: String): Boolean =
        " $normalizedText ".let { text ->
            text.contains(" $term ") || (!term.contains(' ') && text.contains(" ${term}s "))
        }
}
