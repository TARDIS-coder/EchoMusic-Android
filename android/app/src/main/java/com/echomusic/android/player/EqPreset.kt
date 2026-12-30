package com.echomusic.android.player

/**
 * 均衡器预设。增益曲线按频段中心频率计算（dB），不依赖设备自带的预设列表
 * （各 ROM 的 `Equalizer.getPresetName` 命名与数量并不一致）。
 */
enum class EqPreset(val label: String) {
    FLAT("默认"),
    POP("流行"),
    ROCK("摇滚"),
    JAZZ("爵士"),
    CLASSICAL("古典"),
    VOCAL("人声"),
    CUSTOM("自定义");

    companion object {
        fun fromName(name: String?): EqPreset = entries.firstOrNull { it.name == name } ?: FLAT

        /** 各预设的频段增益（dB），频率单位为 Hz。 */
        fun gainDb(preset: EqPreset, freqHz: Int): Float {
            val f = freqHz.coerceAtLeast(1)
            return when (preset) {
                FLAT -> 0f
                POP -> when {
                    f < 150 -> 2.5f
                    f < 600 -> 1f
                    f < 2000 -> 1.5f
                    f < 6000 -> 3f
                    else -> 3.5f
                }
                ROCK -> when {
                    f < 150 -> 4f
                    f < 600 -> 0.5f
                    f < 2000 -> -1f
                    f < 6000 -> 1.5f
                    else -> 3.5f
                }
                JAZZ -> when {
                    f < 150 -> 3f
                    f < 600 -> 1f
                    f < 2000 -> -0.5f
                    f < 6000 -> 1.5f
                    else -> 2.5f
                }
                CLASSICAL -> when {
                    f < 150 -> 3.5f
                    f < 600 -> 0f
                    f < 2000 -> 0f
                    f < 6000 -> 0.5f
                    else -> 3f
                }
                VOCAL -> when {
                    f < 150 -> -1.5f
                    f < 600 -> 0f
                    f < 2000 -> 2.5f
                    f < 6000 -> 2f
                    else -> 0.5f
                }
                CUSTOM -> 0f
            }
        }

        /** 把 dB 增益限制到设备支持的范围内。 */
        fun clampDb(db: Float, minDb: Float, maxDb: Float): Float =
            if (minDb <= maxDb) db.coerceIn(minDb, maxDb) else db.coerceIn(maxDb, minDb)
    }
}
