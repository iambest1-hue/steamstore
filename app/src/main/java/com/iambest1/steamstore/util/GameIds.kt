package com.iambest1.steamstore.util

object GameIds {
    val bannerGameIds = listOf(1245620, 1091500, 1086940)

    val gridGameIds = listOf(
        730,      // Counter-Strike 2
        570,      // Dota 2
        271590,   // GTA V
        292030,   // The Witcher 3
        1174180,  // Red Dead Redemption 2
        578080,   // PUBG
        620,      // Portal 2
        550,      // Left 4 Dead 2
        814380,   // Sekiro
        105600,   // Terraria
        413150,   // Stardew Valley
        367520,   // Hollow Knight
        1145360,  // Hades
        504230,   // Celeste
        945360,   // Among Us
        582010    // Monster Hunter: World
    )

    val allGameIds = bannerGameIds + gridGameIds

    val yearlyTopGames = linkedMapOf(
        2025 to listOf(2246340, 1771300, 1295660, 2166870, 2231770),
        2024 to listOf(2358720, 553850, 1623730, 2379780, 2767030),
        2023 to listOf(1086940, 990080, 1716740, 1627720, 1966720),
        2022 to listOf(1245620, 1332010, 1593500, 1794680, 1313140),
        2021 to listOf(892970, 1426210, 1196590, 1551360, 1240440),
        2020 to listOf(1091500, 1145360, 945360, 1097150, 739630),
        2019 to listOf(814380, 883710, 1172380, 601150, 779340),
        2018 to listOf(582010, 588650, 264710, 504230, 678950),
        2017 to listOf(578080, 268910, 367520, 435150, 524220),
        2016 to listOf(413150, 379720, 374320, 289070, 322330)
    )
}
