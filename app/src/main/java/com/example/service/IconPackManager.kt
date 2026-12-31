package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.concurrent.ConcurrentHashMap

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null
)

class IconPackManager(private val context: Context) {

    private var loadedPackage: String? = null
    private var packResources: Resources? = null
    private val componentMap = ConcurrentHashMap<String, String>()
    private val packageFallbackMap = ConcurrentHashMap<String, String>()

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val actions = listOf(
            "com.novalauncher.THEME",
            "org.adw.launcher.THEMES",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "ch.deletescape.lawnchair.ICONPACK"
        )
        val seen = linkedMapOf<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = runCatching {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName
                if (pkg == context.packageName || seen.containsKey(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
                seen[pkg] = IconPackInfo(packageName = pkg, label = label, icon = icon)
            }
        }
        seen.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconPack(packageName: String?) = withContext(Dispatchers.IO) {
        if (packageName == loadedPackage) return@withContext
        componentMap.clear()
        packageFallbackMap.clear()
        packResources = null
        loadedPackage = null

        if (packageName.isNullOrBlank()) return@withContext
        try {
            val res = context.packageManager.getResourcesForApplication(packageName)
            packResources = res
            loadedPackage = packageName
            parseAppFilter(res, packageName)
        } catch (_: Exception) {
            loadedPackage = null
            packResources = null
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, pkg: String) {
        val parser: XmlPullParser? = runCatching {
            val xmlId = res.getIdentifier("appfilter", "xml", pkg)
            if (xmlId != 0) {
                res.getXml(xmlId)
            } else {
                res.assets.open("appfilter.xml").use { input ->
                    val factory = XmlPullParserFactory.newInstance()
                    factory.newPullParser().apply {
                        setInput(input.bufferedReader().readText().reader())
                    }
                }
            }
        }.getOrNull()

        parser ?: return
        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        componentMap[component] = drawable
                        val match = COMPONENT_REGEX.find(component)
                        val compPkg = match?.groupValues?.getOrNull(1)
                        if (!compPkg.isNullOrBlank() && !packageFallbackMap.containsKey(compPkg)) {
                            packageFallbackMap[compPkg] = drawable
                        }
                    }
                }
                eventType = parser.next()
            }
        }
    }

    @SuppressLint("DiscouragedApi")
    fun resolveIcon(packageName: String, className: String?): Drawable? {
        val pkg = loadedPackage ?: return null
        val res = packResources ?: return null
        val fullKey = if (!className.isNullOrBlank()) "ComponentInfo{$packageName/$className}" else null
        val drawableName = (fullKey?.let { componentMap[it] })
            ?: packageFallbackMap[packageName]
            ?: return null
        val id = res.getIdentifier(drawableName, "drawable", pkg)
        if (id == 0) return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }

    fun openPlayStoreForIconPacks() {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://search?q=minimal+icon+pack&c=apps")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/search?q=minimal+icon+pack&c=apps")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    companion object {
        private val COMPONENT_REGEX = Regex("ComponentInfo\\{([^/]+)/")
    }
}
