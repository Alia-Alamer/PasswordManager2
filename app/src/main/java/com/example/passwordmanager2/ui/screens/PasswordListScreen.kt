package com.example.passwordmanager2.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.passwordmanager2.ui.PasswordListItem
import androidx.compose.ui.tooling.preview.Preview
import com.example.passwordmanager2.ui.sampleEntries

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordListScreen(
    entries: List<PasswordListItem>,
    isKeyInvalidated: Boolean,
    biometricErrorMessage: String?,
    onAddClick: () -> Unit,
    onEntryClick: (PasswordListItem) -> Unit,
    onResetClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Passwörter", fontWeight = FontWeight.SemiBold) }
            )
        },
        floatingActionButton = {
            if (!isKeyInvalidated && biometricErrorMessage == null) {
                FloatingActionButton(
                    onClick = onAddClick,
                    containerColor = Color(0xFF558B2F),
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Neuer Eintrag")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Hinweis, falls am Gerät keine Biometrie eingerichtet ist (P9)
            if (biometricErrorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Text(
                        text = biometricErrorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Screen 6: Neuer Fingerabdruck am Gerät -> Schlüssel ungültig
            if (isKeyInvalidated) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDECEA)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Passwörter nicht mehr lesbar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB71C1C)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Am Gerät wurde ein neuer Fingerabdruck eingerichtet. Der Schlüssel ist dadurch ungültig, die gespeicherten Passwörter sind verloren.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4A1515)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onResetClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF558B2F)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Neu beginnen", fontWeight = FontWeight.SemiBold)
                }
            } else if (entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Noch keine Einträge vorhanden.\nTippe auf +, um ein Passwort zu speichern.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Screen 1: Liste aller Einträge (nur Titel & Benutzername)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    LazyColumn {
                        items(entries, key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEntryClick(entry) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = entry.username.ifBlank { "–" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (entry != entries.last()) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PasswordListScreenPreview() {
    PasswordListScreen(
        entries = sampleEntries,
        isKeyInvalidated = false,
        biometricErrorMessage = null,
        onAddClick = {},
        onEntryClick = {},
        onResetClick = {}
    )
}