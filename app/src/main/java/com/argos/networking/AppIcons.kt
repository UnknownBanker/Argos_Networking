package com.argos.networking

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size

internal fun appIconForTool(title: String): String = when (title) {
    "Overview" -> "globe_book"
    "Public IP" -> "public"
    "Open Ports statistic" -> "door_open"
    "Devices statistic", "Device Information" -> "devices"
    "Settings" -> "settings"
    "Refresh overview", "Refresh" -> "refresh"
    "Network Discovery" -> "radar"
    "Network Diagnostics" -> "network_check"
    "Monitoring & Security" -> "monitor_heart"
    "IP & Subnet Tools" -> "lan"
    "Network Utilities" -> "build"
    "Connectivity" -> "hub"
    "MTR" -> "alt_route"
    "MTU Test" -> "network_check"
    "HTTP Header Checker" -> "language"
    "LAN Messenger" -> "hub"
    "HTTP / HTTPS Tester", "SSH / Telnet" -> "lock"
    "Wi-Fi Security Checker" -> "security"
    "Sites & Services Monitor" -> "monitor_heart"
    "Router Admin" -> "settings"
    "QR WiFi Generator" -> "wifi"
    "IP Address Lookup" -> "public"
    "IP Address List" -> "public"
    "Subnet Design" -> "schema"
    "Network Scanner" -> "radar"
    "Network Scan" -> "network_check"
    "Network Map" -> "lan"
    "Scan History" -> "history"
    "Network Speed Test" -> "speed"
    "Ping / Reachability" -> "network_ping"
    "Traceroute" -> "route"
    "DNS Lookup", "DNS Benchmark" -> "dns"
    "Network Security Scanner" -> "security"
    "Network Health Check" -> "health_and_safety"
    "Wi-Fi Monitoring", "Wi-Fi Network Monitoring", "Wi-Fi Connection" -> "wifi"
    "Device Monitoring" -> "devices"
    "Saved Devices" -> "devices_other"
    "Network Change Monitor" -> "published_with_changes"
    "Network Quality Monitor" -> "signal_cellular_alt"
    "Wake on LAN" -> "bolt"
    "Wi-Fi Channel Analyzer" -> "wifi_channel"
    "Wi-Fi Signal Strength" -> "bigtop_updates"
    "SSL / TLS Checker" -> "lock"
    "IPv6 Calculator" -> "language"
    "Subnet Calculator" -> "lan"
    "IP Class Detector" -> "category"
    "Base Converter" -> "calculate"
    "FLSM Calculator", "VLSM Calculator" -> "schema"
    "Route Summarization" -> "alt_route"
    "Bluetooth Scan", "Bluetooth Scanner" -> "bluetooth_searching"
    "Bluetooth Radio", "Bluetooth information" -> "bluetooth"
    "Tethering" -> "wifi_tethering"
    "Search" -> "search"
    "Share" -> "share"
    "Delete" -> "delete"
    "Download", "Download / Export" -> "download"
    "Information" -> "info"
    "Warning" -> "warning"
    "Success" -> "check_circle"
    "Error" -> "error"
    "Back" -> "arrow_back"
    else -> error("Unmapped app icon: $title")
}

