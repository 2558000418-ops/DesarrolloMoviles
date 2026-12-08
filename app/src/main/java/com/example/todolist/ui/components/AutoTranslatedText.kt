package com.example.todolist.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.coroutines.resume

val LocalSelectedLanguage = compositionLocalOf { "es" }

private val PLACEHOLDER_REGEX = Regex("""[{](\d+)[}]""")

@Composable
fun ProvideSelectedLanguage(languageCode: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    remember(context) {
        UiTextTranslator.initDiskCache(context)
        true
    }
    LaunchedEffect(languageCode) {
        UiTextTranslator.prewarmLanguageModel(languageCode)
    }
    CompositionLocalProvider(LocalSelectedLanguage provides languageCode, content = content)
}

private data class ParsedTemplate(
    val matches: List<Int>,
    val fragments: List<String>,
    val hasTranslatableLetters: Boolean
)

private object UiTextTranslator {
    private const val DISK_CACHE_PREFS = "kairos_instant_translations_v1"
    private const val TEMPLATE_PREFIX = "TPL::"

    private val translators = ConcurrentHashMap<String, Translator>()
    private val cache = ConcurrentHashMap<String, String>(1024)
    private val templateCache = ConcurrentHashMap<String, String>(512)
    private val parsedTemplates = ConcurrentHashMap<String, ParsedTemplate>(128)
    private val downloadedModels = ConcurrentHashMap.newKeySet<String>()
    private val modelDownloadWaiters = ConcurrentHashMap<String, CopyOnWriteArrayList<(Boolean) -> Unit>>()
    private val inFlightTranslations = ConcurrentHashMap<String, CopyOnWriteArrayList<(String) -> Unit>>()
    private val resolvedLanguageTags = ConcurrentHashMap<String, String>()
    @Volatile
    private var diskPrefs: SharedPreferences? = null

    fun initDiskCache(context: Context) {
        if (diskPrefs != null) return
        synchronized(this) {
            if (diskPrefs != null) return
            val prefs = context.applicationContext.getSharedPreferences(DISK_CACHE_PREFS, Context.MODE_PRIVATE)
            diskPrefs = prefs
            prefs.all.forEach { (rawKey, rawValue) ->
                val strVal = rawValue as? String ?: return@forEach
                if (rawKey.startsWith(TEMPLATE_PREFIX)) {
                    templateCache[rawKey.removePrefix(TEMPLATE_PREFIX)] = strVal
                } else {
                    cache[rawKey] = strVal
                }
            }
        }
    }

    private fun persistToDisk(key: String, value: String, isTemplate: Boolean = false) {
        val storageKey = if (isTemplate) "$TEMPLATE_PREFIX$key" else key
        diskPrefs?.edit()?.putString(storageKey, value)?.apply()
    }

