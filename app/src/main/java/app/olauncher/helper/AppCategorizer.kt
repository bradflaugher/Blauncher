package app.olauncher.helper

import android.content.Context
import android.content.pm.ApplicationInfo
import app.olauncher.data.AppCategory
import app.olauncher.data.Constants
import app.olauncher.data.Prefs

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
            "com.google.android.apps.messaging", "com.google.android.dialer",
            "com.google.android.contacts", "com.samsung.android.messaging",
            "com.samsung.android.dialer", "com.samsung.android.app.contacts",
            "com.whatsapp", "org.thoughtcrime.securesms", "org.telegram.messenger",
            "com.facebook.orca", "com.discord", "com.google.android.apps.dynamite",
            "com.google.android.apps.tachyon", "com.google.android.apps.photos",
            "com.viber.voip", "jp.naver.line.android", "com.skype.raider", "com.groupme.android",
        )
        put(
            AppCategory.MAIL,
            "com.google.android.gm", "com.microsoft.office.outlook", "ch.protonmail.android",
            "com.fastmail.app", "net.thunderbird.android", "com.fsck.k9", "com.readdle.spark",
            "com.yahoo.mobile.client.android.mail", "com.basecamp.hey", "com.superhuman.mail",
            "com.easilydo.mail", "me.bluemail.mail", "de.tutao.tutanota", "com.zoho.mail",
        )
        put(
            AppCategory.SOCIAL,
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
            AppCategory.PRODUCTIVITY,
            "com.google.android.calendar", "com.samsung.android.calendar",
            "com.google.android.keep", "com.google.android.apps.docs",
            "com.google.android.apps.tasks", "com.microsoft.office.word",
            "com.microsoft.office.excel", "com.microsoft.office.powerpoint",
            "com.microsoft.office.onenote", "com.microsoft.todos", "com.microsoft.office.officehubrow",
            "com.slack", "com.microsoft.teams", "us.zoom.videomeetings", "com.cisco.wx2.android",
            "com.todoist", "com.ticktick.task", "md.obsidian", "com.evernote", "notion.id",
            "com.dropbox.android", "com.github.android", "com.atlassian.android.jira.core",
            "com.trello", "com.asana.app", "com.linear.app", "com.adobe.reader",
            *Constants.KNOWN_PASSWORD_MANAGERS.toTypedArray(),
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
        )
        put(
            AppCategory.SLEEP,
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
        )
    }

    private val semanticTerms = linkedMapOf(
        AppCategory.AI_AGENTS to setOf(
            "ai assistant", "chatbot", "chatgpt", "claude", "copilot", "deepseek", "gemini",
            "grok", "mistral", "perplexity", "poe"
        ),
        AppCategory.COMMUNICATION to setOf(
            "call", "camera", "chat", "contact", "dialer", "discord", "groupme", "message",
            "messenger", "phone", "photo", "portrait", "signal", "sms", "telegram", "viber",
            "whatsapp"
        ),
        AppCategory.MAIL to setOf(
            "email", "fastmail", "gmail", "inbox", "mail", "outlook", "proton mail", "protonmail",
            "spark mail", "thunderbird", "webmail"
        ),
        AppCategory.SOCIAL to setOf(
            "bluesky", "community", "facebook", "instagram", "linkedin", "mastodon", "nextdoor",
            "pinterest", "snapchat", "social", "threads", "tumblr", "twitter"
        ),
        AppCategory.FAMILY to setOf(
            "bloomz", "brightwheel", "childcare", "class", "classdojo", "classroom", "daycare",
            "family", "infinite campus", "kids", "life360", "parent", "parentsquare",
            "powerschool", "preschool", "pta", "remind", "school", "schoology", "seesaw",
            "student", "teacher", "teamsnap"
        ),
        AppCategory.PRODUCTIVITY to setOf(
            "1password", "bitwarden", "calendar", "credential", "docs", "drive", "dropbox",
            "evernote", "excel", "github", "journal", "keep", "keepass", "meet", "meeting",
            "notes", "notion", "obsidian", "office", "onenote", "password", "pdf", "planner",
            "powerpoint", "print", "recorder", "scan", "sheets", "slack", "slides", "task",
            "teams", "terminal", "todo", "todoist", "trello", "vpn", "webex", "work", "writer",
            "zoom"
        ),
        AppCategory.FINANCE to setOf(
            "account", "bank", "banking", "budget", "card", "cash", "coinbase", "credit",
            "crypto", "finance", "insurance", "invest", "money", "mortgage", "pay", "paypal",
            "payroll", "retirement", "robinhood", "stock", "tax", "trading", "venmo", "wallet", "ynab",
            "zelle"
        ),
        AppCategory.HEALTH to setOf(
            "calorie", "doctor", "exercise", "fit", "fitbit", "fitness", "gym", "health",
            "medical", "mychart", "nutrition", "peloton", "pharmacy", "pilates", "run", "steps",
            "strava", "tennis", "workout", "wellness", "yoga"
        ),
        AppCategory.SLEEP to setOf(
            "bedtime", "breathe", "calm", "headspace", "insight timer", "meditate", "meditation",
            "mindful", "mindfulness", "sleep", "white noise"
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
            "authenticator", "backup", "battery", "bluetooth", "browser", "calculator", "chrome",
            "clock", "compass", "file", "firefox", "flashlight", "keyboard", "launcher",
            "magnifier", "play store", "qr", "remote", "settings", "smart home", "torch",
            "translate", "utility", "weather", "wifi"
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
        val scores = mutableMapOf<AppCategory, Int>()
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
            if (semanticScore > 0) scores[category] = scores.getOrDefault(category, 0) + semanticScore
        }
        // The category the developer declared beats a stray word in the package name, while a
        // clear word in the app's visible name can still outvote it.
        androidCategory(declaredCategory)?.let { scores[it] = scores.getOrDefault(it, 0) + DECLARED_WEIGHT }
        return scores.maxByOrNull { it.value }?.key ?: AppCategory.OTHER
    }

    private const val LABEL_WEIGHT = 4
    private const val DECLARED_WEIGHT = 3
    private const val PACKAGE_WEIGHT = 2

    private fun androidCategory(declaredCategory: Int): AppCategory? =
        when (declaredCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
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
