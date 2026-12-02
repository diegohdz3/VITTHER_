package com.diego.vitther.ui.screens.home

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.diego.vitther.R
import com.diego.vitther.domain.model.ResumenMuseoModel
import com.diego.vitther.ui.components.*
import com.diego.vitther.ui.theme.VITTHERTheme
import java.util.Locale
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

private val GoldLouvre = Color(0xFFE8C97A)
private val MutedLouvre = Color(0xFF8D8777)
private val PlaqueBorderGold = Color(0xFF4A3D1C)
private val VioletLimited = Color(0xFFB9A3E6)

@Composable
fun HomeRoute(
    onPiezaClick: (Long) -> Unit,
    onAbrirColeccion: () -> Unit = {},
    onAgregarPieza: () -> Unit = {},
    vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            estado = estado,
            onPiezaClick = onPiezaClick,
            onAbrirColeccion = onAbrirColeccion,
            onAgregarPieza = onAgregarPieza,
            mostrarNichoAgregar = true
        )
        NotaCuratorialPrimerIngreso(
            moduloKey = "inicio",
            titulo = "Tu galería principal",
            descripcion = "Esta es la vitrina destacada de tu museo personal:",
            puntos = listOf(
                "Desliza entre tus piezas exhibidas o toca un nicho para abrir su Cédula oficial.",
                "Llega al nicho “+” al final del carrusel para incorporar una nueva figura.",
                "El botón central inferior abre tu catálogo completo por salas."
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }
}

/**
 * Pantalla de Inicio con inspiración en el Museo del Louvre:
 * Cielo nocturno parisino, Pirámide de Cristal reticulada detrás del carrusel,
 * nichos arqueados iluminados, cartela de museo con filetes dorados e indicadores mini-nicho.
 */
