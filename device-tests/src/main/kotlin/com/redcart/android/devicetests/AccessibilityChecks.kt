package com.redcart.android.devicetests

import android.app.Instrumentation
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.Parameters
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage
import java.util.Locale

/** What Google's Accessibility Test Framework finds wrong with the screen, contrast included. */
fun Instrumentation.accessibilityProblems(): List<String> {
    val screen = AccessibilityHierarchyAndroid.newBuilder(uiAutomation.rootInActiveWindow, context).build()
    val picture = uiAutomation.takeScreenshot()
    val parameters = Parameters().apply { putScreenCapture(BitmapImage(picture)) }
    val density = context.resources.displayMetrics.density
    return getAccessibilityHierarchyChecksForPreset(AccessibilityCheckPreset.LATEST)
        .flatMap { it.runCheckOnHierarchy(screen, null, parameters) }
        .filter { it.type == AccessibilityCheckResultType.ERROR || it.type == AccessibilityCheckResultType.WARNING }
        // The view that holds the whole app has no label. A screen reader goes to what is inside it.
        .filter { it.element?.resourceName != "com.redcart.android:id/shop_view" }
        // These words are only spoken. The check would compare the colors of the photo itself.
        .filterNot { it.sourceCheckClass == TextContrastCheck::class.java && it.element?.speaks("Product photos") == true }
        // With fewer pixels thin letters mix with what is behind them, and look paler than they are.
        .filterNot { it.sourceCheckClass == TextContrastCheck::class.java && QuarterPixels.isOn }
        // A row that slides sideways goes on past the edge, which Blood cannot tell Android. The check sees only
        // the part of a button that the edge leaves. How high it is still counts.
        .filterNot { it.sourceCheckClass == TouchTargetSizeCheck::class.java && it.element?.isCutBySide(picture.width, density) == true }
        .map { result ->
            val element = result.element
            val label = element?.contentDescription ?: element?.text
            "${result.type} ${result.sourceCheckClass.simpleName}: \"$label\" at ${element?.boundsInScreen?.toShortString()}: ${result.getMessage(Locale.ENGLISH)}"
        }
}

private fun ViewHierarchyElement.speaks(label: String) = (contentDescription ?: text)?.toString() == label

private fun ViewHierarchyElement.isCutBySide(screenWidth: Int, density: Float) =
    (boundsInScreen.left <= 0 || boundsInScreen.right >= screenWidth) && boundsInScreen.height >= TOUCH_DP * density

/** Google's advice for the height and width of everything that takes a tap. */
private const val TOUCH_DP = 48
