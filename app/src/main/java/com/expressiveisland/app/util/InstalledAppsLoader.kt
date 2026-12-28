package com.expressiveisland.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.asImageBitmap
import com.expressiveisland.app.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object InstalledAppsLoader {

    suspend fun loadLaunchableApps(
        context: Context,
        excludeSelf: Boolean = true
    ): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val iconSizePx = (40f * context.resources.displayMetrics.density).toInt().coerceAtLeast(64)
        val seenPackages = LinkedHashSet<String>()
        val result = ArrayList<InstalledAppInfo>(resolveInfos.size)

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (excludeSelf && pkg == context.packageName) continue
            if (!seenPackages.add(pkg)) continue

            val label = runCatching { info.loadLabel(pm).toString() }
                .getOrDefault(pkg)
                .ifBlank { pkg }
            val iconBitmap = runCatching {
                drawableToBitmap(info.loadIcon(pm), iconSizePx).asImageBitmap()
            }.getOrNull()

            result.add(
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    icon = iconBitmap
                )
            )
        }

        result.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        result
    }

    fun getDefaultLauncherPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(homeIntent, 0)
        }
        return infos.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null &&
            drawable.bitmap.width == targetSizePx && drawable.bitmap.height == targetSizePx
        ) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
