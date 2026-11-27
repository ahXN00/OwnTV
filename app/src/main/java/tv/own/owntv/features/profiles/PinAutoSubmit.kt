package tv.own.owntv.features.profiles

/** The PIN field takes digits only, at most this many. */
internal const val PIN_MAX_DIGITS = 6

/** A PIN is checked (OK enabled, or as typed) from this many digits on. */
internal const val PIN_MIN_DIGITS = 4

/** Whether [input] may stand in the PIN field: digits only, at most [PIN_MAX_DIGITS]. */
internal fun pinFieldAccepts(input: String): Boolean = input.length <= PIN_MAX_DIGITS && input.all(Char::isDigit)

/**
 * Whether the PIN dialog submits [entered] without waiting for OK: [accepts] is given (a check that
 * counts no wrong attempts), the dialog has not submitted already, [entered] has at least
 * [PIN_MIN_DIGITS] digits and [accepts] says it is right.
 */
internal fun shouldAutoSubmitPin(entered: String, alreadySubmitted: Boolean, accepts: ((String) -> Boolean)?): Boolean =
    !alreadySubmitted && accepts != null && entered.length >= PIN_MIN_DIGITS && accepts(entered)
