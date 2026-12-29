package com.moneytrack.features.backup.presentation

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.core.backup.BackupCrypto
import com.moneytrack.core.backup.BackupException
import com.moneytrack.core.backup.DatabaseBackup
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.notifications.BillReminders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val backup = DatabaseBackup(db)

    var busy by mutableStateOf(false)
        private set

    fun export(uri: Uri, password: String, onResult: (String?) -> Unit) = work(onResult) {
        val data = BackupCrypto.encrypt(backup.export().toByteArray(), password)
        val out = getApplication<Application>().contentResolver.openOutputStream(uri)
            ?: throw BackupException("File tidak bisa ditulis")
        out.use { it.write(data) }
    }

    fun restore(uri: Uri, password: String, onResult: (String?) -> Unit) = work(onResult) {
        val app = getApplication<Application>()
        val data = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw BackupException("File tidak bisa dibaca")
        backup.restore(String(BackupCrypto.decrypt(data, password)))
        BillReminders.sync(app, db.obligationDao().watchAllBills().first())
    }

    private fun work(onResult: (String?) -> Unit, block: suspend () -> Unit) {
        busy = true
        viewModelScope.launch {
            val error = try {
                withContext(Dispatchers.IO) { block() }
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Terjadi kesalahan"
            }
            busy = false
            onResult(error)
        }
    }
}

/** [showExport] false dipakai di layar awal HP baru (hanya pulihkan). */
@Composable
fun BackupSection(showExport: Boolean, onRestored: () -> Unit, vm: BackupViewModel = viewModel()) {
    val context = LocalContext.current
    var dialog by rememberSaveable { mutableStateOf<String?>(null) } // "export" | "restore"
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var restoreUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    fun close() {
        dialog = null
        password = ""
        confirm = ""
    }

    val saveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri == null) close()
        else {
            val secret = password
            close()
            vm.export(uri, secret) { toast(it ?: "Backup berhasil disimpan") }
        }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            restoreUri = uri.toString()
            dialog = "restore"
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showExport) {
            Button(onClick = { dialog = "export" }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Backup data")
            }
        }
        OutlinedButton(onClick = { openFile.launch(arrayOf("*/*")) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Pulihkan dari backup")
        }
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }

    val mode = dialog ?: return
    val exporting = mode == "export"
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(if (exporting) "Kunci file backup" else "Pulihkan data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (exporting) "Buat password minimal 6 karakter. Kalau lupa, backup tidak bisa dibuka."
                    else "SEMUA data di HP ini akan diganti dengan isi backup."
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, label = { Text("Password backup") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation()
                )
                if (exporting) OutlinedTextField(
                    value = confirm, onValueChange = { confirm = it }, label = { Text("Ulangi password") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = if (exporting) password.length >= 6 && password == confirm else password.isNotEmpty(),
                onClick = {
                    if (exporting) {
                        dialog = null // password dipakai setelah lokasi file dipilih
                        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        saveFile.launch("moneytrack-$date.mtbackup")
                    } else {
                        val uri = Uri.parse(restoreUri)
                        val secret = password
                        close()
                        vm.restore(uri, secret) { error ->
                            if (error != null) toast(error)
                            else {
                                toast("Data dipulihkan. Pilih profil lalu masukkan PIN lama.")
                                onRestored()
                            }
                        }
                    }
                }
            ) { Text(if (exporting) "Pilih lokasi" else "Pulihkan") }
        },
        dismissButton = { TextButton(onClick = ::close) { Text("Batal") } }
    )
}
