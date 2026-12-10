package com.thanhdnv.saa.kudos

/**
 * The Hashtag and Phòng ban filters of the Kudos screen (F005 BR-003). Both are optional and combine with AND; the
 * department is the receiver's. Pure value: the ViewModel resets the carousel to page 1 whenever the value changes.
 */
data class KudosFilter(val hashtagId: String? = null, val department: String? = null) {
    /** A dropdown row: selects that hashtag, or clears it when it is already the selected one. */
    fun selectHashtag(id: String): KudosFilter = copy(hashtagId = if (hashtagId == id) null else id)

    /** A dropdown row: selects that department, or clears it when it is already the selected one. */
    fun selectDepartment(code: String): KudosFilter = copy(department = if (department == code) null else code)

    /** A hashtag chip on a card: sets the hashtag, and keeps it when it is already the selected one (D010). */
    fun tapCardHashtag(id: String): KudosFilter = copy(hashtagId = id)
}
