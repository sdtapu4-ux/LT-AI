package com.example.core

import android.app.ActivityManager
import android.content.Context
import com.example.ui.theme.PerformanceMode

enum class RamTier(val label: String, val recommendedMode: PerformanceMode) {
    LOW_3GB("3 GB Tier", PerformanceMode.PERFORMANCE),
    STANDARD_4GB("4 GB Tier", PerformanceMode.PERFORMANCE),
    MID_6GB("6 GB Tier", PerformanceMode.BALANCED),
    HIGH_8GB("8 GB Tier", PerformanceMode.BALANCED),
    PRO_12GB("12 GB Tier", PerformanceMode.ULTRA),
    FLAGSHIP_16GB("16+ GB Tier", PerformanceMode.ULTRA)
}

object DeviceProfile {
    fun getTotalRamMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        return memInfo.totalMem / (1024L * 1024L)
    }

    fun detectRamTier(context: Context): RamTier {
        val mb = getTotalRamMb(context)
        return when {
            mb <= 3400 -> RamTier.LOW_3GB
            mb <= 4600 -> RamTier.STANDARD_4GB
            mb <= 6700 -> RamTier.MID_6GB
            mb <= 9000 -> RamTier.HIGH_8GB
            mb <= 13000 -> RamTier.PRO_12GB
            else -> RamTier.FLAGSHIP_16GB
        }
    }
}
