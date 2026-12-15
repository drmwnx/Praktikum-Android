package com.moneytrack

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.app.router.AppShell
import com.moneytrack.app.theme.MoneyTrackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun appShell_menampilkan5Tab_danBisaPindahTab() {
        // Shell diuji langsung karena aplikasi sekarang dijaga auth gate (onboarding/PIN).
        rule.setContent { MoneyTrackTheme { AppShell() } }

        // 5 destinasi bottom navigation
        listOf("Home", "Transaksi", "Anggaran", "Laporan", "Profil").forEach { label ->
            assertTrue(rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty())
        }

        // Tap tab "Anggaran" → AppBar berganti judul (tab + judul AppBar + judul placeholder)
        rule.onNodeWithText("Anggaran").performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("Anggaran").fetchSemanticsNodes().size >= 2)
    }
}
