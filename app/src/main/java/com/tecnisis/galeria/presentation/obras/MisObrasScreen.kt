package com.tecnisis.galeria.presentation.obras

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.tecnisis.galeria.presentation.componentes.abrirPdf
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecnisis.galeria.domain.model.EstadoObra
import com.tecnisis.galeria.domain.model.EstadoSolicitud
import com.tecnisis.galeria.domain.model.MAX_OBRAS_POR_SOLICITUD
import com.tecnisis.galeria.domain.model.Obra
import com.tecnisis.galeria.domain.model.SolicitudExhibicion
import com.tecnisis.galeria.domain.model.Tecnica
import com.tecnisis.galeria.presentation.componentes.BotonPrincipal
import com.tecnisis.galeria.presentation.componentes.EstadoPaso
import com.tecnisis.galeria.presentation.componentes.FilaPdf
import com.tecnisis.galeria.presentation.componentes.FotoObra
import com.tecnisis.galeria.presentation.componentes.LineaDeAvance
import com.tecnisis.galeria.presentation.componentes.PasoAvance
import com.tecnisis.galeria.presentation.componentes.TarjetaGaleria
import com.tecnisis.galeria.presentation.componentes.TituloSeccion
import com.tecnisis.galeria.presentation.theme.TecnisisGaleriaTheme
import com.tecnisis.galeria.presentation.theme.galeria
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MisObrasRoute(
    onRegistrar: () -> Unit,
    onEditar: (String) -> Unit,
    viewModel: MisObrasViewModel = viewModel(factory = MisObrasViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(uiState.mensaje) {
        val mensaje = uiState.mensaje ?: return@LaunchedEffect
        snackbar.showSnackbar(mensaje)
        viewModel.onMensajeMostrado()
    }

    // El documento ya está en la caché; se abre con la app de PDF del celular
    val contexto = LocalContext.current
    LaunchedEffect(uiState.pdfParaAbrir) {
        val ruta = uiState.pdfParaAbrir ?: return@LaunchedEffect
        viewModel.onPdfAbierto(abrirPdf(contexto, ruta))
    }

    // El permiso de notificaciones (Android 13+) se pide al confirmar el envío.
    // Si lo niega, todo sigue igual: la decisión igual aparece en Mis obras.
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val confirmarEnvio = {
        viewModel.onConfirmarEnvio()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    MisObrasScreen(
        uiState = uiState,
        snackbarHostState = snackbar,
        onRegistrar = onRegistrar,
        onAbrirObra = onEditar,
        onEnviar = viewModel::onEnviar,
        onConfirmarEnvio = confirmarEnvio,
        onCancelarEnvio = viewModel::onCancelarEnvio,
        onVerDocumento = viewModel::onVerDocumento,
        onVerDocumentoObra = viewModel::onVerDocumentoObra,
        onVerDocumentoVenta = viewModel::onVerDocumentoVenta
    )
}

@Composable
fun MisObrasScreen(
    uiState: MisObrasUiState,
    snackbarHostState: SnackbarHostState,
    onRegistrar: () -> Unit,
    onAbrirObra: (String) -> Unit,
    onEnviar: () -> Unit,
    onConfirmarEnvio: () -> Unit,
    onCancelarEnvio: () -> Unit,
    onVerDocumento: () -> Unit = {},
    onVerDocumentoObra: (String) -> Unit = {},
    onVerDocumentoVenta: (String) -> Unit = {}
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        when {
            uiState.cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            uiState.sinObras -> EstadoVacio(onRegistrar)
            else -> ListaObras(uiState, onRegistrar, onAbrirObra, onEnviar, onVerDocumento, onVerDocumentoObra, onVerDocumentoVenta)
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    if (uiState.confirmandoEnvio) {
        DialogoEnvio(uiState.obras.size, onConfirmarEnvio, onCancelarEnvio)
    }
}

@Composable
private fun EstadoVacio(onRegistrar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Mis obras", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 4.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MarcoVacio()
            Spacer(Modifier.height(20.dp))
            Text("Aún no registras obras", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Registra cada obra con su foto, técnica y medidas. Se guardan en tu celular hasta que envíes tu solicitud de exhibición.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            BotonPrincipal(texto = "Registrar mi primera obra", cargando = false, onClick = onRegistrar, icono = Icons.Filled.Add)
        }
    }
}

/** Marco vacío con tres pigmentos, como el logo. */
@Composable
private fun MarcoVacio() {
    val c = MaterialTheme.colorScheme
    val g = MaterialTheme.galeria
    Canvas(
        Modifier
            .size(132.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(c.surfaceContainerLowest)
    ) {
        val lado = size.minDimension
        val margen = lado * 0.23f
        drawRect(
            color = c.onSurface,
            topLeft = Offset(margen, margen),
            size = Size(lado - 2 * margen, lado - 2 * margen),
            style = Stroke(width = lado * 0.045f)
        )
        drawCircle(c.primary, radius = lado * 0.09f, center = Offset(lado * 0.42f, lado * 0.44f))
        drawCircle(g.pigmentoAmarillo, radius = lado * 0.076f, center = Offset(lado * 0.56f, lado * 0.47f))
        drawCircle(g.pigmentoRojo, radius = lado * 0.076f, center = Offset(lado * 0.48f, lado * 0.58f))
    }
}

@Composable
private fun ListaObras(
    uiState: MisObrasUiState,
    onRegistrar: () -> Unit,
    onAbrirObra: (String) -> Unit,
    onEnviar: () -> Unit,
    onVerDocumento: () -> Unit,
    onVerDocumentoObra: (String) -> Unit,
    onVerDocumentoVenta: (String) -> Unit
) {
    val solicitud = uiState.solicitud ?: return
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Mis obras", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 4.dp))
        Spacer(Modifier.height(16.dp))
        TarjetaSolicitud(solicitud, uiState.hayConexion, uiState.abriendoDocumento, onVerDocumento)
        Spacer(Modifier.height(22.dp))
        TituloSeccion("Obras · ${solicitud.obras.size}")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            solicitud.obras.forEach { obra ->
                TarjetaObra(
                    obra = obra,
                    estadoSolicitud = solicitud.estado,
                    editable = solicitud.esEditable,
                    onClick = { onAbrirObra(obra.id) },
                    abriendoDocumento = uiState.abriendoObra == obra.id,
                    onVerDocumento = { onVerDocumentoObra(obra.id) },
                    onVerDocumentoVenta = { onVerDocumentoVenta(obra.id) }
                )
            }
        }
        if (solicitud.esEditable) {
            Spacer(Modifier.height(12.dp))
            if (solicitud.admiteNuevaObra) {
                OutlinedButton(
                    onClick = onRegistrar,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, c.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Agregar otra obra")
                }
            } else {
                Text(
                    "Llegaste al máximo de $MAX_OBRAS_POR_SOLICITUD obras por solicitud.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            BotonPrincipal(
                texto = "Enviar solicitud · ${textoObras(solicitud.obras.size)}",
                cargando = uiState.enviando,
                onClick = onEnviar,
                icono = Icons.AutoMirrored.Filled.Send
            )
            Text(
                "Después de enviarla no podrás editar ni agregar obras.",
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        } else if (solicitud.admiteNuevaObra) {
            // HU07: la solicitud anterior ya se resolvió, así que puede armar una nueva
            Spacer(Modifier.height(24.dp))
            BotonPrincipal(texto = "Armar una nueva solicitud", cargando = false, onClick = onRegistrar, icono = Icons.Filled.Add)
        }
        Spacer(Modifier.height(24.dp))
    }
}



@Composable
private fun DialogoEnvio(cantidad: Int, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onCancelar,
        containerColor = c.surfaceContainerLowest,
        title = { Text("¿Enviar tu solicitud?", style = MaterialTheme.typography.titleLarge) },
        text = {
            val cuerpo = if (cantidad == 1)
                "Se enviará 1 obra al Anfitrión. Después ya no podrás editarla, borrarla ni agregar otras."
            else
                "Se enviarán $cantidad obras al Anfitrión. Después ya no podrás editarlas, borrarlas ni agregar otras."
            Text(
                "$cuerpo Si no tienes internet, tu solicitud se enviará sola cuando vuelva la conexión.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant
            )
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text("Enviar") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

internal fun textoObras(n: Int) = if (n == 1) "1 obra" else "$n obras"

/** 60.0 → "60"; 60.5 → "60.5". Lo usa también Registrar obra. */
internal fun Double.comoMedida(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

internal fun medidasDe(obra: Obra): String =
    listOfNotNull(obra.altoCm, obra.anchoCm, obra.profundidadCm).joinToString(" × ") { it.comoMedida() } + " cm"

// ---------- Previews ----------

private fun obraEjemplo(
    id: String, titulo: String, tecnica: Tecnica, alto: Double, ancho: Double,
    profundidad: Double? = null, nota: String = "", subida: Boolean = false,
    estado: EstadoObra = EstadoObra.BORRADOR, comentario: String? = null
) = Obra(
    id = id, solicitudId = "s1", titulo = titulo, tecnica = tecnica, altoCm = alto, anchoCm = ancho,
    profundidadCm = profundidad, fotoLocal = "", fotoUrl = if (subida) "https://ejemplo" else null,
    nota = nota, estado = estado, creadaEn = 0L, comentarioVeredicto = comentario
)

private fun solicitudEvaluada(terminada: Boolean) = solicitudEjemplo(EstadoSolicitud.APROBADA).copy(
    obras = listOf(
        obraEjemplo("1", "Mañana en Paracas", Tecnica.OLEO, 60.0, 80.0, subida = true, estado = if (terminada) EstadoObra.LISTA_EXHIBICION else EstadoObra.ACEPTADA,
            comentario = "Buena técnica y buen manejo de la luz. Cuidar el marco para la exhibición."),
        obraEjemplo("2", "Telar de Ocongate", Tecnica.TEXTIL, 120.0, 90.0, estado = EstadoObra.RECHAZADA,
            comentario = "Los bordes del tejido están deshilachados; no está en condiciones de exhibirse."),
        obraEjemplo("3", "Vasija nocturna", Tecnica.CERAMICA, 35.0, 22.0, 22.0,
            estado = if (terminada) EstadoObra.ACEPTADA else EstadoObra.EN_EVALUACION)
    )
)

private fun solicitudEjemplo(estado: EstadoSolicitud): SolicitudExhibicion {
    val estadoObra = when (estado) {
        EstadoSolicitud.ENVIADA -> EstadoObra.ENVIADA
        EstadoSolicitud.APROBADA -> EstadoObra.EN_EVALUACION
        EstadoSolicitud.RECHAZADA -> EstadoObra.NO_ADMITIDA
        else -> EstadoObra.BORRADOR
    }
    val enviada = estado != EstadoSolicitud.BORRADOR && estado != EstadoSolicitud.POR_ENVIAR
    return SolicitudExhibicion(
        id = "s1",
        estado = estado,
        creadaEn = 0L,
        enviadaEn = if (enviada) 1_794_000_000_000 else null,
        motivoRechazo = if (estado == EstadoSolicitud.RECHAZADA) "No hay Experto disponible para Textil en este momento." else null,
        resueltaEn = if (enviada && estado != EstadoSolicitud.ENVIADA) 1_794_100_000_000 else null,
        obras = listOf(
            obraEjemplo("1", "Mañana en Paracas", Tecnica.OLEO, 60.0, 80.0, nota = "Amanecer", subida = true, estado = estadoObra),
            obraEjemplo("2", "Telar de Ocongate", Tecnica.TEXTIL, 120.0, 90.0, estado = estadoObra),
            obraEjemplo("3", "Vasija nocturna", Tecnica.CERAMICA, 35.0, 22.0, 22.0, nota = "Barro", estado = estadoObra)
        )
    )
}

@Composable
private fun VistaPrevia(uiState: MisObrasUiState) {
    TecnisisGaleriaTheme {
        MisObrasScreen(
            uiState = uiState,
            snackbarHostState = remember { SnackbarHostState() },
            onRegistrar = {}, onAbrirObra = {}, onEnviar = {},
            onConfirmarEnvio = {}, onCancelarEnvio = {}
        )
    }
}

@Preview(name = "Borrador · claro", showBackground = true, heightDp = 1000)
@Preview(name = "Borrador · nocturno", showBackground = true, heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasBorradorPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEjemplo(EstadoSolicitud.BORRADOR)))

@Preview(name = "Sin obras · claro", showBackground = true)
@Preview(name = "Sin obras · nocturno", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasVaciaPreview() = VistaPrevia(MisObrasUiState(cargando = false))

@Preview(name = "Pendiente sin internet", showBackground = true, heightDp = 900)
@Composable
private fun MisObrasPendientePreview() = VistaPrevia(
    MisObrasUiState(cargando = false, hayConexion = false, solicitud = solicitudEjemplo(EstadoSolicitud.POR_ENVIAR))
)

@Preview(name = "Enviada · claro", showBackground = true, heightDp = 900)
@Preview(name = "Enviada · nocturno", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasEnviadaPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEjemplo(EstadoSolicitud.ENVIADA)))

@Preview(name = "Aprobada · claro", showBackground = true, heightDp = 1000)
@Preview(name = "Aprobada · nocturno", showBackground = true, heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasAprobadaPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEjemplo(EstadoSolicitud.APROBADA)))

@Preview(name = "Rechazada · claro", showBackground = true, heightDp = 1000)
@Preview(name = "Rechazada · nocturno", showBackground = true, heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasRechazadaPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEjemplo(EstadoSolicitud.RECHAZADA)))

@Preview(name = "Evaluación en curso · claro", showBackground = true, heightDp = 1150)
@Preview(name = "Evaluación en curso · nocturno", showBackground = true, heightDp = 1150, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MisObrasEvaluacionPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEvaluada(terminada = false)))

@Preview(name = "Evaluación terminada", showBackground = true, heightDp = 1150)
@Composable
private fun MisObrasEvaluadaPreview() =
    VistaPrevia(MisObrasUiState(cargando = false, solicitud = solicitudEvaluada(terminada = true)))