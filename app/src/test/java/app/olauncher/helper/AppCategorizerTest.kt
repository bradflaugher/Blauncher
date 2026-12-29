package app.olauncher.helper

import android.content.pm.ApplicationInfo
import app.olauncher.data.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCategorizerTest {
    @Test
    fun popularAppsLandInUsefulCategories() {
        val examples = mapOf(
            "com.amazon.kindle Kindle" to AppCategory.BOOKS,
            "com.overdrive.mobile.android.libby Libby" to AppCategory.BOOKS,
            "com.audible.application Audible" to AppCategory.BOOKS,
            "com.google.android.apps.books Play Books" to AppCategory.BOOKS,
            "com.goodreads Goodreads" to AppCategory.BOOKS,
            "com.google.android.apps.maps Google Maps" to AppCategory.TRAVEL,
            "com.teslamotors.tesla Tesla" to AppCategory.TRAVEL,
            "com.spothero.spothero SpotHero" to AppCategory.TRAVEL,
            "net.sharewire.parkmobilev2 ParkMobile" to AppCategory.TRAVEL,
            "com.opentable OpenTable" to AppCategory.DINING,
            "com.resy.android Resy" to AppCategory.DINING,
            "com.yelp.android Yelp" to AppCategory.DINING,
            "com.amc AMC Theatres" to AppCategory.EVENTS,
            "com.regalcinemas.regal Regal" to AppCategory.EVENTS,
            "com.cinemark.mobile Cinemark" to AppCategory.EVENTS,
            "com.ticketmaster.mobile.android.na Ticketmaster" to AppCategory.EVENTS,
            "com.bamnetworks.mobile.android.ballpark MLB Ballpark" to AppCategory.EVENTS,
            "com.spotify.music Spotify" to AppCategory.AUDIO,
            "com.google.android.apps.youtube.music YouTube Music" to AppCategory.AUDIO,
            "au.com.shiftyjelly.pocketcasts Pocket Casts" to AppCategory.AUDIO,
            "com.google.android.youtube YouTube" to AppCategory.MEDIA,
            "com.netflix.mediaclient Netflix" to AppCategory.MEDIA,
            "com.nytimes.android NYTimes" to AppCategory.NEWS,
            "wsj.reader_sp WSJ" to AppCategory.NEWS,
            "com.economist.lamarr The Economist" to AppCategory.NEWS,
            "com.bbc.news BBC News" to AppCategory.NEWS,
            "flipboard.app Flipboard" to AppCategory.NEWS,
            "com.google.android.gm Gmail" to AppCategory.COMMUNICATION,
            "com.microsoft.office.outlook Outlook" to AppCategory.COMMUNICATION,
            "ch.protonmail.android Proton Mail" to AppCategory.COMMUNICATION,
            "com.Slack Slack" to AppCategory.COMMUNICATION,
            "com.microsoft.teams Teams" to AppCategory.COMMUNICATION,
            "notion.id Notion" to AppCategory.TOOLS,
            "com.strava Strava" to AppCategory.HEALTH,
            "com.whatsapp WhatsApp" to AppCategory.COMMUNICATION,
            "com.google.android.apps.dynamite Google Chat" to AppCategory.COMMUNICATION,
            "com.google.android.apps.photos Google Photos" to AppCategory.COMMUNICATION,
            "com.parentsquare.psapp ParentSquare" to AppCategory.FAMILY,
            "com.classdojo.android ClassDojo" to AppCategory.FAMILY,
            "com.remind101 Remind" to AppCategory.FAMILY,
            "com.dd.doordash DoorDash" to AppCategory.SHOPPING,
            "com.openai.chatgpt ChatGPT" to AppCategory.AI_AGENTS,
            "com.anthropic.claude Claude" to AppCategory.AI_AGENTS,
            "com.google.android.apps.bard Gemini" to AppCategory.AI_AGENTS,
            "ai.perplexity.app.android Perplexity" to AppCategory.AI_AGENTS,
            "com.getsomeheadspace.android Headspace" to AppCategory.HEALTH,
            "com.calm.android Calm" to AppCategory.HEALTH,
            "com.example.zen Daily Meditation" to AppCategory.HEALTH,
            "com.example.tracker Sleep Tracker" to AppCategory.HEALTH,
        )

        examples.forEach { (app, expected) ->
            assertEquals(app, expected, AppCategorizer.categoryFromText(app))
        }
    }

    @Test
    fun newsBooksAudioAndVideoAreSeparate() {
        assertEquals(
            AppCategory.NEWS,
            AppCategorizer.resolveCategory(
                null,
                "com.example.news",
                "Local News",
                ApplicationInfo.CATEGORY_NEWS,
            ),
        )
        assertEquals(
            AppCategory.AUDIO,
            AppCategorizer.resolveCategory(
                null,
                "com.example.stream",
                "Music Stream",
                ApplicationInfo.CATEGORY_AUDIO,
            ),
        )
        assertEquals(
            AppCategory.MEDIA,
            AppCategorizer.resolveCategory(
                null,
                "com.example.stream",
                "Movie Stream",
                ApplicationInfo.CATEGORY_VIDEO,
            ),
        )
        assertEquals(
            AppCategory.BOOKS,
            AppCategorizer.resolveCategory(
                null,
                "com.example.player",
                "Audio Book Player",
                ApplicationInfo.CATEGORY_AUDIO,
            ),
        )
        assertEquals(
            AppCategory.BOOKS,
            AppCategorizer.resolveCategory(
                null,
                "com.example.reader",
                "E-Book Reader",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ),
        )
        assertEquals(
            AppCategory.NEWS,
            AppCategorizer.categoryFromText("com.example.reader Wall Street Journal"),
        )
        assertEquals(
            AppCategory.AUDIO,
            AppCategorizer.categoryFromText("com.example.player Podcast Player"),
        )
    }

    @Test
    fun travelDiningAndEventsAreSeparate() {
        assertEquals(
            AppCategory.TRAVEL,
            AppCategorizer.resolveCategory(
                null,
                "com.example.nav",
                "City Maps",
                ApplicationInfo.CATEGORY_MAPS,
            ),
        )
        assertEquals(
            AppCategory.TRAVEL,
            AppCategorizer.categoryFromText("com.example.lot Street Parking"),
        )
        assertEquals(
            AppCategory.DINING,
            AppCategorizer.categoryFromText("com.example.tables Dinner Reservation"),
        )
        assertEquals(
            AppCategory.EVENTS,
            AppCategorizer.categoryFromText("com.example.movies Alamo Drafthouse"),
        )
        assertEquals(
            AppCategory.EVENTS,
            AppCategorizer.categoryFromText("com.example.tix Concert Tickets"),
        )
    }

    @Test
    fun messagesFamilyAndToolsAreSeparate() {
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.categoryFromText("com.example.chat Personal Chat"),
        )
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.categoryFromText("com.example.inbox Fast Email"),
        )
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.resolveCategory(
                null,
                "com.example.feed",
                "Local Social",
                ApplicationInfo.CATEGORY_SOCIAL,
            ),
        )
        assertEquals(
            AppCategory.FAMILY,
            AppCategorizer.categoryFromText("com.example.kids School Parent Portal"),
        )
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.categoryFromText("com.example.work Team Meeting"),
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categoryFromText("com.example.notes Markdown Notes"),
        )
    }

    @Test
    fun semanticEvidenceCorrectsMisleadingAndroidCategories() {
        val examples = listOf(
            CategoryExample(
                "example.camera",
                "Family Camera",
                ApplicationInfo.CATEGORY_IMAGE,
                AppCategory.FAMILY,
            ),
            CategoryExample(
                "example.camera",
                "Portrait Camera",
                ApplicationInfo.CATEGORY_IMAGE,
                AppCategory.COMMUNICATION,
            ),
            CategoryExample(
                "example.teams",
                "Teams",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                AppCategory.COMMUNICATION,
            ),
            CategoryExample(
                "example.wallet",
                "Retirement Wallet",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                AppCategory.FINANCE,
            ),
            CategoryExample(
                "example.theatres",
                "Local Theatres",
                ApplicationInfo.CATEGORY_UNDEFINED,
                AppCategory.EVENTS,
            ),
            // The store you get apps from is a tool, not a game.
            CategoryExample(
                "example.play",
                "Play Store",
                ApplicationInfo.CATEGORY_UNDEFINED,
                AppCategory.TOOLS,
            ),
            CategoryExample(
                "example.files",
                "File Browser",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                AppCategory.TOOLS,
            ),
        )

        examples.forEach { example ->
            assertEquals(
                example.label,
                example.expected,
                AppCategorizer.resolveCategory(
                    null,
                    example.packageName,
                    example.label,
                    example.declaredCategory,
                ),
            )
        }
    }

    @Test
    fun manualAndKnownPackageCategoriesBeatAndroidDefaults() {
        assertEquals(
            AppCategory.BOOKS,
            AppCategorizer.resolveCategory(
                null,
                "com.amazon.kindle",
                "Kindle",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ),
        )
        assertEquals(
            AppCategory.HEALTH,
            AppCategorizer.resolveCategory(
                AppCategory.HEALTH,
                "com.amazon.kindle",
                "Kindle",
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ),
        )
        assertEquals(
            AppCategory.AI_AGENTS,
            AppCategorizer.resolveCategory(
                null,
                "ai.poe.app",
                "Poe",
                ApplicationInfo.CATEGORY_SOCIAL,
            ),
        )
        assertEquals(
            AppCategory.NEWS,
            AppCategorizer.resolveCategory(
                null,
                "com.nytimes.android",
                "NYTimes",
                ApplicationInfo.CATEGORY_NEWS,
            ),
        )
    }

    @Test
    fun multiCategoryOverridesArePreservedInOrder() {
        val overrides = listOf(AppCategory.NEWS, AppCategory.MEDIA, AppCategory.NEWS)
        assertEquals(
            listOf(AppCategory.NEWS, AppCategory.MEDIA),
            AppCategorizer.resolveCategories(
                overrides,
                "com.example.reader",
                "News Reader",
                ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
    }

    @Test
    fun automaticPlacementStillReturnsASingleCategory() {
        assertEquals(
            listOf(AppCategory.AUDIO),
            AppCategorizer.resolveCategories(
                null,
                "com.spotify.music",
                "Spotify",
                ApplicationInfo.CATEGORY_AUDIO,
            ),
        )
    }

    @Test
    fun emptyOverridesFallBackToAutomatic() {
        assertEquals(
            listOf(AppCategory.AI_AGENTS),
            AppCategorizer.resolveCategories(
                emptyList(),
                "com.openai.chatgpt",
                "ChatGPT",
                ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
    }

    @Test
    fun commonAppsWithUnhelpfulNamesAreKnownByPackage() {
        val examples = mapOf(
            "com.android.chrome Chrome" to AppCategory.TOOLS,
            "com.android.vending Play Store" to AppCategory.TOOLS,
            "com.android.settings Settings" to AppCategory.TOOLS,
            "com.google.android.apps.chromecast.app Google Home" to AppCategory.TOOLS,
            "com.google.android.apps.messaging Messages" to AppCategory.COMMUNICATION,
            "com.instagram.android Instagram" to AppCategory.COMMUNICATION,
            "com.venmo Venmo" to AppCategory.FINANCE,
            "com.chase.sig.android Chase" to AppCategory.FINANCE,
            "com.amazon.mShop.android.shopping Amazon Shopping" to AppCategory.SHOPPING,
            "com.ubercab Uber" to AppCategory.TRAVEL,
            "com.ubercab.eats Uber Eats" to AppCategory.SHOPPING,
            "com.zhiliaoapp.musically TikTok" to AppCategory.MEDIA,
            "com.nytimes.crossword NYT Games" to AppCategory.GAMES,
            "com.x8bit.bitwarden Bitwarden" to AppCategory.TOOLS,
            "com.fitbit.FitbitMobile Fitbit" to AppCategory.HEALTH,
            "com.king.candycrushsaga Candy Crush Saga" to AppCategory.GAMES,
            "com.youneedabudget.evergreen.app YNAB" to AppCategory.FINANCE,
        )
        examples.forEach { (app, expected) ->
            assertEquals(app, expected, AppCategorizer.categoryFromText(app))
        }
    }

    @Test
    fun aKnownPackageMatchesItselfAndWhatIsUnderItOnly() {
        // "com.chess" covers its own app, not an unrelated package that merely starts alike.
        assertEquals(AppCategory.GAMES, AppCategorizer.categoryFromText("com.chess.puzzles Puzzles"))
        assertEquals(AppCategory.TOOLS, AppCategorizer.categoryFromText("com.chessclub.app Utility"))
    }

    @Test
    fun wordsThatMisledBeforeNoLongerDo() {
        assertEquals(AppCategory.TOOLS, AppCategorizer.categoryFromText("com.example.homes Home Finder"))
        assertEquals(AppCategory.SHOPPING, AppCategorizer.categoryFromText("com.rfi.sams.android Sam's Club"))
    }

    @Test
    fun theDeclaredCategoryOutweighsAStrayWordInThePackage() {
        // "call" in the package alone used to send this game to Messages.
        assertEquals(
            AppCategory.GAMES,
            AppCategorizer.resolveCategory(null, "com.example.call.duty", "Warzone", ApplicationInfo.CATEGORY_GAME),
        )
        // A name that says otherwise still wins.
        assertEquals(
            AppCategory.FINANCE,
            AppCategorizer.resolveCategory(null, "com.example.app", "Budget Money", ApplicationInfo.CATEGORY_PRODUCTIVITY),
        )
    }

    @Test
    fun embeddingModelCategorizesUnfamiliarAppsIntoAvailableCategories() {
        assertNotNull("Bundled embedding model should load", CategoryEmbeddingModel.embed("savings"))

        val unseenExamples = mapOf(
            "com.example.pelican Savings Vault" to AppCategory.FINANCE,
            "com.example.invest Dividend Portfolio" to AppCategory.FINANCE,
            "com.example.bake Sourdough Recipe Keeper" to AppCategory.DINING,
            "com.example.wine Sommelier Cellar" to AppCategory.DINING,
            "com.example.hike Mountain Trail Navigator" to AppCategory.TRAVEL,
            "com.example.cruise Caribbean Cruise Planner" to AppCategory.TRAVEL,
            "com.example.bp Blood Pressure Monitor" to AppCategory.HEALTH,
            "com.example.migraine Migraine Symptom Diary" to AppCategory.HEALTH,
            "com.example.dentist Smile Dental Clinic" to AppCategory.HEALTH,
            "com.example.symphony Philharmonic Concert Hall" to AppCategory.EVENTS,
            "com.example.comedy Standup Comedy Club" to AppCategory.EVENTS,
            "com.example.dungeon Dungeon Crawler Quest" to AppCategory.GAMES,
            "com.example.mahjong Classic Mahjong" to AppCategory.GAMES,
            "com.example.vinyl Vinyl Record Discography" to AppCategory.AUDIO,
            "com.example.guitar Acoustic Guitar Chords" to AppCategory.AUDIO,
            "com.example.films Indie Short Films" to AppCategory.MEDIA,
            "com.example.gazette Morning Gazette" to AppCategory.NEWS,
            "com.example.dict Oxford Dictionary" to AppCategory.BOOKS,
            "com.example.poem Classic Poetry Anthology" to AppCategory.BOOKS,
            "com.example.parcel Shipment Parcel Tracker" to AppCategory.SHOPPING,
            "com.example.thrift Vintage Thrift Boutique" to AppCategory.SHOPPING,
            "com.example.pager Walkie Talkie Intercom" to AppCategory.COMMUNICATION,
            "com.example.prompt LLM Prompt Playground" to AppCategory.AI_AGENTS,
            "com.example.chores Kids Allowance Chores" to AppCategory.FAMILY,
        )
        unseenExamples.forEach { (app, expected) ->
            assertEquals(app, expected, AppCategorizer.categoryFromText(app))
        }

        // Completely opaque names still land cleanly in an available category (never "Other").
        val opaque = AppCategorizer.categoryFromText("com.a1.b2 12345")
        assertTrue(opaque in AppCategory.entries)
        assertEquals(AppCategory.TOOLS, opaque)
    }

    @Test
    fun untaggedLinksAreCategorizedIntoAvailableCategories() {
        assertEquals(
            AppCategory.NEWS,
            AppCategorizer.categorizeLink("HN", "https://news.ycombinator.com"),
        )
        assertEquals(
            AppCategory.COMMUNICATION,
            AppCategorizer.categorizeLink("Fastmail", "https://fastmail.com"),
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categorizeLink("omarchy", "ssh://brad@omarchy/#shell"),
        )
        assertEquals(
            AppCategory.TOOLS,
            AppCategorizer.categorizeLink("example.com", "https://example.com"),
        )
    }

    private data class CategoryExample(
        val packageName: String,
        val label: String,
        val declaredCategory: Int,
        val expected: AppCategory,
    )
}
