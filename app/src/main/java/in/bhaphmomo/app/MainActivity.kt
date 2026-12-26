package in.bhaphmomo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

private val Red = Color(0xFFB93624)
private val Cream = Color(0xFFFFF8EF)
private val Ink = Color(0xFF261713)
private val io = Executors.newSingleThreadExecutor()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BhaphApp() }
    }
}

private fun request(path: String, method: String, body: String? = null, token: String? = null): Pair<Int, String> {
    val conn = (URL(BuildConfig.SUPABASE_URL + path).openConnection() as HttpURLConnection)
    try {
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return code to text
    } finally { conn.disconnect() }
}

@Composable
fun BhaphApp() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignup by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Sign in to continue") }
    var role by remember { mutableStateOf<String?>(null) }
    var accessToken by remember { mutableStateOf<String?>(null) }
    val infinite = rememberInfiniteTransition(label = "steam")
    val steamY by infinite.animateFloat(0f, -13f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "steamY")

    MaterialTheme(colorScheme = lightColorScheme(primary = Red, background = Cream, surface = Color.White)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF351710), Color(0xFF8D2D20), Cream)))) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(36.dp))
                Text("♨", color = Color.White, fontSize = 46.sp)
                Text("Bhaph Momo", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("& FOODS", color = Color(0xFFFFD0A8), letterSpacing = 4.sp, fontSize = 12.sp)
                Spacer(Modifier.height(28.dp))
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Text(if (role == null) if (isSignup) "Create account" else "Welcome back" else "Welcome!", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                        if (role == null) {
                            Text("Customer account • Secure sign in", color = Color.Gray, fontSize = 13.sp)
                            if (isSignup) OutlinedTextField(fullName, { fullName = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                            OutlinedTextField(password, { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                            Button(onClick = {
                                if (email.isBlank() || password.length < 6 || (isSignup && fullName.isBlank())) { message = "Enter valid details. Password must be at least 6 characters."; return@Button }
                                busy = true
                                message = "Connecting securely…"
                                io.execute {
                                    try {
                                        val payload = JSONObject().put("email", email.trim()).put("password", password)
                                        if (isSignup) payload.put("data", JSONObject().put("full_name", fullName.trim()))
                                        val path = if (isSignup) "/auth/v1/signup" else "/auth/v1/token?grant_type=password"
                                        val (code, raw) = request(path, "POST", payload.toString())
                                        val obj = JSONObject(raw.ifBlank { "{}" })
                                        if (code !in 200..299) throw Exception(obj.optString("msg", obj.optString("message", obj.optString("error_description", "Sign in failed ($code)"))))
                                        val token = obj.optString("access_token")
                                        val user = obj.optJSONObject("user")
                                        val userId = user?.optString("id").orEmpty()
                                        if (token.isBlank()) throw Exception("Check your email to confirm your account, then sign in.")
                                        val (rc, roleRaw) = request("/rest/v1/user_roles?select=role&user_id=eq.$userId", "GET", token = token)
                                        if (rc !in 200..299) throw Exception("Could not verify account role.")
                                        val rows = org.json.JSONArray(roleRaw)
                                        val assigned = if (rows.length() > 0) rows.getJSONObject(0).optString("role") else "customer"
                                        runOnUiThread {
                                            accessToken = token
                                            role = assigned
                                            message = "Securely signed in"
                                            busy = false
                                        }
                                    } catch (e: Exception) {
                                        runOnUiThread { message = e.message ?: "Something went wrong"; busy = false }
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth().height(50.dp), enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                                Text(if (busy) "Please wait…" else if (isSignup) "Create account" else "Sign in")
                            }
                            TextButton(onClick = { isSignup = !isSignup; message = if (isSignup) "Create a customer account" else "Sign in to continue" }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(if (isSignup) "Already registered? Sign in" else "New customer? Create account")
                            }
                        } else {
                            Text("Signed in as: ${role!!.uppercase()}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Red)
                            when (role) {
                                "admin" -> Text("Admin workspace\nOrder management and store controls will appear here.", color = Ink)
                                "delivery" -> Text("Delivery workspace\nYour assigned deliveries will appear here.", color = Ink)
                                else -> Text("Customer home\nBrowse menu and place orders in the next app release.", color = Ink)
                            }
                            TextButton(onClick = { role = null; accessToken = null; password = ""; message = "Signed out" }) { Text("Sign out") }
                        }
                        Text(message, color = Color(0xFF806F65), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Freshly steamed. Made with love.", color = Color.White, fontSize = 13.sp)
            }
        }
    }
}
