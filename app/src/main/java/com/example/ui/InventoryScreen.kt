package com.example.ui

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Product
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val contentResolver = context.contentResolver

    // Observe State Flows from ViewModel
    val products by viewModel.displayedProducts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCat by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isReplaceMode by viewModel.isReplaceMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val soloFijados by viewModel.soloFijados.collectAsStateWithLifecycle()
    val referenceDate by viewModel.referenceDate.collectAsStateWithLifecycle()
    val livePercentageLimit by viewModel.vidaFilterValue.collectAsStateWithLifecycle()
    val importedFilterSet by viewModel.importedFilterCodes.collectAsStateWithLifecycle()

    val totalCajas by viewModel.totalCajas.collectAsStateWithLifecycle()
    val totalUnidades by viewModel.totalUnidades.collectAsStateWithLifecycle()
    val totalGeneral by viewModel.totalGeneral.collectAsStateWithLifecycle()
    val modifiedProductsCount by viewModel.modifiedProductsCount.collectAsStateWithLifecycle()

    // Dialog state controllers
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialogProduct by remember { mutableStateOf<Product?>(null) }
    var showDeleteConfirmProduct by remember { mutableStateOf<Product?>(null) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var showPasteImportDialog by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    // Register File Picker launcher for CSV imports
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    val text = inputStream.bufferedReader().readText()
                    if (text.isNotEmpty()) {
                        val count = viewModel.importData(text)
                        Toast.makeText(context, "Importación exitosa: $count productos cargados", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "El archivo está vacío", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error al leer archivo: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Main layouts
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Descarga Camiones",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Inventario y Control de Vida Útil",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1E40AF) // Primary corporate royal blue
                ),
                actions = {
                    IconButton(
                        onClick = { showResetAllConfirm = true },
                        modifier = Modifier.testTag("reset_all_button")
                    ) {
                        Icon(imageVector = Icons.Default.DeleteForever, contentDescription = "Reiniciar todo", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            // Footer summary row
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "CAJAS", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "$totalCajas", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF1E40AF))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "UNIDADES", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "$totalUnidades", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF16A34A))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "TOTAL GENERAL", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "$totalGeneral", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = Color(0xFFDC2626))
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(Color(0xFFF8FAFC)) // matches background: var(--bg)
        ) {
            // Top Section Card containing Date Picker, Replace Switch, Import/Add Buttons
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(0.dp, 0.dp, 12.dp, 12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Row 1: Fecha (Date Picker Picker Trigger)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable {
                                    val calendar = Calendar.getInstance()
                                    // Parse current reference date
                                    try {
                                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                        val parseDate = sdf.parse(referenceDate)
                                        if (parseDate != null) {
                                            calendar.time = parseDate
                                        }
                                    } catch (ignored: Exception) {
                                    }

                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            val fmt = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                            viewModel.changeReferenceDate(fmt)
                                        },
                                        calendar.get(Calendar.YEAR),
                                        calendar.get(Calendar.MONTH),
                                        calendar.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                }
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Date Picker", tint = Color(0xFF1E40AF), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Fecha: ${formatToDMY(referenceDate)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        // Mode Replace vs Sum Switcher
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Modo Reemplazar",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = isReplaceMode,
                                onCheckedChange = { viewModel.toggleReplaceMode() },
                                modifier = Modifier.testTag("mode_replace_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Mode explanatory message text
                    Text(
                        text = if (isReplaceMode) {
                            "Modo actual: Reemplazar — escribir u operar pone el valor exacto"
                        } else {
                            "Modo actual: Sumar — los botones + / − usan la cantidad ingresada"
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row of Action buttons (scrollable horizontally to fit beautifully)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Button(
                            onClick = { filePickerLauncher.launch("*/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E40AF)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Importar", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Importar", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { showPasteImportDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64748B)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentPaste, contentDescription = "Pegar", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pegar Excel", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddCircle, contentDescription = "Agregar", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Producto", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Row 3: Sharing and Printing Report Actions
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val csv = viewModel.generateAllModifiedCsvText()
                                val refDateClean = formatToDMY(referenceDate)
                                shareCsvFile(context, "modificados_${refDateClean}.csv", csv)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Compartir todo", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar Todo", fontSize = 11.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val csv = viewModel.generateCategoryModifiedCsvText()
                                val refDateClean = formatToDMY(referenceDate)
                                shareCsvFile(context, "inventario_${selectedCat}_${refDateClean}.csv", csv)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Compartir categoria", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar Cat.", fontSize = 11.sp, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                val html = viewModel.generateHtmlPrintReport()
                                printHtmlReport(context, html)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Print, contentDescription = "Imprimir", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Imprimir", fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    // Indicator showing how many elements are modified
                    AnimatedVisibility(visible = modifiedProductsCount > 0) {
                        Text(
                            text = "ℹ️ Se han modificado $modifiedProductsCount productos. Haz clic en 'Guardar Todo' para compartir el archivo .csv actualizado.",
                            fontSize = 11.sp,
                            color = Color(0xFFD97706),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            // Tab Buttons and Filters Bar
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    // Category Tabs (scrollable horizontal row of filled button options)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isActive = cat.equals(selectedCat, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isActive) Color(0xFF1E40AF) else Color(0xFFF1F5F9),
                                contentColor = if (isActive) Color.White else Color(0xFF475569),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.changeCategory(cat) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Search and checklist panel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.changeSearchQuery(it) },
                            placeholder = { Text("Buscar código...", fontSize = 13.sp) },
                            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar", modifier = Modifier.size(16.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.changeSearchQuery("") }) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "Limpiar busqueda", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("search_input")
                        )

                        // Pinned Filter Switch
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(0.9f)
                                .clickable { viewModel.toggleSoloFijados() }
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("📌 Solo Pinned", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Checkbox(
                                checked = soloFijados,
                                onCheckedChange = { viewModel.toggleSoloFijados() },
                                modifier = Modifier.scale(0.81f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Shelf Life Filter & Clean Filter Buttons Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1.2f)) {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                            ) {
                                Text(
                                    text = if (livePercentageLimit != null) "Filtrar ≤$livePercentageLimit% vida" else "Mostrar todo",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Desplegar")
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Mostrar todo") },
                                    onClick = { viewModel.setVidaFilter(null); dropdownExpanded = false }
                                )
                                listOf(40, 50, 60, 70, 80, 90, 100).forEach { limit ->
                                    DropdownMenuItem(
                                        text = { Text("Filtrar ≤$limit% vida") },
                                        onClick = { viewModel.setVidaFilter(limit); dropdownExpanded = false }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { viewModel.clearFilters() },
                            modifier = Modifier
                                .weight(0.8f)
                                .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(8.dp))
                                .background(Color(0xFFFEE2E2))
                                .height(36.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.FilterAltOff, contentDescription = "Limpiar Filtros", tint = Color(0xFFB91C1C), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Limpiar", fontSize = 11.sp, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Active filters feedback badge
                    val filtersActive = livePercentageLimit != null || importedFilterSet != null || searchQuery.isNotEmpty() || soloFijados
                    if (filtersActive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = buildString {
                                    append("Filtros activos:")
                                    if (importedFilterSet != null) append(" [📥 Importados: ${importedFilterSet?.size}]")
                                    if (livePercentageLimit != null) append(" [⚠️ ≤$livePercentageLimit% Vida]")
                                    if (soloFijados) append(" [📌 Fijados]")
                                    if (searchQuery.isNotEmpty()) append(" [🔍 Buscar: $searchQuery]")
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E40AF)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vistos: ${products.size} productos",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // Products scrollable view
            if (products.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Inbox, contentDescription = "Vacio", tint = Color(0xFFCBD5E1), modifier = Modifier.size(60.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No se encontraron productos", color = Color(0xFF64748B), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Modifica tus filtros, selecciona otra pestaña, o agrega un producto.", color = Color(0xFF94A3B8), fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(products, key = { it.codigo }) { product ->
                        ProductCardRow(
                            product = product,
                            isReplaceMode = isReplaceMode,
                            referenceDate = referenceDate,
                            calculatePctFn = { v, l -> viewModel.calculateRemainingLifePercentage(v, referenceDate, l) },
                            onPinnedToggle = { viewModel.togglePin(product) },
                            onEditClick = { showEditDialogProduct = product },
                            onDeleteClick = { showDeleteConfirmProduct = product },
                            onAdjustCajas = { dir -> viewModel.adjustCajas(product, dir) },
                            onAdjustUnd = { dir -> viewModel.adjustUnd(product, dir) },
                            onSetExactCajas = { valVal -> viewModel.setExactCajas(product, valVal) },
                            onSetExactUnd = { valVal -> viewModel.setExactUnd(product, valVal) },
                            onSaveDeltaCajas = { deltaVal -> viewModel.saveDeltaCajas(product, deltaVal) },
                            onSaveDeltaUnd = { deltaVal -> viewModel.saveDeltaUnd(product, deltaVal) },
                            onResetCounter = { field -> viewModel.resetProductCounters(product, field) },
                            onUpdateVenc = { value -> viewModel.updateVencimiento(product, value) }
                        )
                    }
                }
            }
        }
    }

    // Add Product Dialog Overlay
    if (showAddDialog) {
        AddProductDialog(
            currentCategory = selectedCat,
            categoriesList = categories,
            onDismiss = { showAddDialog = false },
            onSave = { code, cat, boxes, units, life, venc ->
                viewModel.addProduct(code, cat, boxes, units, life, venc)
                showAddDialog = false
            }
        )
    }

    // Edit Product Dialog Overlay
    showEditDialogProduct?.let { product ->
        EditProductDialog(
            product = product,
            onDismiss = { showEditDialogProduct = null },
            onSave = { code, boxes, units, life, venc ->
                viewModel.editProduct(product.codigo, code, boxes, units, life, venc)
                showEditDialogProduct = null
            }
        )
    }

    // Delete Confirmation Overlay
    showDeleteConfirmProduct?.let { product ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmProduct = null },
            title = { Text("Eliminar Producto", fontWeight = FontWeight.Bold) },
            text = { Text("¿Eliminar ${product.codigo} de la categoría ${product.category}? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProduct(product.codigo)
                        showDeleteConfirmProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmProduct = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Reset Inventory Warning Dialog
    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("⚠️ Reiniciar Inventario", fontWeight = FontWeight.Bold) },
            text = { Text("¿Reiniciar TODO el inventario? Se borrarán cajas, unidades, vencimientos y fijados de todas las categorías. Todo vuelve a 0.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetTodo()
                        showResetAllConfirm = false
                        Toast.makeText(context, "Inventario reiniciado", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Reiniciar Inventario", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Paste Spreadsheet Dialog
    if (showPasteImportDialog) {
        PasteImportDialog(
            onDismiss = { showPasteImportDialog = false },
            onImport = { content ->
                val count = viewModel.importData(content)
                showPasteImportDialog = false
                Toast.makeText(context, "Importados $count productos", Toast.LENGTH_LONG).show()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProductCardRow(
    product: Product,
    isReplaceMode: Boolean,
    referenceDate: String,
    calculatePctFn: (String, Int) -> Int?,
    onPinnedToggle: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAdjustCajas: (Int) -> Unit,
    onAdjustUnd: (Int) -> Unit,
    onSetExactCajas: (Int) -> Unit,
    onSetExactUnd: (Int) -> Unit,
    onSaveDeltaCajas: (Int) -> Unit,
    onSaveDeltaUnd: (Int) -> Unit,
    onResetCounter: (String) -> Unit,
    onUpdateVenc: (String) -> Unit
) {
    val context = LocalContext.current
    val lifePct = calculatePctFn(product.venc, product.vida)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (product.pinned) Color(0xFFFEF3C7) else Color.White // Yellow background for pinned
        ),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (product.pinned) Color(0xFFFCD34D) else Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // First section: Code heading + quick action buttons (48dp safe target size)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Code block (holding/tapping code can also trigger pinned status)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = { onPinnedToggle() }
                    )
                ) {
                    Text(
                        text = product.codigo,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color(0xFF0F172A)
                    )
                    if (product.pinned) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("📌", fontSize = 12.sp)
                    }
                }

                // Row Action buttons (Pins, edits, delete)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onPinnedToggle,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (product.pinned) Color(0xFFFDE68A) else Color(0xFFF1F5F9))
                    ) {
                        Text(text = if (product.pinned) "📌" else "📍", fontSize = 14.sp)
                    }

                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9))
                    ) {
                        Text(text = "✏️", fontSize = 14.sp)
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEE2E2))
                    ) {
                        Text(text = "🗑️", fontSize = 14.sp)
                    }
                }
            }

            Divider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 6.dp))

            // Second Box: CAJAS counter section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CAJAS:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.width(55.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Decrease icon button (48dp target)
                    IconButton(
                        onClick = { onAdjustCajas(-1) },
                        modifier = Modifier
                            .size(38.dp)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .background(Color.White)
                    ) {
                        Text("−", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    // Value label holding current boxes
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .widthIn(min = 40.dp)
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                            .padding(vertical = 6.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = "${product.cajas}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color(0xFF1E40AF)
                        )
                    }

                    // Increase icon button (48dp target)
                    IconButton(
                        onClick = { onAdjustCajas(1) },
                        modifier = Modifier
                            .size(38.dp)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .background(Color.White)
                    ) {
                        Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    // Delta value adjust options
                    if (!isReplaceMode) {
                        // Delta box
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
                        ) {
                            Text("Δ:", fontSize = 10.sp, color = Color.Gray)
                            var deltaInputText by remember(product.deltaCajas) { mutableStateOf(product.deltaCajas.toString()) }
                            BasicTextFieldWithBorder(
                                value = deltaInputText,
                                onValueChange = {
                                    deltaInputText = it
                                    val parsed = it.toIntOrNull() ?: 1
                                    onSaveDeltaCajas(parsed)
                                },
                                modifier = Modifier.width(36.dp)
                            )
                        }
                    } else {
                        // Replace value input directly
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.border(1.dp, Color(0xFF1E40AF), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
                        ) {
                            Text("Val:", fontSize = 10.sp, color = Color(0xFF1E40AF))
                            var exactInputText by remember(product.cajas) { mutableStateOf(product.cajas.toString()) }
                            BasicTextFieldWithBorder(
                                value = exactInputText,
                                onValueChange = {
                                    exactInputText = it
                                    val parsed = it.toIntOrNull() ?: 0
                                    onSetExactCajas(parsed)
                                },
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }
                }

                // Restore/Reset counter button
                IconButton(
                    onClick = { onResetCounter("cajas") },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFEE2E2))
                ) {
                    Text("⟲", fontSize = 12.sp, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Third Box: UNIDADES counter section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UND:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.width(55.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Decrease button (48dp target)
                    IconButton(
                        onClick = { onAdjustUnd(-1) },
                        modifier = Modifier
                            .size(38.dp)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .background(Color.White)
                    ) {
                        Text("−", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    // Value label holding current boxes
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .widthIn(min = 40.dp)
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                            .padding(vertical = 6.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = "${product.und}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color(0xFF16A34A)
                        )
                    }

                    // Increase icon button (48dp target)
                    IconButton(
                        onClick = { onAdjustUnd(1) },
                        modifier = Modifier
                            .size(38.dp)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .background(Color.White)
                    ) {
                        Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    // Delta value adjusting option
                    if (!isReplaceMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
                        ) {
                            Text("Δ:", fontSize = 10.sp, color = Color.Gray)
                            var deltaInputText by remember(product.deltaUnd) { mutableStateOf(product.deltaUnd.toString()) }
                            BasicTextFieldWithBorder(
                                value = deltaInputText,
                                onValueChange = {
                                    deltaInputText = it
                                    val parsed = it.toIntOrNull() ?: 1
                                    onSaveDeltaUnd(parsed)
                                },
                                modifier = Modifier.width(36.dp)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.border(1.dp, Color(0xFF1E40AF), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp)
                        ) {
                            Text("Val:", fontSize = 10.sp, color = Color(0xFF1E40AF))
                            var exactInputText by remember(product.und) { mutableStateOf(product.und.toString()) }
                            BasicTextFieldWithBorder(
                                value = exactInputText,
                                onValueChange = {
                                    exactInputText = it
                                    val parsed = it.toIntOrNull() ?: 0
                                    onSetExactUnd(parsed)
                                },
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }
                }

                // Restore/Reset Units counter button
                IconButton(
                    onClick = { onResetCounter("unidad") },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFEE2E2))
                ) {
                    Text("⟲", fontSize = 12.sp, color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Fourth Box: Dates, lifespans, remaining shelf percentage, totals
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // EXPIRE Date trigger calendar dialog
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable {
                            val calendar = Calendar.getInstance()
                            if (product.venc.isNotEmpty()) {
                                try {
                                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                    val parsed = sdf.parse(product.venc)
                                    if (parsed != null) calendar.time = parsed
                                } catch (ignored: Exception) {
                                }
                            }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val formatted = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                    onUpdateVenc(formatted)
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Exp Date", tint = Color(0xFF475569), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (product.venc.isEmpty()) "VENCIMIENTO" else formatToDMY(product.venc),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (product.venc.isEmpty()) Color(0xFF94A3B8) else Color(0xFF334155)
                    )
                }

                // Expiration Details
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Vida Útil", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                    Text(text = "${product.vida}d", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF334155))
                }

                // Remaining shelf % badge indicator
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "% Vida", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (lifePct != null) "$lifePct%" else "—",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = getPctColor(lifePct)
                    )
                }

                // Row overall sum
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Total", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                    Text(text = "${product.cajas + product.und}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                }
            }
        }
    }
}

@Composable
fun BasicTextFieldWithBorder(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        textStyle = TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = Color(0xFF1E40AF)
        ),
        modifier = modifier
            .background(Color.White, RoundedCornerShape(4.dp))
            .padding(vertical = 4.dp, horizontal = 2.dp)
    )
}

