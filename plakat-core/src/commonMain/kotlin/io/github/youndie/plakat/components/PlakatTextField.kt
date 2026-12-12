package io.github.youndie.plakat.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.youndie.plakat.print.plakatHatch
import io.github.youndie.plakat.theme.PlakatEvent
import io.github.youndie.plakat.theme.PlakatFaceMetrics
import io.github.youndie.plakat.theme.PlakatTheme
import io.github.youndie.plakat.theme.cssLine
import io.github.youndie.plakat.tokens.PlakatDurations
import io.github.youndie.plakat.tokens.PlakatGrid
import io.github.youndie.plakat.tokens.PlakatLines
import io.github.youndie.plakat.tokens.PlakatSizes
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor

/** The caret: a red bar 3 × 24 two pixels after the text (the Core page's `gap:2px`, `width:3px;height:24px`). */
private val CaretWidth = PlakatLines.Rule
private val CaretHeight = 24.dp
private val CaretGap = 2.dp

/**
 * Where the caret's bar starts, in the text's own coordinates: on [layout], the shown text, at its offset [at]. After
 * the last letter it stands [gap] clear of it, as the Core page draws it. Between two letters, which the page does not
 * draw, it is centred on the insertion point, as the gap would put it on the next letter (D13).
 */
internal fun caretLeft(
    layout: TextLayoutResult,
    at: Int,
    gap: Float,
    width: Float,
): Float {
    val length = layout.layoutInput.text.length
    val shown = at.coerceIn(0, length)
    val left = layout.getCursorRect(shown).left
    return if (shown == length) left + gap else (left - width / 2).coerceAtLeast(0f)
}

/**
 * The edits [transformation] makes to [text], as (original start, original end, shown start, shown end) per change in
 * text order: what the field shows, read back so that the caret, which the field draws in no way this kit can style,
 * can be drawn by the kit at the shown place. Empty without a transformation.
 */
internal fun shownChanges(
    text: CharSequence,
    transformation: OutputTransformation?,
): List<IntArray> {
    if (transformation == null) return emptyList()
    val scratch = TextFieldState(text.toString())
    var out: List<IntArray> = emptyList()
    scratch.edit {
        with(transformation) { transformOutput() }
        out =
            List(changes.changeCount) { i ->
                val was = changes.getOriginalRange(i)
                val now = changes.getRange(i)
                intArrayOf(was.min, was.max, now.min, now.max)
            }.sortedBy { it[0] }
    }
    return out
}

/**
 * Where the original offset [offset] stands in the shown text that [changes] (from [shownChanges]) make. An offset at
 * an insertion stands before what is inserted, and one inside a replaced run at its start, as the field puts its own
 * cursor there.
 */
internal fun shownOffset(
    changes: List<IntArray>,
    offset: Int,
): Int {
    var delta = 0
    for ((wasStart, wasEnd, nowStart, nowEnd) in changes) {
        if (offset <= wasStart) return offset + delta
        if (offset < wasEnd) return nowStart
        delta = nowEnd - wasEnd
    }
    return offset + delta
}

/** The caret's blink, the spec row `caret`: on 500, off 300, period 800, no fade. */
internal const val CARET_ON_MS = 500L
internal const val CARET_OFF_MS = 300L

/** The error's jolt: 2 px and back, 100 ms each way linear (the page's `translateX(2px)`, `100ms linear`). */
private val ShakeDistance = 2.dp
internal const val SHAKE_MS = 100

/** The error message's line: the Core page's `font-size:14px;line-height:1.35`. */
private const val MESSAGE_LINE = 1.35f

/** The ink weight of the word «ОШИБКА.» in the message (`<b>`): the body face's bold cut. */
private val MessageWordWeight = FontWeight.SemiBold

/**
 * A text field (`plakat/size/field`, 56 dp) with its [label] in capitals above and a 3 dp rule under
 * it. Focused, an 8 dp bar grows over the rule from the left in 120 ms (`underline`) and a square red
 * caret blinks 500 on, 300 off. With an [error] the field jolts 2 dp and back, a red hatch opens under
 * it from the left in 200 ms (`hatch`), and the message follows the word «ОШИБКА.» — colour is never
 * the only sign. Under reduced motion the bar and the hatch appear at once, nothing jolts and the caret
 * stands. The field takes the width it is given, as a CSS block does.
 *
 * [outputTransformation] changes what is shown and not [value] (a mask, a grouping); the caret stands where the shown
 * text puts the insertion point. It replaces the `visualTransformation` the field took before Compose 1.13.
 */
