package com.thanhdnv.saa.kudos

/** How many cards before the end of All Kudos the next page is asked for (F005 ALG-004). */
const val ALL_KUDOS_LOAD_AHEAD = 3

/** The tail of the All Kudos list (F005 SM-003): nothing running, the next page loading, or no more pages. */
enum class AllKudosTail { Idle, LoadingMore, End }

/** The pure rules of keyset paging on All Kudos (F005 ALG-004). */
object AllKudosPaging {
    /** The position the next page starts strictly after: the last card; null while there is none. */
    fun cursor(items: List<KudosRecord>): KudosPageCursor? = items.lastOrNull()?.let { KudosPageCursor(it.createdAt, it.id) }

    /** A page shorter than [ALL_KUDOS_PAGE_SIZE] was the last one. */
    fun tailAfter(page: List<KudosRecord>): AllKudosTail =
        if (page.size < ALL_KUDOS_PAGE_SIZE) AllKudosTail.End else AllKudosTail.Idle

    /** The last card on screen is within [ALL_KUDOS_LOAD_AHEAD] of the end; never on an empty list. */
    fun isNearEnd(lastVisibleIndex: Int, itemCount: Int): Boolean =
        itemCount > 0 && lastVisibleIndex >= itemCount - 1 - ALL_KUDOS_LOAD_AHEAD
}
