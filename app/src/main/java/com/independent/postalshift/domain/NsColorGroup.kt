package com.independent.postalshift.domain

/**
 * Six standard rotating Non-Scheduled (NS) color groups used in postal schedules.
 */
enum class NsColorGroup(
    val displayName: String,
    val shortCode: String,
    val cycleOffset: Int,
    val colorHex: Long,
    val onColorHex: Long,
) {
    BLACK(
        displayName = "Black",
        shortCode = "BLK",
        cycleOffset = 0,
        colorHex = 0xFF212121,
        onColorHex = 0xFFFFFFFF,
    ),
    YELLOW(
        displayName = "Yellow",
        shortCode = "YEL",
        cycleOffset = 1,
        colorHex = 0xFFF9A825,
        onColorHex = 0xFF1A1A1A,
    ),
    BLUE(
        displayName = "Blue",
        shortCode = "BLU",
        cycleOffset = 2,
        colorHex = 0xFF1565C0,
        onColorHex = 0xFFFFFFFF,
    ),
    GREEN(
        displayName = "Green",
        shortCode = "GRN",
        cycleOffset = 3,
        colorHex = 0xFF2E7D32,
        onColorHex = 0xFFFFFFFF,
    ),
    ORANGE(
        displayName = "Orange",
        shortCode = "ORG",
        cycleOffset = 4,
        colorHex = 0xFFEF6C00,
        onColorHex = 0xFFFFFFFF,
    ),
    BROWN(
        displayName = "Brown",
        shortCode = "BRN",
        cycleOffset = 5,
        colorHex = 0xFF6D4C41,
        onColorHex = 0xFFFFFFFF,
    );

    companion object {
        fun fromNameOrDefault(
            name: String?,
            default: NsColorGroup = BLACK,
        ): NsColorGroup = entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default

        fun fromCycleOffset(offset: Int): NsColorGroup {
            val normalized = Math.floorMod(offset, entries.size)
            return entries.first { it.cycleOffset == normalized }
        }
    }
}