@Composable
public fun PlakatTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    outputTransformation: OutputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    // The String API over a TextFieldState. The caret starts before the text, where the value-based field started it.
    val state = remember { TextFieldState(value, TextRange.Zero) }
    val report = rememberUpdatedState(onValueChange)
    val input = remember { ReportEdits(report) }
    // Read in composition on purpose: an edit the caller did not take changes the text and not the caller's value, and
    // this read is what brings the field back here to be corrected. The caret stays where the edit left it, as it did
    // when the value-based field took the caller's text over its own selection.
    val shown = state.text.toString()
    SideEffect {
        if (shown != value) {
            val selection = state.selection
            state.edit {
                replace(0, length, value)
                this.selection = TextRange(selection.start.coerceIn(0, length), selection.end.coerceIn(0, length))
            }
        }
    }
    PlakatTextFieldFrame(
        state,
        modifier,
        label,
        placeholder,
        error,
        enabled,
        keyboardOptions,
        keyboardActions,
        outputTransformation,
        interactionSource,
        inputTransformation = input,
    )
}

/** Hands every edit to the caller inside the edit, so the caller's state has it before anything recomposes. */
private class ReportEdits(
    private val onValueChange: State<(String) -> Unit>,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val next = asCharSequence().toString()
        if (next != originalText.toString()) onValueChange.value(next)
    }
}

/**
 * [KeyboardActions] behind the state-based field's handler: the action for [imeAction] runs, or the default one when
 * there is none, as the value-based field ran it. A single-line field's unspecified action is Done.
 */
private class KeyboardActionsHandler(
    private val actions: State<KeyboardActions>,
    private val imeAction: ImeAction,
) : KeyboardActionHandler {
    override fun onKeyboardAction(performDefaultAction: () -> Unit) {
        val all = actions.value
        val action =
            when (imeAction) {
                ImeAction.Go -> all.onGo
                ImeAction.Search -> all.onSearch
                ImeAction.Send -> all.onSend
                ImeAction.Previous -> all.onPrevious
                ImeAction.Next -> all.onNext
                ImeAction.None -> null
                else -> all.onDone
            }
        if (action == null) {
            performDefaultAction()
            return
        }
        val scope =
            object : KeyboardActionScope {
                override fun defaultKeyboardAction(imeAction: ImeAction) = performDefaultAction()
            }
        scope.action()
    }
}

