package com.example.data.scanner

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.os.storage.StorageManager
import com.example.domain.model.AppStorageEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Consulta somente leitura de uso de espaço por aplicativos usando StorageStatsManager.
 * Requer a permissão opcional PACKAGE_USAGE_STATS.
 */
class AppStorageScanner {

    suspend fun loadAppStorageUsage(context: Context): List<AppStorageEntry> = withContext(Dispatchers.IO) {
        if (!PermissionChecker.hasUsageStatsAccess(context)) {
            return@withContext emptyList()
        }

        val storageStatsManager = context.getSystemService(StorageStatsManager::class.java)
            ?: return@withContext emptyList()
        val packageManager = context.packageManager
        val userHandle = Process.myUserHandle()

        val packageNames = LinkedHashSet<String>()

        // Consulta aplicativos visíveis no launcher (via <queries> no AndroidManifest)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        try {
            val resolvedActivities = packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
            for (info in resolvedActivities) {
                val pkg = info.activityInfo?.packageName
                if (!pkg.isNullOrBlank()) {
                    packageNames.add(pkg)
                }
            }
        } catch (_: Exception) {
            // Segue com a lista disponível
        }

        // Complementa com aplicativos acessíveis ao PackageManager
        try {
            val installed = packageManager.getInstalledApplications(
                PackageManager.ApplicationInfoFlags.of(0L)
            )
            for (appInfo in installed) {
                packageNames.add(appInfo.packageName)
            }
        } catch (_: Exception) {
            // Silencioso em caso de restrição
        }

        val results = mutableListOf<AppStorageEntry>()
        for (pkgName in packageNames) {
            currentCoroutineContext().ensureActive()
            try {
                val stats = storageStatsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    pkgName,
                    userHandle
                )
                val appLabel = try {
                    val appInfo = packageManager.getApplicationInfo(
                        pkgName,
                        PackageManager.ApplicationInfoFlags.of(0L)
                    )
                    packageManager.getApplicationLabel(appInfo).toString().ifBlank { pkgName }
                } catch (_: Exception) {
                    pkgName
                }

                results.add(
                    AppStorageEntry(
                        appName = appLabel,
                        packageName = pkgName,
                        appBytes = stats.appBytes.coerceAtLeast(0L),
                        dataBytes = stats.dataBytes.coerceAtLeast(0L),
                        cacheBytes = stats.cacheBytes.coerceAtLeast(0L)
                    )
                )
            } catch (_: PackageManager.NameNotFoundException) {
                // Ignora silenciosamente
            } catch (_: SecurityException) {
                // Ignora silenciosamente
            } catch (_: IOException) {
                // Ignora silenciosamente
            } catch (_: IllegalArgumentException) {
                // Ignora silenciosamente
            }
        }

        results.sortedByDescending { it.totalBytes }
    }
}