@Composable
fun AddProductDialog(
    currentCategory: String,
    categoriesList: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Int, String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(currentCategory) }
    var boxes by remember { mutableStateOf("0") }
    var units by remember { mutableStateOf("0") }
    var shelfLife by remember { mutableStateOf("180") }
    var expiryDate by remember { mutableStateOf("") }

    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Agregar Nuevo Producto", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1E40AF))

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código de producto (ej: 000101-1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_product_code_input")
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría (Margarina, UHT, Yogurt...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = boxes,
                        onValueChange = { boxes = it },
                        label = { Text("CAJAS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = units,
                        onValueChange = { units = it },
                        label = { Text("UND") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = shelfLife,
                    onValueChange = { shelfLife = it },
                    label = { Text("Vida Útil en días") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Optional expiry trigger
                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = { expiryDate = it },
                    label = { Text("Vencimiento (YYYY-MM-DD) - Opcional") },
                    placeholder = { Text("O haz clic en el icono") },
                    trailingIcon = {
                        IconButton(onClick = {
                            val calendar = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    expiryDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick date")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (code.trim().isEmpty()) {
                                Toast.makeText(context, "El código es obligatorio", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            onSave(
                                code.trim(),
                                category.trim(),
                                boxes.toIntOrNull() ?: 0,
                                units.toIntOrNull() ?: 0,
                                shelfLife.toIntOrNull() ?: 0,
                                expiryDate.trim()
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E40AF))
                    ) {
                        Text("Guardar", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun EditProductDialog(
    product: Product,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, String) -> Unit
) {
    var code by remember { mutableStateOf(product.codigo) }
    var boxes by remember { mutableStateOf(product.cajas.toString()) }
    var units by remember { mutableStateOf(product.und.toString()) }
    var shelfLife by remember { mutableStateOf(product.vida.toString()) }
    var expiryDate by remember { mutableStateOf(product.venc) }

    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Editar Producto", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1E40AF))

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código de producto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_product_code_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = boxes,
                        onValueChange = { boxes = it },
                        label = { Text("CAJAS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = units,
                        onValueChange = { units = it },
                        label = { Text("UND") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = shelfLife,
                    onValueChange = { shelfLife = it },
                    label = { Text("Vida Útil en días") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = { expiryDate = it },
                    label = { Text("Vencimiento (YYYY-MM-DD)") },
                    trailingIcon = {
                        IconButton(onClick = {
                            val calendar = Calendar.getInstance()
                            if (expiryDate.isNotEmpty()) {
                                try {
                                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                    val dateVal = sdf.parse(expiryDate)
                                    if (dateVal != null) calendar.time = dateVal
                                } catch (ignored: Exception) {}
                            }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    expiryDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick date")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (code.trim().isEmpty()) {
                                Toast.makeText(context, "El código es obligatorio", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            onSave(
                                code.trim(),
                                boxes.toIntOrNull() ?: 0,
                                units.toIntOrNull() ?: 0,
                                shelfLife.toIntOrNull() ?: 0,
                                expiryDate.trim()
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E40AF))
                    ) {
                        Text("Aplicar", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun PasteImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var rawText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pegar Datos Excel / CSV", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1E40AF))
                Text(
                    text = "Pega los datos de la planilla. Debe incluir filas en formato CSV o separado por tabulaciones con columnas como: codigo, cajas, und, vencimiento.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = { Text("Pega columnas aquí...", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    maxLines = 15
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (rawText.trim().isNotEmpty()) {
                                onImport(rawText)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E40AF))
                    ) {
                        Text("Importar", color = Color.White)
                    }
                }
            }
        }
    }
}

// Color matching function for remaining shelf life percentage
fun getPctColor(pct: Int?): Color {
    if (pct == null) return Color(0xFF94A3B8)
    return when {
        pct < 50 -> Color(0xFFDC2626)  // Red CSS (--dc2626)
        pct < 75 -> Color(0xFFD97706)  // Amber/Orange CSS (--d97706)
        else -> Color(0xFF16A34A)      // Green CSS (--16a34a)
    }
}

// Convert YYYY-MM-DD input date style to DD-MM-YYYY display style
fun formatToDMY(dateStr: String): String {
    if (dateStr.isEmpty()) return ""
    val parts = dateStr.split('-')
    return if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else dateStr
}

// Triggers direct sharing using Android external ACTION_SEND intents
fun shareCsvFile(context: Context, filename: String, content: String) {
    try {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, filename)
            putExtra(Intent.EXTRA_TEXT, content)
            type = "text/csv"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Descargar reporte csv")
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        Toast.makeText(context, "Error al compartir: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

// Helper trigger to invoke WebView native print engine
fun printHtmlReport(context: Context, htmlContent: String) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager != null) {
            val jobName = "Reporte Descarga Camiones"
            val webView = android.webkit.WebView(context)
            webView.webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                    val printAdapter = webView.createPrintDocumentAdapter(jobName)
                    printManager.print(jobName, printAdapter, android.print.PrintAttributes.Builder().build())
                }
            }
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
        } else {
            Toast.makeText(context, "Impresión de sistema no disponible", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Error de impresión: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
