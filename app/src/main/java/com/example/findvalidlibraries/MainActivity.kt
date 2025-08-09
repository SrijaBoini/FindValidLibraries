package com.example.findvalidlibraries
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.findvalidlibraries.ui.theme.FindValidLibrariesTheme
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder


class MainActivity : ComponentActivity() {


    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FindValidLibrariesTheme {
                var folderUri by remember { mutableStateOf<Uri?>(null) }
                var folderPath by remember { mutableStateOf("") }
                var libraries by remember { mutableStateOf(emptyList<LibraryInfo>()) }


                val folderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        folderUri = uri
                        folderPath = uri.toString()

                        libraries = getLibrariesFromUri(uri)
                    }
                }

                Scaffold(
                    topBar = { TopAppBar(title = { Text("Library Architecture Detector") }) }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                    ) {
                        Button(onClick = { folderPicker.launch(null) }) {
                            Text("Pick Folder")
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Folder: $folderPath")

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Libraries Found: ${libraries.size}")

                        LazyColumn {
                            items(libraries) { lib ->
                                Text("${lib.name} - ${lib.architecture}")
                            }
                        }
                    }
                }
            }

        }
    }


    private fun getLibrariesFromUri(uri: Uri): List<LibraryInfo> {
        val result = mutableListOf<LibraryInfo>()

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            uri,
            DocumentsContract.getTreeDocumentId(uri)
        )

        val cursor = contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null, null, null
        )

        cursor?.use {
            while (it.moveToNext()) {
                val docId = it.getString(0)
                val name = it.getString(1)
                val mimeType = it.getString(2)
                val fileUri =
                    android.provider.DocumentsContract.buildDocumentUriUsingTree(uri, docId)

                if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    // Could recursively scan subfolders here if needed
                    getLibrariesFromUri(fileUri)
                } else if (name.lowercase().endsWith(".so")) {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(uri, docId)
                    contentResolver.openInputStream(fileUri)?.use { inputStream ->
                        detectArchitectureFromElf(inputStream)?.let { arch ->
                            result.add(LibraryInfo(name, arch))
                        }
                    }
                }
            }
        }
        return result
    }


    private fun detectArchitectureFromElf(inputStream: InputStream): String {
        val header = ByteArray(20) // first 20 bytes contain EI_DATA and e_machine
        inputStream.read(header)

        // Validate ELF magic
        if (header[0] != 0x7F.toByte() || header[1] != 'E'.code.toByte() ||
            header[2] != 'L'.code.toByte() || header[3] != 'F'.code.toByte()
        ) {
            return "Unknown (Not ELF)"
        }

        val eiData = header[5].toInt() // 1 = little-endian, 2 = big-endian

        // e_machine is 2 bytes at offset 18
        val eMachineBytes = header.copyOfRange(18, 20)
        val byteOrder = if (eiData == 1) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN
        val eMachine = ByteBuffer.wrap(eMachineBytes).order(byteOrder).short.toInt() and 0xFFFF

        return when (eMachine) {
            0x03 -> "x86"
            0x28 -> "armeabi-v7a"
            0x3E -> "x86_64"
            0xB7 -> "arm64-v8a"
            0x08 -> "mips"
            else -> "Unknown"
        }
    }
}

data class LibraryInfo(val name: String, val architecture: String)