    fun prewarmLanguageModel(languageCode: String) {
        if (isDefaultSpanish(languageCode)) return
        val target = targetLanguage(languageCode) ?: return
        val translator = translators.getOrPut(target) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.SPANISH)
                    .setTargetLanguage(target)
                    .build()
            )
        }
        ensureModelReady(target, translator) { }
    }

    fun isDefaultSpanish(languageCode: String): Boolean =
        languageCode.length == 2 && languageCode.equals("es", ignoreCase = true)

    private fun targetLanguage(languageCode: String): String? {
        if (isDefaultSpanish(languageCode)) return null
        resolvedLanguageTags[languageCode]?.let { cached ->
            return cached.ifEmpty { null }
        }
        val targetTag = when (languageCode.lowercase()) {
            "zh-cn", "zh", "zh-tw" -> "zh"
            else -> languageCode.substringBefore('-').lowercase()
        }
        val resolved = TranslateLanguage.fromLanguageTag(targetTag)
        resolvedLanguageTags[languageCode] = resolved ?: ""
        return resolved
    }

    private fun cacheKey(text: String, target: String): String = "$target|$text"

    fun cached(text: String, languageCode: String): String? {
        if (text.isBlank() || isDefaultSpanish(languageCode)) return text
        BuiltInUiTranslations.translateInstant(text, languageCode)?.let { return it }
        val target = targetLanguage(languageCode) ?: return text
        return cache[cacheKey(text, target)]
    }

    fun cachedTemplate(template: String, languageCode: String): String? {
        if (template.isBlank() || isDefaultSpanish(languageCode)) return template
        BuiltInUiTranslations.translateInstant(template, languageCode)?.let { return it }
        val target = targetLanguage(languageCode) ?: return template
        return templateCache[cacheKey(template, target)]
    }

    fun cacheTemplateResult(template: String, languageCode: String, translatedTemplate: String) {
        val target = targetLanguage(languageCode) ?: return
        val key = cacheKey(template, target)
        templateCache[key] = translatedTemplate
        persistToDisk(key, translatedTemplate, isTemplate = true)
    }

    fun parseTemplate(template: String): ParsedTemplate =
        parsedTemplates.getOrPut(template) {
            val matchResults = PLACEHOLDER_REGEX.findAll(template).toList()
            val indices = matchResults.map { it.groupValues[1].toIntOrNull() ?: 0 }
            val fragments = buildList(matchResults.size + 1) {
                var cursor = 0
                matchResults.forEach { match ->
                    add(template.substring(cursor, match.range.first))
                    cursor = match.range.last + 1
                }
                add(template.substring(cursor))
            }
            ParsedTemplate(
                matches = indices,
                fragments = fragments,
                hasTranslatableLetters = fragments.any { it.any(Char::isLetter) }
            )
        }

    private fun ensureModelReady(target: String, translator: Translator, onReady: (Boolean) -> Unit) {
        if (downloadedModels.contains(target)) {
            onReady(true)
            return
        }
        var shouldStartDownload = false
        val waiters = modelDownloadWaiters.compute(target) { _, existing ->
            if (existing == null) {
                shouldStartDownload = true
                CopyOnWriteArrayList<(Boolean) -> Unit>().apply { add(onReady) }
            } else {
                existing.add(onReady)
                existing
            }
        }!!

        if (shouldStartDownload) {
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    downloadedModels.add(target)
                    modelDownloadWaiters.remove(target)
                    waiters.forEach { callback -> callback(true) }
                }
                .addOnFailureListener {
                    modelDownloadWaiters.remove(target)
                    waiters.forEach { callback -> callback(false) }
                }
        }
    }

    private fun translateSingleLine(line: String, languageCode: String, target: String, onResult: (String) -> Unit) {
        if (line.isBlank() || line.none(Char::isLetter)) {
            onResult(line)
            return
        }
        BuiltInUiTranslations.translateInstant(line, languageCode)?.let {
            onResult(it)
            return
        }
        val key = cacheKey(line, target)
        cache[key]?.let {
            onResult(it)
            return
        }

        val (prefix, core, suffix) = BuiltInUiTranslations.splitAffixes(line)
        if (core.isBlank() || core.none(Char::isLetter)) {
            onResult(line)
            return
        }
        BuiltInUiTranslations.translateInstant(core, languageCode)?.let { instantCore ->
            val resolved = "$prefix$instantCore$suffix"
            cache[key] = resolved
            onResult(resolved)
            return
        }

        var shouldTranslate = false
        val callbacks = inFlightTranslations.compute(key) { _, existing ->
            if (existing == null) {
                shouldTranslate = true
                CopyOnWriteArrayList<(String) -> Unit>().apply { add(onResult) }
            } else {
                existing.add(onResult)
                existing
            }
        }!!

        if (!shouldTranslate) return

        val translator = translators.getOrPut(target) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.SPANISH)
                    .setTargetLanguage(target)
                    .build()
            )
        }

        ensureModelReady(target, translator) { modelReady ->
            if (!modelReady) {
                inFlightTranslations.remove(key)
                callbacks.forEach { cb -> cb(line) }
                return@ensureModelReady
            }
            translator.translate(core)
                .addOnSuccessListener { translatedCore ->
                    val fullResult = "$prefix$translatedCore$suffix"
                    cache[key] = fullResult
                    persistToDisk(key, fullResult)
                    inFlightTranslations.remove(key)
                    callbacks.forEach { cb -> cb(fullResult) }
                }
                .addOnFailureListener {
                    inFlightTranslations.remove(key)
                    callbacks.forEach { cb -> cb(line) }
                }
        }
    }

    fun translate(text: String, languageCode: String, onResult: (String) -> Unit) {
        if (text.isBlank() || isDefaultSpanish(languageCode)) {
            onResult(text)
            return
        }
        BuiltInUiTranslations.translateInstant(text, languageCode)?.let {
            onResult(it)
            return
        }
        val target = targetLanguage(languageCode) ?: run {
            onResult(text)
            return
        }
        val fullKey = cacheKey(text, target)
        cache[fullKey]?.let {
            onResult(it)
            return
        }

        if (!text.contains('\n')) {
            translateSingleLine(text, languageCode, target, onResult)
            return
        }

        val lines = text.split('\n')
        val translatedLines = lines.toMutableList()
        var remaining = lines.count { it.any(Char::isLetter) }
        if (remaining == 0) {
            onResult(text)
            return
        }
        lines.forEachIndexed { idx, line ->
            if (line.none(Char::isLetter)) return@forEachIndexed
            translateSingleLine(line, languageCode, target) { translatedLine ->
                translatedLines[idx] = translatedLine
                remaining--
                if (remaining == 0) {
                    val joined = translatedLines.joinToString("\n")
                    cache[fullKey] = joined
                    onResult(joined)
                }
            }
        }
    }
}

