package com.robin.vozcontrol

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { Pantalla() }
        }
    }
}

@Composable
fun Pantalla() {
    val context = LocalContext.current
    val processor = remember { CommandProcessor(context.applicationContext) }

    var estado by remember { mutableStateOf("Toca el botón y habla") }
    var parcial by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf("") }
    val historial = remember { mutableStateListOf<String>() }

    fun ejecutar(texto: String) {
        historial.add(0, "🗣 $texto\n➡ ${processor.procesar(texto)}")
    }

    val listener = remember {
        VoiceListener(context, object : VoiceListener.Callback {
            override fun onEstado(texto: String) { estado = texto }
            override fun onParcial(texto: String) { parcial = texto }
            override fun onFinal(texto: String) { parcial = ""; ejecutar(texto) }
        })
    }
    DisposableEffect(Unit) { onDispose { listener.destroy() } }

    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        if (ok) listener.start() else estado = "Permiso de micrófono denegado"
    }

    fun hablar() {
        val concedido = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (concedido) listener.start() else pedirPermiso.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Voz Control", style = MaterialTheme.typography.headlineMedium)
        Text(estado)
        if (parcial.isNotEmpty()) Text("… $parcial")

        Button(onClick = { hablar() }, modifier = Modifier.fillMaxWidth()) {
            Text("🎤 Hablar")
        }

        // Para probar comandos sin voz
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = manual,
                onValueChange = { manual = it },
                label = { Text("Comando escrito") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (manual.isNotBlank()) { ejecutar(manual); manual = "" }
            }) { Text("Ir") }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(historial) { Text(it) }
        }
    }
}
