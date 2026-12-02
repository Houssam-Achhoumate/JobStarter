package com.example.jobstarter.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.jobstarter.model.Offre
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun Page(titre: String, sousTitre: String = "", contenu: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(titre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (sousTitre.isNotBlank()) Text(sousTitre, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        contenu()
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun Champ(libelle: String, valeur: String, modifier: Modifier = Modifier, lignes: Int = 1, changement: (String) -> Unit) {
    OutlinedTextField(value = valeur, onValueChange = changement, label = { Text(libelle) }, modifier = modifier.fillMaxWidth(), minLines = lignes, singleLine = lignes == 1)
}

@Composable
fun Choix(libelle: String, valeur: String, options: List<String>, changement: (String) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    Column {
        Text(libelle, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { ouvert = true }, modifier = Modifier.fillMaxWidth()) {
                Text(valeur, modifier = Modifier.weight(1f)); Text("⌄")
            }
            DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
                for (option in options) DropdownMenuItem(text = { Text(option) }, onClick = { changement(option); ouvert = false })
            }
        }
    }
}

@Composable
fun Information(texte: String, erreur: Boolean = false) {
    Surface(color = if (erreur) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Text(texte, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Carte(contenu: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = contenu)
    }
}

@Composable
fun CarteOffre(offre: Offre, ouvrir: () -> Unit) {
    Card(onClick = ouvrir, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (offre.demonstration) Text("DÉMONSTRATION · OFFRE FICTIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(offre.titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(offre.entreprise, style = MaterialTheme.typography.bodyMedium)
            Text("${offre.localisation} · ${offre.typeContrat}", style = MaterialTheme.typography.bodySmall)
            Text(offre.domaine, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

fun dateLisible(date: Long): String = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE))
fun heureLisible(date: Long): String = Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE))
fun debutJour(date: LocalDate): Long = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun choisirDate(context: Context, date: LocalDate, apres: (LocalDate) -> Unit) {
    DatePickerDialog(context, { _, annee, mois, jour -> apres(LocalDate.of(annee, mois + 1, jour)) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
}
fun choisirHeure(context: Context, heure: LocalTime, apres: (LocalTime) -> Unit) {
    TimePickerDialog(context, { _, h, m -> apres(LocalTime.of(h, m)) }, heure.hour, heure.minute, true).show()
}
fun ouvrirLien(context: Context, lien: String) {
    val uri = Uri.parse(lien)
    if (uri.scheme != "https" && uri.scheme != "http") { Toast.makeText(context, "Lien non disponible.", Toast.LENGTH_SHORT).show(); return }
    try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    catch (_: ActivityNotFoundException) { Toast.makeText(context, "Aucun navigateur disponible.", Toast.LENGTH_SHORT).show() }
}
fun ouvrirCV(context: Context, uri: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
    catch (_: ActivityNotFoundException) { Toast.makeText(context, "Installez une application capable d'ouvrir les PDF.", Toast.LENGTH_LONG).show() }
    catch (_: Exception) { Toast.makeText(context, "Ce document n'est plus accessible. Importez une nouvelle version.", Toast.LENGTH_LONG).show() }
}