suspend fun translateUiText(text: String, languageCode: String): String {
    if (text.isBlank() || UiTextTranslator.isDefaultSpanish(languageCode)) return text
    UiTextTranslator.cached(text, languageCode)?.let { return it }
    return suspendCancellableCoroutine { continuation ->
        UiTextTranslator.translate(text, languageCode) { translated ->
            if (continuation.isActive) continuation.resume(translated)
        }
    }
}

@Composable
fun translatedUiString(text: String): String {
    val languageCode = LocalSelectedLanguage.current
    if (text.isBlank() || UiTextTranslator.isDefaultSpanish(languageCode)) {
        return text
    }
    val cachedValue = UiTextTranslator.cached(text, languageCode)
    if (cachedValue != null) {
        return cachedValue
    }
    val translated = produceState(text, text, languageCode) {
        UiTextTranslator.translate(text, languageCode) { value = it }
    }
    return translated.value
}

/** Traduce las partes fijas de una plantilla y conserva intactos sus marcadores {0}, {1}, etc. */
@Composable
fun translatedUiTemplate(template: String): String {
    val languageCode = LocalSelectedLanguage.current
    if (template.isBlank() || UiTextTranslator.isDefaultSpanish(languageCode)) {
        return template
    }
    UiTextTranslator.cachedTemplate(template, languageCode)?.let { return it }

    val parsed = remember(template) { UiTextTranslator.parseTemplate(template) }
    if (!parsed.hasTranslatableLetters) {
        return template
    }

    val (initialText, allCached) = remember(template, languageCode) {
        var everyFragmentCached = true
        val initialFragments = parsed.fragments.map { fragment ->
            if (fragment.any(Char::isLetter)) {
                val cachedFrag = UiTextTranslator.cached(fragment, languageCode)
                if (cachedFrag == null) {
                    everyFragmentCached = false
                    fragment
                } else {
                    cachedFrag
                }
            } else {
                fragment
            }
        }
        val rendered = renderTemplateParts(parsed.matches, initialFragments, emptyArray())
        if (everyFragmentCached) {
            UiTextTranslator.cacheTemplateResult(template, languageCode, rendered)
        }
        rendered to everyFragmentCached
    }

    if (allCached) {
        return initialText
    }

    val translated = produceState(initialText, template, languageCode) {
        val translatedFragments = parsed.fragments.toMutableList()
        var remaining = parsed.fragments.count { it.any(Char::isLetter) }
        fun finishIfReady() {
            if (remaining == 0) {
                val fullTemplate = renderTemplateParts(parsed.matches, translatedFragments, emptyArray())
                UiTextTranslator.cacheTemplateResult(template, languageCode, fullTemplate)
                value = fullTemplate
            }
        }
        parsed.fragments.forEachIndexed { index, fragment ->
            if (fragment.none(Char::isLetter)) return@forEachIndexed
            UiTextTranslator.translate(fragment, languageCode) { result ->
                translatedFragments[index] = result
                remaining--
                finishIfReady()
            }
        }
        finishIfReady()
    }
    return translated.value
}

fun formatTranslatedTemplate(template: String, vararg values: String): String =
    renderTemplate(template, values)

@Composable
fun AutoTranslatedText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val languageCode = LocalSelectedLanguage.current
    val resolvedText = if (
        text.isBlank() ||
        UiTextTranslator.isDefaultSpanish(languageCode)
    ) {
        text
    } else {
        val cachedValue = UiTextTranslator.cached(text, languageCode)
        if (cachedValue != null) {
            cachedValue
        } else {
            val asyncState = produceState(text, text, languageCode) {
                UiTextTranslator.translate(text, languageCode) { value = it }
            }
            asyncState.value
        }
    }

    MaterialText(
        text = resolvedText,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

/** Traduce únicamente la plantilla; los valores dinámicos se insertan después y no se envían al traductor. */
@Composable
fun AutoTranslatedTemplate(
    template: String,
    vararg values: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = LocalTextStyle.current
) {
    val translatedTemplate = translatedUiTemplate(template)
    val renderedText = remember(translatedTemplate, values.contentHashCode()) {
        formatTranslatedTemplate(translatedTemplate, *values)
    }
    MaterialText(
        text = renderedText,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = style
    )
}

private fun renderTemplate(template: String, values: Array<out String>): String {
    if (values.isEmpty() || !template.contains('{')) return template
    return PLACEHOLDER_REGEX.replace(template) { match ->
        val idx = match.groupValues[1].toIntOrNull() ?: -1
        values.getOrNull(idx) ?: match.value
    }
}

private fun renderTemplateParts(
    matches: List<Int>,
    translatedFragments: List<String>,
    values: Array<out String>
): String = buildString {
    matches.forEachIndexed { index, valueIndex ->
        append(translatedFragments[index])
        append(values.getOrNull(valueIndex) ?: "{$valueIndex}")
    }
    append(translatedFragments.last())
}

@Composable
fun AutoTranslatedText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current
) {
    MaterialText(text = text, modifier = modifier, style = style)
}
