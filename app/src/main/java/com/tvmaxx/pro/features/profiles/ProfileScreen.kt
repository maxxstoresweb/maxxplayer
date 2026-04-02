package com.tvmaxx.pro.features.profiles

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.tvmaxx.pro.core.utils.SessionManager
import com.tvmaxx.pro.database.entities.ProfileEntity
import com.tvmaxx.pro.ui.theme.*

// ── Preset avatars (igual ao Profiles.tsx) ────────────────────────────────────
private data class PresetAvatar(val id: String, val name: String, val imageUrl: String)

private val PRESET_AVATARS = listOf(
    PresetAvatar("admin", "ADMIN VIP",   "https://i.postimg.cc/gXsBTzjg/3avatarhomem.png"),
    PresetAvatar("kids",  "KIDS FUN",    "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png"),
    PresetAvatar("fam",   "FAMÍLIA",     "https://i.postimg.cc/47PFSfnC/5avatarmulher.png"),
    PresetAvatar("guest", "CONVIDADO",   "https://i.postimg.cc/CB76Qh5P/2avatarhomem.png"),
)

@Composable
fun ProfileScreen(
    onProfileSelected: () -> Unit,
    onLogout: (() -> Unit)? = null
) {
    val viewModel: ProfileViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val dbProfiles by viewModel.profiles.collectAsState()
    val selectedId  by viewModel.selectedProfileId.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    // Mistura perfis DB com os presets — presets aparecem se DB estiver vazio
    val allProfiles: List<ProfileEntry> = remember(dbProfiles) {
        if (dbProfiles.isEmpty()) {
            PRESET_AVATARS.map { p ->
                ProfileEntry(id = p.id.hashCode(), name = p.name, avatarUrl = p.imageUrl, isPreset = true, presetId = p.id)
            }
        } else {
            dbProfiles.map { e ->
                ProfileEntry(id = e.id, name = e.name, avatarUrl = e.avatarUrl, isPreset = false, presetId = null)
            }
        }
    }

    // Info da conta (do SessionManager)
    val username = SessionManager.getUser() ?: "Convidado"
    val serverUrl = SessionManager.getUrl() ?: ""

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // ── Glow animado background ────────────────────────────────────────────
        GlowBackground()

        // ── Layout principal ───────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = NeonMaxxOrange,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "PAINEL DO ASSINANTE",
                        color = Color.Black,
                        fontSize = 11.sp, // Aumentado para melhor leitura em TV
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row {
                    Text(
                        text = "GERENCIE SUA ",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "EXPERIÊNCIA",
                        color = NeonMaxxOrange,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // ── 2 colunas: Perfis | Dashboard ────────────────────────────────
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // ── COLUNA ESQUERDA: Lista de perfis ─────────────────────────
                Box(
                    modifier = Modifier
                        .weight(4f)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(40.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(40.dp))
                        .padding(24.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "PERFIS DISPONÍVEIS",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 10.sp, // Aumentado
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 3.sp
                        )
                        Spacer(Modifier.height(16.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f), // AQUI: Previne o corte, ocupa só o espaço que sobra
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp) // Espaço seguro para o final da rolagem
                        ) {
                            items(allProfiles) { profile ->
                                ProfileListItem(
                                    profile  = profile,
                                    isSelected = selectedId == profile.id || (selectedId == -1 && allProfiles.firstOrNull()?.id == profile.id),
                                    onClick  = {
                                        if (profile.isPreset) {
                                            // salva como perfil ativo via session
                                            SessionManager.saveActiveProfile(profile.id, profile.name, profile.avatarUrl)
                                            viewModel.selectProfileById(profile.id, profile.name, profile.avatarUrl)
                                        } else {
                                            val entity = dbProfiles.find { it.id == profile.id }
                                            entity?.let { viewModel.selectProfile(it) }
                                        }
                                        onProfileSelected()
                                    }
                                )
                            }

                            // Botão Adicionar
                            item {
                                AddProfileListButton(onClick = { showAddDialog = true })
                            }
                        }
                    }
                }

                // ── COLUNA DIREITA: Dashboard da Conta ───────────────────────
                Box(
                    modifier = Modifier
                        .weight(8f)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(50.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50.dp))
                        .padding(40.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Título
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Row {
                                    Text("MINHA ", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                                    Text("CONTA", color = NeonMaxxOrange, fontSize = 30.sp, fontWeight = FontWeight.Black)
                                }
                                Text(
                                    text = "STATUS DA ASSINATURA E DADOS",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 10.sp, // Aumentado
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 2.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(NeonMaxxOrange, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.Black, modifier = Modifier.size(28.dp))
                            }
                        }

                        Spacer(Modifier.height(28.dp))

                        // Cards de info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Login
                            InfoCard(
                                modifier = Modifier.weight(1f),
                                icon   = Icons.Default.Settings,
                                label  = "LOGIN DE USUÁRIO",
                                value  = username
                            )
                            // Plano
                            InfoCard(
                                modifier   = Modifier.weight(1f),
                                icon       = Icons.Default.Star,
                                label      = "PLANO ATIVO",
                                value      = "MAXX PREMIUM VIP",
                                accentColor = NeonMaxxOrange
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Validade (full width)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(30.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(30.dp))
                                .padding(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.DateRange, contentDescription = null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("VALIDADE DA ASSINATURA", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text("ACESSO ILIMITADO", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                                }
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF16a34a).copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                            .border(1.dp, Color(0xFF16a34a).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 22.dp, vertical = 12.dp)
                                    ) {
                                        Text("STATUS: ATIVO", color = Color(0xFF4ade80), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                                    }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // Botões
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Acessar
                            val btnFocused = remember { mutableStateOf(false) }
                                Button(
                                    onClick = onProfileSelected,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp) // Um pouco mais alto
                                        .onFocusChanged { btnFocused.value = it.isFocused },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonMaxxOrange),
                                    shape = RoundedCornerShape(30.dp)
                                ) {
                                    Text("ACESSAR APLICATIVO", color = Color.Black, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, fontSize = 15.sp)
                                }

                            // Sair
                            if (onLogout != null) {
                                OutlinedButton(
                                    onClick = onLogout,
                                    modifier = Modifier.height(56.dp).width(80.dp),
                                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red.copy(alpha = 0.8f)),
                                    border   = androidx.compose.foundation.BorderStroke(1.dp, Color.Red.copy(alpha = 0.3f)),
                                    shape    = RoundedCornerShape(28.dp)
                                ) {
                                    Icon(Icons.Default.ExitToApp, contentDescription = "Sair", modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Footer de segurança
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White.copy(alpha = 0.1f), modifier = Modifier.size(10.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "CONEXÃO PROTEGIDA POR TV MAXX MOVE ENCRYPTION PIPELINE",
                color = Color.White.copy(alpha = 0.1f),
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
        }
    }

    // Dialog de adicionar perfil
    if (showAddDialog) {
        AddProfileDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, avatar ->
                viewModel.addProfile(name, avatar)
                showAddDialog = false
            }
        )
    }
}

