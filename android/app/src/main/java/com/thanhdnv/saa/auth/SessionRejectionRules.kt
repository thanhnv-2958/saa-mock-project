package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException

/** Which server answers mean "this session is over" during foreground validation, as opposed to a passing fault. */
internal object SessionRejectionRules {
    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_REQUEST_TIMEOUT = 408
    private const val HTTP_TOO_MANY_REQUESTS = 429

    /** GoTrue codes that name the session or its user as gone: no refresh can help. */
    private val revocationCodes = setOf(
        AuthErrorCode.SessionNotFound,
        AuthErrorCode.SessionExpired,
        AuthErrorCode.UserBanned,
        AuthErrorCode.UserNotFound,
        AuthErrorCode.RefreshTokenNotFound,
        AuthErrorCode.RefreshTokenAlreadyUsed,
    )

    fun isRevocation(e: RestException): Boolean = (e as? AuthRestException)?.errorCode in revocationCodes

    /** 401/403 on GET /user: the access token was refused, possibly only for its age (e.g. `bad_jwt`). */
    fun isAccessTokenRefused(e: RestException): Boolean =
        e.statusCode == HTTP_UNAUTHORIZED || e.statusCode == HTTP_FORBIDDEN

    /** A 4xx on the refresh grant is the server refusing the refresh token; 408 and 429 only say "not now". */
    fun isRefreshRefused(e: RestException): Boolean =
        e.statusCode in 400..499 && e.statusCode != HTTP_REQUEST_TIMEOUT && e.statusCode != HTTP_TOO_MANY_REQUESTS
}
