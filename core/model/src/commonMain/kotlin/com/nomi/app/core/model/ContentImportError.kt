package com.nomi.app.core.model

/** Why an import failed, so the UI can show a localized message instead of a raw exception. */
enum class ContentImportError {
    /** The entered address isn't a usable http(s) URL. */
    InvalidUrl,

    /** The link isn't recognizable as a YouTube video. */
    InvalidYouTubeUrl,

    /** The request never completed: offline, DNS failure, timeout, TLS error. */
    NetworkFailure,

    /** The server answered with an error status. */
    BadResponse,

    /** The fetch succeeded but yielded too little text to build cards from. */
    NoText,

    /** The video has no caption track we can read. */
    NoTranscript,

    /** The PDF couldn't be opened or contained no extractable text. */
    PdfUnreadable
}
