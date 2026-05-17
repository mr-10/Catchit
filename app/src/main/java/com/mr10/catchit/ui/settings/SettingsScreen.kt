package com.mr10.catchit.ui.settings

import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mr10.catchit.data.local.SettingsManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsManager: SettingsManager) {
    val isDarkMode by settingsManager.isDarkMode.collectAsState(initial = false)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings", fontWeight = FontWeight.Bold) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(16.dp)
            )
            ListItem(
                headlineContent = { Text("Dark Mode") },
                leadingContent = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = {
                            scope.launch { settingsManager.setDarkMode(it) }
                        }
                    )
                }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            AboutSection()
        }
    }
}

@Composable
fun AboutSection() {
    val context = LocalContext.current
    // Use optimized icons via URL or resources to prevent memory-related crashes
    val githubUrl = "https://github.com/mr-10"
    val fbUrl = "https://www.facebook.com/youcancallmeRakib/"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Rakibul Hasan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Economics Student · AI Executor · Bangladesh",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Built by Rakibul Hasan — an Economics student and AI executor who turns ideas into working apps using AI tools. CatchIt is a Kotlin + Jetpack Compose P2P file sharing app built entirely through AI-assisted development.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.outline,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SocialIcon(
                iconUrl = "https://cdn-icons-png.flaticon.com/512/25/25231.png",
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl))) }
            )
            Spacer(modifier = Modifier.width(48.dp))
            SocialIcon(
                iconUrl = "https://cdn-icons-png.flaticon.com/512/124/124010.png",
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fbUrl))) }
            )
        }
    }
}

@Composable
fun SocialIcon(iconUrl: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        AsyncImage(
            model = iconUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}
