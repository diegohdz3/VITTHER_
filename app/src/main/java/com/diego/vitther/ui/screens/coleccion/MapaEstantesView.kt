package com.diego.vitther.ui.screens.coleccion

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diego.vitther.data.local.PiezaEntity
import com.diego.vitther.ui.components.FotoPieza
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class EstanteFisico(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val pisos: Int = 4,
    val columnas: Int = 3,
    val asignaciones: Map<String, Long> = emptyMap()
)

fun formatearUbicacionEstante(nombreEstante: String, pisoCero: Int, columnaCero: Int): String =
    "${nombreEstante.trim()} · Piso ${pisoCero + 1} · Pos ${columnaCero + 1}"

private const val PREFS_ESTANTES = "vitther_estantes_prefs"
private const val KEY_ESTANTES = "estantes_json"
private val jsonEstantes = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private fun cargarEstantes(context: Context): List<EstanteFisico> {
    val raw = context.getSharedPreferences(PREFS_ESTANTES, Context.MODE_PRIVATE)
        .getString(KEY_ESTANTES, null)
    val parsed = raw?.let {
        runCatching { jsonEstantes.decodeFromString<List<EstanteFisico>>(it) }.getOrNull()
    }
    if (!parsed.isNullOrEmpty()) return parsed
    return listOf(
        EstanteFisico(
            id = "vitrina_principal",
            nombre = "Vitrina Principal",
            pisos = 4,
            columnas = 3
        )
    )
}

private fun guardarEstantes(context: Context, estantes: List<EstanteFisico>) {
    val payload = jsonEstantes.encodeToString(estantes)
    context.getSharedPreferences(PREFS_ESTANTES, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_ESTANTES, payload)
        .apply()
}

