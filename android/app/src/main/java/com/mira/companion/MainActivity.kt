package com.mira.companion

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
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault() }
        val prefs = getSharedPreferences("mira_private", MODE_PRIVATE)
        setContent {
            var name by remember { mutableStateOf(prefs.getString("name", "Mira") ?: "Mira") }
            var persona by remember { mutableStateOf(prefs.getString("persona", "Warm, playful, attentive fictional adult companion.") ?: "") }
            var input by remember { mutableStateOf("") }
            var voice by remember { mutableStateOf(prefs.getBoolean("voice", true)) }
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
                    if (isEmpty()) add("Mira" to "Hi! I'm Mira. My Android home is ready. The local AI brain is not connected yet.")
                }
            }
            fun save() {
                val arr = JSONArray()
                messages.forEach { (role, text) -> arr.put(JSONObject().put("role", role).put("text", text)) }
                prefs.edit().putString("messages", arr.toString()).putString("name", name)
                    .putString("persona", persona).putBoolean("voice", voice).apply()
            }
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFD6A6C8), background = Color(0xFF100E14), surface = Color(0xFF211B27))) {
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF34243A), Color(0xFF100E14)))).padding(16.dp)) {
                    Text("♡ $name", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Your private companion · prototype", color = Color.LightGray)
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(130.dp).background(Color(0xFF49384B), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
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
                            messages.add(name to "I'm here. My chat interface and on-device memory are working, but the AI model still needs to be integrated.")
                            input = ""
                            save()
                            if (voice) tts?.speak(messages.last().second, TextToSpeech.QUEUE_FLUSH, null, "mira_reply")
                        }
                    }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Send") }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Voice replies", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(voice, { voice = it; save() })
                        TextButton(onClick = { messages.clear(); save() }) { Text("Clear chat") }
                    }
                    HorizontalDivider(color = Color(0xFF55445B))
                    Text("Character settings", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(name, { name = it; save() }, Modifier.fillMaxWidth(), label = { Text("Character name") }, singleLine = true)
                    OutlinedTextField(persona, { persona = it; save() }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("Personality notes") }, minLines = 2)
                    Text("Saved locally on this device. AI model, realistic avatar, voice input, app lock and backup are not included in this first build.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}
