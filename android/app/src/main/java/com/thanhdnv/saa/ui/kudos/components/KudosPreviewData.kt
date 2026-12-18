package com.thanhdnv.saa.ui.kudos.components

/*
 * Sample data for @Previews only: texts are copied from the design ([iOS] Sun*Kudos fO0Kt19sZZ: "Huỳnh Dương Xuân...", CECV10, Rising
 * Hero / Legend Hero, IDOL GIỚI TRẺ, the message, #Dedicated #Inspring, the Spotlight names, 08:30PM, the stat value 25). The time
 * format, the initials, the filter rows, the gift line and the heart count of 1000 are samples (the design has no data for them).
 */

private val PreviewSender = KudosPersonUi("HX", "Huỳnh Dương Xuân...", "CECV10", stars = 2, titleBadge = "Rising Hero")
private val PreviewReceiver = KudosPersonUi("HX", "Huỳnh Dương Xuân...", "CECV10", stars = 3, titleBadge = "Legend Hero")

internal val PreviewCard = KudosCardUi(
    id = "k1",
    sender = PreviewSender,
    receiver = PreviewReceiver,
    time = "10:00 - 10/30/2025",
    title = "IDOL GIỚI TRẺ",
    content = "Cảm ơn người em bình thường nhưng phi thường :D Cảm ơn sự chăm chỉ, cần mẫn của em đã tạo động lực rất lớn cho cả team " +
        "trong suốt dự án vừa qua. Chúc em luôn giữ được ngọn lửa nhiệt huyết này nhé!",
    hashtags = listOf(KudosHashtagUi("h1", "Dedicated"), KudosHashtagUi("h2", "Inspring"), KudosHashtagUi("h3", "Dedicated")),
    heart = KudosHeartUi(count = 1000, hearted = true, pending = false, enabled = true),
)

internal val PreviewCardNoExtras = PreviewCard.copy(
    id = "k2",
    sender = PreviewSender.copy(stars = 0, titleBadge = null),
    receiver = PreviewReceiver.copy(stars = 0, titleBadge = null),
    title = null,
    hashtags = emptyList(),
    heart = KudosHeartUi(count = 12, hearted = false, pending = false, enabled = true),
)

/** F007 formatted message (bold, italic, mention, link, quote, numbered list): the sample is invented, the design has no data for it. */
internal val PreviewFormattedCard = PreviewCard.copy(
    id = "k6",
    title = null,
    content = "Cảm ơn **Huỳnh Xuân** rất *nhiều* @[Đỗ Hoàng Hiệp](11111111-2222-3333-4444-555555555555)\n" +
        "> Luôn nỗ lực hơn nữa\n1. Tận tâm\n2. Cẩn mẫn\nXem [báo cáo](https://example.com)",
)

internal val PreviewCards = listOf(
    PreviewCard,
    PreviewCardNoExtras,
    PreviewCard.copy(id = "k3", heart = KudosHeartUi(count = 7, hearted = false, pending = true, enabled = true)),
    PreviewCard.copy(id = "k4", heart = KudosHeartUi(count = 3, hearted = true, pending = false, enabled = false)),
    PreviewCard.copy(id = "k5"),
    PreviewFormattedCard,
)

/*
 * Kudo detail ([iOS] Sun*Kudos_View kudo 6885:10128 / ẩn danh 6885:10194): the texts of the frames. The message is the design's sentence
 * repeated (its box is eleven lines), the six hashtags are the design's "#Dedicated #Inspring" pairs, the heart count is 10.
 */
private const val DETAIL_SENTENCE = "Cảm ơn người em bình thường nhưng phi thường :D Cảm ơn sự chăm chỉ, cần mẫn của em đã tạo động lực rất nhiều " +
    "cho team, để luôn nhắc mình luôn phải nỗ lực hơn nữa trong công việc. <3 và cuộc sống"

internal val PreviewDetailCard = KudosCardUi(
    id = "d1",
    sender = PreviewSender,
    receiver = KudosPersonUi("DX", "Dương Xuân Huỳnh...", "CECV10", stars = 0, titleBadge = "Legend Hero"),
    time = "10:00 - 10/30/2025",
    title = "NGƯỜI HÙNG CỦA LÒNG EM",
    content = List(3) { DETAIL_SENTENCE }.joinToString("...") + "...",
    hashtags = List(6) { KudosHashtagUi("dh$it", if (it % 2 == 0) "Dedicated" else "Inspring") },
    heart = KudosHeartUi(count = 10, hearted = true, pending = false, enabled = true),
)

internal val PreviewDetailAnonymousCard = PreviewDetailCard.copy(
    id = "d2",
    sender = KudosPersonUi("", "Anh Hùng Xạ Điêu", "", stars = 0, titleBadge = null, isAnonymous = true),
)

private val SpotlightSampleNames = listOf(
    "Đỗ hoàng Hiệp", "Dương thúy An", "Mai phương Thúy", "Lê Kiều Trang", "Nguyễn Văn Quy", "Nguyễn Bá Chức", "Nguyễn Hoàng Linh",
)

/** 100 names spread over the board with a golden-ratio sequence (the real layout comes from phase 06). */
internal val PreviewSpotlight = SpotlightUi(
    total = 388,
    names = List(100) { i ->
        SpotlightNameUi(
            id = "s$i",
            name = SpotlightSampleNames[i % SpotlightSampleNames.size],
            xFraction = 0.06f + 0.88f * ((i * 0.618034f) % 1f),
            yFraction = 0.2f + 0.7f * ((i * 0.381966f + 0.3f) % 1f),
        )
    },
    latest = SpotlightLatestUi("08:30PM", "Nguyễn Bá Chức"),
)

private const val GIFT_LINE = "Nhận được 1 áo phông SAA" // the seeded gift_name is the whole line

internal val PreviewGifts = listOf(
    KudosGiftUi("NC", "Nguyễn Bá Chức", GIFT_LINE),
    KudosGiftUi("MT", "Mai phương Thúy", GIFT_LINE),
    KudosGiftUi("LT", "Lê Kiều Trang", GIFT_LINE),
)

internal val PreviewStats = KudosStatsUi(
    kudosReceived = 25, kudosSent = 25, heartsReceived = 25, showDoubleBadge = true,
    boxesOpened = 25, boxesUnopened = 25, gifts = PreviewGifts,
)

internal val PreviewFilters = KudosFiltersUi(
    hashtags = listOf("Dedicated", "Inspring", "Teamwork", "Creative").mapIndexed { i, n -> KudosFilterOptionUi("h$i", n) },
    departments = listOf("CECV10", "CEV1", "CEV2", "SVN1").map { KudosFilterOptionUi(it, it) },
    selectedHashtagId = null,
    selectedDepartment = null,
)

internal val PreviewNoTransform = SpotlightTransformUi(scale = 1f, offsetX = 0f, offsetY = 0f)
internal val PreviewZoomed = SpotlightTransformUi(scale = 2.5f, offsetX = -120f, offsetY = -40f)

internal val PreviewScreen = KudosScreenUi(
    highlight = KudosBlockUi.Content(HighlightUi(PreviewCards, page = 1)),
    spotlight = KudosBlockUi.Content(PreviewSpotlight),
    stats = KudosBlockUi.Content(PreviewStats),
    allKudos = KudosBlockUi.Content(PreviewCards.take(3)),
    filters = PreviewFilters,
    isRefreshing = false,
)

internal val PreviewActions = KudosBodyActions({}, {}, {}, {}, {}, {}, { _, _, _, _, _ -> }, {}, {}, {}, { _ -> }, {})
