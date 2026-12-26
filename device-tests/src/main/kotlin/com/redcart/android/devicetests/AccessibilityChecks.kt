package com.redcart.android.devicetests

import android.app.Instrumentation
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.Parameters
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage
import java.util.Locale

/** What Google's Accessibility Test Framework finds wrong with the screen, contrast included. */
fun Instrumentation.accessibilityProblems(): List<String> {
    val screen = AccessibilityHierarchyAndroid.newBuilder(uiAutomation.rootInActiveWindow, context).build()
    val parameters = Parameters().apply { putScreenCapture(BitmapImage(uiAutomation.takeScreenshot())) }
    return getAccessibilityHierarchyChecksForPreset(AccessibilityCheckPreset.LATEST)
        .flatMap { it.runCheckOnHierarchy(screen, null, parameters) }
        .filter { it.type == AccessibilityCheckResultType.ERROR || it.type == AccessibilityCheckResultType.WARNING }
        // The view that holds the whole app has no label. A screen reader goes to what is inside it.
        .filter { it.element?.resourceName != "com.redcart.android:id/shop_view" }
        .map { result ->
            val element = result.element
            val label = element?.contentDescription ?: element?.text
            "${result.type} ${result.sourceCheckClass.simpleName}: \"$label\" at ${element?.boundsInScreen?.toShortString()}: ${result.getMessage(Locale.ENGLISH)}"
        }
}
