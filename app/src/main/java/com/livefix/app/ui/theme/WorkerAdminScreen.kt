package com.livefix.app.ui.theme

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.livefix.app.model.Issue
import com.livefix.app.network.RetrofitClient
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerAdminScreen(
    userRole: String,
    userName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var issues by remember { mutableStateOf<List<Issue>>(emptyList()) }
    val workerNameInputs = remember { mutableStateMapOf<Int, String>() }
    val notesInputs = remember { mutableStateMapOf<Int, String>() }
    var activeUploadIssueId by remember { mutableStateOf<Int?>(null) }
    var selectedProofUri by remember { mutableStateOf<Uri?>(null) }

    fun refresh() {
        scope.launch {
            try {
                issues = RetrofitClient.api.getIssues()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedProofUri = uri
        if (uri != null) {
            Toast.makeText(context, "Proof photo selected!", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (userRole == "admin") "Admin Dispatch Console" else "Worker Task Board",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(issues, key = { it.id }) { issue ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "#${issue.id} • ${issue.title} [${issue.status}]",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Category: ${issue.category} • GPS: %.4f, %.4f".format(issue.latitude, issue.longitude))

                        if (userRole == "admin") {
                            val wName = workerNameInputs[issue.id] ?: issue.worker_name ?: ""
                            OutlinedTextField(
                                value = wName,
                                onValueChange = { workerNameInputs[issue.id] = it },
                                label = { Text("Assign Worker Name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            RetrofitClient.api.adminUpdateIssue(
                                                id = issue.id,
                                                status = "ASSIGNED",
                                                workerName = wName.ifBlank { "Field Team A" }
                                            )
                                            Toast.makeText(context, "Worker Assigned!", Toast.LENGTH_SHORT).show()
                                            refresh()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Assign") }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            RetrofitClient.api.adminUpdateIssue(id = issue.id, status = "RESOLVED")
                                            refresh()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Resolve") }
                            }
                        } else {
                            val noteText = notesInputs[issue.id] ?: issue.work_notes ?: ""
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { notesInputs[issue.id] = it },
                                label = { Text("Work Progress Note") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedButton(
                                onClick = {
                                    activeUploadIssueId = issue.id
                                    proofPicker.launch("image/*")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (activeUploadIssueId == issue.id && selectedProofUri != null)
                                        "Proof Photo Ready"
                                    else
                                        "Attach Completion Proof Photo"
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            RetrofitClient.api.workerUpdateIssue(
                                                id = issue.id,
                                                status = "IN_PROGRESS".toRequestBody("text/plain".toMediaTypeOrNull()),
                                                workNotes = noteText.toRequestBody("text/plain".toMediaTypeOrNull()),
                                                proof_photo = null
                                            )
                                            Toast.makeText(context, "Marked In Progress", Toast.LENGTH_SHORT).show()
                                            refresh()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("In Progress") }

                                Button(
                                    onClick = {
                                        scope.launch {
                                            val photoPart = if (activeUploadIssueId == issue.id && selectedProofUri != null) {
                                                uriToProofMultipart(context, selectedProofUri!!)
                                            } else null

                                            RetrofitClient.api.workerUpdateIssue(
                                                id = issue.id,
                                                status = "RESOLVED".toRequestBody("text/plain".toMediaTypeOrNull()),
                                                workNotes = noteText.ifBlank { "Resolved by $userName" }
                                                    .toRequestBody("text/plain".toMediaTypeOrNull()),
                                                proof_photo = photoPart
                                            )
                                            selectedProofUri = null
                                            Toast.makeText(context, "Issue Marked Resolved!", Toast.LENGTH_SHORT).show()
                                            refresh()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Complete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun uriToProofMultipart(context: Context, uri: Uri): MultipartBody.Part {
    val inputStream = context.contentResolver.openInputStream(uri)!!
    val tempFile = File(context.cacheDir, "proof_${System.currentTimeMillis()}.jpg")
    tempFile.outputStream().use { out -> inputStream.copyTo(out) }
    val body = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
    return MultipartBody.Part.createFormData("proof_photo", tempFile.name, body)
}