@Composable
internal fun PlakatTextFieldFrame(
    state: TextFieldState,
    modifier: Modifier,
    label: String?,
    placeholder: String?,
    error: String?,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    outputTransformation: OutputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
    inputTransformation: InputTransformation? = null,
    forceFocused: Boolean = false,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focusedNow by source.collectIsFocusedAsState()
    val focused = focusedNow || forceFocused
    val colors = PlakatTheme.colors
    val type = PlakatTheme.typography
    val reduce = PlakatTheme.reduceMotion
    val events by rememberUpdatedState(PlakatTheme.events)
    val ink = if (enabled) colors.ink else colors.inkMuted

    // Focus: the bar grows from the left, 120 ms linear, and shrinks back the same way.
    val bar = remember { Animatable(if (focused) 1f else 0f) }
    var focusSeen by remember { mutableStateOf(focused) }
    LaunchedEffect(focused, reduce) {
        if (focused && !focusSeen) events.onEvent(PlakatEvent.Underline)
        focusSeen = focused
        val target = if (focused) 1f else 0f
        if (reduce ||
            forceFocused
        ) {
            bar.snapTo(target)
        } else {
            bar.animateTo(target, tween(PlakatDurations.QUICK, easing = LinearEasing))
        }
    }

    // Error: the hatch opens from the left in 200 ms linear while the field jolts 2 dp and back.
    val failing = error != null
    val hatch = remember { Animatable(if (failing) 1f else 0f) }
    val shake = remember { Animatable(0f) }
    var errorSeen by remember { mutableStateOf(failing) }
    LaunchedEffect(failing, reduce) {
        val appeared = failing && !errorSeen
        errorSeen = failing
        // A jolt cut short by the error clearing, the next keystroke's validation, leaves nothing shifted.
        shake.snapTo(0f)
        if (!failing) {
            hatch.snapTo(0f)
            return@LaunchedEffect
        }
        if (appeared) events.onEvent(PlakatEvent.Hatch)
        if (reduce || !appeared) {
            hatch.snapTo(1f)
            return@LaunchedEffect
        }
        hatch.snapTo(0f)
        coroutineScope {
            launch { hatch.animateTo(1f, tween(PlakatDurations.NORMAL, easing = LinearEasing)) }
            shake.animateTo(1f, tween(SHAKE_MS, easing = LinearEasing))
            shake.animateTo(0f, tween(SHAKE_MS, easing = LinearEasing))
        }
    }

    // The caret blinks while focused, starting on again whenever the text or the caret moves.
    var caretOn by remember { mutableStateOf(true) }
    val text = state.text
    val selection = state.selection
    LaunchedEffect(focused, text.toString(), selection, reduce) {
        caretOn = true
        if (!focused || reduce) return@LaunchedEffect
        while (true) {
            delay(CARET_ON_MS)
            caretOn = false
            delay(CARET_OFF_MS)
            caretOn = true
        }
    }

    // The field hands out its layout as a getter that reads snapshot state: read here, a new layout recomposes.
    var layoutOf by remember { mutableStateOf<(() -> TextLayoutResult?)?>(null) }
    val layout = layoutOf?.invoke()
    val changes = remember(text.toString(), outputTransformation) { shownChanges(text, outputTransformation) }
    val density = LocalDensity.current
    val gap = with(density) { CaretGap.toPx() }
    val caretWide = with(density) { CaretWidth.toPx() }
    val caretAt = layout?.let { caretLeft(it, shownOffset(changes, selection.end), gap, caretWide) }
    val actions = rememberUpdatedState(keyboardActions)
    val imeAction = keyboardOptions.imeAction
    val actionHandler = remember(imeAction) { KeyboardActionsHandler(actions, imeAction) }

    // The field scrolls itself, not the toolkit, whose offset nothing outside it can read and the caret must follow.
    val scroll = rememberScrollState()
    LaunchedEffect(caretAt, focused, scroll.viewportSize) {
        if (caretAt == null || !focused) return@LaunchedEffect
        val right = caretAt + caretWide
        when {
            right > scroll.value + scroll.viewportSize -> scroll.scrollTo(ceil(right).toInt() - scroll.viewportSize)
            caretAt < scroll.value -> scroll.scrollTo(floor(caretAt).toInt())
        }
    }
    // The page sets no line height: the field's text and the message's word are on `normal` lines.
    val fieldStyle =
        type.bodyL.style
            .copy(color = ink)
            .cssLine(PlakatFaceMetrics.Body)

    Column(
        modifier.maxContentWidth(),
        verticalArrangement = Arrangement.spacedBy(PlakatGrid.Step),
    ) {
        if (label != null) {
            // Read with the editable node, which it names, and not again as a text beside it.
            BasicText(
                type.label.text(label),
                Modifier.clearAndSetSemantics {},
                style = type.label.style.copy(color = ink),
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(PlakatSizes.Field)
                .graphicsLayer { translationX = shake.value * ShakeDistance.toPx() }
                .drawWithContent {
                    drawContent()
                    drawRule(enabled, ink, bar.value)
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxSize().horizontalScroll(scroll, overscrollEffect = null)) {
                BasicTextField(
                    state,
                    // The whole field takes the finger, not only the line of text in its middle (B-36).
                    Modifier
                        .fillMaxHeight()
                        .semantics {
                            if (label != null) contentDescription = label
                            if (error != null) error(error)
                        }.drawWithContent {
                            drawContent()
                            if (focused && caretOn && enabled && caretAt != null) {
                                val h = CaretHeight.toPx()
                                drawRect(
                                    colors.red,
                                    Offset(caretAt, (size.height - h) / 2),
                                    Size(caretWide, h),
                                )
                            }
                        },
                    enabled = enabled,
                    inputTransformation = inputTransformation,
                    textStyle = fieldStyle,
                    keyboardOptions = keyboardOptions,
                    onKeyboardAction = actionHandler,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    onTextLayout = { getResult -> layoutOf = getResult },
                    interactionSource = source,
                    cursorBrush = SolidColor(Color.Transparent),
                    outputTransformation = outputTransformation,
                    decorator =
                        TextFieldDecorator { inner ->
                            // Room at the end for the caret after the last letter, inside what takes the finger.
                            Box(Modifier.fillMaxHeight().padding(end = CaretGap + CaretWidth), Alignment.CenterStart) {
                                if (text.isEmpty() && placeholder != null) {
                                    BasicText(
                                        placeholder,
                                        style = fieldStyle.copy(color = colors.inkMuted),
                                        maxLines = 1,
                                    )
                                }
                                inner()
                            }
                        },
                )
            }
        }
        if (error != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(PlakatLines.Bar)
                    .drawWithContent {
                        clipRect(
                            right = size.width * hatch.value,
                        ) { this@drawWithContent.drawContent() }
                    }.plakatHatch(colors.red, Color.Transparent),
            )
            val message = type.bodyS.style
            BasicText(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = MessageWordWeight)) {
                        append(PlakatTheme.strings.error.uppercase() + ".")
                    }
                    append(" ")
                    append(error)
                },
                style = message.copy(color = ink).cssLine(PlakatFaceMetrics.Body, MESSAGE_LINE),
            )
        }
    }
}

/** The 3 dp rule under the field, the bar grown over it by [bar], or a dashed hair when disabled. */
private fun DrawScope.drawRule(
    enabled: Boolean,
    ink: Color,
    bar: Float,
) {
    if (!enabled) {
        val w = PlakatLines.Hair.toPx()
        dashedLine(ink, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
        return
    }
    val rule = PlakatLines.Rule.toPx()
    drawRect(ink, Offset(0f, size.height - rule), Size(size.width, rule))
    if (bar > 0f) {
        val h = PlakatLines.Bar.toPx()
        drawRect(ink, Offset(0f, size.height - h), Size(size.width * bar, h))
    }
}
