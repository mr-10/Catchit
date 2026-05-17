package com.mr10.catchit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mr10.catchit.data.remote.SmbRepository
import com.mr10.catchit.domain.model.SmbFileItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmbScreen(smbRepository: SmbRepository) {
    var smbFiles by remember { mutableStateOf(listOf<SmbFileItem>()) }
    var isLoading by remember { mutableStateOf(false) }
    var serverIp by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    // Simple "Saved Servers" state
    var savedServers by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Network Shares (SMB)", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(if (showForm) Icons.Rounded.ExpandLess else Icons.Rounded.Add, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            AnimatedVisibility(visible = showForm) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = serverIp,
                        onValueChange = { serverIp = it },
                        label = { Text("Server IP (e.g., 192.168.1.5)") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Computer, contentDescription = null) }
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) }
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (Optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) }
                    )
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                isLoading = true
                                scope.launch {
                                    val url = "smb://$serverIp/"
                                    smbFiles = smbRepository.listFiles(url, username, password)
                                    isLoading = false
                                    showForm = false
                                    if (serverIp !in savedServers) {
                                        savedServers = savedServers + serverIp
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = serverIp.isNotEmpty() && !isLoading
                        ) {
                            Text(if (isLoading) "Connecting..." else "Connect")
                        }
                        
                        OutlinedButton(onClick = { 
                            serverIp = ""
                            username = ""
                            password = ""
                        }) {
                            Text("Clear")
                        }
                    }

                    if (savedServers.isNotEmpty()) {
                        Text("Saved Servers", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 16.dp))
                        savedServers.forEach { ip ->
                            Surface(
                                onClick = { serverIp = ip },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(ip, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { savedServers = savedServers - ip }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (smbFiles.isNotEmpty()) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        Text("Remote Files", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(16.dp))
                    }
                    items(smbFiles) { file ->
                        ListItem(
                            headlineContent = { Text(file.name) },
                            supportingContent = { if (!file.isDirectory) Text("${file.size / 1024} KB") },
                            leadingContent = {
                                Icon(
                                    imageVector = if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.clickable { /* Handle file open */ }
                        )
                    }
                }
            } else if (!showForm && !isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No files found or not connected", color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
