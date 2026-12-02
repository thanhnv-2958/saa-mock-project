package com.thanhdnv.saa.auth

import java.io.IOException

/** Holds the single encrypted session blob. Implementations do blocking I/O; call them off the main thread. */
interface SessionBlobStore {
    fun read(): String?

    /** @throws IOException when the blob could not be persisted. */
    fun write(blob: String)

    /** Best effort: a failed removal is logged, never thrown, so sign-out always completes in memory. */
    fun remove()
}
