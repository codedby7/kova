package com.example.data

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppCategory(val id: String, val displayName: String, val defaultIconKey: String) {
    FREQUENT("frequent", "Frequent", "schedule"),
    PRODUCTIVITY("productivity", "Productivity", "work"),
    COMMUNICATION("communication", "Communication", "chat"),
    MEDIA("media", "Media & Audio", "music"),
    UTILITIES("utilities", "Utilities", "build"),
    FINANCE("finance", "Finance & Payments", "finance"),
    GAMES("games", "Games", "games"),
    MORE("more", "More", "apps"),
}

enum class DrawerViewMode(val label: String) {
    CATEGORIES("Categories"),
    ALPHABET("A–Z List"),
    RECENTS("Recents"),
}

enum class CategoryNavStyle(val label: String) {
    LABELED("Labeled"),
    ICON("Icon"),
}

data class ContainerIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

object ContainerIconCatalog {
    val all: List<ContainerIconOption> = listOf(
        ContainerIconOption("schedule", "Clock", Icons.Outlined.Schedule),
        ContainerIconOption("work", "Work", Icons.Outlined.WorkOutline),
        ContainerIconOption("chat", "Chat", Icons.Outlined.ChatBubbleOutline),
        ContainerIconOption("music", "Media", Icons.Outlined.MusicNote),
        ContainerIconOption("build", "Tools", Icons.Outlined.Build),
        ContainerIconOption("games", "Games", Icons.Outlined.SportsEsports),
        ContainerIconOption("apps", "Apps", Icons.Outlined.Apps),
        ContainerIconOption("folder", "Folder", Icons.Outlined.Folder),
        ContainerIconOption("star", "Star", Icons.Outlined.StarOutline),
        ContainerIconOption("favorite", "Heart", Icons.Outlined.FavoriteBorder),
        ContainerIconOption("bookmark", "Saved", Icons.Outlined.BookmarkBorder),
        ContainerIconOption("bolt", "Quick", Icons.Outlined.Bolt),
        ContainerIconOption("camera", "Camera", Icons.Outlined.CameraAlt),
        ContainerIconOption("book", "Read", Icons.Outlined.MenuBook),
        ContainerIconOption("shopping", "Shop", Icons.Outlined.ShoppingBag),
        ContainerIconOption("finance", "Finance", Icons.Outlined.Savings),
        ContainerIconOption("fitness", "Health", Icons.Outlined.FitnessCenter),
    )

    fun iconForKey(key: String?): ImageVector =
        all.firstOrNull { it.key == key }?.icon ?: Icons.Outlined.Folder
}

@Immutable
data class DockItem(
    val id: String,
    val builtInType: DockSlotType? = null,
    val packageName: String? = null,
) {
    val isBuiltIn: Boolean get() = builtInType != null

    companion object {
        fun builtIn(type: DockSlotType) = DockItem(id = "builtin_${type.name.lowercase()}", builtInType = type)
        fun app(packageName: String) = DockItem(id = "app_$packageName", packageName = packageName)

        val defaults: List<DockItem> = listOf(
            builtIn(DockSlotType.PHONE),
            builtIn(DockSlotType.MESSAGES),
            builtIn(DockSlotType.CAMERA),
        )
    }
}

@Immutable
data class CustomContainer(
    val id: String,
    val name: String,
    val packageNames: Set<String> = emptySet(),
    val iconKey: String = "folder",
)

@Immutable
data class DrawerContainer(
    val id: String,
    val title: String,
    val apps: List<InstalledApp>,
    val iconKey: String = "folder",
    val isCustom: Boolean = false,
    val builtInCategory: AppCategory? = null,
    val isHidden: Boolean = false,
)

object AppCategorizer {

    val defaultBuiltInOrder: List<String> = listOf(
        AppCategory.FREQUENT.id,
        AppCategory.PRODUCTIVITY.id,
        AppCategory.COMMUNICATION.id,
        AppCategory.MEDIA.id,
        AppCategory.UTILITIES.id,
        AppCategory.FINANCE.id,
        AppCategory.GAMES.id,
        AppCategory.MORE.id,
    )

