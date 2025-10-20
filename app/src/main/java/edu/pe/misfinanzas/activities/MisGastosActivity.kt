package edu.pe.misfinanzas.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.pe.misfinanzas.database.DatabaseHelper
import edu.pe.misfinanzas.models.CategoriasData
import edu.pe.misfinanzas.models.Gasto
import edu.pe.misfinanzas.ui.theme.MisFinanzasTheme
import kotlinx.coroutines.launch


class MisGastosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MisFinanzasTheme {
                MisGastosScreen(
                    onNavigateToRegistrar = {
                        startActivity(Intent(this, RegistrarGastoActivity::class.java))
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisGastosScreen(
    onNavigateToRegistrar: () -> Unit
) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper(context) }

    // MEJORA: Recolectar el Flow de forma reactiva.
    val gastos by dbHelper.gastosFlow.collectAsState(initial = emptyList())
    val totalGeneral = remember(gastos) { gastos.sumOf { it.monto } }

    var gastoSeleccionado by remember { mutableStateOf<Gasto?>(null) }
    var mostrarBottomSheet by remember { mutableStateOf(false) }
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Mis Gastos") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToRegistrar,
                containerColor = Color(0xFF4CAF50),
                shape = CircleShape
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Agregar gasto",
                    tint = Color.White
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (gastos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "No hay gastos registrados",
                            fontSize = 18.sp,
                            color = Color.Gray
                        )
                        Text(
                            "Presiona el botón + para agregar uno",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(gastos, key = { it.id }) { gasto ->
                        GastoItem(
                            gasto = gasto,
                            onClick = {
                                gastoSeleccionado = gasto
                                mostrarBottomSheet = true
                            }
                        )
                    }

                    item {
                        Divider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 2.dp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Total:",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "-\$${String.format("%.2f", totalGeneral)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarBottomSheet && gastoSeleccionado != null) {
        ModalBottomSheet(
            onDismissRequest = { mostrarBottomSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            coroutineScope.launch {
                                sheetState.hide()
                            }.invokeOnCompletion { 
                                if (!sheetState.isVisible) {
                                    mostrarBottomSheet = false
                                    mostrarDialogoEliminar = true
                                }
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("🗑", fontSize = 24.sp)
                    Text(
                        "Eliminar",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Divider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { 
                            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { 
                                if (!sheetState.isVisible) mostrarBottomSheet = false
                            }
                         }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "✕",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Cancelar",
                        fontSize = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (mostrarDialogoEliminar && gastoSeleccionado != null) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            title = { Text("Confirmar eliminación") },
            text = {
                Text("¿Eliminar este gasto de \$${String.format("%.2f", gastoSeleccionado!!.monto)}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            dbHelper.eliminarGasto(gastoSeleccionado!!.id)
                            mostrarDialogoEliminar = false
                            gastoSeleccionado = null
                            snackbarHostState.showSnackbar(
                                message = "🗑 Gasto eliminado",
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEliminar = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun GastoItem(
    gasto: Gasto,
    onClick: () -> Unit
) {
    val categoria = CategoriasData.obtenerPorId(gasto.categoriaId)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = categoria?.icono ?: "📦",
                    fontSize = 32.sp
                )
                Column {
                    Text(
                        text = if (gasto.descripcion.isNotBlank())
                            gasto.descripcion
                        else
                            categoria?.nombre ?: "Sin categoría",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = gasto.fecha,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
            Text(
                text = "-\$${String.format("%.2f", gasto.monto)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}