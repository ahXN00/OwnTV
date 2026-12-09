package tv.own.owntv.core.i18n

/**
 * 国内版默认语言。
 *
 * 上游把「跟随系统」表示为 LocaleStore 里的空标签（`""`）。这个构建把它改成默认简体中文：
 * 没手动选过语言、或选的是「跟随系统」时，界面一律用 zh-CN；手动选过的其它语言照旧生效。
 *
 * 注意：所有读取 LocaleStore 的地方都必须走 [resolveLocaleTag]。只改一部分会让
 * `LocalizedContent` 里的 `current != baseContextTag` 一直成立，从而反复触发 Activity.recreate()。
 */
internal const val DEFAULT_LOCALE_TAG = "zh-CN"

internal fun resolveLocaleTag(stored: String?): String =
    stored?.takeIf { it.isNotBlank() } ?: DEFAULT_LOCALE_TAG