    fun classify(app: InstalledApp): AppCategory {
        // Token-based matching (whole words, plus prefix match for longer
        // words) instead of raw substrings: "phone" no longer matches
        // inside "PhonePe", "pay" does not fire on "payday", etc.
        val tokens = Regex("[a-z0-9]+").findAll((app.packageName + " " + app.label).lowercase())
            .map { it.value }.toSet()
        fun has(vararg words: String): Boolean = words.any { w ->
            tokens.any { it == w || (w.length >= 5 && it.startsWith(w)) }
        }

        // 1. Strong specific signals FIRST. Many finance/calling apps
        // declare CATEGORY_PRODUCTIVITY (Android has no finance category),
        // which used to short-circuit them into Productivity.
        if (has(
                "pay", "paytm", "phonepe", "gpay", "wallet", "bank", "banking", "upi", "bhim",
                "finance", "financial", "money", "cash", "loan", "loans", "lending", "venmo",
                "paypal", "cashapp", "razorpay", "cred", "zerodha", "groww", "stocks", "trading",
            )
        ) return AppCategory.FINANCE

        if (has(
                "game", "games", "gaming", "chess", "sudoku", "puzzle", "puzzles", "clash",
                "minecraft", "roblox", "candy", "pubg", "bgmi", "fortnite", "arcade", "solitaire",
                "wordle", "duty", "genshin", "valorant",
            )
        ) return AppCategory.GAMES

        if (has(
                "whatsapp", "telegram", "signal", "discord", "messenger", "instagram", "facebook",
                "twitter", "reddit", "threads", "snapchat", "tiktok", "linkedin", "zoom", "meet",
                "duo", "wechat", "viber", "skype", "dialer", "truecaller", "phone", "call", "calls",
                "calling", "message", "messages", "messaging", "sms", "mms", "contact", "contacts",
                "chat", "social", "teams",
            )
        ) return AppCategory.COMMUNICATION

        if (has(
                "spotify", "youtube", "netflix", "twitch", "vlc", "podcast", "podcasts", "audible",
                "soundcloud", "shazam", "radio", "gallery", "photo", "photos", "camera", "video",
                "videos", "movie", "movies", "music", "hulu",
            )
        ) return AppCategory.MEDIA

        // 2. OS-declared category as the generic fallback.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (app.osCategory) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.UTILITIES
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
            }
        }

        // 3. Generic whole-word leftovers.
        if (has(
                "note", "notes", "keep", "calendar", "task", "tasks", "todo", "reminder",
                "reminders", "doc", "docs", "sheet", "sheets", "slide", "slides", "drive",
                "dropbox", "onedrive", "office", "word", "excel", "powerpoint", "notion",
                "obsidian", "evernote", "trello", "asana", "linear", "slack", "file", "files",
                "explorer", "pdf", "reader", "kindle", "scan", "scanner", "vault", "1password",
                "password", "passwords", "bitwarden", "keepass", "authenticator", "clock",
                "alarm", "timer", "calculator", "translate", "journal", "diary", "writer",
                "focus", "pomodoro", "mail", "gmail", "outlook", "proton", "todoist", "ticktick",
            )
        ) return AppCategory.PRODUCTIVITY

        if (has(
                "settings", "chrome", "browser", "firefox", "brave", "opera", "edge", "search",
                "map", "maps", "waze", "uber", "lyft", "transit", "weather", "compass", "store",
                "playstore", "vending", "health", "fitness", "fit", "download", "downloader",
                "update", "backup", "vpn", "wifi", "bluetooth", "terminal", "adb", "launcher",
                "tools", "tool", "utility", "utilities", "flashlight", "measure",
            )
        ) return AppCategory.UTILITIES

        return AppCategory.MORE
    }

    fun buildSearchTags(app: InstalledApp): String {
        val cat = app.category.displayName.lowercase()
        val extra = when (app.category) {
            AppCategory.PRODUCTIVITY -> "work notes focus office tasks"
            AppCategory.COMMUNICATION -> "chat social messages call"
            AppCategory.MEDIA -> "music video audio photos camera"
            AppCategory.UTILITIES -> "tools browser maps settings"
            AppCategory.FINANCE -> "money pay bank payments upi"
            AppCategory.GAMES -> "play fun entertainment"
            AppCategory.FREQUENT -> "top pinned recent"
            AppCategory.MORE -> "apps other"
        }
        return "${app.label.lowercase()} ${app.packageName.lowercase()} $cat $extra"
    }

    /**
     * Computes effective visible apps for ANY container (built-in or custom),
     * combining automatic categorization with manual additions and removals.
     */
    fun buildManagedContainers(
        apps: List<InstalledApp>,
        settings: LauncherSettings,
    ): List<DrawerContainer> {
        val visibleApps = apps.filterNot { it.packageName in settings.hiddenAppPackages }
        val appByPkg = visibleApps.associateBy { it.packageName }
        val grouped = visibleApps.groupBy { it.category }

        val byId = linkedMapOf<String, DrawerContainer>()

        for (cat in AppCategory.entries) {
            if (cat.id in settings.deletedCategories) continue
            val autoPkgs = if (cat == AppCategory.FREQUENT) {
                computeFrequentApps(visibleApps, appByPkg, settings.recentPackages, settings.launchCounts)
                    .map { it.packageName }
                    .toSet()
            } else {
                grouped[cat].orEmpty().map { it.packageName }.toSet()
            }
            val added = settings.containerAddedApps[cat.id].orEmpty()
            val removed = settings.containerRemovedApps[cat.id].orEmpty()
            val effectivePkgs = (autoPkgs + added) - removed
            val bucketApps = effectivePkgs.mapNotNull { appByPkg[it] }
                .sortedBy { it.label.lowercase() }
            val displayName = settings.categoryRenames[cat.id]?.takeIf { it.isNotBlank() } ?: cat.displayName
            val iconKey = settings.categoryIcons[cat.id]?.takeIf { it.isNotBlank() } ?: cat.defaultIconKey

            byId[cat.id] = DrawerContainer(
                id = cat.id,
                title = displayName,
                apps = bucketApps,
                iconKey = iconKey,
                isCustom = false,
                builtInCategory = cat,
                isHidden = cat.id in settings.hiddenCategories,
            )
        }

        for (custom in settings.customContainers) {
            val added = settings.containerAddedApps[custom.id].orEmpty()
            val removed = settings.containerRemovedApps[custom.id].orEmpty()
            val effectivePkgs = (custom.packageNames + added) - removed
            val customApps = effectivePkgs.mapNotNull { appByPkg[it] }
                .sortedBy { it.label.lowercase() }
            val displayName = settings.categoryRenames[custom.id]?.takeIf { it.isNotBlank() } ?: custom.name
            val iconKey = settings.categoryIcons[custom.id]?.takeIf { it.isNotBlank() } ?: custom.iconKey

            byId[custom.id] = DrawerContainer(
                id = custom.id,
                title = displayName,
                apps = customApps,
                iconKey = iconKey,
                isCustom = true,
                builtInCategory = null,
                isHidden = custom.id in settings.hiddenCategories,
            )
        }

        val ordered = mutableListOf<DrawerContainer>()
        val seen = mutableSetOf<String>()

        for (id in settings.categoryOrder) {
            byId[id]?.let {
                ordered.add(it)
                seen.add(id)
            }
        }
        for (id in defaultBuiltInOrder) {
            if (id !in seen) {
                byId[id]?.let {
                    ordered.add(it)
                    seen.add(id)
                }
            }
        }
        for ((id, container) in byId) {
            if (id !in seen) {
                ordered.add(container)
            }
        }
        return ordered
    }

    /**
     * Groups visible apps into single-container categories for the App Drawer pager.
     */
    fun groupIntoContainers(
        apps: List<InstalledApp>,
        settings: LauncherSettings,
    ): List<DrawerContainer> {
        val visibleApps = apps.filterNot { it.packageName in settings.hiddenAppPackages }
        if (!settings.autoGroupApps) {
            return listOf(
                DrawerContainer(
                    id = "all_apps",
                    title = "All Apps",
                    apps = visibleApps.sortedBy { it.label.lowercase() },
                    iconKey = "apps",
                    isCustom = false,
                    builtInCategory = AppCategory.MORE,
                )
            )
        }

        val managed = buildManagedContainers(apps, settings)
        val filtered = managed.filter { container ->
            when {
                container.isHidden -> false
                container.builtInCategory == AppCategory.FREQUENT && !settings.showFrequentRow -> false
                else -> container.apps.isNotEmpty()
            }
        }

        return if (filtered.isNotEmpty()) {
            filtered
        } else {
            listOf(
                DrawerContainer(
                    id = AppCategory.MORE.id,
                    title = settings.categoryRenames[AppCategory.MORE.id] ?: AppCategory.MORE.displayName,
                    apps = visibleApps.sortedBy { it.label.lowercase() },
                    iconKey = settings.categoryIcons[AppCategory.MORE.id] ?: AppCategory.MORE.defaultIconKey,
                    builtInCategory = AppCategory.MORE,
                )
            )
        }
    }

    private fun computeFrequentApps(
        apps: List<InstalledApp>,
        appByPkg: Map<String, InstalledApp>,
        recentPackages: List<String>,
        launchCounts: Map<String, Int>,
    ): List<InstalledApp> {
        val rankedFrequent = (launchCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { appByPkg[it.key] } +
            recentPackages.mapNotNull { appByPkg[it] })
            .distinctBy { it.packageName }
            .take(12)

        return if (rankedFrequent.isNotEmpty()) {
            rankedFrequent
        } else {
            val preferred = apps.filter {
                val key = "${it.packageName} ${it.label}".lowercase()
                matchesAny(key, "phone", "dialer", "message", "camera", "chrome", "browser", "settings", "clock", "calendar", "gallery", "photo", "maps")
            }.take(8)
            if (preferred.isNotEmpty()) preferred else apps.take(8)
        }
    }

    private fun matchesAny(text: String, vararg tokens: String): Boolean =
        tokens.any { text.contains(it) }
}