private data class CeldaSeleccionada(
    val estanteId: String,
    val piso: Int,
    val columna: Int,
    val piezaActual: PiezaEntity?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaEstantesView(
    piezas: List<PiezaEntity>,
    resolverArchivo: (String?) -> File?,
    onAbrirPieza: (Long) -> Unit,
    onAsignarUbicacion: (piezaId: Long, nuevaUbicacion: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gold = Color(0xFFE8C97A)
    val cream = Color(0xFFF2EAD8)
    val muted = Color(0xFF8D8777)

    var estantes by remember { mutableStateOf(cargarEstantes(context)) }
    var estanteActivoId by rememberSaveable { mutableStateOf(estantes.firstOrNull()?.id ?: "") }
    val estanteActivo = estantes.find { it.id == estanteActivoId } ?: estantes.firstOrNull()

    var celdaActiva by remember { mutableStateOf<CeldaSeleccionada?>(null) }
    var mostrarSelectorPieza by remember { mutableStateOf(false) }
    var mostrarDialogNuevo by remember { mutableStateOf(false) }

    fun actualizarEstantes(nuevos: List<EstanteFisico>) {
        estantes = nuevos
        guardarEstantes(context, nuevos)
    }

    val mapaPiezaPorId = remember(piezas) { piezas.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 104.dp)
    ) {
        // Cabecera informativa
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MAPA DE VITRINAS REALES",
                    fontSize = 9.5.sp,
                    letterSpacing = 2.2.sp,
                    color = gold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Toca un espacio para ubicar o encontrar tu figura",
                    fontSize = 12.sp,
                    color = muted
                )
            }
            if (estantes.size > 1 && estanteActivo != null) {
                IconButton(
                    onClick = {
                        val restantes = estantes.filterNot { it.id == estanteActivo.id }
                        actualizarEstantes(restantes)
                        estanteActivoId = restantes.firstOrNull()?.id ?: ""
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar estante",
                        tint = Color(0xFFA86C6C),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Selector de muebles / estantes + "+ Estante"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            estantes.forEach { est ->
                val seleccionado = est.id == estanteActivo?.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (seleccionado) Color(0xFF211C13) else Color(0xFF12141A))
                        .border(
                            1.dp,
                            if (seleccionado) Color(0xFF6B5A2C) else Color(0xFF26231C),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { estanteActivoId = est.id }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = est.nombre,
                        color = if (seleccionado) gold else Color(0xFFB5AE9F),
                        fontSize = 12.sp,
                        fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF14110C))
                    .border(1.dp, Color(0xFF3E341D), RoundedCornerShape(999.dp))
                    .clickable { mostrarDialogNuevo = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Estante",
                    color = gold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Gabinete visual de cristal y oro
        estanteActivo?.let { mueble ->
            val ocupadas = mueble.asignaciones.values.count { mapaPiezaPorId.containsKey(it) }
            val capacidad = mueble.pisos * mueble.columnas

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF101524), Color(0xFF0B0D14), Color(0xFF0A0908))
                        )
                    )
                    .border(1.5.dp, Color(0xFF4C3F21), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = mueble.nombre,
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = cream
                    )
                    Text(
                        text = "$ocupadas / $capacidad LUGARES",
                        fontSize = 9.5.sp,
                        letterSpacing = 1.6.sp,
                        color = gold
                    )
                }

                for (piso in 0 until mueble.pisos) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (piso < mueble.pisos - 1) 14.dp else 4.dp)
                    ) {
                        // Luz LED superior del nivel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            gold.copy(alpha = 0.55f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until mueble.columnas) {
                                val clave = "${piso}_${col}"
                                val idAsignado = mueble.asignaciones[clave]
                                val piezaSlot = idAsignado?.let { mapaPiezaPorId[it] }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.76f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (piezaSlot != null) Color(0xFF141824)
                                            else Color(0x66090B10)
                                        )
                                        .border(
                                            1.dp,
                                            if (piezaSlot != null) Color(0xFF6B5A2C) else Color(0xFF232530),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            val sel = CeldaSeleccionada(mueble.id, piso, col, piezaSlot)
                                            celdaActiva = sel
                                            mostrarSelectorPieza = piezaSlot == null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (piezaSlot != null) {
                                        val fotoFile = remember(piezaSlot.fotoPath) {
                                            resolverArchivo(piezaSlot.fotoPath)
                                        }
                                        FotoPieza(
                                            archivo = fotoFile,
                                            nombre = piezaSlot.nombre,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0f to Color.Transparent,
                                                        0.52f to Color.Transparent,
                                                        1f to Color(0xDD08090C)
                                                    )
                                                )
                                        )
                                        Text(
                                            text = piezaSlot.nombre,
                                            color = cream,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 12.sp,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 5.dp, vertical = 5.dp)
                                        )
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = "Colocar figura",
                                                tint = muted.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "P${piso + 1}·${col + 1}",
                                                fontSize = 9.sp,
                                                color = muted.copy(alpha = 0.7f),
                                                letterSpacing = 0.8.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Repisa de cristal templado
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0x33E8C97A),
                                            Color(0x99F5E3B3),
                                            Color(0x33E8C97A)
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }
    }

    // Hoja de acciones para celda ocupada
    val celda = celdaActiva
    if (celda != null && !mostrarSelectorPieza && celda.piezaActual != null) {
        val pieza = celda.piezaActual
        ModalBottomSheet(
            onDismissRequest = { celdaActiva = null },
            containerColor = Color(0xFF14161C),
            contentColor = cream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formatearUbicacionEstante(
                        estantes.find { it.id == celda.estanteId }?.nombre ?: "Estante",
                        celda.piso,
                        celda.columna
                    ).uppercase(),
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp,
                    color = gold
                )
                Text(
                    text = pieza.nombre,
                    fontFamily = FontFamily.Serif,
                    fontSize = 22.sp,
                    color = cream
                )
                Text(
                    text = listOfNotNull(pieza.franquicia, pieza.linea).joinToString(" · "),
                    fontSize = 12.sp,
                    color = muted
                )
                Spacer(Modifier.height(6.dp))

                AccionEstanteFila(
                    icono = Icons.AutoMirrored.Outlined.OpenInNew,
                    texto = "Abrir cédula completa",
                    colorIcono = gold,
                    colorTexto = cream,
                    onClick = {
                        celdaActiva = null
                        onAbrirPieza(pieza.id)
                    }
                )
                AccionEstanteFila(
                    icono = Icons.Outlined.SwapHoriz,
                    texto = "Cambiar por otra figura",
                    colorIcono = cream,
                    colorTexto = cream,
                    onClick = { mostrarSelectorPieza = true }
                )
                AccionEstanteFila(
                    icono = Icons.Outlined.RemoveCircleOutline,
                    texto = "Quitar de este lugar",
                    colorIcono = Color(0xFFE08888),
                    colorTexto = Color(0xFFE08888),
                    onClick = {
                        val clave = "${celda.piso}_${celda.columna}"
                        val actualizados = estantes.map { est ->
                            if (est.id == celda.estanteId) {
                                est.copy(asignaciones = est.asignaciones - clave)
                            } else est
                        }
                        actualizarEstantes(actualizados)
                        onAsignarUbicacion(pieza.id, null)
                        celdaActiva = null
                    }
                )
            }
        }
    }

    // Selector de figura para colocar en la celda elegida
    if (celda != null && mostrarSelectorPieza) {
        val estanteNombre = estantes.find { it.id == celda.estanteId }?.nombre ?: "Vitrina"
        val idsEnEsteEstante = estantes
            .find { it.id == celda.estanteId }
            ?.asignaciones
            ?.values
            ?.toSet()
            ?: emptySet()
        val ordenadas = remember(piezas, idsEnEsteEstante) {
            piezas.sortedBy { it.id in idsEnEsteEstante }
        }

        ModalBottomSheet(
            onDismissRequest = {
                mostrarSelectorPieza = false
                celdaActiva = null
            },
            containerColor = Color(0xFF14161C),
            contentColor = cream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "COLOCAR EN ${formatearUbicacionEstante(estanteNombre, celda.piso, celda.columna).uppercase()}",
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = gold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Elige la pieza",
                    fontFamily = FontFamily.Serif,
                    fontSize = 22.sp,
                    color = cream
                )
                Spacer(Modifier.height(12.dp))

                if (ordenadas.isEmpty()) {
                    Text(
                        text = "Aún no tienes figuras registradas en tu colección.",
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        color = muted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(ordenadas, key = { it.id }) { p ->
                            val fotoFile = remember(p.fotoPath) { resolverArchivo(p.fotoPath) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0E1016))
                                    .border(1.dp, Color(0xFF28251E), RoundedCornerShape(12.dp))
                                    .clickable {
                                        val clave = "${celda.piso}_${celda.columna}"
                                        val actualizados = estantes.map { est ->
                                            val limpias = est.asignaciones.filterValues { it != p.id }
                                            if (est.id == celda.estanteId) {
                                                est.copy(asignaciones = limpias + (clave to p.id))
                                            } else {
                                                est.copy(asignaciones = limpias)
                                            }
                                        }
                                        actualizarEstantes(actualizados)
                                        onAsignarUbicacion(
                                            p.id,
                                            formatearUbicacionEstante(estanteNombre, celda.piso, celda.columna)
                                        )
                                        mostrarSelectorPieza = false
                                        celdaActiva = null
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, Color(0xFF3E341D), RoundedCornerShape(8.dp))
                                ) {
                                    FotoPieza(
                                        archivo = fotoFile,
                                        nombre = p.nombre,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.nombre,
                                        color = cream,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(
                                        p.franquicia,
                                        p.ubicacion?.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(
                                        text = sub,
                                        color = muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    tint = gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo "+ Nuevo estante"
    if (mostrarDialogNuevo) {
        var nombreNuevo by remember { mutableStateOf("") }
        var pisosNuevo by remember { mutableIntStateOf(4) }
        var columnasNuevo by remember { mutableIntStateOf(3) }

        AlertDialog(
            onDismissRequest = { mostrarDialogNuevo = false },
            containerColor = Color(0xFF14161C),
            titleContentColor = cream,
            textContentColor = cream,
            title = {
                Text("Nuevo estante real", fontFamily = FontFamily.Serif)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nombreNuevo,
                        onValueChange = { nombreNuevo = it },
                        singleLine = true,
                        label = { Text("Nombre del mueble") },
                        placeholder = { Text("Ej. Vitrina Sala, Detolf #2") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = cream,
                            unfocusedTextColor = cream,
                            focusedBorderColor = gold,
                            unfocusedBorderColor = Color(0xFF2D281E),
                            focusedLabelColor = gold,
                            unfocusedLabelColor = muted
                        )
                    )
                    Column {
                        Text("Pisos: $pisosNuevo", fontSize = 12.sp, color = gold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (2..6).forEach { n ->
                                ChipNumeroEstante(
                                    valor = n,
                                    activo = pisosNuevo == n,
                                    gold = gold,
                                    onClick = { pisosNuevo = n }
                                )
                            }
                        }
                    }
                    Column {
                        Text("Espacios por piso: $columnasNuevo", fontSize = 12.sp, color = gold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (2..4).forEach { n ->
                                ChipNumeroEstante(
                                    valor = n,
                                    activo = columnasNuevo == n,
                                    gold = gold,
                                    onClick = { columnasNuevo = n }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val limpio = nombreNuevo.trim().ifBlank { "Estante ${estantes.size + 1}" }
                        val creado = EstanteFisico(
                            nombre = limpio,
                            pisos = pisosNuevo,
                            columnas = columnasNuevo
                        )
                        actualizarEstantes(estantes + creado)
                        estanteActivoId = creado.id
                        mostrarDialogNuevo = false
                    }
                ) {
                    Text("Crear", color = gold, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogNuevo = false }) {
                    Text("Cancelar", color = muted)
                }
            }
        )
    }
}

@Composable
private fun AccionEstanteFila(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String,
    colorIcono: Color,
    colorTexto: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E1016))
            .border(1.dp, Color(0xFF26231C), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(18.dp))
        Text(text = texto, color = colorTexto, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ChipNumeroEstante(
    valor: Int,
    activo: Boolean,
    gold: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (activo) Color(0xFF241E12) else Color(0xFF0E1016))
            .border(1.dp, if (activo) gold else Color(0xFF2A261E), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = valor.toString(),
            color = if (activo) gold else Color(0xFFAAA395),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
