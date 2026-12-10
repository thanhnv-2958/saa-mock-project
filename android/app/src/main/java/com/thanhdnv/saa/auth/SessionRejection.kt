package com.thanhdnv.saa.auth

/**
 * A content read was refused with 401: answers whether the session is really over (F001 DEC-011), so only a confirmed
 * rejection hands over to the session-expired dialog and anything else stays an ordinary load failure. A session
 * another screen or block already saw rejected needs no second server check. Used by Kudos; Home and Awards still keep
 * their private copy of the same rule until they migrate (follow-up B-S3).
 */
internal suspend fun AuthRepository.isSessionRejected(): Boolean {
    if (sessionState.value is AuthSessionState.Rejected) return true
    validateSession()
    return sessionState.value is AuthSessionState.Rejected
}