internal fun outlinedSymbolVector(name: String, vararg pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        addGroup(translationY = 960f)
        pathData.forEach { data ->
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
        clearGroup()
    }.build()

private fun appIconVector(name: String): ImageVector {
    val symbol = when (name) {
        "route" -> "alt_route"
        "schema" -> "account_tree"
        else -> name
    }
    return when (symbol) {
        "globe_book", "public", "radar", "troubleshoot", "build", "monitor_heart", "lan",
        "speed", "network_ping", "network_check", "devices_other", "alt_route",
        "dns", "security", "health_and_safety", "wifi_off" ->
            materialSymbolsOutlinedA(symbol)
        "wifi", "devices", "published_with_changes",
        "signal_cellular_alt", "bolt", "query_stats", "lock", "language",
        "account_tree", "category", "calculate", "bluetooth", "bluetooth_searching" ->
            materialSymbolsOutlinedB(symbol)
        "wifi_channel" -> wifiChannelIcon
        "bigtop_updates" -> bigtopUpdatesIcon
        "wifi_tethering", "history", "menu", "home", "dark_mode", "light_mode",
        "door_open", "refresh", "settings", "hub", "search", "share", "delete",
        "download", "info" ->
            materialSymbolsOutlinedC(symbol)
        "warning", "check_circle", "error", "arrow_back", "more_vert",
        "expand_more", "expand_less", "content_copy", "close", "add",
        "filter_list", "sort", "picture_as_pdf", "table_view", "content_paste", "chevron_right" ->
            materialSymbolsOutlinedD(symbol)
        else -> error("Unmapped app icon: $name")
    }
}

@Composable
internal fun AppIcon(
    name: String,
    contentDescription: String? = null,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        imageVector = appIconVector(name),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}


// Centralized Material Symbols Outlined and custom icon definitions.
internal fun materialSymbolsOutlinedA(name: String): ImageVector = when (name) {
    "globe_book" -> outlinedSymbolVector("globe_book", "M123-440q-1-10-1.5-20t-.5-20q0-75 28-140.5t77-114q49-48.5 114-77T480-840q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-480q0 10-.5 20t-1.5 20h-81q2-10 2.5-20t.5-20q0-10-.5-20t-2.5-20H639q1 10 1 20v40q0 10-1 20h-79v-33q0-12-.5-24t-1.5-23H403q-1 11-1.5 23t-.5 24v33h-79q-1-10-1-20v-40q0-10 1-20H204q-2 10-2.5 20t-.5 20q0 10 .5 20t2.5 20h-81Zm105-160h103q8-43 20-77.5t26-62.5q-48 18-87 54.5T228-600Zm186 0h132q-10-43-25-84t-41-76q-26 35-41.5 76T414-600Zm216 0h103q-23-49-62.5-85.5T583-740q14 30 26.5 63.5T630-600ZM440-120v-40q0-50-35-85t-85-35H80v-80h240q48 0 89.5 21t70.5 59q29-38 70.5-59t89.5-21h240v80H640q-50 0-85 35t-35 85v40h-80Z")
    "public" -> outlinedSymbolVector("public", "M480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm-40-82v-78q-33 0-56.5-23.5T360-320v-40L168-552q-3 18-5.5 36t-2.5 36q0 121 79.5 212T440-162Zm276-102q20-22 36-47.5t26.5-53q10.5-27.5 16-56.5t5.5-59q0-98-54.5-179T600-776v16q0 33-23.5 56.5T520-680h-80v80q0 17-11.5 28.5T400-560h-80v80h240q17 0 28.5 11.5T600-440v120h40q26 0 47 15.5t29 40.5Z")
    "radar" -> outlinedSymbolVector("radar", "M480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q56 0 105.5-17.5T676-227l-57-57q-29 21-64.5 32.5T480-240q-100 0-170-70t-70-170q0-100 70-170t170-70q100 0 170 70t70 170q0 39-12 75t-33 65l57 57q32-41 50-91t18-106q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-160q22 0 42.5-5.5T561-342l-61-61q-5 2-10 2.5t-10 .5q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 6-.5 11.5T557-458l60 60q11-18 17-38.5t6-43.5q0-66-47-113t-113-47q-66 0-113 47t-47 113q0 66 47 113t113 47Z")
    "troubleshoot" -> outlinedSymbolVector("troubleshoot", "M824-120 636-308q-41 32-90.5 50T440-240q-90 0-162.5-44T163-400h98q34 37 79.5 58.5T440-320q100 0 170-70t70-170q0-100-70-170t-170-70q-94 0-162.5 63.5T201-580h-80q8-127 99.5-213.5T440-880q134 0 227 93t93 227q0 56-18 105.5T692-364l188 188-56 56ZM397-400l-63-208-52 148H80v-60h160l66-190h60l61 204 43-134h60l60 120h30v60h-67l-47-94-50 154h-59Z")
    "build" -> outlinedSymbolVector("build", "M686-132 444-376q-20 8-40.5 12t-43.5 4q-100 0-170-70t-70-170q0-36 10-68.5t28-61.5l146 146 72-72-146-146q29-18 61.5-28t68.5-10q100 0 170 70t70 170q0 23-4 43.5T584-516l244 242q12 12 12 29t-12 29l-84 84q-12 12-29 12t-29-12Zm29-85 27-27-256-256q18-20 26-46.5t8-53.5q0-60-38.5-104.5T386-758l74 74q12 12 12 28t-12 28L332-500q-12 12-28 12t-28-12l-74-74q9 57 53.5 95.5T360-440q26 0 52-8t47-25l256 256ZM472-488Z")
    "monitor_heart" -> outlinedSymbolVector("monitor_heart", "M80-600v-120q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v120h-80v-120H160v120H80Zm80 440q-33 0-56.5-23.5T80-240v-120h80v120h640v-120h80v120q0 33-23.5 56.5T800-160H160Zm240-120q11 0 21-5.5t15-16.5l124-248 44 88q5 11 15 16.5t21 5.5h240v-80H665l-69-138q-5-11-15-15.5t-21-4.5q-11 0-21 4.5T524-658L400-410l-44-88q-5-11-15-16.5t-21-5.5H80v80h215l69 138q5 11 15 16.5t21 5.5Zm80-200Z")
    "lan" -> outlinedSymbolVector("lan", "M120-80v-280h120v-160h200v-80H320v-280h320v280H520v80h200v160h120v280H520v-280h120v-80H320v80h120v280H120Zm280-600h160v-120H400v120ZM200-160h160v-120H200v120Zm400 0h160v-120H600v120ZM480-680ZM360-280Zm240 0Z")
    "speed" -> outlinedSymbolVector("speed", "M418-340q24 24 62 23.5t56-27.5l224-336-336 224q-27 18-28.5 55t22.5 61Zm62-460q59 0 113.5 16.5T696-734l-76 48q-33-17-68.5-25.5T480-720q-133 0-226.5 93.5T160-400q0 42 11.5 83t32.5 77h552q23-38 33.5-79t10.5-85q0-36-8.5-70T766-540l48-76q30 47 47.5 100T880-406q1 57-13 109t-41 99q-11 18-30 28t-40 10H204q-21 0-40-10t-30-28q-26-45-40-95.5T80-400q0-83 31.5-155.5t86-127Q252-737 325-768.5T480-800Zm7 313Z")
    "network_ping" -> outlinedSymbolVector("network_ping", "M160-240v-80h260L80-660l56-56 344 343 208-208q-4-9-6-18.5t-2-20.5q0-42 29-71t71-29q42 0 71 29t29 71q0 42-29 71t-71 29q-9 0-17.5-1.5T746-526L540-320h260v80H160Z")
    "network_check" -> outlinedSymbolVector("network_check", "M84-516 0-600q95-97 219.5-148.5T480-800q24 0 48 1.5t48 4.5l-60 116q-9-1-18-1.5t-18-.5q-112 0-214.5 42.5T84-516Zm170 170-84-86q57-57 131-89t155-37l-64 131q-39 11-74 31.5T254-346Zm198 180q-33-11-48-41.5t0-60.5l240-488q4-8 12-10.5t16 .5q8 3 12 10.5t2 15.5L556-214q-8 33-39.5 47t-64.5 1Zm254-180q-7-7-13.5-12.5T678-370l32-125q21 14 41.5 29.5T790-432l-84 86Zm169-169q-32-29-65.5-55T738-616l28-120q54 26 103 60t91 76l-85 85Z")
    "devices_other" -> outlinedSymbolVector("devices_other", "M280-160H160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640v80H160v480h120v80Zm160-100q25 0 42.5-17.5T500-320q0-25-17.5-42.5T440-380q-25 0-42.5 17.5T380-320q0 25 17.5 42.5T440-260Zm-80 100v-71q-19-17-29.5-40T320-320q0-26 10.5-49t29.5-40v-71h160v71q19 17 29.5 40t10.5 49q0 26-10.5 49T520-231v71H360Zm480 0H640q-17 0-28.5-11.5T600-200v-360q0-17 11.5-28.5T640-600h200q17 0 28.5 11.5T880-560v360q0 17-11.5 28.5T840-160Zm-160-80h120v-280H680v280Zm0 0h120-120Z")
    "alt_route" -> outlinedSymbolVector("alt_route", "M440-80v-200q0-56-17-83t-45-53l57-57q12 11 23 23.5t22 26.5q14-19 28.5-33.5T538-485q38-35 69-81t33-161l-63 63-57-56 160-160 160 160-56 56-64-63q-2 143-44 203.5T592-425q-32 29-52 56.5T520-280v200h-80ZM248-633q-4-20-5.5-44t-2.5-50l-64 63-56-56 160-160 160 160-57 56-63-62q0 21 2 39.5t4 34.5l-78 19Zm86 176q-20-21-38.5-49T263-575l77-19q10 27 23 46t28 34l-57 57Z")
    "dns" -> outlinedSymbolVector("dns", "M300-720q-25 0-42.5 17.5T240-660q0 25 17.5 42.5T300-600q25 0 42.5-17.5T360-660q0-25-17.5-42.5T300-720Zm0 400q-25 0-42.5 17.5T240-260q0 25 17.5 42.5T300-200q25 0 42.5-17.5T360-260q0-25-17.5-42.5T300-320ZM160-840h640q17 0 28.5 11.5T840-800v280q0 17-11.5 28.5T800-480H160q-17 0-28.5-11.5T120-520v-280q0-17 11.5-28.5T160-840Zm40 80v200h560v-200H200Zm-40 320h640q17 0 28.5 11.5T840-400v280q0 17-11.5 28.5T800-80H160q-17 0-28.5-11.5T120-120v-280q0-17 11.5-28.5T160-440Zm40 80v200h560v-200H200Zm0-400v200-200Zm0 400v200-200Z")
    "security" -> outlinedSymbolVector("security", "M480-80q-139-35-229.5-159.5T160-516v-244l320-120 320 120v244q0 152-90.5 276.5T480-80Zm0-84q97-30 162-118.5T718-480H480v-315l-240 90v207q0 7 2 18h238v316Z")
    "health_and_safety" -> outlinedSymbolVector("health_and_safety", "M420-340h120v-100h100v-120H540v-100H420v100H320v120h100v100Zm60 260q-139-35-229.5-159.5T160-516v-244l320-120 320 120v244q0 152-90.5 276.5T480-80Zm0-84q104-33 172-132t68-220v-189l-240-90-240 90v189q0 121 68 220t172 132Zm0-316Z")
    "wifi_off" -> outlinedSymbolVector("wifi_off", "M790-56 414-434q-47 11-87.5 33T254-346l-84-86q32-32 69-56t79-42l-90-90q-41 21-76.5 46.5T84-516L0-602q32-32 66.5-57.5T140-708l-84-84 56-56 736 736-58 56Zm-310-64q-42 0-71-29.5T380-220q0-42 29-71t71-29q42 0 71 29t29 71q0 41-29 70.5T480-120Zm236-238-29-29-29-29-144-144q81 8 151.5 41T790-432l-74 74Zm160-158q-77-77-178.5-120.5T480-680q-21 0-40.5 1.5T400-674L298-776q44-12 89.5-18t92.5-6q142 0 265 53t215 145l-84 86Z")
    else -> error("Unmapped Material Symbol Outlined: $name")
}

internal fun materialSymbolsOutlinedB(name: String): ImageVector = when (name) {
    "wifi" -> outlinedSymbolVector("wifi", "M480-120q-42 0-71-29t-29-71q0-42 29-71t71-29q42 0 71 29t29 71q0 42-29 71t-71 29ZM254-346l-84-86q59-59 138.5-93.5T480-560q92 0 171.5 35T790-430l-84 84q-44-44-102-69t-124-25q-66 0-124 25t-102 69ZM84-516 0-600q92-94 215-147t265-53q142 0 265 53t215 147l-84 84q-77-77-178.5-120.5T480-680q-116 0-217.5 43.5T84-516Z")
    "wifi_channel" -> outlinedSymbolVector("wifi_channel", "M120-120q11-87 30.5-190.5T200-496q26-69 56-106.5t64-37.5q20 0 40 14t39 43q19 29 35.5 70t29.5 96q13-103 30-181.5T533-731q22-54 48.5-81.5T640-840q43 0 77 51t59 145q31 116 45 260t19 264h-80q-18-88-56-164t-64-76q-26 0-64.5 76T520-120h-80q-8-72-21.5-141.5T388-391q-17-60-34-103.5T320-555q-17 17-34 60t-34 103q-17 60-30.5 129.5T200-120h-80Zm420-260q23-29 48-44.5t52-15.5q27 0 52 15.5t48 44.5q-9-76-20.5-139.5T695-633q-13-50-27-82t-28-43q-14 11-28 43t-27 82q-13 50-24.5 113.5T540-380Z")
    "devices" -> outlinedSymbolVector("devices", "M80-160v-120h80v-440q0-33 23.5-56.5T240-800h600v80H240v440h240v120H80Zm520 0q-17 0-28.5-11.5T560-200v-400q0-17 11.5-28.5T600-640h240q17 0 28.5 11.5T880-600v400q0 17-11.5 28.5T840-160H600Zm40-120h160v-280H640v280Zm0 0h160-160Z")
    "published_with_changes" -> outlinedSymbolVector("published_with_changes", "M440-82q-76-8-141.5-41.5t-114-87Q136-264 108-333T80-480q0-91 36.5-168T216-780h-96v-80h240v240h-80v-109q-55 44-87.5 108.5T160-480q0 123 80.5 212.5T440-163v81Zm-17-214L254-466l56-56 113 113 227-227 56 57-283 283Zm177 196v-240h80v109q55-45 87.5-109T800-480q0-123-80.5-212.5T520-797v-81q152 15 256 128t104 270q0 91-36.5 168T744-180h96v80H600Z")
    "signal_cellular_alt" -> outlinedSymbolVector("signal_cellular_alt", "M200-160v-240h120v240H200Zm240 0v-440h120v440H440Zm240 0v-640h120v640H680Z")
    "bolt" -> outlinedSymbolVector("bolt", "m422-232 207-248H469l29-227-185 267h139l-30 208ZM320-80l40-280H160l360-520h80l-40 320h240L400-80h-80Zm151-390Z")
    "query_stats" -> outlinedSymbolVector("query_stats", "m105-233-65-47 200-320 120 140 160-260 109 163q-23 1-43.5 5.5T545-539l-22-33-152 247-121-141-145 233ZM863-40 738-165q-20 14-44.5 21t-50.5 7q-75 0-127.5-52.5T463-317q0-75 52.5-127.5T643-497q75 0 127.5 52.5T823-317q0 26-7 50.5T795-221L920-97l-57 57ZM643-217q42 0 71-29t29-71q0-42-29-71t-71-29q-42 0-71 29t-29 71q0 42 29 71t71 29Zm89-320q-19-8-39.5-13t-42.5-6l205-324 65 47-188 296Z")
    "lock" -> outlinedSymbolVector("lock", "M240-80q-33 0-56.5-23.5T160-160v-400q0-33 23.5-56.5T240-640h40v-80q0-83 58.5-141.5T480-920q83 0 141.5 58.5T680-720v80h40q33 0 56.5 23.5T800-560v400q0 33-23.5 56.5T720-80H240Zm0-80h480v-400H240v400Zm240-120q33 0 56.5-23.5T560-360q0-33-23.5-56.5T480-440q-33 0-56.5 23.5T400-360q0 33 23.5 56.5T480-280ZM360-640h240v-80q0-50-35-85t-85-35q-50 0-85 35t-35 85v80ZM240-160v-400 400Z")
    "language" -> outlinedSymbolVector("language", "M480-80q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 31.5-155.5t86-127Q252-817 325-848.5T480-880q83 0 155.5 31.5t127 86q54.5 54.5 86 127T880-480q0 82-31.5 155t-86 127.5q-54.5 54.5-127 86T480-80Zm0-82q26-36 45-75t31-83H404q12 44 31 83t45 75Zm-104-16q-18-33-31.5-68.5T322-320H204q29 50 72.5 87t99.5 55Zm208 0q56-18 99.5-55t72.5-87H638q-9 38-22.5 73.5T584-178ZM170-400h136q-3-20-4.5-39.5T300-480q0-21 1.5-40.5T306-560H170q-5 20-7.5 39.5T160-480q0 21 2.5 40.5T170-400Zm216 0h188q3-20 4.5-39.5T580-480q0-21-1.5-40.5T574-560H386q-3 20-4.5 39.5T380-480q0 21 1.5 40.5T386-400Zm268 0h136q5-20 7.5-39.5T800-480q0-21-2.5-40.5T790-560H654q3 20 4.5 39.5T660-480q0 21-1.5 40.5T654-400Zm-16-240h118q-29-50-72.5-87T584-782q18 33 31.5 68.5T638-640Zm-234 0h152q-12-44-31-83t-45-75q-26 36-45 75t-31 83Zm-200 0h118q9-38 22.5-73.5T376-782q-56 18-99.5 55T204-640Z")
    "account_tree" -> outlinedSymbolVector("account_tree", "M600-120v-120H440v-400h-80v120H80v-320h280v120h240v-120h280v320H600v-120h-80v320h80v-120h280v320H600ZM160-760v160-160Zm520 400v160-160Zm0-400v160-160Zm0 160h120v-160H680v160Zm0 400h120v-160H680v160ZM160-600h120v-160H160v160Z")
    "category" -> outlinedSymbolVector("category", "m260-520 220-360 220 360H260ZM700-80q-75 0-127.5-52.5T520-260q0-75 52.5-127.5T700-440q75 0 127.5 52.5T880-260q0 75-52.5 127.5T700-80Zm-580-20v-320h320v320H120Zm580-60q42 0 71-29t29-71q0-42-29-71t-71-29q-42 0-71 29t-29 71q0 42 29 71t71 29Zm-500-20h160v-160H200v160Zm202-420h156l-78-126-78 126Zm78 0ZM360-340Zm340 80Z")
    "calculate" -> outlinedSymbolVector("calculate", "M320-240h60v-80h80v-60h-80v-80h-60v80h-80v60h80v80Zm200-30h200v-60H520v60Zm0-100h200v-60H520v60Zm44-152 56-56 56 56 42-42-56-58 56-56-42-42-56 56-56-56-42 42 56 56-56 58 42 42Zm-314-70h200v-60H250v60Zm-50 472q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560H200v560Zm0-560v560-560Z")
    "bluetooth" -> outlinedSymbolVector("bluetooth", "M440-80v-304L256-200l-56-56 224-224-224-224 56-56 184 184v-304h40l228 228-172 172 172 172L480-80h-40Zm80-496 76-76-76-74v150Zm0 342 76-74-76-76v150Z")
    "bluetooth_searching" -> outlinedSymbolVector("bluetooth_searching", "M360-80v-304L176-200l-56-56 224-224-224-224 56-56 184 184v-304h40l228 228-172 172 172 172L400-80h-40Zm80-496 76-76-76-74v150Zm0 342 76-74-76-76v150Zm222-152-92-94 92-92q9 22 14.5 45t5.5 47q0 24-5.5 47.5T662-386Zm118 114-50-48q20-37 31-77.5t11-82.5q0-42-11-82.5T730-640l50-50q29 48 44.5 101T840-480q0 56-15.5 108.5T780-272Z")
    else -> error("Unmapped Material Symbol Outlined: $name")
}

internal fun materialSymbolsOutlinedC(name: String): ImageVector = when (name) {
    "wifi_tethering" -> outlinedSymbolVector("wifi_tethering", "M204-150q-57-55-90.5-129.5T80-440q0-83 31.5-156T197-723q54-54 127-85.5T480-840q83 0 156 31.5T763-723q54 54 85.5 127T880-440q0 86-33.5 161T756-150l-56-56q46-44 73-104.5T800-440q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 69 27 129t74 104l-57 57Zm113-113q-35-33-56-78.5T240-440q0-100 70-170t170-70q100 0 170 70t70 170q0 53-21 99t-56 78l-57-57q25-23 39.5-54t14.5-66q0-66-47-113t-113-47q-66 0-113 47t-47 113q0 36 14.5 66.5T374-320l-57 57Zm163-97q-33 0-56.5-23.5T400-440q0-33 23.5-56.5T480-520q33 0 56.5 23.5T560-440q0 33-23.5 56.5T480-360Z")
    "history" -> outlinedSymbolVector("history", "M480-120q-138 0-240.5-91.5T122-440h82q14 104 92.5 172T480-200q117 0 198.5-81.5T760-480q0-117-81.5-198.5T480-760q-69 0-129 32t-101 88h110v80H120v-240h80v94q51-64 124.5-99T480-840q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-480q0 75-28.5 140.5t-77 114q-48.5 48.5-114 77T480-120Zm112-192L440-464v-216h80v184l128 128-56 56Z")
    "menu" -> outlinedSymbolVector("menu", "M120-240v-80h720v80H120Zm0-200v-80h720v80H120Zm0-200v-80h720v80H120Z")
    "home" -> outlinedSymbolVector("home", "M240-200h120v-240h240v240h120v-360L480-740 240-560v360Zm-80 80v-480l320-240 320 240v480H520v-240h-80v240H160Zm320-350Z")
    "dark_mode" -> outlinedSymbolVector("dark_mode", "M480-120q-150 0-255-105T120-480q0-150 105-255t255-105q14 0 27.5 1t26.5 3q-41 29-65.5 75.5T444-660q0 90 63 153t153 63q55 0 101-24.5t75-65.5q2 13 3 26.5t1 27.5q0 150-105 255T480-120Zm0-80q88 0 158-48.5T740-375q-20 5-40 8t-40 3q-123 0-209.5-86.5T364-660q0-20 3-40t8-40q-78 32-126.5 102T200-480q0 116 82 198t198 82Zm-10-270Z")
    "light_mode" -> outlinedSymbolVector("light_mode", "M480-360q50 0 85-35t35-85q0-50-35-85t-85-35q-50 0-85 35t-35 85q0 50 35 85t85 35Zm0 80q-83 0-141.5-58.5T280-480q0-83 58.5-141.5T480-680q83 0 141.5 58.5T680-480q0 83-58.5 141.5T480-280ZM200-440H40v-80h160v80Zm720 0H760v-80h160v80ZM440-760v-160h80v160h-80Zm0 720v-160h80v160h-80ZM256-650l-101-97 57-59 96 100-52 56Zm492 496-97-101 53-55 101 97-57 59Zm-98-550 97-101 59 57-100 96-56-52ZM154-212l101-97 55 53-97 101-59-57Zm326-268Z")
    "door_open" -> outlinedSymbolVector("door_open", "M440-440q17 0 28.5-11.5T480-480q0-17-11.5-28.5T440-520q-17 0-28.5 11.5T400-480q0 17 11.5 28.5T440-440ZM280-120v-80l240-40v-445q0-15-9-27t-23-14l-208-34v-80l220 36q44 8 72 41t28 77v512l-320 54Zm-160 0v-80h80v-560q0-34 23.5-57t56.5-23h400q34 0 57 23t23 57v560h80v80H120Zm160-80h400v-560H280v560Z")
    "refresh" -> outlinedSymbolVector("refresh", "M480-160q-134 0-227-93t-93-227q0-134 93-227t227-93q69 0 132 28.5T720-690v-110h80v280H520v-80h168q-32-56-87.5-88T480-720q-100 0-170 70t-70 170q0 100 70 170t170 70q77 0 139-44t87-116h84q-28 106-114 173t-196 67Z")
    "settings" -> outlinedSymbolVector("settings", "m370-80-16-128q-13-5-24.5-12T307-235l-119 50L78-375l103-78q-1-7-1-13.5v-27q0-6.5 1-13.5L78-585l110-190 119 50q11-8 23-15t24-12l16-128h220l16 128q13 5 24.5 12t22.5 15l119-50 110 190-103 78q1 7 1 13.5v27q0 6.5-2 13.5l103 78-110 190-118-50q-11 8-23 15t-24 12L590-80H370Zm70-80h79l14-106q31-8 57.5-23.5T639-327l99 41 39-68-86-65q5-14 7-29.5t2-31.5q0-16-2-31.5t-7-29.5l86-65-39-68-99 42q-22-23-48.5-38.5T533-694l-13-106h-79l-14 106q-31 8-57.5 23.5T321-633l-99-41-39 68 86 64q-5 15-7 30t-2 32q0 16 2 31t7 30l-86 65 39 68 99-42q22 23 48.5 38.5T427-266l13 106Zm42-180q58 0 99-41t41-99q0-58-41-99t-99-41q-59 0-99.5 41T342-480q0 58 40.5 99t99.5 41Zm-2-140Z")
    "hub" -> outlinedSymbolVector("hub", "M240-40q-50 0-85-35t-35-85q0-50 35-85t85-35q14 0 26 3t23 8l57-71q-28-31-39-70t-5-78l-81-27q-17 25-43 40t-58 15q-50 0-85-35T0-580q0-50 35-85t85-35q50 0 85 35t35 85v8l81 28q20-36 53.5-61t75.5-32v-87q-39-11-64.5-42.5T360-840q0-50 35-85t85-35q50 0 85 35t35 85q0 42-26 73.5T510-724v87q42 7 75.5 32t53.5 61l81-28v-8q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35q-32 0-58.5-15T739-515l-81 27q6 39-5 77.5T614-340l57 70q11-5 23-7.5t26-2.5q50 0 85 35t35 85q0 50-35 85t-85 35q-50 0-85-35t-35-85q0-20 6.5-38.5T624-232l-57-71q-41 23-87.5 23T392-303l-56 71q11 15 17.5 33.5T360-160q0 50-35 85t-85 35ZM120-540q17 0 28.5-11.5T160-580q0-17-11.5-28.5T120-620q-17 0-28.5 11.5T80-580q0 17 11.5 28.5T120-540Zm120 420q17 0 28.5-11.5T280-160q0-17-11.5-28.5T240-200q-17 0-28.5 11.5T200-160q0 17 11.5 28.5T240-120Zm240-680q17 0 28.5-11.5T520-840q0-17-11.5-28.5T480-880q-17 0-28.5 11.5T440-840q0 17 11.5 28.5T480-800Zm0 440q42 0 71-29t29-71q0-42-29-71t-71-29q-42 0-71 29t-29 71q0 42 29 71t71 29Zm240 240q17 0 28.5-11.5T760-160q0-17-11.5-28.5T720-200q-17 0-28.5 11.5T680-160q0 17 11.5 28.5T720-120Zm120-420q17 0 28.5-11.5T880-580q0-17-11.5-28.5T840-620q-17 0-28.5 11.5T800-580q0 17 11.5 28.5T840-540ZM480-840ZM120-580Zm360 120Zm360-120ZM240-160Zm480 0Z")
    "search" -> outlinedSymbolVector("search", "M784-120 532-372q-30 24-69 38t-83 14q-109 0-184.5-75.5T120-580q0-109 75.5-184.5T380-840q109 0 184.5 75.5T640-580q0 44-14 83t-38 69l252 252-56 56ZM380-400q75 0 127.5-52.5T560-580q0-75-52.5-127.5T380-760q-75 0-127.5 52.5T200-580q0 75 52.5 127.5T380-400Z")
    "share" -> outlinedSymbolVector("share", "M720-80q-50 0-85-35t-35-85q0-7 1-14.5t3-13.5L322-392q-17 15-38 23.5t-44 8.5q-50 0-85-35t-35-85q0-50 35-85t85-35q23 0 44 8.5t38 23.5l282-164q-2-6-3-13.5t-1-14.5q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35q-23 0-44-8.5T638-672L356-508q2 6 3 13.5t1 14.5q0 7-1 14.5t-3 13.5l282 164q17-15 38-23.5t44-8.5q50 0 85 35t35 85q0 50-35 85t-85 35Zm0-640q17 0 28.5-11.5T760-760q0-17-11.5-28.5T720-800q-17 0-28.5 11.5T680-760q0 17 11.5 28.5T720-720ZM240-440q17 0 28.5-11.5T280-480q0-17-11.5-28.5T240-520q-17 0-28.5 11.5T200-480q0 17 11.5 28.5T240-440Zm480 280q17 0 28.5-11.5T760-200q0-17-11.5-28.5T720-240q-17 0-28.5 11.5T680-200q0 17 11.5 28.5T720-160Zm0-600ZM240-480Zm480 280Z")
    "delete" -> outlinedSymbolVector("delete", "M280-120q-33 0-56.5-23.5T200-200v-520h-40v-80h200v-40h240v40h200v80h-40v520q0 33-23.5 56.5T680-120H280Zm400-600H280v520h400v-520ZM360-280h80v-360h-80v360Zm160 0h80v-360h-80v360ZM280-720v520-520Z")
    "download" -> outlinedSymbolVector("download", "M480-320 280-520l56-58 104 104v-326h80v326l104-104 56 58-200 200ZM240-160q-33 0-56.5-23.5T160-240v-120h80v120h480v-120h80v120q0 33-23.5 56.5T720-160H240Z")
    "info" -> outlinedSymbolVector("info", "M440-280h80v-240h-80v240Zm40-320q17 0 28.5-11.5T520-640q0-17-11.5-28.5T480-680q-17 0-28.5 11.5T440-640q0 17 11.5 28.5T480-600Zm0 520q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z")
    else -> error("Unmapped Material Symbol Outlined: $name")
}

internal fun materialSymbolsOutlinedD(name: String): ImageVector = when (name) {
    "warning" -> outlinedSymbolVector("warning", "m40-120 440-760 440 760H40Zm138-80h604L480-720 178-200Zm302-40q17 0 28.5-11.5T520-280q0-17-11.5-28.5T480-320q-17 0-28.5 11.5T440-280q0 17 11.5 28.5T480-240Zm-40-120h80v-200h-80v200Zm40-100Z")
    "check_circle" -> outlinedSymbolVector("check_circle", "m424-296 282-282-56-56-226 226-114-114-56 56 170 170Zm56 216q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z")
    "error" -> outlinedSymbolVector("error", "M480-280q17 0 28.5-11.5T520-320q0-17-11.5-28.5T480-360q-17 0-28.5 11.5T440-320q0 17 11.5 28.5T480-280Zm-40-160h80v-240h-80v240Zm40 360q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z")
    "arrow_back" -> outlinedSymbolVector("arrow_back", "m313-440 224 224-57 56-320-320 320-320 57 56-224 224h487v80H313Z")
    "more_vert" -> outlinedSymbolVector("more_vert", "M480-160q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56.5T480-160Zm0-240q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm0-240q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56.5 23.5T560-720q0 33-23.5 56.5T480-640Z")
    "expand_more" -> outlinedSymbolVector("expand_more", "M480-345 240-585l56-56 184 184 184-184 56 56-240 240Z")
    "expand_less" -> outlinedSymbolVector("expand_less", "m296-345-56-56 240-240 240 240-56 56-184-184-184 184Z")
    "content_copy" -> outlinedSymbolVector("content_copy", "M360-240q-33 0-56.5-23.5T280-320v-480q0-33 23.5-56.5T360-880h360q33 0 56.5 23.5T800-800v480q0 33-23.5 56.5T720-240H360Zm0-80h360v-480H360v480ZM200-80q-33 0-56.5-23.5T120-160v-560h80v560h440v80H200Zm160-240v-480 480Z")
    "content_paste" -> outlinedSymbolVector("content_paste", "M360-160q-33 0-56.5-23.5T280-240v-560q0-33 23.5-56.5T360-880h240q33 0 56.5 23.5T680-800v40h80v600H360Zm0-80h320v-520H600v-40H360v560Zm80-120h160v-80H440v80Zm0-160h160v-80H440v80Zm-160-360v560-560Z")
    "chevron_right" -> outlinedSymbolVector("chevron_right", "M504-480 320-664l56-56 240 240-240 240-56-56 184-184Z")
    "close" -> outlinedSymbolVector("close", "m256-200-56-56 224-224-224-224 56-56 224 224 224-224 56 56-224 224 224 224-56 56-224-224-224 224Z")
    "add" -> outlinedSymbolVector("add", "M440-440H200v-80h240v-240h80v240h240v80H520v240h-80v-240Z")
    "filter_list" -> outlinedSymbolVector("filter_list", "M400-240v-80h160v80H400ZM240-440v-80h480v80H240ZM120-640v-80h720v80H120Z")
    "sort" -> outlinedSymbolVector("sort", "M120-240v-80h240v80H120Zm0-200v-80h480v80H120Zm0-200v-80h720v80H120Z")
    "picture_as_pdf" -> outlinedSymbolVector("picture_as_pdf", "M360-460h40v-80h40q17 0 28.5-11.5T480-580v-40q0-17-11.5-28.5T440-660h-80v200Zm40-120v-40h40v40h-40Zm120 120h80q17 0 28.5-11.5T640-500v-120q0-17-11.5-28.5T600-660h-80v200Zm40-40v-120h40v120h-40Zm120 40h40v-80h40v-40h-40v-40h40v-40h-80v200ZM320-240q-33 0-56.5-23.5T240-320v-480q0-33 23.5-56.5T320-880h480q33 0 56.5 23.5T880-800v480q0 33-23.5 56.5T800-240H320Zm0-80h480v-480H320v480ZM160-80q-33 0-56.5-23.5T80-160v-560h80v560h560v80H160Zm160-720v480-480Z")
    "table_view" -> outlinedSymbolVector("table_view", "M360-120q-33 0-56.5-23.5T280-200v-400q0-33 23.5-56.5T360-680h400q33 0 56.5 23.5T840-600v400q0 33-23.5 56.5T760-120H360Zm0-400h400v-80H360v80Zm160 160h80v-80h-80v80Zm0 160h80v-80h-80v80ZM360-360h80v-80h-80v80Zm320 0h80v-80h-80v80ZM360-200h80v-80h-80v80Zm320 0h80v-80h-80v80Zm-480-80q-33 0-56.5-23.5T120-360v-400q0-33 23.5-56.5T200-840h400q33 0 56.5 23.5T680-760v40h-80v-40H200v400h40v80h-40Z")
    else -> error("Unmapped Material Symbol Outlined: $name")
}

internal val wifiChannelIcon: ImageVector
    get() {
        if (_wifiChannelIcon != null) return _wifiChannelIcon!!
        _wifiChannelIcon = ImageVector.Builder(
            name = "wifi_channel",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(3f, 21f)
                quadTo(3.28f, 18.83f, 3.76f, 16.24f)
                reflectiveQuadTo(5f, 11.6f)
                quadTo(5.65f, 9.88f, 6.4f, 8.94f)
                reflectiveQuadTo(8f, 8f)
                quadTo(8.5f, 8f, 9f, 8.35f)
                reflectiveQuadTo(9.98f, 9.42f)
                reflectiveQuadToRelative(0.89f, 1.75f)
                reflectiveQuadToRelative(0.74f, 2.4f)
                quadTo(11.93f, 11f, 12.35f, 9.04f)
                reflectiveQuadTo(13.33f, 5.72f)
                quadTo(13.88f, 4.38f, 14.54f, 3.69f)
                reflectiveQuadTo(16f, 3f)
                quadToRelative(1.07f, 0f, 1.93f, 1.27f)
                reflectiveQuadTo(19.4f, 7.9f)
                quadToRelative(0.77f, 2.9f, 1.13f, 6.5f)
                reflectiveQuadTo(21f, 21f)
                horizontalLineTo(19f)
                quadTo(18.55f, 18.8f, 17.6f, 16.9f)
                reflectiveQuadTo(16f, 15f)
                reflectiveQuadToRelative(-1.61f, 1.9f)
                reflectiveQuadTo(13f, 21f)
                horizontalLineTo(11f)
                quadTo(10.8f, 19.2f, 10.46f, 17.46f)
                quadTo(10.13f, 15.73f, 9.7f, 14.23f)
                reflectiveQuadTo(8.85f, 11.64f)
                quadTo(8.43f, 10.55f, 8f, 10.13f)
                quadToRelative(-0.42f, 0.42f, -0.85f, 1.5f)
                reflectiveQuadTo(6.3f, 14.2f)
                reflectiveQuadTo(5.54f, 17.44f)
                reflectiveQuadTo(5f, 21f)
                horizontalLineTo(3f)
                close()
                moveTo(13.5f, 14.5f)
                quadToRelative(0.58f, -0.73f, 1.2f, -1.11f)
                reflectiveQuadTo(16f, 13f)
                quadToRelative(0.68f, 0f, 1.3f, 0.39f)
                reflectiveQuadToRelative(1.2f, 1.11f)
                quadTo(18.28f, 12.6f, 17.99f, 11.01f)
                reflectiveQuadTo(17.38f, 8.17f)
                quadTo(17.05f, 6.93f, 16.7f, 6.13f)
                reflectiveQuadTo(16f, 5.05f)
                quadTo(15.65f, 5.32f, 15.3f, 6.13f)
                reflectiveQuadTo(14.63f, 8.17f)
                reflectiveQuadToRelative(-0.61f, 2.84f)
                reflectiveQuadTo(13.5f, 14.5f)
                close()
            }
        }.build()
        return _wifiChannelIcon!!
    }

