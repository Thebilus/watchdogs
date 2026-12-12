package com.dedsec.lab.feature.command

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.Process
import android.os.StatFs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class SystemSnapshot(
    val cpuPercent: Float = 0f,
    val cpuIsProcess: Boolean = false,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 0,
    val rxKbps: Float = 0f,
    val txKbps: Float = 0f,
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

@Singleton
class SystemMonitor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var lastCpu: CpuTimes? = null
    private var lastProcessCpuMs: Long? = null
    private var lastProcessWall = System.currentTimeMillis()
    private var lastRx = readRx()
    private var lastTx = readTx()
    private var lastNetTime = System.currentTimeMillis()

    suspend fun snapshot(): SystemSnapshot = withContext(Dispatchers.IO) {
        val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activity.getMemoryInfo(memory)
        val deviceCpu = readDeviceCpu()
        val cpu = deviceCpu ?: readProcessCpu()
        val now = System.currentTimeMillis()
        val rx = readRx()
        val tx = readTx()
        val seconds = ((now - lastNetTime).coerceAtLeast(1)) / 1000f
        val rxRate = if (rx >= 0 && lastRx >= 0 && rx >= lastRx) ((rx - lastRx) / 1024f) / seconds else 0f
        val txRate = if (tx >= 0 && lastTx >= 0 && tx >= lastTx) ((tx - lastTx) / 1024f) / seconds else 0f
        lastRx = rx
        lastTx = tx
        lastNetTime = now
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val stats = StatFs(Environment.getDataDirectory().path)
        val total = stats.blockCountLong * stats.blockSizeLong
        val free = stats.availableBlocksLong * stats.blockSizeLong
        SystemSnapshot(
            cpuPercent = cpu,
            cpuIsProcess = deviceCpu == null,
            ramUsedMb = (memory.totalMem - memory.availMem) / (1024L * 1024L),
            ramTotalMb = memory.totalMem / (1024L * 1024L),
            rxKbps = rxRate,
            txKbps = txRate,
            batteryPercent = if (level >= 0) level * 100 / scale else 0,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            storageUsedGb = (total - free) / (1024f * 1024f * 1024f),
            storageTotalGb = total / (1024f * 1024f * 1024f)
        )
    }

    // Android 8+ denies /proc/stat to apps, so this usually returns null and the
    // monitor falls back to the CPU time of this process.
    private fun readDeviceCpu(): Float? {
        val line = runCatching {
            File("/proc/stat").useLines { it.firstOrNull { row -> row.startsWith("cpu ") } }
        }.getOrNull() ?: return null
        val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (parts.size < 4) return null
        val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
        val total = parts.sum()
        val previous = lastCpu
        lastCpu = CpuTimes(idle, total)
        if (previous == null) return 0f
        val totalDelta = (total - previous.total).coerceAtLeast(1)
        val idleDelta = (idle - previous.idle).coerceAtLeast(0)
        return ((totalDelta - idleDelta).toFloat() / totalDelta * 100f).coerceIn(0f, 100f)
    }

    private fun readProcessCpu(): Float {
        val cpuMs = Process.getElapsedCpuTime()
        val now = System.currentTimeMillis()
        val wallMs = (now - lastProcessWall).coerceAtLeast(1)
        val previous = lastProcessCpuMs
        lastProcessCpuMs = cpuMs
        lastProcessWall = now
        if (previous == null) return 0f
        val cpuDelta = (cpuMs - previous).coerceAtLeast(0)
        return (cpuDelta.toFloat() / wallMs * 100f).coerceIn(0f, 100f)
    }

    private fun readRx(): Long =
        TrafficStats.getTotalRxBytes().takeIf { it >= 0 }
            ?: TrafficStats.getUidRxBytes(Process.myUid())

    private fun readTx(): Long =
        TrafficStats.getTotalTxBytes().takeIf { it >= 0 }
            ?: TrafficStats.getUidTxBytes(Process.myUid())

    private data class CpuTimes(val idle: Long, val total: Long)
}
