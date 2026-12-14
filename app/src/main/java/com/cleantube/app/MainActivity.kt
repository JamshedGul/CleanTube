package com.cleantube.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cleantube.app.model.PlaylistItem
import com.cleantube.app.model.VideoItem
import com.cleantube.app.ui.CleanYouTubePlayer
import com.cleantube.app.ui.SaveToPlaylistSheet

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CleanTubeApp()
            }
        }
    }
}

@Composable
fun CleanTubeApp() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    val sampleVideos = remember {
        listOf(
            VideoItem("dQw4w9WgXcQ", "Sample Long Video - Clean Playback", "Tech Channel", isShort = false),
            VideoItem("jNQXAC9IVRw", "Me at the zoo (Classic)", "jawed", isShort = false),
            VideoItem("aqz-KE-bpKQ", "Big Buck Bunny 60fps", "Blender Foundation", isShort = true)
        )
    }

    // Sample 50+ playlists to demonstrate instant search + multi-select
    val playlists = remember {
        (1..50).map { i ->
            PlaylistItem(
                id = "pl_$i",
                title = when (i) {
                    1 -> "Watch Later"
                    2 -> "Favorites"
                    3 -> "Coding & Android"
                    4 -> "Music Mix"
                    5 -> "Tech Reviews"
                    else -> "Custom Playlist #$i"
                },
                videoCount = (i * 3) % 45,
                isPrivate = i % 2 == 0
            )
        }
    }

    var currentVideo by remember { mutableStateOf(sampleVideos.first()) }
    var showSaveSheet by remember { mutableStateOf(false) }
    val savedMap = remember { mutableStateMapOf<String, Set<String>>() }

    // Search states: "none", "channel", or "global"
    var searchMode by remember { mutableStateOf("none") }
    var searchQuery by remember { mutableStateOf("") }

    val displayedVideos = remember(searchMode, searchQuery, currentVideo, sampleVideos) {
        when (searchMode) {
            "channel" -> sampleVideos.filter {
                it.channel == currentVideo.channel &&
                    (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true))
            }
            "global" -> if (searchQuery.isBlank()) sampleVideos else sampleVideos.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.channel.contains(searchQuery, ignoreCase = true)
            }
            else -> sampleVideos
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        if (!isLandscape) {
            // Top Bar with 2 separate Search Icons: Channel Search & Global YouTube Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CleanTube",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    IconButton(onClick = {
                        searchMode = if (searchMode == "channel") "none" else "channel"
                        searchQuery = ""
                    }) {
                        Icon(
                            Icons.Default.PersonSearch,
                            contentDescription = "Search current channel",
                            tint = if (searchMode == "channel") Color(0xFF3EA6FF) else Color.White
                        )
                    }
                    IconButton(onClick = {
                        searchMode = if (searchMode == "global") "none" else "global"
                        searchQuery = ""
                    }) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search whole YouTube",
                            tint = if (searchMode == "global") Color(0xFF3EA6FF) else Color.White
                        )
                    }
                }
            }

            if (searchMode != "none") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (searchMode == "channel") "Search in ${currentVideo.channel}..."
                            else "Search all YouTube...",
                            color = Color.Gray
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            searchMode = "none"
                            searchQuery = ""
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", tint = Color.Gray)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF3EA6FF),
                        unfocusedBorderColor = Color(0xFF3A3A3A)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Video Player (takes full screen in landscape with brightness/volume gestures)
        CleanYouTubePlayer(videoId = currentVideo.id)

        if (!isLandscape) {
            // Video Info + Save Button
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = currentVideo.title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${currentVideo.channel} • ${if (currentVideo.isShort) "Short" else "Video"}",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { showSaveSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF272727)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    val count = savedMap[currentVideo.id]?.size ?: 0
                    Text(
                        text = if (count > 0) "Saved ($count)" else "Save to Playlists",
                        color = Color.White
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF272727))

            // Up Next List
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(displayedVideos) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { currentVideo = video }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (video.id == currentVideo.id) Color(0xFF3EA6FF) else Color.Gray
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = video.title,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = video.channel,
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveSheet) {
        SaveToPlaylistSheet(
            playlists = playlists,
            initialSelectedIds = savedMap[currentVideo.id] ?: emptySet(),
            onDismiss = { showSaveSheet = false },
            onSaveSelected = { selected ->
                savedMap[currentVideo.id] = selected
                showSaveSheet = false
                Toast.makeText(
                    context,
                    "Saved to ${selected.size} playlist(s)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}
