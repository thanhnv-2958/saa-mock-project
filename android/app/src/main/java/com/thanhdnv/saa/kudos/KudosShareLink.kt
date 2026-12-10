package com.thanhdnv.saa.kudos

/** The link Copy Link puts on the clipboard (F005 BR-010): the configured prefix, "/kudos/", the Kudos id. */
object KudosShareLink {
    /** "<prefix>/kudos/<id>" with exactly one "/" at the join, whether or not [prefix] ends with slashes. */
    fun of(prefix: String, kudosId: String): String {
        val base = prefix.trim().trimEnd('/')
        require(base.isNotEmpty()) { "Share link prefix is blank" }
        require(kudosId.isNotBlank()) { "Kudos id is blank" }
        return "$base/kudos/${kudosId.trim()}"
    }
}
