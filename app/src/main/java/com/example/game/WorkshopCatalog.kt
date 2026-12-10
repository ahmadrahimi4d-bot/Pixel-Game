package com.example.game

import androidx.annotation.DrawableRes
import com.example.R

data class WorkbenchQueueSlotState(
    val itemId: String? = null,
    val remainingSeconds: Long? = null,
)

data class WorkbenchStationDef(
    val workbenchId: String,
    val titleFa: String,
    val requiredLevel: Int,
    val defaultBuilt: Boolean = false,
    val currentLevel: Int = 1,
    @DrawableRes val iconRes: Int,
    val queueSlots: List<WorkbenchQueueSlotState> = List(5) { WorkbenchQueueSlotState() },
)

object WorkshopCatalog {
    val stations: List<WorkbenchStationDef> = listOf(
        WorkbenchStationDef(
            workbenchId = "workshop_main",
            titleFa = "کارگاه اصلی",
            requiredLevel = 1,
            defaultBuilt = true,
            currentLevel = 1,
            iconRes = R.drawable.ic_wb_main_workbench,
        ),
        WorkbenchStationDef(
            workbenchId = "campfire_hearth",
            titleFa = "آتش و اجاق",
            requiredLevel = 1,
            defaultBuilt = true,
            currentLevel = 1,
            iconRes = R.drawable.ic_wb_hearth,
        ),
        WorkbenchStationDef(
            workbenchId = "charcoal_kiln",
            titleFa = "کوره‌ی زغال",
            requiredLevel = 2,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_charcoal_kiln,
        ),
        WorkbenchStationDef(
            workbenchId = "pottery_kiln",
            titleFa = "کوره‌ی سفال",
            requiredLevel = 3,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_pottery_kiln,
        ),
        WorkbenchStationDef(
            workbenchId = "tanning_rack",
            titleFa = "رک دباغی",
            requiredLevel = 4,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_tanning_rack,
        ),
        WorkbenchStationDef(
            workbenchId = "rope_trap_station",
            titleFa = "تله‌ی ریسمانی",
            requiredLevel = 5,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_rope_trap,
        ),
        WorkbenchStationDef(
            workbenchId = "smelter_kiln",
            titleFa = "کوره‌ی ذوب",
            requiredLevel = 6,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_smelter,
        ),
        WorkbenchStationDef(
            workbenchId = "blacksmith_anvil",
            titleFa = "سندان آهنگری",
            requiredLevel = 7,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_anvil,
        ),
        WorkbenchStationDef(
            workbenchId = "loom_machine",
            titleFa = "ماشین بافندگی",
            requiredLevel = 8,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_loom,
        ),
        WorkbenchStationDef(
            workbenchId = "oil_press",
            titleFa = "پرس روغن",
            requiredLevel = 9,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_oil_press,
        ),
        WorkbenchStationDef(
            workbenchId = "saltpeter_bed",
            titleFa = "بستر شوره",
            requiredLevel = 11,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_saltpeter_bed,
        ),
        WorkbenchStationDef(
            workbenchId = "electronics_desk",
            titleFa = "میز الکترونیک",
            requiredLevel = 14,
            defaultBuilt = false,
            iconRes = R.drawable.ic_wb_electronics_desk,
        ),
    )

    fun formatQueueTimerFa(remainingSeconds: Long): String {
        val total = remainingSeconds.coerceAtLeast(0L)
        val mins = total / 60L
        val secs = total % 60L
        val raw = "%02d:%02d".format(mins, secs)
        return buildString(raw.length) {
            for (ch in raw) {
                append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
            }
        }
    }
}
