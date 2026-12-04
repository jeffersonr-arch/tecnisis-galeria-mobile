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

private val formatoEnvio = SimpleDateFormat("d MMM · h:mm a", Locale.forLanguageTag("es-PE"))
private val formatoDia = SimpleDateFormat("d MMM", Locale.forLanguageTag("es-PE"))

@Composable
internal fun TarjetaSolicitud(solicitud: SolicitudExhibicion, hayConexion: Boolean, abriendoDocumento: Boolean, onVerDocumento: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val cantidad = solicitud.obras.size
    TarjetaGaleria {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Solicitud de exhibición", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            val (fondo, texto) = coloresSolicitud(solicitud.estado)
            ChipTexto(solicitud.estado.etiqueta, fondo, texto)
        }
        Spacer(Modifier.height(12.dp))
        when (solicitud.estado) {
            EstadoSolicitud.BORRADOR -> Text(
                "${textoObras(cantidad)} ${if (cantidad == 1) "guardada" else "guardadas"} en tu celular. " +
                        "Cuando estén completas, envía la solicitud al Anfitrión.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant
            )
            EstadoSolicitud.POR_ENVIAR -> AvisoEnvio(hayConexion)
            EstadoSolicitud.ENVIADA -> LineaDeAvance(pasosEnviada(solicitud))
            EstadoSolicitud.APROBADA, EstadoSolicitud.RECHAZADA ->
                Resolucion(solicitud, abriendoDocumento, onVerDocumento)
        }
    }
}

/** Avance, motivo (si se rechazó) y su copia del documento. */
@Composable
private fun Resolucion(solicitud: SolicitudExhibicion, abriendoDocumento: Boolean, onVerDocumento: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val aprobada = solicitud.estado == EstadoSolicitud.APROBADA
    LineaDeAvance(pasosResuelta(solicitud))
    if (!aprobada && !solicitud.motivoRechazo.isNullOrBlank()) {
        Spacer(Modifier.height(4.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.errorContainer)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text("MOTIVO DEL ANFITRIÓN", style = MaterialTheme.typography.labelSmall, color = c.onErrorContainer)
            Spacer(Modifier.height(4.dp))
            Text(solicitud.motivoRechazo, style = MaterialTheme.typography.bodyMedium, color = c.onErrorContainer)
        }
    }
    Spacer(Modifier.height(12.dp))
    FilaPdf(
        titulo = if (aprobada) "Mi documento de aprobación" else "Mi documento de rechazo",
        subtitulo = null,
        onClick = onVerDocumento,
        cargando = abriendoDocumento,
        icono = Icons.Outlined.FileDownload,
        fondo = c.surfaceVariant
    )
}

private fun pasosResuelta(s: SolicitudExhibicion): List<PasoAvance> {
    val enviada = PasoAvance(
        "Solicitud enviada",
        listOfNotNull(s.enviadaEn?.let { formatoEnvio.format(Date(it)) }, textoObras(s.obras.size)).joinToString(" · "),
        EstadoPaso.COMPLETO
    )
    val fecha = s.resueltaEn?.let { " el ${formatoDia.format(Date(it))}" }.orEmpty()
    return if (s.estado == EstadoSolicitud.APROBADA) listOf(
        enviada,
        PasoAvance("Asignación de expertos", "Aprobada$fecha", EstadoPaso.COMPLETO),
        pasoEvaluacion(s)
    ) else listOf(
        enviada,
        PasoAvance("Revisión del Anfitrión", "Rechazada$fecha", EstadoPaso.COMPLETO)
    )
}

/** En curso mientras alguna obra siga "en evaluación"; completo cuando todas tienen veredicto. */
private fun pasoEvaluacion(s: SolicitudExhibicion): PasoAvance = when {
    s.evaluacionTerminada -> PasoAvance(
        "Evaluación artística",
        "Terminada · ${cantidadTexto(s.cantidadAceptadas, "aceptada", "aceptadas")}, " +
                cantidadTexto(s.cantidadRechazadas, "rechazada", "rechazadas"),
        EstadoPaso.COMPLETO
    )
    s.cantidadEvaluadas == 0 -> PasoAvance("Evaluación artística", "Tus obras están con los Expertos", EstadoPaso.ACTUAL)
    else -> PasoAvance("Evaluación artística", "${s.cantidadEvaluadas} de ${s.obras.size} obras evaluadas", EstadoPaso.ACTUAL)
}

private fun cantidadTexto(n: Int, singular: String, plural: String) = "$n ${if (n == 1) singular else plural}"

@Composable
private fun AvisoEnvio(hayConexion: Boolean) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.secondaryContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(
            if (hayConexion) Icons.Outlined.CloudUpload else Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = c.onSecondaryContainer,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            if (hayConexion) "Enviando tu solicitud: las fotos suben en segundo plano. Ya no puedes editar las obras."
            else "Sin conexión. Tu solicitud se enviará sola cuando vuelva internet; puedes cerrar la app.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSecondaryContainer
        )
    }
}

