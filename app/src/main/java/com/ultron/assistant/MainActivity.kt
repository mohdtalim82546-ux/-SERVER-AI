package com.ultron.assistant

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltronApp() }
    }
}

private val http = OkHttpClient.Builder()
    .callTimeout(60, TimeUnit.SECONDS)
    .build()
private val jsonType = "application/json; charset=utf-8".toMediaType()
private const val BASE_URL = BuildConfig.SUPABASE_URL
private const val API_KEY = BuildConfig.SUPABASE_KEY
private const val AI_URL = BuildConfig.AI_FUNCTION_URL

private data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
private fun UltronApp() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accessToken by remember { mutableStateOf<String?>(null) }
    var isSignUp by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Your personal AI companion") }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    val bg = Brush.verticalGradient(
        listOf(Color(0xFF080B18), Color(0xFF10152B), Color(0xFF180D20))
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF405D),
            secondary = Color(0xFF48A9FF),
            background = Color(0xFF080B18),
            surface = Color(0xFF151B30)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(bg).padding(18.dp)
        ) {
            if (accessToken == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ULTRON", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text("AI COMPANION", color = Color(0xFF69B9FF), fontSize = 12.sp, letterSpacing = 4.sp)
                    Spacer(Modifier.height(28.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xCC171D33)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (isSignUp) "Create account" else "Welcome back", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = email, onValueChange = { email = it },
                                label = { Text("Email") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = password, onValueChange = { password = it },
                                label = { Text("Password") }, singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (email.isBlank() || password.length < 6) {
                                        status = "Enter a valid email and password (6+ characters)."
                                    } else {
                                        busy = true
                                        status = "Connecting securely..."
                                        authRequest(email.trim(), password, isSignUp) { token, message ->
                                            accessToken = token
                                            status = message
                                            busy = false
                                            if (token != null) messages.add(ChatMessage("Hello! I am ULTRON. How can I help?", false))
                                        }
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (busy) "Please wait..." else if (isSignUp) "Create account" else "Sign in") }
                            TextButton(onClick = { isSignUp = !isSignUp; status = "Your personal AI companion" }) {
                                Text(if (isSignUp) "Already have an account? Sign in" else "New here? Create account")
                            }
                            Text(status, color = Color(0xFFB8C4DA), fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ULTRON", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                            Text("ONLINE • AI COMPANION", color = Color(0xFF69B9FF), fontSize = 10.sp, letterSpacing = 2.sp)
                        }
                        TextButton(onClick = {
                            accessToken = null
                            messages.clear()
                            status = "Signed out"
                        }) { Text("Sign out", color = Color(0xFFFF7186)) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xAA151B30)),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages) { msg ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (msg.fromUser) Color(0xFF263F70) else Color(0xFF25243A),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Text(msg.text, color = Color.White, modifier = Modifier.padding(12.dp))
                                    }
                                }
                            }
                            if (busy) item { Text("ULTRON is thinking...", color = Color(0xFF75BFFF)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = prompt, onValueChange = { prompt = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message ULTRON...") },
                            maxLines = 4
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                val question = prompt.trim()
                                val token = accessToken
                                if (question.isNotEmpty() && token != null && !busy) {
                                    messages.add(ChatMessage(question, true))
                                    prompt = ""
                                    busy = true
                                    askUltron(token, messages.toList()) { answer ->
                                        messages.add(ChatMessage(answer, false))
                                        busy = false
                                    }
                                }
                            },
                            enabled = prompt.isNotBlank() && !busy
                        ) { Icon(Icons.Default.Send, contentDescription = "Send") }
                    }
                    Text(status, color = Color(0xFF9BA9C4), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

private fun authRequest(
    email: String,
    password: String,
    signUp: Boolean,
    callback: (String?, String) -> Unit
) {
    Thread {
        try {
            val path = if (signUp) "/auth/v1/signup" else "/auth/v1/token?grant_type=password"
            val body = JSONObject().put("email", email).put("password", password)
                .toString().toRequestBody(jsonType)
            val request = Request.Builder()
                .url(BASE_URL + path)
                .addHeader("apikey", API_KEY)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()
            http.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val obj = JSONObject(raw)
                if (response.isSuccessful) {
                    val token = obj.optString("access_token").takeIf { it.isNotBlank() }
                    val message = if (token != null) "Signed in successfully." else
                        "Account created. Check your email if confirmation is enabled, then sign in."
                    runOnMain { callback(token, message) }
                } else {
                    runOnMain { callback(null, obj.optString("msg", obj.optString("message", obj.optString("error_description", "Sign-in failed. Check your details.")))) }
                }
            }
        } catch (e: Exception) {
            runOnMain { callback(null, "Network error: ${e.message ?: "Please try again."}") }
        }
    }.start()
}

private fun askUltron(
    token: String,
    history: List<ChatMessage>,
    callback: (String) -> Unit
) {
    Thread {
        val answer = try {
            val contents = JSONArray()
            history.takeLast(20).forEach { msg ->
                val part = JSONObject().put("text", msg.text)
                val item = JSONObject()
                    .put("role", if (msg.fromUser) "user" else "model")
                    .put("parts", JSONArray().put(part))
                contents.put(item)
            }
            val payload = JSONObject()
                .put("model", "gemini-2.5-flash")
                .put("contents", contents)
            val request = Request.Builder()
                .url(AI_URL)
                .addHeader("apikey", API_KEY)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            http.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val error = runCatching { JSONObject(raw).optString("error", raw) }.getOrDefault(raw)
                    "Request failed (${response.code}): $error"
                } else {
                    val obj = JSONObject(raw)
                    obj.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.takeIf { !it.isNullOrBlank() }
                        ?: "I received an empty response. Please try again."
                }
            }
        } catch (e: Exception) {
            "Connection error: ${e.message ?: "Please try again."}"
        }
        runOnMain { callback(answer) }
    }.start()
}

private fun runOnMain(action: () -> Unit) {
    Handler(Looper.getMainLooper()).post(action)
}
