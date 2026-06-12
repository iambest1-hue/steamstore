package com.iambest1.steamstore.util

object SteamAvatars {
    private const val STORE_CDN = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps"
    private const val AVATAR_CDN = "https://avatars.akamai.steamstatic.com"

    val avatarList = listOf(
        // Steam 默认头像
        "$AVATAR_CDN/fef49e7fa7e1997310d705b2a6158ff8dc1cdfeb_full.jpg",
        // 游戏封面作为头像选项
        "$STORE_CDN/730/header.jpg",       // CS2
        "$STORE_CDN/570/header.jpg",       // Dota 2
        "$STORE_CDN/1245620/header.jpg",   // Elden Ring
        "$STORE_CDN/1091500/header.jpg",   // Cyberpunk 2077
        "$STORE_CDN/1086940/header.jpg",   // Baldur's Gate 3
        "$STORE_CDN/292030/header.jpg",    // The Witcher 3
        "$STORE_CDN/1174180/header.jpg",   // RDR2
        "$STORE_CDN/814380/header.jpg",    // Sekiro
        "$STORE_CDN/367520/header.jpg",    // Hollow Knight
        "$STORE_CDN/1145360/header.jpg",   // Hades
        "$STORE_CDN/413150/header.jpg",    // Stardew Valley
        "$STORE_CDN/105600/header.jpg"     // Terraria
    )
}