// ── Glow Background ────────────────────────────────────────────────────────────
@Composable
private fun GlowBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue  = 0.25f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .size(700.dp)
                .align(Alignment.TopStart)
                .offset(x = (-200).dp, y = (-200).dp)
                .background(Brush.radialGradient(listOf(NeonMaxxOrange.copy(alpha = pulse), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .size(500.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 150.dp, y = 150.dp)
                .background(Brush.radialGradient(listOf(NeonMaxxOrange.copy(alpha = pulse * 0.5f), Color.Transparent)))
        )
    }
}

// ── ProfileEntry (unifica DB + Presets) ───────────────────────────────────────
data class ProfileEntry(
    val id: Int,
    val name: String,
    val avatarUrl: String?,
    val isPreset: Boolean,
    val presetId: String?
)

// ── ProfileListItem (linha horizontal como no Profiles.tsx) ───────────────────
@Composable
private fun ProfileListItem(
    profile: ProfileEntry,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused || isSelected) 1.02f else 1.0f)

    val alpha = if (isSelected || isFocused) 1f else 0.65f
    val bg = if (isSelected) NeonMaxxOrange else Color.White.copy(alpha = 0.05f)
    val borderColor = if (isSelected) NeonMaxxOrange else Color.Transparent
    val textColor = if (isSelected) Color.Black else Color.White.copy(alpha = alpha)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .background(bg, RoundedCornerShape(24.dp))
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SecondaryBackground)
                .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape)
        ) {
            if (profile.avatarUrl != null) {
                AsyncImage(
                    model = profile.avatarUrl,
                    contentDescription = profile.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(28.dp))
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            if (isSelected) {
                Text("SELECIONADO", color = Color.Black.copy(alpha = 0.7f), fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
        }

        if (isSelected) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
        }
    }
}

