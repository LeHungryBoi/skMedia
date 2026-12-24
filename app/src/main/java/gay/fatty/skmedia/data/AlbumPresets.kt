package gay.fatty.skmedia.data

data class AlbumGroup(val title: String, val albums: List<String>)

object AlbumPresets {
    /**
     * Raw playlist snapshots kept verbatim for reference. Do not edit these when curating the
     * bottom album buttons; add/tweak aliases or [removedFromPresets] below instead.
     */
    val rawGooglePhoto: List<String> = listOf(
        "胖熊🐻",
        "身材",
        "AI",
        "身形参考",
        "🤏🐣",
        "【応援】スポーツ少年少女",
        "AIME",
        "AI人 猪猪侠",
        "直畜",
        "🏃野裸🏃",
        "🍣相撲🤼",
        "XXL Citia",
        "贱逼👑👾",
        "街拍🎞️",
        "AI角色 - 军人",
        "k1",
        "tt",
        "AI角色 桐言",
        "张北德",
        "ai 反差脸",
        "aiChar 水产店胖子",
        "#二郎露@大阪 #hadakadebu",
        "#嘿咻",
        "AI角色 小胖祖彭浩",
        "异性恋",
        "力士",
        "相扑icon",
        "🔒🫡锁贱逼",
        "marc's 雄畜",
        "David Goldberg",
        "塔樓",
        "merge",
        "Altaimne",
        "隔壁婊子",
        "#杰瑞 #RubberJerry2023",
        "Petty",
        "に",
        "婊子",
        "AIME脸",
        "胖腿叔叔",
        "熊野 日本人 胖侦探",
        "AI资料 - 脸",
        "桐言",
        "hero",
        "K2",
        "Yimen @SAMO_pup 萨摩耶终末旅行",
        "爸爸",
        "AI角色 - 壮熊兔女郎",
        "AI角色 - 小工人 烤翅生煎包",
        "AI角色 - 神父",
        "壁纸",
        "吸血鬼 プルーム",
        "爺ai",
    )

    val rawTelegram: List<String> = listOf(
        "AI",
        "身材",
        "【応援】スポーツ少年少女",
        "AIME",
        "直畜",
        "賤逼",
        "相撲",
        "野裸",
        "街拍",
        "AI角色",
        "tt",
        "漫畫",
        "胖太",
        "Marc's 雄畜",
        "General",
        "杰瑞",
        "文檔",
        "に",
        "AI角色 桐言",
        "水产店胖子",
        "爸爸",
        "AI角色 小胖祖彭浩",
        "异性恋",
        "AI资料 - 脸",
        "AI角色 hero",
        "壁纸",
        "身份证",
        "脸",
        "爺ai",
    )

    /** Albums intentionally hidden from the app's preset buttons (raw lists stay untouched). */
    val removedFromPresets: Set<String> = setOf("tt", "k1")

    /**
     * Telegram spellings of albums that correspond to a canonical Google Photo album name.
     * Keys are raw Telegram names; values must exist in [googlePhoto].
     */
    val telegramAliases: Map<String, String> = mapOf(
        "胖太" to "胖熊🐻",
        "野裸" to "🏃野裸🏃",
        "相撲" to "🍣相撲🤼",
        "賤逼" to "贱逼👑👾",
        "街拍" to "街拍🎞️",
        "Marc's 雄畜" to "marc's 雄畜",
        "杰瑞" to "#杰瑞 #RubberJerry2023",
        "水产店胖子" to "aiChar 水产店胖子",
        "AI角色 hero" to "hero",
    )

    val googlePhoto: List<String> = rawGooglePhoto.filterNot { it in removedFromPresets }

    val telegram: List<String> = rawTelegram.filterNot { it in removedFromPresets }

    val unified: List<String>
    val googleOnly: List<String>
    val telegramOnly: List<String>

    init {
        val googleSet = googlePhoto.toSet()
        val canonicalTelegram = telegram.map { telegramAliases[it] ?: it }
        val telegramSet = canonicalTelegram.toSet()
        unified = googlePhoto.filter { it in telegramSet }
        googleOnly = googlePhoto.filterNot { it in telegramSet }
        telegramOnly = telegram.filter { (telegramAliases[it] ?: it) !in googleSet }
    }

    val groups: List<AlbumGroup> = buildList {
        add(AlbumGroup("统一", unified))
        add(AlbumGroup("仅 Google Photo", googleOnly))
        add(AlbumGroup("仅 Telegram", telegramOnly))
    }.filter { it.albums.isNotEmpty() }
}
