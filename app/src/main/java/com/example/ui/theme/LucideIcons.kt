package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun lucide(name: String, d: String): Lazy<ImageVector> = lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(name = "Lucide.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(d),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
        .build()
}

/** Outline icons for the Pro theme. Paths from Lucide 0.460 (ISC licence, lucide.dev), 24 px grid, 1.5 stroke. */
object LucideIcons {
    val Zap by lucide("Zap", "M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z")
    val Plus by lucide("Plus", "M5 12h14 M12 5v14")
    val Trophy by lucide("Trophy", "M6 9H4.5a2.5 2.5 0 0 1 0-5H6 M18 9h1.5a2.5 2.5 0 0 0 0-5H18 M4 22h16 M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22 M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22 M18 2H6v7a6 6 0 0 0 12 0V2Z")
    val Pencil by lucide("Pencil", "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z M15 5l4 4")
    val Bluetooth by lucide("Bluetooth", "M7 7l10 10-5 5V2l5 5L7 17")
    val ArrowRight by lucide("ArrowRight", "M5 12h14 M12 5l7 7-7 7")
    val ArrowLeft by lucide("ArrowLeft", "M12 19l-7-7 7-7 M19 12H5")
    val RotateCcw by lucide("RotateCcw", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8 M3 3v5h5")
    val ArchiveRestore by lucide("ArchiveRestore", "M3 3h18a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-18a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z M4 8v11a2 2 0 0 0 2 2h2 M20 8v11a2 2 0 0 1-2 2h-2 M9 15l3-3 3 3 M12 12v9")
    val Radio by lucide("Radio", "M4.9 19.1C1 15.2 1 8.8 4.9 4.9 M7.8 16.2c-2.3-2.3-2.3-6.1 0-8.5 M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M16.2 7.8c2.3 2.3 2.3 6.1 0 8.5 M19.1 4.9C23 8.8 23 15.1 19.1 19")
    val UserPlus by lucide("UserPlus", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z M19 8L19 14 M22 11L16 11")
    val ChartColumn by lucide("ChartColumn", "M3 3v16a2 2 0 0 0 2 2h16 M18 17V9 M13 17V5 M8 17v-3")
    val CircleDot by lucide("CircleDot", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")
    val Users by lucide("Users", "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75")
    val Star by lucide("Star", "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z")
    val QrCode by lucide("QrCode", "M4 3h3a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z M17 3h3a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z M4 16h3a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1z M21 16h-3a2 2 0 0 0-2 2v3 M21 21v.01 M12 7v3a2 2 0 0 1-2 2H7 M3 12h.01 M12 3h.01 M12 16v.01 M16 12h1 M21 12v.01 M12 21v-1")
    val ScanLine by lucide("ScanLine", "M3 7V5a2 2 0 0 1 2-2h2 M17 3h2a2 2 0 0 1 2 2v2 M21 17v2a2 2 0 0 1-2 2h-2 M7 21H5a2 2 0 0 1-2-2v-2 M7 12h10")
    val Trash2 by lucide("Trash2", "M3 6h18 M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6 M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2 M10 11L10 17 M14 11L14 17")
    val Undo2 by lucide("Undo2", "M9 14 4 9l5-5 M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H11")
    val ArrowLeftRight by lucide("ArrowLeftRight", "M8 3 4 7l4 4 M4 7h16 M16 21l4-4-4-4 M20 17H4")
    val Share2 by lucide("Share2", "M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z M8.59 13.51L15.42 17.49 M15.41 6.51L8.59 10.49")
    val Minus by lucide("Minus", "M5 12h14")
    val Palette by lucide("Palette", "M13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z")
    val EllipsisVertical by lucide("EllipsisVertical", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M11 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M11 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")
    val Ellipsis by lucide("Ellipsis", "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z")
    val CircleAlert by lucide("CircleAlert", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M12 8L12 12 M12 16L12.01 16")
    val X by lucide("X", "M18 6 6 18 M6 6l12 12")
    val CircleCheck by lucide("CircleCheck", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M9 12l2 2 4-4")
    val Check by lucide("Check", "M20 6 9 17l-5-5")
    val Wifi by lucide("Wifi", "M12 20h.01 M2 8.82a15 15 0 0 1 20 0 M5 12.859a10 10 0 0 1 14 0 M8.5 16.429a5 5 0 0 1 7 0")
    val WifiOff by lucide("WifiOff", "M12 20h.01 M8.5 16.429a5 5 0 0 1 7 0 M5 12.859a10 10 0 0 1 5.17-2.69 M19 12.859a10 10 0 0 0-2.007-1.523 M2 8.82a15 15 0 0 1 4.177-2.643 M22 8.82a15 15 0 0 0-11.288-3.764 M2 2l20 20")
    val Eye by lucide("Eye", "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0 M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z")
    val Timer by lucide("Timer", "M10 2L14 2 M12 14L15 11 M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z")
    val CircleStop by lucide("CircleStop", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M10 9h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1z")
    val Search by lucide("Search", "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z M21 21l-4.3-4.3")
    val ChevronRight by lucide("ChevronRight", "M9 18l6-6-6-6")
    val ChevronLeft by lucide("ChevronLeft", "M15 18l-6-6 6-6")
    val ChevronDown by lucide("ChevronDown", "M6 9l6 6 6-6")
    val ChevronUp by lucide("ChevronUp", "M18 15l-6-6-6 6")
    val House by lucide("House", "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8 M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val CalendarDays by lucide("CalendarDays", "M8 2v4 M16 2v4 M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z M3 10h18 M8 14h.01 M12 14h.01 M16 14h.01 M8 18h.01 M12 18h.01 M16 18h.01")
    val SlidersHorizontal by lucide("SlidersHorizontal", "M21 4L14 4 M10 4L3 4 M21 12L12 12 M8 12L3 12 M21 20L16 20 M12 20L3 20 M14 2L14 6 M8 10L8 14 M16 18L16 22")
    val Settings by lucide("Settings", "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z")
    val Play by lucide("Play", "M6 3 20 12 6 21 6 3z")
    val User by lucide("User", "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2 M8 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z")
    val Moon by lucide("Moon", "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z")
    val Sun by lucide("Sun", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z M12 2v2 M12 20v2 M4.93 4.93l1.41 1.41 M17.66 17.66l1.41 1.41 M2 12h2 M20 12h2 M6.34 17.66l-1.41 1.41 M19.07 4.93l-1.41 1.41")
    val Lock by lucide("Lock", "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2z M7 11V7a5 5 0 0 1 10 0v4")
    val Flashlight by lucide("Flashlight", "M18 6c0 2-2 2-2 4v10a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2V10c0-2-2-2-2-4V2h12z M6 6L18 6 M12 12L12 12")
    val FlashlightOff by lucide("FlashlightOff", "M16 16v4a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2V10c0-2-2-2-2-4 M7 2h11v4c0 2-2 2-2 4v1 M11 6L18 6 M2 2L22 22")
    val Flag by lucide("Flag", "M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z M4 22L4 15")
    val Download by lucide("Download", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10 12 15 17 10 M12 15L12 3")
    val MonitorSmartphone by lucide("MonitorSmartphone", "M18 8V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h8 M10 19v-3.96 3.15 M7 19h5 M18 12h2a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z")
    val Copy by lucide("Copy", "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2")
    val Target by lucide("Target", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z")
    val Clock by lucide("Clock", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M12 6 12 12 16 14")

    /** Lucide icon for a Material icon name such as "Filled.Home", or null to keep the Material icon. */
    fun forMaterial(name: String): ImageVector? = when (name.substringAfterLast('.')) {
        "Bolt" -> Zap
        "Add" -> Plus
        "EmojiEvents" -> Trophy
        "Edit" -> Pencil
        "Bluetooth", "BluetoothSearching", "BluetoothConnected" -> Bluetooth
        "ArrowForward" -> ArrowRight
        "ArrowBack" -> ArrowLeft
        "Refresh" -> RotateCcw
        "RestoreFromTrash" -> ArchiveRestore
        "Podcasts", "WifiTethering" -> Radio
        "PersonAdd" -> UserPlus
        "BarChart" -> ChartColumn
        "SportsCricket" -> CircleDot
        "Groups", "People" -> Users
        "Star", "StarOutline" -> Star
        "QrCode", "QrCode2" -> QrCode
        "QrCodeScanner" -> ScanLine
        "Delete", "DeleteOutline", "DeleteForever" -> Trash2
        "Undo", "Replay" -> Undo2
        "SwapHoriz" -> ArrowLeftRight
        "Share" -> Share2
        "Remove" -> Minus
        "Palette" -> Palette
        "MoreVert" -> EllipsisVertical
        "MoreHoriz" -> Ellipsis
        "ErrorOutline" -> CircleAlert
        "Close" -> X
        "CheckCircle" -> CircleCheck
        "Check" -> Check
        "Wifi" -> Wifi
        "WifiOff" -> WifiOff
        "Visibility" -> Eye
        "Timer" -> Timer
        "StopCircle" -> CircleStop
        "Search" -> Search
        "KeyboardArrowRight" -> ChevronRight
        "KeyboardArrowLeft" -> ChevronLeft
        "KeyboardArrowDown", "ExpandMore" -> ChevronDown
        "ExpandLess" -> ChevronUp
        "Home" -> House
        "History" -> CalendarDays
        "Tune" -> SlidersHorizontal
        "Settings" -> Settings
        "PlayArrow" -> Play
        "Person" -> User
        "NightsStay" -> Moon
        "LightMode" -> Sun
        "Lock" -> Lock
        "FlashlightOn" -> Flashlight
        "FlashlightOff" -> FlashlightOff
        "Flag" -> Flag
        "Download" -> Download
        "Devices" -> MonitorSmartphone
        "ContentCopy" -> Copy
        else -> null
    }
}