// ── Add Profile Button (lista) ─────────────────────────────────────────────────
@Composable
private fun AddProfileListButton(onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .border(1.dp, if (isFocused) Color.White.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text("ADICIONAR PERFIL", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

// ── Info Card ─────────────────────────────────────────────────────────────────
@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color = Color.White.copy(alpha = 0.3f)
) {
    Box(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(30.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(30.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, color = accentColor, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

// ── Avatares disponíveis para seleção ─────────────────────────────────────────
private val ALL_AVATARS = listOf(
    // Avatares personalizados do usuário
    "https://i.postimg.cc/XGLDzjq2/1avatarmulher.png",
    "https://i.postimg.cc/CB76Qh5P/2avatarhomem.png",
    "https://i.postimg.cc/gXsBTzjg/3avatarhomem.png",
    "https://i.postimg.cc/HczPhYnB/4avatarhomem.png",
    "https://i.postimg.cc/47PFSfnC/5avatarmulher.png",
    "https://i.postimg.cc/phC16Wyb/6avatarmulher.png",
    "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png",
    "https://i.postimg.cc/qhwZ5JgH/8avatarmenina.png",
    "https://i.postimg.cc/V0NHyxb1/9avatarmenina.png",
    // Avatares padrão
    "https://images.unsplash.com/photo-1535378437327-b71494669e9d?q=80&w=400&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1559453253-12822987624c?q=80&w=400&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=400&auto=format&fit=crop",
    "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?q=80&w=400&auto=format&fit=crop"
)

// ── Add Profile Dialog ────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .width(560.dp)
                .background(SecondaryBackground, RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
                .padding(32.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Título
                Text(
                    "NOVO PERFIL",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(24.dp))

                // Preview do avatar selecionado + campo de nome
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Preview do avatar
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(
                                2.dp,
                                if (selectedAvatar != null) NeonMaxxOrange else Color.White.copy(alpha = 0.2f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedAvatar != null) {
                            AsyncImage(
                                model = selectedAvatar,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    // Campo de nome
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome do Perfil") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonMaxxOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedLabelColor = NeonMaxxOrange,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f)
                        )
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Label da grade
                Text(
                    "ESCOLHA SEU AVATAR",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                // Grade de avatares
                val rows = ALL_AVATARS.chunked(5)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowAvatars ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowAvatars.forEach { avatarUrl ->
                                val isSelected = selectedAvatar == avatarUrl
                                var isFocused by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 3.dp else if (isFocused) 2.dp else 1.dp,
                                            color = if (isSelected) NeonMaxxOrange
                                                    else if (isFocused) NeonMaxxOrange.copy(alpha = 0.6f)
                                                    else Color.White.copy(alpha = 0.15f),
                                            shape = CircleShape
                                        )
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .focusable()
                                        .clickable { selectedAvatar = avatarUrl }
                                ) {
                                    AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    // Overlay laranja quando selecionado
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(NeonMaxxOrange.copy(alpha = 0.25f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = NeonMaxxOrange,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                // Botão criar
                Button(
                    onClick = {
                        if (name.isNotBlank()) onConfirm(name, selectedAvatar)
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonMaxxOrange,
                        disabledContainerColor = NeonMaxxOrange.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("CRIAR PERFIL", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                }

                TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                    Text("CANCELAR", color = Color.White.copy(alpha = 0.5f))
                }
            }
        }
    }
}
