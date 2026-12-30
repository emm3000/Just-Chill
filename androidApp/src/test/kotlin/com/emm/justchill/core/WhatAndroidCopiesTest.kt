package com.emm.justchill.core

import android.content.Context
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.provideSqlDriver
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertContains
import kotlin.test.assertEquals

private const val ENCRYPTED_ONLY: String = "clientSideEncryption"

private val LEDGER_AND_PREFERENCES: List<String> = listOf(
    "include database com.emm.data.db",
    "include database com.emm.data.db-wal",
    "include database com.emm.data.db-journal",
    "include sharedpref $PREFS_NAME.xml",
)

@RunWith(RobolectricTestRunner::class)
class WhatAndroidCopiesTest {

    private val application: Element = parse("src/main/AndroidManifest.xml").only("application")
    private val rulesSinceAndroid12: Document = parse("src/main/res/xml/data_extraction_rules.xml")
    private val rulesUntilAndroid11: Element =
        parse("src/main/res/xml/full_backup_content.xml").only("full-backup-content")

    @Test
    fun `the manifest turns the copy on with both rule files`() {
        assertEquals("true", application.getAttribute("android:allowBackup"))
        assertEquals("@xml/data_extraction_rules", application.getAttribute("android:dataExtractionRules"))
        assertEquals("@xml/full_backup_content", application.getAttribute("android:fullBackupContent"))
    }

    @Test
    fun `a copy made by a newer version is never restored under an older one`() {
        assertEquals("", application.getAttribute("android:restoreAnyVersion"))
    }

    @Test
    fun `the cloud copy since Android 12 takes the ledger and the preferences`() {
        assertEquals(LEDGER_AND_PREFERENCES, rulesSinceAndroid12.only("cloud-backup").rules())
    }

    @Test
    fun `the transfer to another phone since Android 12 takes the ledger and the preferences`() {
        assertEquals(LEDGER_AND_PREFERENCES, rulesSinceAndroid12.only("device-transfer").rules())
    }

    @Test
    fun `the copy until Android 11 takes the ledger and the preferences`() {
        assertEquals(LEDGER_AND_PREFERENCES, rulesUntilAndroid11.rules())
    }

    @Test
    fun `the cloud copy since Android 12 is made only when it is encrypted`() {
        assertEquals(
            "true",
            rulesSinceAndroid12.only("cloud-backup").getAttribute("disableIfNoEncryptionCapabilities"),
        )
    }

    @Test
    fun `every file of the copy until Android 11 leaves only when it is encrypted`() {
        val requirements: List<String> =
            rulesUntilAndroid11.children().map { rule: Element -> rule.getAttribute("requireFlags") }

        assertEquals(List(LEDGER_AND_PREFERENCES.size) { ENCRYPTED_ONLY }, requirements)
    }

    @Test
    fun `the database of the rules is the one the app opens`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val driver: SqlDriver = provideSqlDriver(context)
        driver.executeQuery(null, "SELECT 1", { QueryResult.Unit }, 0)
        driver.close()

        assertContains(context.databaseList().toList(), "com.emm.data.db")
    }

    private fun parse(path: String): Document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
        File(path),
    )
}

private fun Document.only(tag: String): Element = getElementsByTagName(tag).elements().single()

private fun Element.children(): List<Element> = childNodes.elements()

private fun Element.rules(): List<String> = children().map { rule: Element ->
    "${rule.tagName} ${rule.getAttribute("domain")} ${rule.getAttribute("path")}"
}

private fun NodeList.elements(): List<Element> =
    (0 until length).map { index: Int -> item(index) }.filterIsInstance<Element>()
