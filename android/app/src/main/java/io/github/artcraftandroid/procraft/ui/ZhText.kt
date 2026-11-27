package io.github.artcraftandroid.procraft.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/**
 * Puts [text] into Chinese, leaving anything the table does not know as it was.
 *
 * The table lives in `Zh.kt` and is generated from `tools/zh_dict.json`. Two
 * cases are looked up past the exact match: a string whose case was changed
 * before it reached here (`heading.uppercase()` in the settings), and a string
 * that carries spaces around it for layout.
 *
 * Callable from anywhere, so a `Toast` or a `const val` can use it as well as
 * the composables below.
 */
internal fun zh(text: String): String {
    ZH_TEXT[text]?.let { return it }
    val loose = text.trim()
    if (loose.isNotEmpty() && loose != text) {
        val found = ZH_TEXT[loose] ?: ZH_TEXT_LOWER[loose.lowercase()]
        if (found != null) {
            val start = text.indexOf(loose)
            return text.substring(0, start) + found + text.substring(start + loose.length)
        }
    }
    ZH_TEXT_LOWER[text.lowercase()]?.let { return it }
    return text
}

/**
 * Spacing for Chinese, in place of the theme's tight Inter tracking.
 *
 * The bundled face has no Chinese, so Android draws those characters in a system
 * face; the -0.045 em the theme uses to bring Inter to the measured widths pulls
 * that face's characters into each other instead. A little air is what Chinese
 * set at these sizes wants.
 */
private val CJK_TRACKING: TextUnit = 0.02f.em

/** Whether [text] has any character Chinese is written in, so [CJK_TRACKING] is wanted. */
private fun hasChinese(text: String): Boolean {
    for (character in text) {
        val code = character.code
        if (code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF || code in 0xFF00..0xFFEF || code in 0x3000..0x303F) {
            return true
        }
    }
    return false
}

/** [ZH_TEXT] keyed by lowercase, so a string shouted or folded still finds its entry. */
private val ZH_TEXT_LOWER: Map<String, String> by lazy {
    val lower = HashMap<String, String>(ZH_TEXT.size * 2)
    for ((english, chinese) in ZH_TEXT) {
        // a few words arrive both ways round ("Flip Horizontal" and "Flip horizontal");
        // either reading gives the same Chinese, so the first one wins
        lower.putIfAbsent(english.lowercase(), chinese)
    }
    lower
}

/**
 * `Text`, in Chinese.
 *
 * Every label in the interface is written in English at the place it is used,
 * so translating at the one composable they all end up in leaves the call sites
 * alone. Same parameters as `androidx.compose.material3.Text`, in the same
 * order, so a call written for that one means the same thing here.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val shown = zh(text)
    androidx.compose.material3.Text(
        text = shown,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = if (letterSpacing == TextUnit.Unspecified && hasChinese(shown)) CJK_TRACKING else letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

/**
 * `Text` for a string already styled run by run, left as it is.
 *
 * Its pieces are put together at runtime (a weight, then a number), so no table
 * entry can match the whole of it; the caller translates the words it appends.
 */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = if (letterSpacing == TextUnit.Unspecified && hasChinese(text.text)) CJK_TRACKING else letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}