@Composable
fun HomeScreen(
    estado: HomeUiState,
    onPiezaClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onAbrirColeccion: () -> Unit = {},
    onAgregarPieza: () -> Unit = {},
    mostrarNichoAgregar: Boolean = false
) {
    val louvreBackground = Brush.verticalGradient(
        0.0f to Color(0xFF0B1224),
        0.28f to Color(0xFF0A0D17),
        0.58f to Color(0xFF0A0A0A),
        1.0f to Color(0xFF0A0A0A)
    )

    val inclinacion by rememberInclinacionVitrina()
    var mostrarModoExhibicion by remember { mutableStateOf(false) }
    var indiceExhibicion by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(louvreBackground)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val ancho = maxWidth
            val anchoNicho = 260.dp
            val altoNicho = 390.dp

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 18.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. HEADER: Emblema VITTHER + Botón Modo Exhibición + "Tu museo, hoy."
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        VittherLogo(
                            size = 46.dp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        if (estado is HomeUiState.Contenido && estado.piezas.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x9912141C))
                                    .border(1.dp, Color(0xFF3E341D), CircleShape)
                                    .clickable { mostrarModoExhibicion = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fullscreen,
                                    contentDescription = "Modo exhibición de museo",
                                    tint = GoldLouvre,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildAnnotatedString {
                            append("Tu museo, ")
                            withStyle(
                                SpanStyle(
                                    fontStyle = FontStyle.Italic,
                                    color = GoldLouvre
                                )
                            ) {
                                append("hoy.")
                            }
                        },
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFFF2EAD8),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(6.dp))

                when (estado) {
                    HomeUiState.Cargando -> CircularProgressIndicator(
                        modifier = Modifier.padding(48.dp),
                        color = GoldLouvre
                    )

                    HomeUiState.Error -> Text(
                        text = stringResource(R.string.home_error),
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = MutedLouvre
                    )

                    is HomeUiState.Vacia -> {
                        if (mostrarNichoAgregar) {
                            // Escenario Louvre con el nicho arqueado esperando la primera pieza
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(430.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                PiramideLouvreCanvas(
                                    modifier = Modifier
                                        .width(390.dp)
                                        .height(360.dp)
                                        .graphicsLayer {
                                            translationX = -inclinacion.x * 14f
                                            translationY = -inclinacion.y * 8f
                                        }
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 14.dp)
                                        .width(anchoNicho)
                                        .height(altoNicho)
                                        .efectoVitrina3D(inclinacion, intensidadRotacion = 5.5f)
                                ) {
                                    NichoAgregarCard(
                                        onClick = onAgregarPieza,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                BaseLuzNichoLouvre(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                )
                            }

                            PlacaMuseoLouvre(
                                franquicia = "TU PRÓXIMA PIEZA",
                                fabricante = null,
                                titulo = "Un nicho te espera",
                                ubicacion = "Toca para añadir",
                                edicionLimitada = false,
                                numeroEdicion = null,
                                onClick = onAgregarPieza
                            )

                            Spacer(Modifier.height(16.dp))
                            IndicadoresCarrusel(total = 1, actual = 0)
                        }

                        // Mensaje curatorial discreto (y compatible con pruebas de estado vacío)
                        Column(
                            Modifier.padding(horizontal = 32.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_vacia),
                                fontSize = if (mostrarNichoAgregar) 13.sp else 20.sp,
                                fontFamily = FontFamily.Serif,
                                color = if (mostrarNichoAgregar) MutedLouvre else Color(0xFFF2EAD8),
                                textAlign = TextAlign.Center
                            )
                            if (!mostrarNichoAgregar) {
                                Text(
                                    text = stringResource(R.string.home_vacia_descripcion),
                                    textAlign = TextAlign.Center,
                                    color = MutedLouvre,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        estado.diasHastaCapsula?.let { dias ->
                            AvisoCapsulaLouvre(dias)
                        }
                    }

                    is HomeUiState.Contenido -> {
                        val piezas = estado.piezas
                        val totalPaginas = piezas.size + if (mostrarNichoAgregar) 1 else 0
                        if (totalPaginas > 0) {
                            val pager = rememberPagerState(pageCount = { totalPaginas })
                            val scope = rememberCoroutineScope()
                            val actual by remember { derivedStateOf { pager.currentPage } }
                            val moviendo by remember { derivedStateOf { pager.isScrollInProgress } }
                            LaunchedEffect(actual, piezas.size) {
                                if (piezas.isNotEmpty()) {
                                    indiceExhibicion = actual.coerceIn(0, piezas.size - 1)
                                }
                            }

                            // 2. ESCENARIO LOUVRE: Pirámide de cristal + Carrusel de nichos arqueados + Reflejo de luz
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(430.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                PiramideLouvreCanvas(
                                    modifier = Modifier
                                        .width(390.dp)
                                        .height(360.dp)
                                        .graphicsLayer {
                                            translationX = -inclinacion.x * 14f
                                            translationY = -inclinacion.y * 8f
                                        }
                                )

                                HorizontalPager(
                                    state = pager,
                                    pageSize = PageSize.Fixed(anchoNicho),
                                    contentPadding = PaddingValues(
                                        start = (ancho - anchoNicho) / 2,
                                        end = (ancho - anchoNicho) / 2,
                                        top = 14.dp,
                                        bottom = 26.dp
                                    ),
                                    pageSpacing = 16.dp,
                                    beyondViewportPageCount = 2,
                                    key = { idx ->
                                        if (idx < piezas.size) "pieza_${piezas[idx].id}" else "nicho_agregar"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { pagina ->
                                    val esCentralFijo = pagina == actual && !moviendo
                                    val inclinacionPagina = if (esCentralFijo) inclinacion else Offset.Zero
                                    val modifierEscala = Modifier
                                        .width(anchoNicho)
                                        .height(altoNicho)
                                        .graphicsLayer {
                                            val offset = (pager.currentPage - pagina) + pager.currentPageOffsetFraction
                                            val distancia = offset.absoluteValue.coerceIn(0f, 1.5f)
                                            val escala = 1f - 0.10f * distancia.coerceAtMost(1f)
                                            scaleX = escala
                                            scaleY = escala
                                            translationY = if (distancia < 0.25f) (-4).dp.toPx() else 0f
                                            alpha = (1f - 0.62f * distancia.coerceAtMost(1f)).coerceAtLeast(0.38f)
                                        }
                                        .then(
                                            if (esCentralFijo) {
                                                Modifier.efectoVitrina3D(inclinacion, intensidadRotacion = 7.5f)
                                            } else {
                                                Modifier
                                            }
                                        )

                                    if (pagina < piezas.size) {
                                        val pieza = piezas[pagina]
                                        PiezaCarouselCard(
                                            foto = pieza.foto,
                                            nombre = pieza.nombre,
                                            enabled = esCentralFijo,
                                            onClick = { onPiezaClick(pieza.id) },
                                            modifier = modifierEscala,
                                            inclinacion = inclinacionPagina
                                        )
                                    } else {
                                        NichoAgregarCard(
                                            enabled = esCentralFijo,
                                            onClick = onAgregarPieza,
                                            modifier = modifierEscala
                                        )
                                    }
                                }

                                // Flechas laterales circulares (.arr)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 195.dp, start = 10.dp, end = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FlechaCarrusel(
                                        anterior = true,
                                        enabled = actual > 0 && !moviendo,
                                        onClick = {
                                            scope.launch {
                                                pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0))
                                            }
                                        }
                                    )
                                    FlechaCarrusel(
                                        anterior = false,
                                        enabled = actual < totalPaginas - 1 && !moviendo,
                                        onClick = {
                                            scope.launch {
                                                pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(totalPaginas - 1))
                                            }
                                        }
                                    )
                                }

                                // Línea base dorada (.base) y charco de luz reflejada (.pool)
                                BaseLuzNichoLouvre(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                )
                            }

                            // 3. PLACA / CARTELA DE MUSEO (.plq)
                            val indiceSeguro = actual.coerceIn(0, totalPaginas - 1)
                            AnimatedContent(
                                targetState = indiceSeguro,
                                modifier = Modifier.fillMaxWidth(),
                                transitionSpec = {
                                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                        slideInVertically(tween(260)) { it / 6 })
                                        .togetherWith(fadeOut(tween(160)))
                                },
                                label = "placaLouvre"
                            ) { idxPlaca ->
                                if (idxPlaca < piezas.size) {
                                    val central = piezas[idxPlaca]
                                    PlacaMuseoLouvre(
                                        franquicia = central.franquicia,
                                        fabricante = central.linea,
                                        titulo = central.nombre,
                                        ubicacion = central.ubicacion?.takeIf { it.isNotBlank() } ?: "En exhibición",
                                        edicionLimitada = central.edicionLimitada,
                                        numeroEdicion = central.numeroEdicion,
                                        onClick = { onPiezaClick(central.id) }
                                    )
                                } else {
                                    PlacaMuseoLouvre(
                                        franquicia = "TU PRÓXIMA PIEZA",
                                        fabricante = null,
                                        titulo = "Un nicho te espera",
                                        ubicacion = "Toca para añadir",
                                        edicionLimitada = false,
                                        numeroEdicion = null,
                                        onClick = onAgregarPieza
                                    )
                                }
                            }

                            // 4. INDICADORES MINI-NICHO (.dots)
                            Spacer(Modifier.height(16.dp))
                            IndicadoresCarrusel(
                                total = totalPaginas,
                                actual = indiceSeguro,
                                modifier = Modifier.widthIn(max = ancho - 48.dp)
                            )

                            estado.diasHastaCapsula?.let { dias ->
                                Spacer(Modifier.height(14.dp))
                                AvisoCapsulaLouvre(dias)
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarModoExhibicion && estado is HomeUiState.Contenido && estado.piezas.isNotEmpty()) {
        ModoExhibicionMuseoDialog(
            piezas = estado.piezas,
            inicialIdx = indiceExhibicion,
            inclinacion = inclinacion,
            onDismiss = { mostrarModoExhibicion = false }
        )
    }
}

@Composable
private fun ModoExhibicionMuseoDialog(
    piezas: List<PiezaHome>,
    inicialIdx: Int,
    inclinacion: Offset,
    onDismiss: () -> Unit
) {
    val vistaActual = LocalView.current
    DisposableEffect(vistaActual) {
        val window = (vistaActual.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var indice by remember { mutableIntStateOf(inicialIdx.coerceIn(0, (piezas.size - 1).coerceAtLeast(0))) }
    var enPausa by remember { mutableStateOf(false) }
    val progreso = remember { Animatable(0f) }

    LaunchedEffect(indice, enPausa, piezas.size) {
        if (piezas.size <= 1) {
            progreso.snapTo(1f)
            return@LaunchedEffect
        }
        if (enPausa) {
            progreso.snapTo(progreso.value)
            return@LaunchedEffect
        }
        progreso.snapTo(0f)
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 8000, easing = LinearEasing)
        )
        indice = (indice + 1) % piezas.size
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF090E1C),
                        0.55f to Color(0xFF070708),
                        1.0f to Color(0xFF050506)
                    )
                )
        ) {
            PiramideLouvreCanvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(420.dp)
                    .height(380.dp)
                    .graphicsLayer {
                        translationX = -inclinacion.x * 16f
                        translationY = -inclinacion.y * 10f
                        alpha = 0.72f
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MODO EXHIBICIÓN",
                        fontSize = 10.sp,
                        letterSpacing = 3.2.sp,
                        color = GoldLouvre
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (piezas.size > 1) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF141720))
                                    .border(1.dp, PlaqueBorderGold, CircleShape)
                                    .clickable { enPausa = !enPausa },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (enPausa) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                    contentDescription = if (enPausa) "Reanudar rotación" else "Pausar rotación",
                                    tint = GoldLouvre,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF141720))
                                .border(1.dp, Color(0xFF332D22), CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Cerrar modo exhibición",
                                tint = Color(0xFFF2EAD8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                AnimatedContent(
                    targetState = indice,
                    transitionSpec = {
                        (fadeIn(tween(520, easing = FastOutSlowInEasing))) togetherWith
                            (fadeOut(tween(420)))
                    },
                    label = "exhibicionPieza"
                ) { idxAnim ->
                    val actual = piezas[idxAnim]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PiezaCarouselCard(
                            foto = actual.foto,
                            nombre = actual.nombre,
                            enabled = false,
                            onClick = {},
                            modifier = Modifier
                                .width(272.dp)
                                .height(404.dp)
                                .efectoVitrina3D(inclinacion, intensidadRotacion = 8.5f),
                            inclinacion = inclinacion
                        )
                        Spacer(Modifier.height(22.dp))
                        PlacaMuseoLouvre(
                            franquicia = actual.franquicia,
                            fabricante = actual.linea,
                            titulo = actual.nombre,
                            ubicacion = actual.ubicacion?.takeIf { it.isNotBlank() } ?: "En exhibición",
                            edicionLimitada = actual.edicionLimitada,
                            numeroEdicion = actual.numeroEdicion,
                            onClick = {}
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (piezas.size > 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF232018))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progreso.value.coerceIn(0f, 1f))
                                .background(GoldLouvre)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141720))
                            .border(1.dp, PlaqueBorderGold, CircleShape)
                            .clickable(enabled = piezas.size > 1) {
                                indice = if (indice == 0) piezas.lastIndex else indice - 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Pieza anterior",
                            tint = GoldLouvre,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "${indice + 1} / ${piezas.size} · VITTHER",
                        fontSize = 10.sp,
                        letterSpacing = 2.4.sp,
                        color = MutedLouvre
                    )

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141720))
                            .border(1.dp, PlaqueBorderGold, CircleShape)
                            .clickable(enabled = piezas.size > 1) {
                                indice = (indice + 1) % piezas.size
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Siguiente pieza",
                            tint = GoldLouvre,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Pirámide de cristal del Louvre dibujada con retícula de rombos dorados (idéntica al SVG #pyr del HTML). */
@Composable
private fun PiramideLouvreCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 390f
        val sy = h / 360f
        val strokeColor = GoldLouvre.copy(alpha = 0.16f)
        val strokeWidth = 0.85.dp.toPx()

        // Triángulo exterior: M195 10 L20 330 H370 Z
        val outerPath = Path().apply {
            moveTo(195f * sx, 10f * sy)
            lineTo(20f * sx, 330f * sy)
            lineTo(370f * sx, 330f * sy)
            close()
        }
        drawPath(outerPath, color = strokeColor, style = Stroke(width = strokeWidth))

        // Retícula interior de 8 divisiones diagonales cruzadas
        val n = 8
        for (i in 1 until n) {
            val t = i.toFloat() / n.toFloat()
            val baseX = (20f + 350f * t) * sx
            val baseY = 330f * sy

            val rightEdgeX = (195f + 175f * t) * sx
            val rightEdgeY = (10f + 320f * t) * sy
            drawLine(
                color = strokeColor,
                start = Offset(baseX, baseY),
                end = Offset(rightEdgeX, rightEdgeY),
                strokeWidth = strokeWidth
            )

            val leftEdgeX = (20f + 175f * t) * sx
            val leftEdgeY = (330f - 320f * t) * sy
            drawLine(
                color = strokeColor,
                start = Offset(baseX, baseY),
                end = Offset(leftEdgeX, leftEdgeY),
                strokeWidth = strokeWidth
            )
        }
    }
}

