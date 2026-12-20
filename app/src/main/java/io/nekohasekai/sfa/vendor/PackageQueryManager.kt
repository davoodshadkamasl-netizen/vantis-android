package io.nekohasekai.sfa.vendor

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import io.nekohasekai.sfa.Application

object PackageQueryManager {
    suspend fun getInstalledPackages(flags: Int): List<PackageInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Application.packageManager.getInstalledPackages(
                PackageManager.PackageInfoFlags.of(flags.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            Application.packageManager.getInstalledPackages(flags)
        }

    fun getPackagesForUid(uid: Int): List<String> =
        Application.packageManager.getPackagesForUid(uid)?.toList().orEmpty()

    fun getApplicationInfo(packageName: String): ApplicationInfo? = try {
        Application.packageManager.getApplicationInfo(packageName, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
