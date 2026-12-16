@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.mallmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mallmap.data.*

private val GENDERS = listOf("laki-laki" to "Laki-laki", "perempuan" to "Perempuan")
private val ROLES = listOf("admin" to "Admin", "superadmin" to "Superadmin")

fun roleLabel(role: String): String = ROLES.firstOrNull { it.first == role }?.second ?: role

@Composable
private fun Choices(label: String, options: List<Pair<String, String>>, value: String, enabled: Boolean = true, onPick: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MapsColors.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (key, text) ->
                FilterChip(
                    selected = value == key, enabled = enabled, onClick = { onPick(key) },
                    label = { Text(text) }, colors = blueChips(),
                )
            }
        }
    }
}

// ======================= Footer akun di menu samping =======================
@Composable
fun AccountFooter(onLogin: () -> Unit, onLogout: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val user = Repo.user

    HorizontalDivider(color = MapsColors.Line)
    if (user == null) {
        NavigationDrawerItem(label = { Text("Masuk") }, selected = false, onClick = onLogin)
    } else {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(user.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(roleLabel(user.role), style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
            }
            Box {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable { menu = true },
                    contentAlignment = Alignment.Center,
                ) { MoreIcon(MapsColors.Muted) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Logout", color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; confirm = true },
                    )
                }
            }
        }
    }
    if (confirm) ConfirmDialog(
        "Logout?", "Anda akan keluar dari akun ini.", confirmLabel = "Logout",
        onDismiss = { confirm = false },
    ) { confirm = false; onLogout() }
}

// ======================= Kelola pengguna (superadmin) =======================
@Composable
fun AdminUsersScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var form by remember { mutableStateOf<UserReq?>(null) }
    var toDelete by remember { mutableStateOf<User?>(null) }
    LaunchedEffect(Unit) { Repo.loadUsers() }
    val shown = Repo.users.filter { "${it.name} ${it.email} ${it.role}".contains(query.trim(), ignoreCase = true) }

    AppScaffold(
        "Kelola Pengguna", onBack,
        fab = {
            FloatingActionButton(
                onClick = { form = UserReq(0, "", "", "admin", "") },
                containerColor = MapsColors.Blue, contentColor = Color.White, shape = CircleShape,
            ) { GlyphIcon(Glyph.Plus, Color.White) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MapsColors.Canvas)) {
            Box(Modifier.fillMaxWidth().background(HeaderBrush).padding(12.dp)) {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Cari nama, email, atau role\u2026") }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                        focusedBorderColor = Color.White, unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = MapsColors.Ink, unfocusedTextColor = MapsColors.Ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shown, key = { it.id }) { u ->
                    val self = u.id == Repo.user?.id
                    Card(
                        Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(u.name + if (self) " (Anda)" else "", fontWeight = FontWeight.Bold)
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = MapsColors.Muted)
                                Text(
                                    listOfNotNull(roleLabel(u.role), GENDERS.firstOrNull { it.first == u.gender }?.second)
                                        .joinToString(" \u00B7 "),
                                    style = MaterialTheme.typography.labelMedium, color = MapsColors.Blue,
                                )
                            }
                            val edit = { form = UserReq(u.id, u.name, u.gender, u.role, u.email) }
                            if (self) TextButton(onClick = edit) { Text("Ubah / sandi") }
                            else EditDeleteMenu("Ubah pengguna", "Hapus pengguna", edit, { toDelete = u })
                        }
                    }
                }
            }
        }
    }

    form?.let { initial ->
        UserFormDialog(initial, onDismiss = { form = null }) { Repo.saveUser(it); form = null }
    }
    toDelete?.let { u ->
        ConfirmDialog("Hapus pengguna?", "Akun ${u.name} (${u.email}) akan dihapus.", onDismiss = { toDelete = null }) {
            Repo.deleteUser(u.id); toDelete = null
        }
    }
}

@Composable
private fun UserFormDialog(initial: UserReq, onDismiss: () -> Unit, onSave: (UserReq) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var gender by remember { mutableStateOf(initial.gender) }
    // hanya ada satu superadmin (akun sendiri); akun lain selalu admin
    val role = if (initial.id != 0 && initial.id == Repo.user?.id) "superadmin" else "admin"
    var email by remember { mutableStateOf(initial.email) }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val isNew = initial.id == 0

    FormDialog(if (isNew) "Tambah pengguna" else "Ubah pengguna", error, onDismiss, onSave = {
        error = when {
            name.isBlank() -> "Nama wajib diisi"
            gender.isEmpty() -> "Pilih jenis kelamin"
            else -> validateEmail(email) ?: if (isNew || pass.isNotEmpty()) validatePassword(pass) else null
        }
        if (error == null) onSave(initial.copy(name = name.trim(), gender = gender, role = role, email = email.trim(), password = pass))
    }) {
        OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Choices("Jenis kelamin", GENDERS, gender) { gender = it }
        Text("Role: ${roleLabel(role)}", style = MaterialTheme.typography.labelLarge, color = MapsColors.Blue)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            pass, { pass = it }, label = { Text(if (isNew) "Kata sandi" else "Kata sandi baru (opsional)") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
        )
    }
}
