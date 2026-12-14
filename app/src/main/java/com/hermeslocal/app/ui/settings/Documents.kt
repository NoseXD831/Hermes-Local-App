package com.hermeslocal.app.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.hermeslocal.app.data.model.*
import com.hermeslocal.app.ui.nav.HermesDestination as Page
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrl

import android.content.Context
import android.net.Uri
import androidx.compose.material.icons.filled.AttachFile
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File

data class Document(val name: String, val bytes: ByteArray, val mime: String) {
    fun text(): String {
        require(bytes.size <= 128 * 1024 && !bytes.contains(0.toByte())) { "Se admite texto UTF-8 de hasta 128 KiB" }
        return bytes.decodeToString(throwOnInvalidSequence = true)
    }
    fun image() = if (mime.startsWith("image/")) "data:$mime;base64," +
        Base64.encodeToString(bytes, Base64.NO_WRAP) else null
    fun suffix() = if (imageType()) "\n[Imagen: $name]" else "\nArchivo: $name\n" + text()
    fun imageType() = mime.startsWith("image/")
}

private fun Context.workspace() = File(filesDir, "documents").apply { mkdirs() }
private fun Context.documents() = workspace().listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
private fun document(name: String, bytes: ByteArray): Document {
    val mime = java.net.URLConnection.guessContentTypeFromStream(bytes.inputStream())
    val kind = if (mime in listOf("image/png", "image/jpeg", "image/gif")) mime!! else "text/plain"
    return Document(name, bytes, kind)
}

@Composable
internal fun PickDocument(label: String, includeWorkspace: Boolean = false, accept: (Document) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    fun read(load: () -> Document) {
        scope.launch {
            try {
                val doc = withContext(Dispatchers.IO) { load() }
                error = ""
                accept(doc)
            } catch (e: Exception) { error = e.message ?: "Archivo no compatible" }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) read {
            val cr = ctx.contentResolver
            val name = cr.query(uri, arrayOf("_display_name"), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }.orEmpty().replace(Regex("[^A-Za-z0-9._ -]"), "_").take(110).trim('.',' ').ifBlank { "archivo" }
            val bytes = requireNotNull(cr.openInputStream(uri)).use { input ->
                val data = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(data.size() + count <= 4 * 1024 * 1024) { "Máximo 4 MiB" }
                    data.write(buffer, 0, count)
                }
                data.toByteArray()
            }
            document(name, bytes)
        }
    }
    Box {
        if (includeWorkspace) {
            IconButton(onClick = { expanded = true }) {
                Icon(androidx.compose.material.icons.Icons.Filled.AttachFile, "Adjuntar")
            }
            DropdownMenu(expanded, { expanded = false }) {
                DropdownMenuItem(text = { Text("Desde el dispositivo") }, onClick = {
                    expanded = false; picker.launch(arrayOf("*/*"))
                })
                ctx.documents().forEach { file ->
                    DropdownMenuItem(text = { Text(file.name) }, onClick = {
                        expanded = false
                        read { document(file.name, file.readBytes()) }
                    })
                }
            }
        } else OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text(label) }
        if (error.isNotBlank()) AlertDialog(onDismissRequest = { error = "" }, text = { Text(error) },
            confirmButton = { TextButton(onClick = { error = "" }) { Text("Cerrar") } })
    }
}

@Composable
internal fun WorkspacePanel() {
    val ctx = LocalContext.current
    var files by remember { mutableStateOf(ctx.documents()) }
    var pending by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val source = pending
        if (uri != null && source != null) scope.launch {
            status = runCatching {
                withContext(Dispatchers.IO) {
                    requireNotNull(ctx.contentResolver.openOutputStream(uri)).use { output ->
                        source.inputStream().use { it.copyTo(output) }
                    }
                }
                "Exportado"
            }.getOrElse { "No se pudo exportar" }
        }
    }
    Text("Copias privadas · hasta 4 MiB. Adjunta imágenes o texto desde el clip del chat.")
    PickDocument("Importar archivo") { doc ->
        scope.launch {
            status = runCatching {
                withContext(Dispatchers.IO) {
                    val file = File(ctx.workspace(), doc.name)
                    check(file.createNewFile()) { "Ya existe un archivo con ese nombre" }
                    file.writeBytes(doc.bytes)
                }
                files = ctx.documents()
                "Importado"
            }.getOrElse { it.message.orEmpty() }
        }
    }
    Text(status)
    files.forEach { file ->
        key(file.name) {
            Text(file.name + " · " + file.length() + " B")
            Row {
                TextButton(onClick = { pending = file; export.launch(file.name) }) { Text("Exportar") }
                Confirm("Eliminar", "¿Eliminar la copia de ${file.name}?") {
                    if (!file.delete()) status = "No se pudo eliminar"
                    files = ctx.documents()
                }
            }
        }
    }
}

@Composable
internal fun SkillPanel(vm: SettingsViewModel, p: ConnectionProfile) {
    Text("Importa SKILL.md o instrucciones de texto. Revisa el contenido antes de activarlo. Se enviará como mensaje de sistema en cada solicitud, sin ejecutar scripts ni instalar dependencias.")
    PickDocument("Importar Skill") { doc ->
        val body = doc.text().trim()
        require(body.isNotEmpty() && body.length <= 24000) { "Usa de 1 a 24 000 caracteres" }
        val name = body.lineSequence().firstOrNull { it.startsWith("name:") }?.substringAfter(":")?.trim()
            ?.take(80) ?: doc.name
        require(p.skills.none { it.name == name }) { "Ya existe esta Skill" }
        vm.updateProfile { it.copy(skills = it.skills + Instruction(name, body)) }
    }
    p.skills.forEach { skill ->
        key(skill.name) {
            var expanded by remember { mutableStateOf(false) }
            TextButton(onClick = { expanded = !expanded }) { Text(skill.name) }
            if (expanded) Text(skill.body)
            Row {
                Confirm(if (skill.enabled) "Desactivar" else "Activar", skill.body) {
                    vm.updateProfile { it.copy(skills = it.skills.map { old ->
                        if (old.name == skill.name) old.copy(enabled = !old.enabled) else old
                    }) }
                }
                Confirm("Eliminar", skill.name) { vm.updateProfile { it.copy(skills = it.skills - skill) } }
            }
        }
    }
}
