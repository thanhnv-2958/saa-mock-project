package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.kudos.HeartEntry
import com.thanhdnv.saa.kudos.KudosPerson
import com.thanhdnv.saa.kudos.KudosRecord
import com.thanhdnv.saa.kudos.KudosStars
import com.thanhdnv.saa.kudos.KudosTimeFormatter
import com.thanhdnv.saa.kudos.heartEntry
import com.thanhdnv.saa.ui.kudos.components.KudosCardUi
import com.thanhdnv.saa.ui.kudos.components.KudosHashtagUi
import com.thanhdnv.saa.ui.kudos.components.KudosHeartUi
import com.thanhdnv.saa.ui.kudos.components.KudosPersonUi
import java.time.ZoneId
import java.util.Locale

/**
 * One Kudos card as drawn (F005 A6, A7, FR-211..FR-214; F006 BR-009). Pure, so every rule is a JVM test.
 *
 * People: initials, name, department code and title chip as seeded (never translated), stars from the Kudos they
 * received. Time: "HH:mm - MM/DD/YYYY" in [ZoneId] (the device zone). A blank title is hidden. The heart reads the
 * screen's shared entry for the Kudos (count, colour, pending spinner), else the row's own values; my own Kudos keeps
 * its count with the button disabled. An anonymous Kudos (FR-290) shows the pseudonym only: no initials, department,
 * stars or chip; the receiver and the heart rule are the same.
 */
internal object KudosCardUiMapper {
    fun card(record: KudosRecord, hearts: Map<String, HeartEntry>, zone: ZoneId): KudosCardUi {
        val heart = hearts[record.id] ?: record.heartEntry()
        return KudosCardUi(
            id = record.id,
            sender = record.sender?.let(::person) ?: anonymous(record),
            receiver = person(record.receiver),
            time = KudosTimeFormatter.card(record.createdAt, zone),
            title = record.title?.takeIf { it.isNotBlank() },
            content = record.content,
            hashtags = record.hashtags.map { KudosHashtagUi(it.id, it.name) },
            heart = KudosHeartUi(heart.count, heart.hearted, heart.pending, enabled = !record.sentByMe),
        )
    }

    /**
     * Avatar text (FR-214): the first letter of the first and of the last word, upper case ("Huỳnh Dương Xuân" -> "HX"),
     * one letter for a one-word name, empty for a blank one.
     */
    fun initials(name: String): String {
        val words = name.trim().split(WHITESPACE)
        if (words.first().isEmpty()) return ""
        val first = firstLetter(words.first())
        return if (words.size == 1) first else first + firstLetter(words.last())
    }

    private fun person(person: KudosPerson) = KudosPersonUi(
        initials = initials(person.name),
        name = person.name,
        departmentCode = person.departmentCode,
        stars = KudosStars.of(person.kudosReceived),
        titleBadge = person.titleBadge?.takeIf { it.isNotBlank() },
    )

    private fun anonymous(record: KudosRecord) = KudosPersonUi(
        initials = "",
        name = requireNotNull(record.anonymousName) { "anonymous kudos ${record.id} has no pseudonym" },
        departmentCode = "",
        stars = 0,
        titleBadge = null,
        isAnonymous = true,
    )

    /** The word's first code point (never half of a surrogate pair), upper-cased without the device locale. */
    private fun firstLetter(word: String): String =
        word.substring(0, Character.charCount(word.codePointAt(0))).uppercase(Locale.ROOT)

    private val WHITESPACE = Regex("\\s+")
}
