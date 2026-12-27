package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp
import com.example.ui.theme.LocalKovaUseDefaultIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders a crisp monochrome Kova Minimal line-art glyph for recognized apps,
 * and falls back gracefully to a desaturated monochrome rendering of the real installed app icon.
 */
@Composable
fun KovaAppGlyph(
    app: InstalledApp,
    tint: Color,
    hairline: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    useDefaultIcon: Boolean = LocalKovaUseDefaultIcons.current,
) {
    if (useDefaultIcon && app.packageName.isNotBlank()) {
        DefaultPackageIcon(
            packageName = app.packageName,
            size = size,
            tint = tint,
            modifier = modifier,
        )
        return
    }

    val key = "${app.label} ${app.packageName}".lowercase()

    // Exact custom Kova dock line-art glyphs for phone/messages/camera/notes
    when {
        matchesAny(key, "phone", "dialer") -> {
            KovaPhoneIcon(color = tint, modifier = modifier.size(size), strokeDp = 1.7.dp)
            return
        }
        matchesAny(key, "messaging", "messages", "sms") && !key.contains("mail") -> {
            KovaMessagesIcon(color = tint, modifier = modifier.size(size), strokeDp = 1.7.dp)
            return
        }
        key.contains("camera") -> {
            KovaCameraIcon(color = tint, modifier = modifier.size(size), strokeDp = 1.7.dp)
            return
        }
        matchesAny(key, "note", "notebook", "journal") && !key.contains("keep") -> {
            KovaNotesIcon(color = tint, modifier = modifier.size(size), strokeDp = 1.7.dp)
            return
        }
    }

    val mappedVector = remember(key) { resolveMinimalVector(key) }
    if (mappedVector != null) {
        Icon(
            imageVector = mappedVector,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    } else {
        MonochromePackageIcon(
            packageName = app.packageName,
            tint = tint,
            hairline = hairline,
            size = size,
            modifier = modifier,
        )
    }
}

private fun resolveMinimalVector(key: String): ImageVector? = when {
    matchesAny(key, "calendar", "calender") -> Icons.Outlined.CalendarToday
    matchesAny(key, "task", "todo", "to-do", "tick") -> Icons.Outlined.CheckCircleOutline
    matchesAny(key, "file", "explorer", "documentsui") -> Icons.Outlined.FolderOpen
    matchesAny(key, "sheet", "excel", "calc") && key.contains("sheet") -> Icons.Outlined.TableChart
    matchesAny(key, "doc", "word", "writer", "pdf", "reader", "kindle") -> Icons.Outlined.Description
    matchesAny(key, "reminder", "bell", "notify") -> Icons.Outlined.Notifications
    matchesAny(key, "calculator", "calc") -> Icons.Outlined.Calculate
    matchesAny(key, "scan", "qr", "lens") -> Icons.Outlined.DocumentScanner
    matchesAny(key, "vault", "password", "1password", "bitwarden", "keepass", "authenticator", "lock") -> Icons.Outlined.Lock
    matchesAny(key, "clock", "alarm", "deskclock", "timer") -> Icons.Outlined.Alarm
    matchesAny(key, "keep", "idea", "bulb") -> Icons.Outlined.Lightbulb
    matchesAny(key, "mail", "gmail", "outlook", "proton") -> Icons.Outlined.Email
    matchesAny(key, "contact", "people") -> Icons.Outlined.Contacts
    matchesAny(key, "chrome", "browser", "firefox", "brave", "opera", "edge", "webview") -> Icons.Outlined.Public
    matchesAny(key, "map", "waze", "navigation") -> Icons.Outlined.Map
    matchesAny(key, "music", "spotify", "audio", "podcast", "radio", "soundcloud") -> Icons.Outlined.MusicNote
    matchesAny(key, "youtube", "yt", "video") && key.contains("youtube") -> Icons.Outlined.PlayArrow
    matchesAny(key, "video", "movie", "netflix", "vlc", "prime video", "disney") -> Icons.Outlined.Movie
    matchesAny(key, "photo", "gallery", "image") -> Icons.Outlined.PhotoLibrary
    matchesAny(key, "setting") -> Icons.Outlined.Settings
    matchesAny(key, "store", "vending", "shop", "amazon") -> Icons.Outlined.ShoppingBag
    matchesAny(key, "wallet", "pay", "bank", "finance") -> Icons.Outlined.AccountBalanceWallet
    matchesAny(key, "weather", "forecast") -> Icons.Outlined.WbSunny
    matchesAny(key, "drive", "dropbox", "onedrive", "cloud") -> Icons.Outlined.CloudQueue
    matchesAny(key, "terminal", "termux", "shell", "console") -> Icons.Outlined.Terminal
    matchesAny(key, "game", "play games", "chess", "sudoku", "arcade") -> Icons.Outlined.SportsEsports
    matchesAny(key, "memo", "scratch", "sticky") -> Icons.Outlined.StickyNote2
    else -> null
}

@Composable
fun DefaultPackageIcon(
    packageName: String,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable, 128).asImageBitmap()
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.22f)),
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.FolderOpen,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

@Composable
private fun MonochromePackageIcon(
    packageName: String,
    tint: Color,
    hairline: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(drawable, 96).asImageBitmap()
            }.getOrNull()
        }
    }

    val grayscaleFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0f) }
        ColorFilter.colorMatrix(matrix)
    }

    val loaded = bitmap
    if (loaded != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, hairline.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = grayscaleFilter,
                alpha = 0.85f,
                modifier = Modifier.size(size - 4.dp).clip(RoundedCornerShape(8.dp)),
            )
        }
    } else {
        Icon(
            imageVector = Icons.Outlined.FolderOpen,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

private fun matchesAny(text: String, vararg tokens: String): Boolean =
    tokens.any { text.contains(it) }
