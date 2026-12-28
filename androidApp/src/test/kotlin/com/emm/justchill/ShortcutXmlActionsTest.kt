package com.emm.justchill

import com.emm.justchill.core.shortcuts.ShortcutRelayActivity
import com.emm.justchill.shell.ACTION_ADD_TRANSACTION
import com.emm.justchill.shell.ACTION_OPEN_LOANS
import com.emm.justchill.shell.EXTRA_TYPE
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals

class ShortcutXmlActionsTest {

    @Test
    fun `main declares Gasto, Ingreso and Deudas in the package of the release`() {
        assertEquals(shortcutsIn("com.emm.justchill"), declaredIn("main"))
    }

    @Test
    fun `dev declares Gasto, Ingreso and Deudas in the package of dev`() {
        assertEquals(shortcutsIn("com.emm.justchill.dev"), declaredIn("dev"))
    }

    private fun shortcutsIn(targetPackage: String): List<DeclaredShortcut> {
        val target: String = "$targetPackage/${ShortcutRelayActivity::class.java.name}"
        return listOf(
            DeclaredShortcut(
                id = "spend",
                labels = listOf("Gasto", "Anotar un gasto"),
                action = ACTION_ADD_TRANSACTION,
                extras = mapOf(EXTRA_TYPE to "Spend"),
                target = target,
            ),
            DeclaredShortcut(
                id = "income",
                labels = listOf("Ingreso", "Anotar un ingreso"),
                action = ACTION_ADD_TRANSACTION,
                extras = mapOf(EXTRA_TYPE to "Income"),
                target = target,
            ),
            DeclaredShortcut(
                id = "loans",
                labels = listOf("Deudas", "Ver las deudas"),
                action = ACTION_OPEN_LOANS,
                extras = emptyMap(),
                target = target,
            ),
        )
    }

    private fun declaredIn(sourceSet: String): List<DeclaredShortcut> {
        val labels: Map<String, String> = elements(File("src/main/res/values/strings.xml"), "string")
            .associate { string -> "@string/${string.getAttribute("name")}" to string.textContent }
        return elements(File("src/$sourceSet/res/xml/shortcuts.xml"), "shortcut").map { shortcut ->
            val intent: Element = shortcut.children("intent").single()
            DeclaredShortcut(
                id = shortcut.android("shortcutId"),
                labels = listOf("shortcutShortLabel", "shortcutLongLabel")
                    .map { label -> labels.getValue(shortcut.android(label)) },
                action = intent.android("action"),
                extras = intent.children("extra").associate { it.android("name") to it.android("value") },
                target = "${intent.android("targetPackage")}/${intent.android("targetClass")}",
            )
        }
    }

    private fun elements(file: File, tag: String): List<Element> =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.children(tag)

    private fun Element.children(tag: String): List<Element> {
        val nodes: NodeList = getElementsByTagName(tag)
        return (0 until nodes.length).map { index -> nodes.item(index) as Element }
    }

    private fun Element.android(name: String): String = getAttribute("android:$name")

    private data class DeclaredShortcut(
        val id: String,
        val labels: List<String>,
        val action: String,
        val extras: Map<String, String>,
        val target: String,
    )
}
