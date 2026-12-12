package com.baphomet.aplicacionv2.vista

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.baphomet.aplicacionv2.controlador.ControladorMazos

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaEditarMazo(controladorMazos: ControladorMazos) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editar Mazo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controladorMazos.cancelarEdicionMazo() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Configuración del mazo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = controladorMazos.editarNombreInput,
                onValueChange = { controladorMazos.onEditarNombreChange(it) },
                label = { Text("Nombre del mazo (máx. 25 caracteres)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = controladorMazos.editarLimiteNuevasInput,
                onValueChange = { controladorMazos.onEditarLimiteNuevasChange(it) },
                label = { Text("Límite de tarjetas nuevas por día (0 - 20)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = controladorMazos.editarLimiteRepasosInput,
                onValueChange = { controladorMazos.onEditarLimiteRepasosChange(it) },
                label = { Text("Límite diario de repasos (100 - 130)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (controladorMazos.errorEdicionMazo != null) {
                Text(
                    text = controladorMazos.errorEdicionMazo!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { controladorMazos.cancelarEdicionMazo() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }

                Button(
                    onClick = { controladorMazos.guardarEdicionMazo() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Guardar cambios")
                }
            }
        }
    }
}