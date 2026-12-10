package com.thanhdnv.saa.kudos

/** Star count beside a sender or receiver name (F005 ALG-001, BR-005): from the number of Kudos they received. */
object KudosStars {
    private const val ONE_STAR_AT = 10
    private const val TWO_STARS_AT = 20
    private const val THREE_STARS_AT = 50

    /** 0 below 10 Kudos, then 1 from 10, 2 from 20, 3 from 50 (each threshold inclusive). Negative counts give 0. */
    fun of(kudosReceived: Int): Int = when {
        kudosReceived >= THREE_STARS_AT -> 3
        kudosReceived >= TWO_STARS_AT -> 2
        kudosReceived >= ONE_STAR_AT -> 1
        else -> 0
    }
}