/** Línea de horizonte dorada (.base) y reflejo elíptico en el piso (.pool) debajo del nicho activo. */
@Composable
private fun BaseLuzNichoLouvre(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.height(34.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // .base (bottom: 24px, height: 1px)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.25f to Color(0xFF6B5A2C),
                        0.75f to Color(0xFF6B5A2C),
                        1.0f to Color.Transparent
                    )
                )
        )
        // .pool (width: 230dp, height: 22dp, radial glow)
        Canvas(
            modifier = Modifier
                .width(230.dp)
                .height(22.dp)
                .align(Alignment.BottomCenter)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldLouvre.copy(alpha = 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.width * 0.52f
                )
            )
        }
    }
}

/** Cartela / Placa de museo (.plq) con filetes horizontales dorados arriba y abajo. */
@Composable
private fun PlacaMuseoLouvre(
    franquicia: String,
    fabricante: String?,
    titulo: String,
    ubicacion: String,
    edicionLimitada: Boolean,
    numeroEdicion: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(color = PlaqueBorderGold, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // .mk: Franquicia (y fabricante si existe)
            val textoFranquicia = franquicia.uppercase(Locale.forLanguageTag("es-MX"))
            Text(
                text = buildAnnotatedString {
                    append(textoFranquicia)
                    fabricante?.takeIf { it.isNotBlank() }?.let { fab ->
                        append(" · ")
                        withStyle(SpanStyle(color = Color(0xFFF2EAD8), fontWeight = FontWeight.Normal)) {
                            append(fab.uppercase(Locale.forLanguageTag("es-MX")))
                        }
                    }
                },
                fontSize = 11.sp,
                letterSpacing = 1.8.sp,
                color = MutedLouvre,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            // h2: Nombre de la pieza
            Text(
                text = titulo,
                fontSize = 27.sp,
                lineHeight = 30.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF2EAD8),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            // .meta: Ubicación + etiqueta de edición limitada si aplica
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ubicacion,
                    fontSize = 12.sp,
                    color = MutedLouvre,
                    fontWeight = FontWeight.Light
                )
                if (edicionLimitada) {
                    val etiqueta = numeroEdicion?.takeIf { it.isNotBlank() }
                        ?.let { "Edición limitada · $it" } ?: "Edición limitada"
                    Box(
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = VioletLimited.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(99.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = etiqueta,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = VioletLimited
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = PlaqueBorderGold, thickness = 1.dp)
    }
}

@Composable
private fun AvisoCapsulaLouvre(dias: Long) {
    val texto = if (dias == 0L) {
        stringResource(R.string.home_capsula_hoy)
    } else {
        pluralStringResource(
            R.plurals.home_capsula_dias,
            dias.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            dias
        )
    }
    Text(
        text = texto,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        color = MutedLouvre,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
    )
}

@Preview(showBackground = true, widthDp = 393, heightDp = 780)
@Composable
private fun HomePreview() {
    VITTHERTheme {
        HomeScreen(
            estado = HomeUiState.Contenido(
                piezas = listOf(
                    PiezaHome(
                        id = 1,
                        nombre = "Guts Berserker Armor",
                        franquicia = "Berserk",
                        linea = "Threezero",
                        edicionLimitada = true,
                        ubicacion = "Estante 3 · lateral"
                    ),
                    PiezaHome(
                        id = 2,
                        nombre = "Link Tears of the Kingdom",
                        franquicia = "The Legend of Zelda",
                        linea = "Figma",
                        ubicacion = "Estante 1"
                    )
                ),
                diasHastaCapsula = 7,
                resumen = ResumenMuseoModel(6, 4, 2, 5, 4500000L)
            ),
            onPiezaClick = {},
            mostrarNichoAgregar = true
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 780)
@Composable
private fun HomeVaciaPreview() {
    VITTHERTheme {
        HomeScreen(
            estado = HomeUiState.Vacia(),
            onPiezaClick = {},
            mostrarNichoAgregar = true
        )
    }
}