private fun pasosEnviada(s: SolicitudExhibicion) = listOf(
    PasoAvance(
        "Solicitud enviada",
        listOfNotNull(s.enviadaEn?.let { formatoEnvio.format(Date(it)) }, textoObras(s.obras.size)).joinToString(" · "),
        EstadoPaso.COMPLETO
    ),
    PasoAvance("Asignación de expertos", "En revisión del Anfitrión", EstadoPaso.ACTUAL),
    PasoAvance("Aprobación de la solicitud", "Pendiente", EstadoPaso.PENDIENTE)
)

@Composable
internal fun TarjetaObra(obra: Obra, estadoSolicitud: EstadoSolicitud, editable: Boolean, onClick: () -> Unit, abriendoDocumento: Boolean = false, onVerDocumento: () -> Unit = {}, onVerDocumentoVenta: () -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = editable,
        shape = MaterialTheme.shapes.medium,
        color = c.surfaceContainerLowest,
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FotoObra(obra.fotoLocal, Modifier.size(72.dp), ladoMaximo = 240)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(obra.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${obra.tecnica.etiqueta} · ${medidasDe(obra)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val (texto, fondo, color) = chipDeObra(obra, estadoSolicitud)
                        ChipTexto(texto, fondo, color)
                        if (obra.nota.isNotBlank()) {
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Outlined.Mic, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Nota", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        }
                    }
                }
                if (editable) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Editar", tint = c.outline)
                }
            }
            // El comentario del Especialista (sin su nombre). Si no escribió nada, no aparece nada
            val comentario = obra.comentarioVeredicto
            if (obra.estado.tieneVeredicto && !comentario.isNullOrBlank()) {
                val aceptada = obra.estado != EstadoObra.RECHAZADA
                val color = if (aceptada) c.onTertiaryContainer else c.onErrorContainer
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (aceptada) c.tertiaryContainer else c.errorContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("COMENTARIO DEL EXPERTO", style = MaterialTheme.typography.labelSmall, color = color)
                    Spacer(Modifier.height(3.dp))
                    Text(comentario, style = MaterialTheme.typography.bodyMedium, color = color)
                }
            }
            // El documento de rechazo (copia del artista). Si no existe, el ViewModel avisa
            if (obra.estado == EstadoObra.RECHAZADA) {
                FilaPdf(
                    titulo = "Mi documento de rechazo",
                    subtitulo = null,
                    onClick = onVerDocumento,
                    cargando = abriendoDocumento,
                    icono = Icons.Outlined.FileDownload,
                    fondo = c.surfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                )
            }
            // El documento de venta (copia del artista) de la obra lista para exhibición
            if (obra.estado == EstadoObra.LISTA_EXHIBICION) {
                FilaPdf(
                    titulo = "Mi documento de venta",
                    subtitulo = null,
                    onClick = onVerDocumentoVenta,
                    cargando = abriendoDocumento,
                    icono = Icons.Outlined.FileDownload,
                    fondo = c.surfaceVariant,
                    selloFondo = c.tertiaryContainer,
                    selloTexto = c.onTertiaryContainer,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ChipTexto(texto: String, fondo: Color, color: Color) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun coloresSolicitud(estado: EstadoSolicitud): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (estado) {
        EstadoSolicitud.BORRADOR -> c.surfaceVariant to c.onSurfaceVariant
        EstadoSolicitud.POR_ENVIAR, EstadoSolicitud.ENVIADA -> c.secondaryContainer to c.onSecondaryContainer
        EstadoSolicitud.APROBADA -> c.tertiaryContainer to c.onTertiaryContainer
        EstadoSolicitud.RECHAZADA -> c.errorContainer to c.onErrorContainer
    }
}

/** Mientras espera el envío, cada obra dice si su foto ya subió (lo que hace WorkManager). */
@Composable
private fun chipDeObra(obra: Obra, estadoSolicitud: EstadoSolicitud): Triple<String, Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (estadoSolicitud) {
        EstadoSolicitud.BORRADOR -> Triple("Borrador", c.surfaceVariant, c.onSurfaceVariant)
        EstadoSolicitud.POR_ENVIAR ->
            if (obra.fotoSubida) Triple("Foto subida", c.tertiaryContainer, c.onTertiaryContainer)
            else Triple("Foto en espera", c.secondaryContainer, c.onSecondaryContainer)
        else -> when (obra.estado) {
            EstadoObra.NO_ADMITIDA, EstadoObra.RECHAZADA ->
                Triple(obra.estado.etiqueta, c.errorContainer, c.onErrorContainer)
            EstadoObra.ACEPTADA, EstadoObra.LISTA_EXHIBICION ->
                Triple(obra.estado.etiqueta, c.tertiaryContainer, c.onTertiaryContainer)
            else -> Triple(obra.estado.etiqueta, c.primaryContainer, c.onPrimaryContainer)
        }
    }
}