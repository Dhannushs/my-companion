package com.mira.companion

import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import android.util.Base64

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault() }
        val prefs = getSharedPreferences("mira_private", MODE_PRIVATE)
        setContent {
            var name by remember { mutableStateOf(prefs.getString("name", "Mira") ?: "Mira") }
            var persona by remember { mutableStateOf(prefs.getString("persona", "Warm, playful, attentive fictional adult companion.") ?: "") }
            var input by remember { mutableStateOf("") }
            var voice by remember { mutableStateOf(prefs.getBoolean("voice", true)) }
            var ttsEndpoint by remember { mutableStateOf(prefs.getString("tts_endpoint", "") ?: "") }
            var ttsToken by remember { mutableStateOf(prefs.getString("tts_token", "") ?: "") }
            var voiceStatus by remember { mutableStateOf("Tavi · Friendly voice is ready to configure.") }
            var speaking by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val messages = remember {
                mutableStateListOf<Pair<String, String>>().apply {
                    val raw = prefs.getString("messages", "[]") ?: "[]"
                    runCatching {
                        val arr = JSONArray(raw)
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            add(o.optString("role") to o.optString("text"))
                        }
                    }
                    if (isEmpty()) add("Mira" to "Hi! I'm Mira. My Android home is ready. The AI brain is not connected yet.")
                }
            }
            fun save() {
                val arr = JSONArray()
                messages.forEach { (role, text) -> arr.put(JSONObject().put("role", role).put("text", text)) }
                prefs.edit().putString("messages", arr.toString()).putString("name", name)
                    .putString("persona", persona).putBoolean("voice", voice)
                    .putString("tts_endpoint", ttsEndpoint).putString("tts_token", ttsToken).apply()
            }
            suspend fun speakWithTavi(text: String) {
                if (ttsEndpoint.isBlank()) {
                    withContext(Dispatchers.Main) {
                        voiceStatus = "Add your private TTS service URL below to enable Tavi. Using device voice for now."
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mira_fallback")
                    }
                    return
                }
                speaking = true
                voiceStatus = "Generating Tavi's voice…"
                try {
                    val wav = withContext(Dispatchers.IO) {
                        val conn = (URL(ttsEndpoint.trim()).openConnection() as HttpURLConnection)
                        conn.requestMethod = "POST"
                        conn.connectTimeout = 20000
                        conn.readTimeout = 90000
                        conn.doOutput = true
                        conn.setRequestProperty("Content-Type", "application/json")
                        if (ttsToken.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer ${ttsToken.trim()}")
                        val body = JSONObject().put("text", text).toString().toByteArray(Charsets.UTF_8)
                        conn.outputStream.use { it.write(body) }
                        val code = conn.responseCode
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val response = stream.bufferedReader().use { it.readText() }
                        conn.disconnect()
                        if (code !in 200..299) throw IllegalStateException("Voice service error ($code): $response")
                        val encoded = JSONObject(response).getString("audioBase64")
                        Base64.decode(encoded, Base64.DEFAULT)
                    }
                    val file = File(cacheDir, "mira_tavi_reply.wav")
                    file.writeBytes(wav)
                    withContext(Dispatchers.Main) {
                        player?.release()
                        player = MediaPlayer().apply {
                            setDataSource(file.absolutePath)
                            setOnPreparedListener { it.start(); voiceStatus = "Speaking with Tavi · Friendly" }
                            setOnCompletionListener { voiceStatus = "Tavi · Friendly" }
                            setOnErrorListener { _, _, _ -> voiceStatus = "Audio playback failed"; true }
                            prepareAsync()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        voiceStatus = "Tavi unavailable: ${e.message ?: "connection error"}. Using device voice."
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mira_fallback")
                    }
                } finally {
                    speaking = false
                }
            }

            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFD6A6C8), background = Color(0xFF100E14), surface = Color(0xFF211B27))) {
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF34243A), Color(0xFF100E14)))).padding(16.dp)) {
                    Text("♡ $name", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Your private companion · prototype", color = Color.LightGray)
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(110.dp).background(Color(0xFF49384B), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("M", style = MaterialTheme.typography.displayLarge, color = Color(0xFFF0C3D8))
                            Text("Avatar preview · illustration placeholder", color = Color.White)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Conversation", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
                        items(messages) { (role, text) ->
                            Text("$role: $text", Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                .background(Color(0xFF292431), RoundedCornerShape(14.dp)).padding(12.dp), color = Color.White)
                        }
                    }
                    OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), label = { Text("Message") })
                    Button(onClick = {
                        val msg = input.trim()
                        if (msg.isNotEmpty()) {
                            messages.add("You" to msg)
                            val reply = "I'm here. My chat interface and on-device memory are working, but the AI model still needs to be integrated."
                            messages.add(name to reply)
                            input = ""
                            save()
                            if (voice) scope.launch { speakWithTavi(reply) }
                        }
                    }, enabled = !speaking, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text(if (speaking) "Generating voice…" else "Send") }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Voice replies", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(voice, { voice = it; save() })
                        TextButton(onClick = { messages.clear(); save() }) { Text("Clear chat") }
                    }
                    Text(voiceStatus, color = Color(0xFFE5BBD5), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = Color(0xFF55445B))
                    Text("Character settings", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(name, { name = it; save() }, Modifier.fillMaxWidth(), label = { Text("Character name") }, singleLine = true)
                    OutlinedTextField(persona, { persona = it; save() }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("Personality notes") }, minLines = 2)
                    Text("Tavi voice connection", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
                    OutlinedTextField(ttsEndpoint, { ttsEndpoint = it; save() }, Modifier.fillMaxWidth(), label = { Text("Private voice service URL") }, singleLine = true)
                    OutlinedTextField(ttsToken, { ttsToken = it; save() }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("Voice service access token (optional)") }, singleLine = true)
                    Text("Tavi · Friendly uses your private speech service when configured. Until then, Mira falls back to your phone's voice. The AI chat brain is still separate.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }

    override fun onDestroy() {
        player?.release()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
