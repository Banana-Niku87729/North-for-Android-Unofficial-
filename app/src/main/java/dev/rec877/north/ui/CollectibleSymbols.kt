package dev.rec877.north.ui

/** ガチャで手に入るバッジの中央の図柄（100x100のSVGパス）。Web版と同じもの。 */
internal class CollectibleSymbol(
    val path: String,
    val fill: Boolean = true,
    /** 0 は縁取りなし */
    val strokeWidth: Float = 2f,
    /** 線を縁の色ではなく、図柄のグラデーションで描く */
    val symbolStroke: Boolean = false,
    /** northのマークだけ原点中心・別縮尺で定義されている */
    val northMark: Boolean = false,
)

/** 知らない記号のときは Web版と同じく星屑の図柄を使う */
internal fun collectibleSymbol(symbol: String): CollectibleSymbol =
    COLLECTIBLE_SYMBOLS[symbol] ?: COLLECTIBLE_SYMBOLS.getValue("✦")

private val COLLECTIBLE_SYMBOLS: Map<String, CollectibleSymbol> = mapOf(
    "✦" to CollectibleSymbol("M50 22 Q55 44 78 50 Q55 56 50 78 Q44 56 22 50 Q44 44 50 22Z"),
    "☾" to CollectibleSymbol("M52 23 A27 27 0 1 0 75 64 A24 24 0 0 1 52 23Z"),
    "❄" to CollectibleSymbol("M50 22V76M26 36L74 63M26 63L74 36M42 28L50 36L58 28M42 70L50 62L58 70M33 38L36 49L25 52M67 61L64 50L75 47", fill = false, strokeWidth = 3.5f),
    "❧" to CollectibleSymbol("M26 71Q38 35 73 27Q73 53 54 62Q42 65 35 58M27 72L58 45"),
    "◆" to CollectibleSymbol("M50 24L74 50L50 76L26 50Z"),
    "☀" to CollectibleSymbol("M50 33 A17 17 0 1 0 50 67 A17 17 0 1 0 50 33Z M50 20V26 M50 74V80 M20 50H26 M74 50H80 M29 29L35 35 M65 65L71 71 M29 71L35 65 M65 35L71 29", strokeWidth = 3.5f),
    "✿" to CollectibleSymbol("M50 42C37 19 23 32 36 46C15 47 22 68 41 60C42 80 63 78 60 60C79 69 85 47 64 46C76 29 61 20 50 42Z"),
    "◈" to CollectibleSymbol("M50 22L75 50L50 77L25 50Z M50 37L62 50L50 63L38 50Z"),
    "💩" to CollectibleSymbol("M22 61Q22 53 30 50Q27 42 39 37Q38 30 49 27Q54 25 53 20Q67 25 63 36Q73 40 69 49Q79 53 79 63Q79 72 68 72H32Q21 72 22 61Z M37 52a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0Z M56 52a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0Z M43 59Q50 70 57 59Z", strokeWidth = 0f),
    "🎒" to CollectibleSymbol("M32 29L36 28V25Q36 19 43 19H54Q61 19 61 26V27L69 29Q77 31 77 39V63Q77 70 71 73L55 78H32Q23 78 23 69V40Q23 32 32 29Z M42 27H55Q55 24 52 24H45Q42 24 42 27Z M61 36L70 34V63Q70 66 67 67L61 69Z M29 48Q30 53 35 53H46Q51 53 55 49V56Q51 60 46 60H35Q30 60 29 56Z M37 64H46V71H37Z", strokeWidth = 0f),
    "✧" to CollectibleSymbol("M0 -126 C 0.5 -8 6 -0.7 84 0 C 6 0.7 0.5 8 0 126 C -0.5 8 -6 0.7 -84 0 C -6 -0.7 -0.5 -8 0 -126 Z", strokeWidth = 0f, northMark = true),
    "Ⓐ" to CollectibleSymbol("M50 22a25 25 0 1 0 0 50a25 25 0 1 0 0-50Z M35 66L50 25L65 66M36 54L65 50", fill = false, strokeWidth = 4f, symbolStroke = true),
    "🐈" to CollectibleSymbol("M24 44L22 20L42 32Q50 30 58 32L78 20L76 44Q78 46 79 49L87 45L89 51L80 55V60L88 63L86 69L77 66Q70 77 50 77Q30 77 23 66L14 69L12 63L20 60V55L11 51L13 45L21 49Q22 46 24 44Z M31 51a5.5 5 0 1 0 11 0a5.5 5 0 1 0-11 0Z M58 51a5.5 5 0 1 0 11 0a5.5 5 0 1 0-11 0Z M44 60Q50 57 56 60L50 66Z", strokeWidth = 0f),
    "☕" to CollectibleSymbol("M25 39H64Q80 35 80 48Q80 60 64 60Q59 66 52 66H40Q25 65 25 49Z M67 44V53Q75 53 75 48Q75 43 67 44Z M22 69H72L68 73H26Z M41 32Q35 26 41 21Q40 26 45 30L45 34Z M54 32Q48 25 54 20Q52 25 59 30L59 34Z", strokeWidth = 0f),
    "⚡" to CollectibleSymbol("M52 20H68L55 42H71L42 74L46 53H31Z", strokeWidth = 0f),
    "🍄" to CollectibleSymbol("M22 49Q25 23 50 22Q75 23 78 49Q76 54 57 55L59 68Q60 74 50 74Q40 74 41 68L43 55Q24 54 22 49Z M45 34a5 4 0 1 0 10 0a5 4 0 1 0-10 0Z M31 44a4 3.5 0 1 0 8 0a4 3.5 0 1 0-8 0Z M61 43a4 3.5 0 1 0 8 0a4 3.5 0 1 0-8 0Z", strokeWidth = 0f),
    "🌱" to CollectibleSymbol("M47 78V57Q24 57 21 33Q45 30 50 49Q53 25 80 23Q80 51 54 54V78Z", strokeWidth = 0f),
    "🎵" to CollectibleSymbol("M37 34L74 24V62a11 9 0 1 1-6-8V38L43 45V68a11 9 0 1 1-6-8Z", strokeWidth = 0f),
    "🍞" to CollectibleSymbol("M29 69V49C10 31 33 21 50 22C67 21 90 31 71 49V69Q71 76 64 76H36Q29 76 29 69Z M38 43L47 34L51 38L42 47Z M48 57L62 43L66 47L52 61Z", strokeWidth = 0f),
    "☂" to CollectibleSymbol("M47 24V19H53V24Q77 28 81 53Q71 46 61 53Q57 50 53 50V67C53 82 32 82 32 67H38C38 74 47 74 47 67V50L39 53Q28 46 19 53Q23 28 47 24Z", strokeWidth = 0f),
    "🐾" to CollectibleSymbol("M30 58Q50 29 70 58C83 80 61 73 50 71C39 73 17 80 30 58Z M20 42a6 8 0 1 0 12 0a6 8 0 1 0-12 0 M35 31a6 9 0 1 0 12 0a6 9 0 1 0-12 0 M53 31a6 9 0 1 0 12 0a6 9 0 1 0-12 0 M68 42a6 8 0 1 0 12 0a6 8 0 1 0-12 0", strokeWidth = 0f),
    "⛵" to CollectibleSymbol("M47 19V58H24Z M53 26Q71 40 75 58H53Z M19 63H81L69 76H31Z", strokeWidth = 0f),
    "🔑" to CollectibleSymbol("M48 60A20 20 0 1 1 60 48L78 66L68 76L61 69L65 65L60 60L55 65Z M30 37a7 7 0 1 0 14 0a7 7 0 1 0-14 0", strokeWidth = 0f),
    "🦋" to CollectibleSymbol("M50 44C22 10 7 26 29 52C12 76 39 82 50 58C61 82 88 76 71 52C93 26 78 10 50 44Z M29 35L43 48Q31 49 29 35Z M71 35L57 48Q69 49 71 35Z", strokeWidth = 0f),
    "🧭" to CollectibleSymbol("M50 18A32 32 0 1 1 49.99 18Z M50 23A27 27 0 1 1 49.99 23Z M67 31L56 56L33 69L44 44Z M46 50a4 4 0 1 0 8 0a4 4 0 1 0-8 0", strokeWidth = 0f),
    "👑" to CollectibleSymbol("M19 34L37 47L50 22L63 47L81 34L72 64H28Z M50 42L44 51L50 59L56 51Z M28 69H72V76H28Z", strokeWidth = 0f),
    "🪐" to CollectibleSymbol("M66 36A19 19 0 0 0 31 50M69 44A19 19 0 0 1 37 62M31 49Q20 60 24 64Q30 69 53 56Q80 40 78 33Q76 28 62 35", fill = false, strokeWidth = 4f, symbolStroke = true),
)
