package com.cleantube.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cleantube.app.model.PlaylistItem
import com.cleantube.app.ui.SaveToPlaylistSheet
import java.net.URLEncoder
import kotlin.math.roundToInt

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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CleanTubeApp() {
    val context = LocalContext.current
    val activity = context as? Activity
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf("https://m.youtube.com") }

    // Search states: "none", "channel", or "global"
    var searchMode by remember { mutableStateOf("none") }
    var searchQuery by remember { mutableStateOf("") }

    // Save to Playlist sheet state
    var showSaveSheet by remember { mutableStateOf(false) }
    val savedMap = remember { mutableStateMapOf<String, Set<String>>() }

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

    // Gesture HUD state for landscape
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var isBrightnessGesture by remember { mutableStateOf(true) }
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        if (!isLandscape) {
            // Top Bar: Channel Search, Global Search, and Multi-Select Save to Playlist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CleanTube",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    IconButton(onClick = { showSaveSheet = true }) {
                        Icon(
                            Icons.Default.PlaylistAdd,
                            contentDescription = "Save to Playlists",
                            tint = Color(0xFF3EA6FF)
                        )
                    }
                }
            }

            if (searchMode != "none") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                if (searchMode == "channel") "Search in current channel..."
                                else "Search all YouTube...",
                                color = Color.Gray
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                searchMode = "none"
                                searchQuery = ""
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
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
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val encoded = URLEncoder.encode(searchQuery.trim(), "UTF-8")
                            if (encoded.isNotEmpty()) {
                                val targetUrl = if (searchMode == "channel" && currentUrl.contains("/@")) {
                                    val base = currentUrl.substringBefore("?").trimEnd('/')
                                    "$base/search?query=$encoded"
                                } else {
                                    "https://m.youtube.com/results?search_query=$encoded"
                                }
                                webViewRef?.loadUrl(targetUrl)
                                searchMode = "none"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3EA6FF))
                    ) {
                        Text("Go", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Real YouTube WebView + Landscape Gesture Overlays
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                if (url != null) currentUrl = url
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(INJECTED_YT_SCRIPT, null)
                            }
                        }
                        loadUrl("https://m.youtube.com")
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Landscape swipe overlays: Left = Brightness, Right = Volume
            if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = { gestureLabel = null },
                                    onDragCancel = { gestureLabel = null }
                                ) { _, dragAmount ->
                                    isBrightnessGesture = true
                                    val window = activity?.window ?: return@detectVerticalDragGestures
                                    val lp = window.attributes
                                    val current = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                    val next = (current - dragAmount / 600f).coerceIn(0.05f, 1.0f)
                                    lp.screenBrightness = next
                                    window.attributes = lp
                                    gestureLabel = "${(next * 100).roundToInt()}%"
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = { gestureLabel = null },
                                    onDragCancel = { gestureLabel = null }
                                ) { _, dragAmount ->
                                    isBrightnessGesture = false
                                    val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val delta = if (dragAmount < -15f) 1 else if (dragAmount > 15f) -1 else 0
                                    if (delta != 0) {
                                        val nextVol = (currentVol + delta).coerceIn(0, maxVolume)
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                        val pct = ((nextVol.toFloat() / maxVolume) * 100).roundToInt()
                                        gestureLabel = "$pct%"
                                    }
                                }
                            }
                    )
                }
            }

            gestureLabel?.let { label ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isBrightnessGesture) Icons.Default.BrightnessHigh else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = label, color = Color.White, fontSize = 18.sp)
                }
            }
        }
    }

    if (showSaveSheet) {
        SaveToPlaylistSheet(
            playlists = playlists,
            initialSelectedIds = savedMap[currentUrl] ?: emptySet(),
            onDismiss = { showSaveSheet = false },
            onSaveSelected = { selected ->
                savedMap[currentUrl] = selected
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

private const val INJECTED_YT_SCRIPT = """
(function() {
  if (window.__cleanTubeInjected) return;
  window.__cleanTubeInjected = true;

  // 1. Auto-skip & hide ads
  setInterval(() => {
    const skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern');
    if (skipBtn) skipBtn.click();
    document.querySelectorAll('ytm-promoted-sparkles-web-renderer, ytm-ad-slot-renderer, .ad-showing .ytp-ad-module').forEach(el => {
      el.style.display = 'none';
    });
  }, 800);

  // 2. Enhance YouTube's "Save to..." sheet with Search Bar + Multi-select
  const enhanceSaveSheet = () => {
    const sheets = document.querySelectorAll('ytm-bottom-sheet-renderer, tp-yt-paper-dialog, [role="dialog"]');
    sheets.forEach(sheet => {
      if (sheet.dataset.ctEnhanced) return;
      const text = sheet.innerText || '';
      if (!text.includes('Save to') && !text.includes('Watch later')) return;

      sheet.dataset.ctEnhanced = 'true';

      // Create Search Bar
      const searchInput = document.createElement('input');
      searchInput.type = 'text';
      searchInput.placeholder = 'Search playlists...';
      searchInput.style.cssText = 'width:calc(100% - 24px);margin:8px 12px;padding:10px 12px;border-radius:10px;border:1px solid #3ea6ff;background:#121212;color:#fff;font-size:15px;outline:none;box-sizing:border-box;';

      // Create "Save Selected" button
      const saveBtn = document.createElement('button');
      saveBtn.innerText = 'Save Selected (0)';
      saveBtn.style.cssText = 'width:calc(100% - 24px);margin:6px 12px 10px;padding:10px;border-radius:10px;border:none;background:#3ea6ff;color:#000;font-weight:bold;font-size:15px;cursor:pointer;';

      const items = Array.from(sheet.querySelectorAll('ytm-playlist-add-to-option-renderer, ytm-menu-item, [role="menuitem"], [role="option"]'));
      const selectedItems = new Set();

      items.forEach(item => {
        if (item.dataset.ctCheck) return;
        item.dataset.ctCheck = 'true';
        const cb = document.createElement('input');
        cb.type = 'checkbox';
        cb.style.cssText = 'width:20px;height:20px;margin-right:10px;accent-color:#3ea6ff;flex-shrink:0;';
        cb.addEventListener('click', (e) => {
          e.stopPropagation();
          if (cb.checked) selectedItems.add(item);
          else selectedItems.delete(item);
          saveBtn.innerText = 'Save Selected (' + selectedItems.size + ')';
        });
        item.style.display = 'flex';
        item.style.alignItems = 'center';
        item.prepend(cb);
      });

      searchInput.addEventListener('input', () => {
        const q = searchInput.value.toLowerCase();
        items.forEach(item => {
          const label = (item.innerText || '').toLowerCase();
          item.style.display = label.includes(q) ? 'flex' : 'none';
        });
      });

      saveBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        selectedItems.forEach(item => item.click());
      });

      sheet.prepend(saveBtn);
      sheet.prepend(searchInput);
    });
  };

  const observer = new MutationObserver(() => enhanceSaveSheet());
  observer.observe(document.body, { childList: true, subtree: true });
})();
"""
