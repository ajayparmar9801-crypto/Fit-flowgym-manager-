package com.example

import com.example.data.model.extractGoogleSheetId
import com.example.data.repository.GoogleSheetsRepository
import com.example.data.website.GeneratedSiteConfig
import com.example.data.website.WebsiteCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun extractGoogleSheetId_handlesUrlsAndRawIds() {
        val url = "https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/edit#gid=0"
        assertEquals("1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms", extractGoogleSheetId(url))
        assertEquals("1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms", extractGoogleSheetId("1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms"))
        assertEquals("", extractGoogleSheetId("not valid"))
    }

    @Test
    fun csvCustomerImportAndExport_roundTripsCleanly() {
        val csv = """
            Full Name,Email,Phone,Plan,Fee,Goal
            Rohan Patel,rohan@fit.io,+919825012345,Elite AI Pro,99,Muscle Gain
            Priya Shah,priya@fit.io,+919825054321,Starter,49,Fat Loss
        """.trimIndent()
        val parsed = GoogleSheetsRepository.parseCustomerCsvText(csv)
        assertEquals(2, parsed.size)
        assertEquals("Rohan Patel", parsed[0].fullName)
        assertEquals(9900L, parsed[0].monthlyFeeCents)
        assertEquals("Fat Loss", parsed[1].fitnessGoal)

        val exported = GoogleSheetsRepository.buildCustomerCsvExport(parsed, "$")
        assertTrue(exported.contains("Rohan Patel"))
        assertTrue(exported.contains("$99"))
    }

    @Test
    fun websiteGenerator_produces19FixesAndAppsScriptBridge() {
        val checklist = WebsiteCodeGenerator.defaultChecklist()
        assertEquals(19, checklist.size)

        val bundle = WebsiteCodeGenerator.generateSiteBundle(
            GeneratedSiteConfig(
                siteName = "IronPulse Studio",
                domainUrl = "https://ironpulse.fit",
                contactEmail = "hello@ironpulse.fit",
                sheetsWebhookUrl = "https://script.google.com/macros/s/demo/exec"
            )
        )
        val fileNames = bundle.map { it.fileName }
        assertTrue(fileNames.contains("index.html"))
        assertTrue(fileNames.contains("vercel.json"))
        assertTrue(fileNames.contains("apps-script-sheets.gs"))
        assertTrue(fileNames.contains("404.html"))
        assertTrue(fileNames.contains("robots.txt"))
        assertTrue(fileNames.contains("sitemap.xml"))
    }
}
