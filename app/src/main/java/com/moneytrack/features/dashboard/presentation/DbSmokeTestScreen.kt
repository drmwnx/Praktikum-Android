package com.moneytrack.features.dashboard.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytrack.app.theme.AppControl
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.database.tables.Workspace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Screen SEMENTARA untuk membuktikan DB berfungsi.
 * Hapus di pertemuan berikutnya setelah ada profile screen asli.
 *
 * Cara menjalankan: buka ikon "MoneyTrack Smoke Test" (lihat README).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DbSmokeTestScreen() {
    val context = LocalContext.current
    val db = remember { DatabaseProvider.get(context) }
    val scope = rememberCoroutineScope()
    var log by remember { mutableStateOf("Tekan tombol untuk mulai test…") }
    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DB Smoke Test", fontSize = 20.sp, fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.surface,
                    titleContentColor = cs.onSurface
                )
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(20.dp)) {
            Text(
                "Test ini akan insert 1 profile + 1 workspace, query balik, lalu hapus lagi.",
                fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { scope.launch { log = runSmokeTest(db) } },
                modifier = Modifier.fillMaxWidth().height(AppControl.Height),
                shape = AppControl.Shape
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Jalankan Test", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(
                    log,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    color = Color(0xFF22D3EE),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
            }
        }
    }
}

private suspend fun runSmokeTest(db: AppDatabase): String {
    val buffer = StringBuilder()
    try {
        withContext(Dispatchers.IO) { db.openHelper.writableDatabase }
        buffer.appendLine("1. Database terbuka ✓")

        // Insert profile
        val profileId = UUID.randomUUID().toString()
        db.appProfileDao().insert(
            AppProfile(id = profileId, displayName = "Test User", createdAt = System.currentTimeMillis())
        )
        buffer.appendLine("2. Insert profile ✓ ($profileId)")

        // Insert workspace
        val workspaceId = UUID.randomUUID().toString()
        db.workspaceDao().insert(
            Workspace(
                id = workspaceId,
                name = "Personal",
                type = "personal",
                ownerProfileId = profileId,
                createdAt = System.currentTimeMillis()
            )
        )
        buffer.appendLine("3. Insert workspace ✓")

        // Query
        val profiles = db.appProfileDao().getAll()
        val workspaces = db.workspaceDao().getAll()
        buffer.appendLine("4. Query ✓ — ${profiles.size} profile, ${workspaces.size} workspace")

        // Stream (reactive)
        val streamCount = db.appProfileDao().watchAll().first()
        buffer.appendLine("5. Reactive stream ✓ — ${streamCount.size} rows")

        buffer.appendLine("\n✓ SEMUA TEST PASSED")

        // Cleanup supaya bisa test ulang
        // Hanya hapus data milik test ini, data asli pengguna tidak disentuh.
        db.workspaceDao().deleteById(workspaceId)
        db.appProfileDao().deleteById(profileId)
        buffer.appendLine("6. Cleanup ✓")
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        buffer.appendLine("\n✗ ERROR: $e")
        buffer.appendLine(e.stackTraceToString().lines().take(3).joinToString("\n"))
    }
    return buffer.toString()
}
