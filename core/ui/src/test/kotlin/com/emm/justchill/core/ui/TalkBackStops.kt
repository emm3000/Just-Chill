package com.emm.justchill.core.ui

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction

internal fun SemanticsNodeInteraction.talkBackStops(): List<Int> {
    val top: SemanticsNode = fetchSemanticsNode()
    val root: RootForTest = checkNotNull(top.root)
    val host: View = (root as ViewRootForTest).view
    val provider: AccessibilityNodeProvider = host.accessibilityNodeProvider

    return top.withDescendants().map(SemanticsNode::id).filter { id: Int ->
        val info: AccessibilityNodeInfo? = provider.createAccessibilityNodeInfo(id)
        info != null && info.isVisibleToUser && info.isImportantForAccessibility
    }
}

private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
    listOf(this) + children.flatMap(SemanticsNode::withDescendants)
