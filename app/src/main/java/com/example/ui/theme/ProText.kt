package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.AlertDialog as M3AlertDialog
import androidx.compose.material3.Text as M3Text

// Drop-in Text and AlertDialog. Every theme except Pro goes straight to Material.

/** Nearest of Pro's four sizes and its line height, for screens that hard-code a font size. */
internal fun proSize(sp: Float): Pair<Int, Int> = when {
    sp < 15f -> 14 to 20
    sp < 18f -> 16 to 24
    sp <= 30f -> 20 to 24
    else -> 40 to 48
}

private fun TextStyle.snapToPro(override: TextUnit): TextStyle {
    val wanted = if (override.isSp) override else fontSize
    if (!wanted.isSp) return this
    val (size, line) = proSize(wanted.value)
    return copy(
        fontSize = size.sp, lineHeight = line.sp, letterSpacing = 0.sp,
        fontFamily = ProFontFamily, fontFeatureSettings = "tnum"
    )
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = LocalTextStyle.current
) {
    if (isPro()) {
        M3Text(
            text = text, modifier = modifier, color = color, fontWeight = fontWeight, textAlign = textAlign,
            overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines, style = style.snapToPro(fontSize)
        )
    } else {
        M3Text(
            text = text, modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
            fontFamily = fontFamily, letterSpacing = letterSpacing, textAlign = textAlign, lineHeight = lineHeight,
            overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines, style = style
        )
    }
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current
) {
    if (isPro()) {
        M3Text(
            text = text, modifier = modifier, color = color, textAlign = textAlign,
            overflow = overflow, maxLines = maxLines, style = style.snapToPro(fontSize)
        )
    } else {
        M3Text(
            text = text, modifier = modifier, color = color, fontSize = fontSize, textAlign = textAlign,
            overflow = overflow, maxLines = maxLines, style = style
        )
    }
}

/** Labels that start with an emoji or symbol lose it in Pro ("🏆 Man of the Match" -> "Man of the Match"). */
internal fun withoutSymbol(label: String): String = label.dropWhile { !it.isLetterOrDigit() }

@Composable
fun plainInPro(label: String): String = if (isPro()) withoutSymbol(label) else label

/** Pop-up. In Pro it is glass: the screen behind is blurred on Android 12+, otherwise nearly solid. */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor
) {
    if (!isPro()) {
        M3AlertDialog(
            onDismissRequest, confirmButton, modifier, dismissButton, icon, title, text,
            shape = shape, containerColor = containerColor
        )
        return
    }
    val context = LocalContext.current
    val blurs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled
    M3AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            if (blurs) BlurBehindDialog()
            confirmButton()
        },
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = ProCardShape,
        containerColor = pro.glass.copy(alpha = if (blurs) 0.84f else 0.98f)
    )
}

@Composable
private fun BlurBehindDialog() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 60 }
        }
    }
}
