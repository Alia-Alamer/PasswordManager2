package com.example.passwordmanager2.ui

data class PasswordListItem(
    val id: String,
    val title: String,
    val username: String
)

val sampleEntries = listOf(
    PasswordListItem("1", "GitHub", "mhuber"),
    PasswordListItem("2", "Moodle FH", "maria.huber"),
    PasswordListItem("3", "WLAN Zuhause", "")
)