private var _wifiChannelIcon: ImageVector? = null

internal val bigtopUpdatesIcon: ImageVector
    get() {
        if (_bigtopUpdatesIcon != null) return _bigtopUpdatesIcon!!
        _bigtopUpdatesIcon = ImageVector.Builder(
            name = "bigtop_updates",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(4.95f, 17.05f)
                quadTo(3.53f, 15.63f, 2.76f, 13.81f)
                reflectiveQuadTo(2f, 10f)
                reflectiveQuadTo(2.76f, 6.19f)
                reflectiveQuadTo(4.95f, 2.95f)
                lineToRelative(1.2f, 1.2f)
                quadTo(4.98f, 5.32f, 4.34f, 6.84f)
                reflectiveQuadTo(3.7f, 10f)
                reflectiveQuadToRelative(0.64f, 3.16f)
                reflectiveQuadToRelative(1.81f, 2.69f)
                lineToRelative(-1.2f, 1.2f)
                close()
                moveToRelative(2.3f, -2.3f)
                quadTo(6.3f, 13.8f, 5.8f, 12.58f)
                reflectiveQuadTo(5.3f, 10f)
                reflectiveQuadTo(5.8f, 7.43f)
                reflectiveQuadTo(7.25f, 5.25f)
                lineToRelative(1.2f, 1.2f)
                quadTo(7.73f, 7.18f, 7.36f, 8.09f)
                reflectiveQuadTo(7f, 10f)
                reflectiveQuadToRelative(0.36f, 1.91f)
                reflectiveQuadToRelative(1.09f, 1.64f)
                lineToRelative(-1.2f, 1.2f)
                close()
                moveTo(11f, 21f)
                verticalLineTo(12.3f)
                quadTo(10.33f, 12f, 9.91f, 11.38f)
                reflectiveQuadTo(9.5f, 10f)
                quadToRelative(0f, -1.05f, 0.73f, -1.78f)
                reflectiveQuadTo(12f, 7.5f)
                reflectiveQuadToRelative(1.78f, 0.72f)
                reflectiveQuadTo(14.5f, 10f)
                quadToRelative(0f, 0.75f, -0.41f, 1.38f)
                reflectiveQuadTo(13f, 12.3f)
                verticalLineTo(21f)
                horizontalLineTo(11f)
                close()
                moveToRelative(5.75f, -6.25f)
                lineToRelative(-1.2f, -1.2f)
                quadToRelative(0.73f, -0.72f, 1.09f, -1.64f)
                reflectiveQuadTo(17f, 10f)
                reflectiveQuadTo(16.64f, 8.09f)
                quadTo(16.28f, 7.18f, 15.55f, 6.45f)
                lineToRelative(1.2f, -1.2f)
                quadTo(17.7f, 6.2f, 18.2f, 7.43f)
                reflectiveQuadTo(18.7f, 10f)
                reflectiveQuadToRelative(-0.5f, 2.57f)
                reflectiveQuadToRelative(-1.45f, 2.18f)
                close()
                moveToRelative(2.3f, 2.3f)
                lineToRelative(-1.2f, -1.2f)
                quadToRelative(1.18f, -1.18f, 1.81f, -2.69f)
                reflectiveQuadTo(20.3f, 10f)
                reflectiveQuadTo(19.66f, 6.84f)
                reflectiveQuadTo(17.85f, 4.15f)
                lineToRelative(1.2f, -1.2f)
                quadToRelative(1.43f, 1.43f, 2.19f, 3.24f)
                reflectiveQuadTo(22f, 10f)
                reflectiveQuadToRelative(-0.76f, 3.81f)
                reflectiveQuadToRelative(-2.19f, 3.24f)
                close()
            }
        }.build()
        return _bigtopUpdatesIcon!!
    }

private var _bigtopUpdatesIcon: ImageVector? = null
