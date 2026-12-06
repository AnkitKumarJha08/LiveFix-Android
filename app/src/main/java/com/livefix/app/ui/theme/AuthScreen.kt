package com.livefix.app.ui.theme

import android.util.Patterns
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livefix.app.data.SessionManager
import com.livefix.app.model.AuthRequest
import com.livefix.app.network.RetrofitClient
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    sessionManager: SessionManager,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRegisterMode by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("citizen") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val isEmailValid = remember(email) {
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    }
    val isPhoneValid = remember(phone) {
        phone.length == 10 && phone.all { it.isDigit() }
    }

    // Subtle breathing animation for the logo & live status dot
    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoPulse"
    )
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotPulse"
    )

    // Admin is available ONLY in Login mode, never in Registration mode
    val availableRoles = if (isRegisterMode) {
        listOf(
            RoleOption("citizen", "Citizen", "Report issues", Icons.Default.Person),
            RoleOption("worker", "Worker", "Field tasks", Icons.Default.Build)
        )
    } else {
        listOf(
            RoleOption("citizen", "Citizen", "Resident", Icons.Default.Person),
            RoleOption("worker", "Worker", "Field crew", Icons.Default.Build),
            RoleOption("admin", "Admin", "Control", Icons.Default.AdminPanelSettings)
        )
    }

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A192F),
            Color(0xFF0F3D82),
            Color(0xFF0284C7)
        )
    )
    val buttonGradient = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF0F62FE),
            Color(0xFF0284C7),
            Color(0xFF0D9488)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
            .verticalScroll(rememberScrollState())
    ) {
        // 1. Curved Smart-City Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(heroGradient)
                .padding(top = 42.dp, bottom = 58.dp, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            // Decorative translucent background circles
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 60.dp, y = (-50).dp)
                    .background(Color.White.copy(alpha = 0.06f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-40).dp, y = 30.dp)
                    .background(Color(0xFF2DD4BF).copy(alpha = 0.10f), CircleShape)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Live Pill Badge
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF34D399).copy(alpha = dotAlpha), CircleShape)
                        )
                        Text(
                            text = "SMART CITY CIVIC PORTAL",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Glowing Animated Logo Badge
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .scale(logoScale)
                        .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocationCity,
                                contentDescription = "LiveFix Logo",
                                tint = Color(0xFF0F62FE),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "LiveFix",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Real-Time Civic Issue Reporting & Resolution",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 2. Overlapping Elevated Auth Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .offset(y = (-34).dp)
                .shadow(16.dp, RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Custom Pill Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(4.dp)
                ) {
                    val tabs = listOf(false to "Sign In", true to "New User Register")
                    tabs.forEach { (tabIsRegister, tabTitle) ->
                        val active = isRegisterMode == tabIsRegister
                        val bgColor by animateColorAsState(
                            targetValue = if (active) Color.White else Color.Transparent,
                            label = "tabBg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(bgColor)
                                .clickable {
                                    isRegisterMode = tabIsRegister
                                    if (tabIsRegister && selectedRole == "admin") {
                                        selectedRole = "citizen"
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (active) Color(0xFF0F62FE) else Color(0xFF64748B)
                            )
                        }
                    }
                }

                // Role Cards Section
                Text(
                    text = if (isRegisterMode) "Choose Account Type" else "Select Portal Access",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    availableRoles.forEach { roleItem ->
                        val isSelected = selectedRole == roleItem.key
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) Color(0xFF0F62FE) else Color(0xFFE2E8F0),
                            label = "roleBorder"
                        )
                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            label = "roleContainer"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedRole = roleItem.key },
                            shape = RoundedCornerShape(14.dp),
                            color = containerColor,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            if (isSelected) Color(0xFF0F62FE) else Color(0xFFE2E8F0),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = roleItem.icon,
                                        contentDescription = roleItem.title,
                                        tint = if (isSelected) Color.White else Color(0xFF475569),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = roleItem.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFF0F62FE) else Color(0xFF1E293B)
                                )
                                Text(
                                    text = roleItem.subtitle,
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }

                // Animated Registration Extra Fields (Full Name + 10-Digit Mobile)
                AnimatedVisibility(
                    visible = isRegisterMode,
                    enter = expandVertically(tween(260)) + fadeIn(),
                    exit = shrinkVertically(tween(200)) + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name *") },
                            placeholder = { Text("Ankit Kumar") },
                            leadingIcon = {
                                Icon(Icons.Default.Badge, contentDescription = null, tint = Color(0xFF0F62FE))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = cleanTextFieldColors()
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { input ->
                                phone = input.filter { it.isDigit() }.take(10)
                            },
                            label = { Text("10-Digit Mobile Number *") },
                            placeholder = { Text("9876543210") },
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF0F62FE))
                            },
                            trailingIcon = {
                                Surface(
                                    color = if (isPhoneValid) Color(0xFFD1FAE5) else Color(0xFFF1F5F9),
                                    shape = CircleShape,
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "${phone.length}/10",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPhoneValid) Color(0xFF059669) else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            },
                            isError = phone.isNotEmpty() && !isPhoneValid,
                            supportingText = {
                                if (phone.isNotEmpty() && !isPhoneValid) {
                                    Text("Enter all 10 digits of your mobile number")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = cleanTextFieldColors()
                        )
                    }
                }

                // Email Field
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address *") },
                    placeholder = { Text("name@example.com") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF0F62FE))
                    },
                    trailingIcon = {
                        if (isEmailValid) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Valid Email",
                                tint = Color(0xFF10B981)
                            )
                        }
                    },
                    isError = email.isNotEmpty() && !isEmailValid,
                    supportingText = {
                        if (email.isNotEmpty() && !isEmailValid) {
                            Text("Please enter a valid email address")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = cleanTextFieldColors()
                )

                // Password Field
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password *") },
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF0F62FE))
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password",
                                tint = Color(0xFF64748B)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = cleanTextFieldColors()
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Gradient Submit Button
                Button(
                    onClick = {
                        if (!isEmailValid) {
                            Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (password.length < 4) {
                            Toast.makeText(context, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (isRegisterMode) {
                            if (name.isBlank()) {
                                Toast.makeText(context, "Please enter your full name", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (!isPhoneValid) {
                                Toast.makeText(context, "Mobile number must be exactly 10 digits", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                        }

                        isLoading = true
                        scope.launch {
                            try {
                                val res = if (isRegisterMode) {
                                    RetrofitClient.api.register(
                                        AuthRequest(
                                            name = name.trim(),
                                            email = email.trim(),
                                            phone = phone,
                                            password = password,
                                            role = selectedRole
                                        )
                                    )
                                } else {
                                    RetrofitClient.api.login(
                                        AuthRequest(
                                            email = email.trim(),
                                            password = password,
                                            role = selectedRole
                                        )
                                    )
                                }
                                sessionManager.saveSession(res)
                                Toast.makeText(
                                    context,
                                    "Welcome ${res.user_name} (${res.role.uppercase()})!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onAuthSuccess()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Auth failed: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isLoading,
                    contentPadding = PaddingValues(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(buttonGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isRegisterMode)
                                        "Create ${selectedRole.replaceFirstChar { it.uppercase() }} Account"
                                    else
                                        "Continue as ${selectedRole.replaceFirstChar { it.uppercase() }}",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Footer Security & System Note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-18).dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = Color(0xFF0D9488),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Verified Municipal Network • End-to-End Live Sync",
                fontSize = 11.sp,
                color = Color(0xFF64748B),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private data class RoleOption(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun cleanTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF0F62FE),
    unfocusedBorderColor = Color(0xFFCBD5E1),
    focusedContainerColor = Color(0xFFF8FAFC),
    unfocusedContainerColor = Color(0xFFF8FAFC),
    focusedTextColor = Color(0xFF0F172A),
    unfocusedTextColor = Color(0xFF0F172A)
)