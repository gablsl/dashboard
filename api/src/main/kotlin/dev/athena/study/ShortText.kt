package dev.athena.study

const val MAX_TEXT_LENGTH = 100

/** The rule for every name the user types: not empty, not too long, and on one line. */
fun checkShortText(field: String, text: String) {
	// Control characters are line breaks and invisible codes. PostgreSQL cannot save some of them.
	if (text.isBlank() || text.length > MAX_TEXT_LENGTH || text.any(Char::isISOControl)) throw InvalidText(field)
}
