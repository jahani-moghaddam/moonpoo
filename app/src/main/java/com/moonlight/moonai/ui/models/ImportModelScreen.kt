package com.moonlight.moonai.ui.models

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moonlight.moonai.data.model.DownloadProgress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportModelScreen(
    onNavigateBack: () -> Unit,
    viewModel: ImportModelViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val importState by viewModel.importState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val error by viewModel.error.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var huggingFaceUrl by remember { mutableStateOf("") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = "model_${System.currentTimeMillis()}.gguf"
            viewModel.importFromFile(it, fileName)
        }
    }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(importState) {
        if (importState is ImportState.Success) {
            snackbarHostState.showSnackbar("Model imported successfully!")
            viewModel.resetState()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import Model") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Local file import section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Import from Device",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Select a GGUF model file from your device storage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { filePickerLauncher.launch("*/*") },
                        enabled = importState == ImportState.Idle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose File")
                    }
                }
            }

            // Hugging Face download section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Download from Hugging Face",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Enter a direct link to a GGUF model file",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = huggingFaceUrl,
                        onValueChange = { huggingFaceUrl = it },
                        label = { Text("Hugging Face URL") },
                        placeholder = { Text("https://huggingface.co/...") },
                        enabled = importState == ImportState.Idle,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 3
                    )
                    Button(
                        onClick = { viewModel.downloadFromHuggingFace(huggingFaceUrl) },
                        enabled = importState == ImportState.Idle && huggingFaceUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Download")
                    }
                }
            }

            // Progress indicator
            when (importState) {
                ImportState.Importing -> {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("Importing model...")
                        }
                    }
                }
                ImportState.Downloading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Downloading...",
                                style = MaterialTheme.typography.titleMedium
                            )
                            when (val progress = downloadProgress) {
                                is DownloadProgress.Downloading -> {
                                    LinearProgressIndicator(
                                        progress = { progress.progress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "${(progress.progress * 100).toInt()}% - ${formatBytes(progress.bytesDownloaded)} / ${formatBytes(progress.totalBytes)}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                else -> {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
