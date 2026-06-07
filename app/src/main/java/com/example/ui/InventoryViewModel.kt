package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = ProductRepository(db.productDao)

    // Reactive State Inputs
    val referenceDate = MutableStateFlow(getTodayDateString())
    val selectedCategory = MutableStateFlow("Margarina")
    val isReplaceMode = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")
    val soloFijados = MutableStateFlow(false)
    val vidaFilterValue = MutableStateFlow<Int?>(null)
    val importedFilterCodes = MutableStateFlow<Set<String>?>(null)

    // All categories found in DB (initial default + custom)
    val categories = repository.allProducts.map { products ->
        val defaults = listOf("Margarina", "UHT", "Yogurt")
        val customs = products.map { it.category }.distinct().filter { it !in defaults }
        defaults + customs.sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Margarina", "UHT", "Yogurt"))

    // Filtered Products State
    val displayedProducts: StateFlow<List<Product>> = combine(
        repository.allProducts,
        selectedCategory,
        searchQuery,
        soloFijados,
        vidaFilterValue,
        importedFilterCodes,
        referenceDate
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val products = args[0] as List<Product>
        val cat = args[1] as String
        val query = args[2] as String
        val onlyPinned = args[3] as Boolean
        val lifeLimit = args[4] as Int?
        @Suppress("UNCHECKED_CAST")
        val importedSet = args[5] as Set<String>?
        val refDate = args[6] as String

        var list = products.filter { it.category.equals(cat, ignoreCase = true) }

        // Imported Filter
        if (importedSet != null) {
            list = list.filter { it.codigo in importedSet }
        }

        // Pinned/Search Filter
        if (onlyPinned) {
            list = list.filter { it.pinned }
        } else if (query.isNotEmpty()) {
            list = list.filter { it.codigo.contains(query, ignoreCase = true) }
        }

        // Life Limit Filter
        if (lifeLimit != null) {
            list = list.filter { product ->
                val pct = calculateRemainingLifePercentage(product.venc, refDate, product.vida)
                pct != null && pct <= lifeLimit
            }
        }

        // Sort: Pinned first, then Alphanumeric split comparator
        list.sortedWith { a, b ->
            if (a.pinned != b.pinned) {
                if (a.pinned) -1 else 1
            } else {
                val aParts = a.codigo.split('-')
                val bParts = b.codigo.split('-')
                val a1 = aParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
                val a2 = aParts.getOrNull(1)?.toIntOrNull() ?: 0
                val b1 = bParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
                val b2 = bParts.getOrNull(1)?.toIntOrNull() ?: 0
                if (a1 != b1) {
                    a1.compareTo(b1)
                } else {
                    a2.compareTo(b2)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Summary calculations (on the filtered list)
    val totalCajas = displayedProducts.map { list -> list.sumOf { it.cajas } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalUnidades = displayedProducts.map { list -> list.sumOf { it.und } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalGeneral = displayedProducts.map { list -> list.sumOf { it.cajas + it.und } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Tracks overall modified count to trigger save/export warning indicator
    val modifiedProductsCount = repository.allProducts.map { list ->
        list.count { it.isModified }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            repository.populateIfEmpty()
        }
    }

    // Actions
    fun changeReferenceDate(dateStr: String) {
        referenceDate.value = dateStr
    }

    fun changeCategory(cat: String) {
        selectedCategory.value = cat
    }

    fun toggleReplaceMode() {
        isReplaceMode.value = !isReplaceMode.value
    }

    fun changeSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun toggleSoloFijados() {
        soloFijados.value = !soloFijados.value
    }

    fun setVidaFilter(limit: Int?) {
        vidaFilterValue.value = limit
    }

    fun clearFilters() {
        importedFilterCodes.value = null
        vidaFilterValue.value = null
        searchQuery.value = ""
        soloFijados.value = false
    }

    fun togglePin(product: Product) {
        viewModelScope.launch {
            repository.update(product.copy(pinned = !product.pinned))
        }
    }

    fun saveDeltaCajas(product: Product, delta: Int) {
        viewModelScope.launch {
            repository.update(product.copy(deltaCajas = delta.coerceAtLeast(1)))
        }
    }

    fun saveDeltaUnd(product: Product, delta: Int) {
        viewModelScope.launch {
            repository.update(product.copy(deltaUnd = delta.coerceAtLeast(1)))
        }
    }

    fun adjustCajas(product: Product, dir: Int) {
        viewModelScope.launch {
            val amount = if (isReplaceMode.value) 1 else product.deltaCajas
            val newVal = (product.cajas + dir * amount).coerceAtLeast(0)
            repository.update(product.copy(cajas = newVal, isModified = true))
        }
    }

    fun adjustUnd(product: Product, dir: Int) {
        viewModelScope.launch {
            val amount = if (isReplaceMode.value) 1 else product.deltaUnd
            val newVal = (product.und + dir * amount).coerceAtLeast(0)
            repository.update(product.copy(und = newVal, isModified = true))
        }
    }

    fun setExactCajas(product: Product, value: Int) {
        viewModelScope.launch {
            repository.update(product.copy(cajas = value.coerceAtLeast(0), isModified = true))
        }
    }

    fun setExactUnd(product: Product, value: Int) {
        viewModelScope.launch {
            repository.update(product.copy(und = value.coerceAtLeast(0), isModified = true))
        }
    }

    fun resetProductCounters(product: Product, field: String) {
        viewModelScope.launch {
            if (field == "cajas") {
                repository.update(product.copy(cajas = 0, isModified = true))
            } else {
                repository.update(product.copy(und = 0, isModified = true))
            }
        }
    }

    fun updateVencimiento(product: Product, value: String) {
        viewModelScope.launch {
            repository.update(product.copy(venc = value, isModified = true))
        }
    }

    fun addProduct(code: String, categoryName: String, initialCajas: Int, initialUnd: Int, shelfLife: Int, vencStr: String = "") {
        viewModelScope.launch {
            val trimmedCode = code.trim()
            val finalCategory = categoryName.trim().ifEmpty { selectedCategory.value }
            val existingList = repository.allProducts.first()
            val alreadyExists = existingList.any { it.codigo.equals(trimmedCode, ignoreCase = true) }
            
            if (alreadyExists) return@launch
            
            val lifeValue = if (shelfLife > 0) shelfLife else (InitDataset.lifeMap[trimmedCode] ?: 0)
            val newProd = Product(
                codigo = trimmedCode,
                category = finalCategory,
                cajas = initialCajas.coerceAtLeast(0),
                und = initialUnd.coerceAtLeast(0),
                venc = vencStr,
                vida = lifeValue,
                isModified = true
            )
            repository.insert(newProd)
            selectedCategory.value = finalCategory
        }
    }

    fun editProduct(originalCode: String, newCode: String, cases: Int, units: Int, life: Int, vencStr: String) {
        viewModelScope.launch {
            val trimOrig = originalCode.trim()
            val trimNew = newCode.trim()
            if (trimOrig != trimNew) {
                // Delete original, and insert new
                val existing = repository.allProducts.first()
                val originalProductObj = existing.find { it.codigo == trimOrig } ?: return@launch
                repository.delete(trimOrig)
                val newProductObj = Product(
                    codigo = trimNew,
                    category = originalProductObj.category,
                    cajas = cases,
                    und = units,
                    venc = vencStr,
                    vida = life,
                    pinned = originalProductObj.pinned,
                    isModified = true,
                    deltaCajas = originalProductObj.deltaCajas,
                    deltaUnd = originalProductObj.deltaUnd
                )
                repository.insert(newProductObj)
            } else {
                val existing = repository.allProducts.first()
                val originalProductObj = existing.find { it.codigo == trimOrig } ?: return@launch
                repository.update(originalProductObj.copy(
                    cajas = cases,
                    und = units,
                    vida = life,
                    venc = vencStr,
                    isModified = true
                ))
            }
        }
    }

    fun deleteProduct(codigo: String) {
        viewModelScope.launch {
            repository.delete(codigo)
        }
    }

    fun resetTodo() {
        viewModelScope.launch {
            repository.resetAll()
            importedFilterCodes.value = null
        }
    }

    // Parsing Excel/CSV Imports
    fun importData(content: String): Int {
        val lines = content.replace("\r", "").split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return 0

        val headerLine = lines.first()
        val delimiters = listOf('\t', ';', ',')
        var delimiter = ','
        var maxCols = 0
        for (d in delimiters) {
            val cols = headerLine.split(d).size
            if (cols > maxCols) {
                maxCols = cols
                delimiter = d
            }
        }

        val headers = headerLine.split(delimiter).map { it.lowercase(Locale.getDefault()).trim() }
        val idxCat = headers.indexOfFirst { it == "categoria" || it == "category" }
        val idxCod = headers.indexOfFirst { it == "codigo" || it == "code" || it == "código" }
        val idxCaj = headers.indexOfFirst { it == "cajas" || it == "cases" }
        val idxUnd = headers.indexOfFirst { it == "und" || it == "units" || it == "unidades" }
        val idxVen = headers.indexOfFirst { it == "vencimiento" || it == "venc" || it == "expiry" }

        val hasHeader = idxCod >= 0
        val linesToProcess = if (hasHeader) lines.drop(1) else lines
        
        val defaultCodIdx = if (idxCod >= 0) idxCod else 0
        val defaultCajIdx = if (idxCaj >= 0) idxCaj else 1
        val defaultUndIdx = if (idxUnd >= 0) idxUnd else 2
        val defaultVenIdx = if (idxVen >= 0) idxVen else 3
        val defaultCatIdx = if (idxCat >= 0) idxCat else -1

        val listToInsert = mutableListOf<Product>()
        val importedCodes = mutableSetOf<String>()

        for (line in linesToProcess) {
            val cols = line.split(delimiter).map { it.trim() }
            if (cols.size <= defaultCodIdx) continue

            val rawCode = cols.getOrNull(defaultCodIdx).orEmpty()
            if (rawCode.isEmpty()) continue

            val currentSelectedCat = selectedCategory.value
            val targetCat = if (defaultCatIdx >= 0 && defaultCatIdx < cols.size) {
                cols[defaultCatIdx].ifEmpty { currentSelectedCat }
            } else {
                currentSelectedCat
            }

            val cajas = cols.getOrNull(defaultCajIdx)?.toIntOrNull() ?: 0
            val und = cols.getOrNull(defaultUndIdx)?.toIntOrNull() ?: 0

            var rawVenc = cols.getOrNull(defaultVenIdx).orEmpty()
            var parsedVenc = ""
            if (rawVenc.isNotEmpty()) {
                if (rawVenc.matches(Regex("\\d{2}[-/]\\d{2}[-/]\\d{4}"))) {
                    val parts = rawVenc.split(Regex("[-/]"))
                    parsedVenc = "${parts[2]}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}"
                } else if (rawVenc.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    parsedVenc = rawVenc
                } else {
                    // formats fallback
                    val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy", "yyyy/MM/dd")
                    for (format in formats) {
                        try {
                            val sdf = SimpleDateFormat(format, Locale.US)
                            val d = sdf.parse(rawVenc)
                            if (d != null) {
                                val outSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                parsedVenc = outSdf.format(d)
                                break
                            }
                        } catch (ignored: Exception) {}
                    }
                }
            }

            val shelfLife = InitDataset.lifeMap[rawCode] ?: 0
            importedCodes.add(rawCode)
            listToInsert.add(
                Product(
                    codigo = rawCode,
                    category = targetCat,
                    cajas = cajas,
                    und = und,
                    venc = parsedVenc,
                    vida = shelfLife,
                    isModified = true
                )
            )
        }

        if (listToInsert.isNotEmpty()) {
            viewModelScope.launch {
                repository.insertProducts(listToInsert)
                importedFilterCodes.value = importedCodes
            }
        }
        return listToInsert.size
    }

    // CSV Generators
    fun generateAllModifiedCsvText(): String {
        val allProds = runGetFlowValue(repository.allProducts) ?: emptyList()
        val modifiedList = allProds.filter { it.isModified }.sortedWith { a, b ->
            val aParts = a.codigo.split('-')
            val bParts = b.codigo.split('-')
            val a1 = aParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
            val a2 = aParts.getOrNull(1)?.toIntOrNull() ?: 0
            val b1 = bParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
            val b2 = bParts.getOrNull(1)?.toIntOrNull() ?: 0
            if (a1 != b1) a1.compareTo(b1) else a2.compareTo(b2)
        }

        val refDateStr = referenceDate.value
        val sb = java.lang.StringBuilder()
        sb.append("PRODUCTOS MODIFICADOS\n")
        sb.append("Fecha:,${fmtDMY(refDateStr)}\n\n")
        sb.append("Categoria,Codigo,CAJAS,UND,VENCIMIENTO,Vida util,% Vida,TOTAL\n")

        var sumCajas = 0
        var sumUnd = 0
        for (p in modifiedList) {
            sumCajas += p.cajas
            sumUnd += p.und
            val pct = calculateRemainingLifePercentage(p.venc, refDateStr, p.vida)
            val pctStr = if (pct != null) "$pct%" else ""
            sb.append("${p.category},${p.codigo},${p.cajas},${p.und},${fmtDMY(p.venc)},${p.vida},$pctStr,${p.cajas + p.und}\n")
        }
        sb.append("\nTOTAL GENERAL,,,${sumCajas},${sumUnd},,,,${sumCajas + sumUnd}\n")
        return sb.toString()
    }

    fun generateCategoryModifiedCsvText(): String {
        val cat = selectedCategory.value
        val allProds = runGetFlowValue(repository.allProducts) ?: emptyList()
        val modifiedList = allProds.filter { it.category.equals(cat, ignoreCase = true) && it.isModified }.sortedWith { a, b ->
            val aParts = a.codigo.split('-')
            val bParts = b.codigo.split('-')
            val a1 = aParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
            val a2 = aParts.getOrNull(1)?.toIntOrNull() ?: 0
            val b1 = bParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
            val b2 = bParts.getOrNull(1)?.toIntOrNull() ?: 0
            if (a1 != b1) a1.compareTo(b1) else a2.compareTo(b2)
        }

        val refDateStr = referenceDate.value
        val sb = java.lang.StringBuilder()
        sb.append("INVENTARIO - ${cat.uppercase(Locale.getDefault())}\n")
        sb.append("Fecha:,${fmtDMY(refDateStr)}\n\n")
        sb.append("Codigo,CAJAS,UND,VENCIMIENTO,Vida util,% Vida,TOTAL\n")

        for (p in modifiedList) {
            val pct = calculateRemainingLifePercentage(p.venc, refDateStr, p.vida)
            val pctStr = if (pct != null) "$pct%" else ""
            sb.append("${p.codigo},${p.cajas},${p.und},${fmtDMY(p.venc)},${p.vida},$pctStr,${p.cajas + p.und}\n")
        }
        return sb.toString()
    }

    // Auxiliary HTML Report Generator for Native Printing
    fun generateHtmlPrintReport(): String {
        val allProds = runGetFlowValue(repository.allProducts) ?: emptyList()
        val refDateStr = referenceDate.value
        val dateFormatted = fmtDMY(refDateStr)
        
        // Find categories that have products with boxes or units greater than 0
        val activeCats = allProds.groupBy { it.category }.filter { entry ->
            entry.value.any { it.cajas > 0 || it.und > 0 }
        }

        val sb = java.lang.StringBuilder()
        sb.append("""
            <html>
            <head>
            <title>Inventario Completo $dateFormatted</title>
            <style>
            body { font-family: system-ui, -apple-system, sans-serif; padding: 24px; color: #0f172a; }
            h1 { margin: 0 0 4px; font-size: 22px; }
            h2 { margin: 20px 0 8px; font-size: 17px; color: #1e40af; border-bottom: 2px solid #e2e8f0; padding-bottom: 4px; }
            p { margin: 0 0 16px; color: #475569; }
            table { width: 100%; border-collapse: collapse; margin-bottom: 12px; }
            th, td { border: 1px solid #cbd5e1; padding: 8px; text-align: left; font-size: 12px; }
            th { background: #f1f5f9; font-weight: 700; }
            .tot { font-weight: 700; margin: 6px 0 20px; font-size: 13px; color: #1e293b; }
            </style>
            </head>
            <body>
            <h1>Inventario Completo - Descarga Camiones</h1>
            <p>Fecha de cálculo: $dateFormatted</p>
        """.trimIndent())

        var grandTotalCajas = 0
        var grandTotalUnd = 0

        if (activeCats.isEmpty()) {
            sb.append("<p style='font-weight:700; color:#dc2626;'>No hay productos modificados con cantidad mayor a 0.</p>")
        } else {
            activeCats.keys.sorted().forEach { catName ->
                val list = activeCats[catName].orEmpty().sortedWith { a, b ->
                    val aParts = a.codigo.split('-')
                    val bParts = b.codigo.split('-')
                    val a1 = aParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
                    val a2 = aParts.getOrNull(1)?.toIntOrNull() ?: 0
                    val b1 = bParts.getOrNull(0)?.toIntOrNull() ?: Int.MAX_VALUE
                    val b2 = bParts.getOrNull(1)?.toIntOrNull() ?: 0
                    if (a1 != b1) a1.compareTo(b1) else a2.compareTo(b2)
                }
                
                var catCajas = 0
                var catUnd = 0
                
                sb.append("<h2>${catName.uppercase(Locale.getDefault())}</h2>")
                sb.append("""
                    <table>
                    <thead>
                    <tr>
                    <th>Código</th>
                    <th>CAJAS</th>
                    <th>UND</th>
                    <th>VENCIMIENTO</th>
                    <th>Vida útil</th>
                    <th>% Vida</th>
                    <th>TOTAL</th>
                    </tr>
                    </thead>
                    <tbody>
                """.trimIndent())

                list.forEach { p ->
                    catCajas += p.cajas
                    catUnd += p.und
                    val pct = calculateRemainingLifePercentage(p.venc, refDateStr, p.vida)
                    val pctStr = if (pct != null) "$pct%" else ""
                    
                    sb.append("""
                        <tr>
                        <td><b>${p.codigo}</b></td>
                        <td>${p.cajas}</td>
                        <td>${p.und}</td>
                        <td>${fmtDMY(p.venc)}</td>
                        <td>${p.vida}</td>
                        <td>$pctStr</td>
                        <td>${p.cajas + p.und}</td>
                        </tr>
                    """.trimIndent())
                }

                sb.append("</tbody></table>")
                sb.append("<div class='tot'>Subtotal $catName — CAJAS: $catCajas | UND: $catUnd | TOTAL: ${catCajas + catUnd}</div>")
                
                grandTotalCajas += catCajas
                grandTotalUnd += catUnd
            }
        }

        sb.append("<hr>")
        sb.append("<div class='tot' style='font-size: 15px; color:#1e40af;'>TOTAL GENERAL — CAJAS: $grandTotalCajas | UND: $grandTotalUnd | TOTAL: ${grandTotalCajas + grandTotalUnd}</div>")
        sb.append("</body></html>")
        return sb.toString()
    }

    // Helpers
    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun fmtDMY(v: String): String {
        if (v.isEmpty()) return ""
        val p = v.split('-')
        return if (p.size == 3) "${p[2]}-${p[1]}-${p[0]}" else v
    }

    private fun <T> runGetFlowValue(flow: Flow<T>): T? {
        var value: T? = null
        val job = viewModelScope.launch {
            flow.collect { value = it }
        }
        job.cancel()
        return value
    }

    fun calculateRemainingLifePercentage(expiryDateStr: String, referenceDateStr: String, shelfLifeDays: Int): Int? {
        if (expiryDateStr.isEmpty() || shelfLifeDays <= 0) return null
        try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val expiryDate = dateFormat.parse(expiryDateStr) ?: return null
            val refDate = dateFormat.parse(referenceDateStr) ?: return null
            
            val diffMs = expiryDate.time - refDate.time
            val diffDays = Math.round(diffMs.toDouble() / (1000 * 60 * 60 * 24)).toInt()
            
            val pct = (diffDays.toDouble() / shelfLifeDays * 100).toInt()
            return pct.coerceIn(0, 100)
        } catch (e: Exception) {
            return null
        }
    }
}
