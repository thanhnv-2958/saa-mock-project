package com.thanhdnv.saa.kudos.image

import java.net.URLEncoder

/** Private Storage bucket holding the Kudos images (F005 A26, INT-003); readable by signed-in users only. */
internal const val KUDO_IMAGES_BUCKET = "kudos-images"

/** Storage route serving private objects to a caller that sends a Bearer token. */
private const val AUTHENTICATED_OBJECT_ROUTE = "/storage/v1/object/authenticated/"

/**
 * `<supabaseUrl>/storage/v1/object/authenticated/kudos-images/<storagePath>` (INT-003): one slash at each join whatever
 * slashes surround [supabaseUrl] and [storagePath]; each path segment is percent-encoded, the slashes between them
 * kept. The URL carries no token (no signed URL): the session token travels in the header that
 * [KudosStorageAuthInterceptor] adds.
 */
internal fun kudosImageUrl(supabaseUrl: String, storagePath: String): String =
    kudosImagesRoot(supabaseUrl) + storagePath.trim('/').split('/').joinToString("/", transform = ::encodePathSegment)

/** `<supabaseUrl>/storage/v1/object/authenticated/kudos-images/`: every Kudos image URL starts with it. */
internal fun kudosImagesRoot(supabaseUrl: String): String =
    supabaseUrl.trim().trimEnd('/') + AUTHENTICATED_OBJECT_ROUTE + KUDO_IMAGES_BUCKET + "/"

/**
 * One RFC 3986 path segment. [URLEncoder] does form encoding, whose "+" for a space must become "%20" (a literal "+"
 * is already "%2B"). The String charset overload, because the Charset one needs API 33.
 */
private fun encodePathSegment(segment: String): String = URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
