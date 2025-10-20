package edu.pe.misfinanzas.activities

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.pe.misfinanzas.MisFinanzasApp
import edu.pe.misfinanzas.models.Categoria
import edu.pe.misfinanzas.models.CategoriasData
import edu.pe.misfinanzas.models.Gasto
import edu.pe.misfinanzas.ui.theme.MisFinanzasTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class RegistrarGastoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MisFinanzasTheme {
                RegistrarGastoScreen(
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarGastoScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    // Use the single, shared database instance from the Application class.
    val dbHelper = (context.applicationContext as MisFinanzasApp).database

    var monto by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var categoriaSeleccionada by remember { mutableStateOf<Categoria?>(null) }
    var fecha by remember { mutableStateOf(obtenerFechaActual()) }
    var mostrarMenuCategorias by remember { mutableStateOf(false) }
    var mostrarDialogo by remember { mutableStateOf(false) }
    var mensajeDialogo by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // DatePickerDialog
    val calendario = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            fecha = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year)
        },
        calendario.get(Calendar.YEAR),
        calendario.get(Calendar.MONTH),
        calendario.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Registrar Nuevo Gasto") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Campo Monto
            OutlinedTextField(
                value = monto,
                onValueChange = { monto = it },
                label = { Text("Monto") },
                leadingIcon = { Text("$", fontSize = 20.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Campo Fecha
            OutlinedTextField(
                value = fecha,
                onValueChange = { },
                label = { Text("Fecha") },
                trailingIcon = {
                    IconButton(onClick = { datePickerDialog.show() }) {
                        Icon(Icons.Default.DateRange, "Seleccionar fecha")
                    }
                },
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { datePickerDialog.show() }
            )

            // Selector de Categoría
            ExposedDropdownMenuBox(
                expanded = mostrarMenuCategorias,
                onExpandedChange = { mostrarMenuCategorias = it }
            ) {
                OutlinedTextField(
                    value = categoriaSeleccionada?.let {
                        "${it.icono} ${it.nombre} - \$${it.limitesMensual}"
                    } ?: "",
                    onValueChange = { },
                    label = { Text("Categoría") },
                    readOnly = true,
                    trailingIcon = {
                        Icon(Icons.Default.ArrowDropDown, "Expandir")
                    },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = mostrarMenuCategorias,
                    onDismissRequest = { mostrarMenuCategorias = false }
                ) {
                    CategoriasData.TODAS.forEach { categoria ->
                        DropdownMenuItem(
                            text = {
                                Text("${categoria.icono} ${categoria.nombre} - \$${categoria.limitesMensual}")
                            },
                            onClick = {
                                categoriaSeleccionada = categoria
                                mostrarMenuCategorias = false
                            }
                        )
                    }
                }
            }

            // Campo Descripción
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción (Opcional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Botón Guardar
            Button(
                onClick = {
                    val montoDouble = monto.toDoubleOrNull()
                    when {
                        montoDouble == null || montoDouble <= 0 -> {
                            mensajeDialogo = "El monto debe ser mayor a 0"
                            mostrarDialogo = true
                        }
                        categoriaSeleccionada == null -> {
                            mensajeDialogo = "Debe seleccionar una categoría"
                            mostrarDialogo = true
                        }
                        else -> {
                            coroutineScope.launch {
                                val gasto = Gasto(
                                    categoriaId = categoriaSeleccionada!!.id,
                                    monto = montoDouble,
                                    descripcion = descripcion.ifBlank { categoriaSeleccionada!!.nombre },
                                    fecha = fecha
                                )
                                dbHelper.insertarGasto(gasto)

                                val totalMensual = dbHelper.obtenerTotalMensualPorCategoria(
                                    categoriaSeleccionada!!.id
                                )

                                if (totalMensual > categoriaSeleccionada!!.limitesMensual) {
                                    snackbarHostState.showSnackbar(
                                        message = "⚠ Has excedido el límite de ${categoriaSeleccionada!!.nombre}: \$${String.format("%.2f", totalMensual)} de \$${categoriaSeleccionada!!.limitesMensual}",
                                        duration = SnackbarDuration.Long
                                    )
                                } else {
                                    snackbarHostState.showSnackbar(
                                        message = "✓ Gasto guardado correctamente",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                                onNavigateBack()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    "GUARDAR GASTO",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            title = { Text("Error de validación") },
            text = { Text(mensajeDialogo) },
            confirmButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Aceptar")
                }
            }
        )
    }
}

fun obtenerFechaActual(): String {
    val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return formato.format(Date())
}
