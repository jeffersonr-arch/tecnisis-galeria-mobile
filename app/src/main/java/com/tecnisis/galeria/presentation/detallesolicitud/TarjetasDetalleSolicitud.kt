package com.tecnisis.galeria.presentation.detallesolicitud

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecnisis.galeria.domain.model.CARGA_MAXIMA
import com.tecnisis.galeria.domain.model.CandidatoExperto
import com.tecnisis.galeria.domain.model.CopiaDocumento
import com.tecnisis.galeria.domain.model.EstadoAnalisis
import com.tecnisis.galeria.domain.model.EstadoEspecialista
import com.tecnisis.galeria.domain.model.EstadoObra
import com.tecnisis.galeria.domain.model.EstadoSolicitud
import com.tecnisis.galeria.domain.model.MOTIVO_MAXIMO
import com.tecnisis.galeria.domain.model.PerfilEspecialista
import com.tecnisis.galeria.domain.model.ObraEnRevision
import com.tecnisis.galeria.domain.model.SolicitudEnRevision
import com.tecnisis.galeria.domain.model.Tecnica
import com.tecnisis.galeria.domain.model.seleccionInicial
import com.tecnisis.galeria.presentation.componentes.abrirPdf
import com.tecnisis.galeria.presentation.componentes.Aviso
import com.tecnisis.galeria.presentation.componentes.BarraConVolver
import com.tecnisis.galeria.presentation.componentes.ChipColor
import com.tecnisis.galeria.presentation.componentes.ChipEstadoObra
import com.tecnisis.galeria.presentation.componentes.FilaPdf
import com.tecnisis.galeria.presentation.componentes.FilaExperto
import com.tecnisis.galeria.presentation.componentes.FotoRemota
import com.tecnisis.galeria.presentation.componentes.TarjetaGaleria
import com.tecnisis.galeria.presentation.componentes.TituloSeccion
import com.tecnisis.galeria.presentation.componentes.iniciales
import com.tecnisis.galeria.presentation.componentes.rememberFotoRemota
import com.tecnisis.galeria.presentation.theme.TecnisisGaleriaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val formatoFecha = SimpleDateFormat("d MMM · h:mm a", Locale.forLanguageTag("es-PE"))

@Composable
internal fun TarjetaSocio(s: SolicitudEnRevision) {
    val c = MaterialTheme.colorScheme
    val (fondo, texto) = when (s.estado) {
        EstadoSolicitud.APROBADA -> c.tertiaryContainer to c.onTertiaryContainer
        EstadoSolicitud.RECHAZADA -> c.errorContainer to c.onErrorContainer
        else -> c.secondaryContainer to c.onSecondaryContainer
    }
    TarjetaGaleria(relleno = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.primaryContainer),
                contentAlignment = Alignment.Center
            ) { Text(iniciales(s.nombreSocio), style = MaterialTheme.typography.titleSmall, color = c.onPrimaryContainer) }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
            ) {
                Text(s.nombreSocio, style = MaterialTheme.typography.titleMedium)
                val fecha = s.fechaEnvio?.let { "enviada ${formatoFecha.format(Date(it))}" }
                Text(
                    listOfNotNull(s.numeroSocio.takeIf { it.isNotBlank() }, fecha).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant
                )
            }
            ChipColor(s.estado.etiqueta, fondo, texto)
        }
    }
}

/**
 * La franja bajo el socio: analizando, error con Reintentar, el avance de obras con Experto
 * o, si ya se resolvió (Parte 2), la decisión con sus 2 documentos.
 */
@Composable
internal fun EstadoDelAnalisis(
    uiState: DetalleSolicitudUiState,
    onReintentar: () -> Unit,
    onAbrirDocumento: (CopiaDocumento) -> Unit
) {
    val c = MaterialTheme.colorScheme
    when {
        !uiState.enRevision -> TarjetaResolucion(
            aprobada = uiState.aprobada,
            fecha = uiState.solicitud?.fechaResolucion?.let { formatoFecha.format(Date(it)) },
            motivo = uiState.solicitud?.motivoRechazo,
            abriendoArchivo = uiState.abriendo == CopiaDocumento.ARCHIVO,
            abriendoArtista = uiState.abriendo == CopiaDocumento.ARTISTA,
            onAbrirArchivo = { onAbrirDocumento(CopiaDocumento.ARCHIVO) },
            onAbrirArtista = { onAbrirDocumento(CopiaDocumento.ARTISTA) }
        )
        uiState.analizando -> Aviso(
            "Analizando las obras con IA",
            "Se describe cada obra y se busca el Experto más afín. Puede tardar hasta un minuto.",
            Icons.Outlined.AutoAwesome, c.primaryContainer, c.onPrimaryContainer
        )
        uiState.mostrarReintentar -> Aviso(
            "No se pudo analizar la solicitud",
            "Revisa tu conexión a internet e inténtalo de nuevo.",
            Icons.Outlined.CloudOff, c.errorContainer, c.onErrorContainer
        ) {
            OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
        }
        uiState.analisisListo -> {
            val total = uiState.obras.size
            val conExperto = uiState.obrasConExperto
            TarjetaGaleria(relleno = PaddingValues(16.dp)) {
                Text("$conExperto de $total obras con Experto", style = MaterialTheme.typography.titleSmall)
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else conExperto.toFloat() / total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .height(8.dp),
                    color = if (conExperto == total) c.tertiary else c.secondary,
                    trackColor = c.surfaceVariant,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                if (conExperto < total) {
                    Aviso(
                        "Falta Experto en ${total - conExperto} obra(s)",
                        "No podrás aprobar: tendrás que rechazar la solicitud e indicar el motivo al socio.",
                        Icons.Outlined.ErrorOutline, c.errorContainer, c.onErrorContainer
                    )
                } else {
                    Text(
                        "Descripciones y recomendaciones generadas con IA. Revísalas antes de decidir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun TarjetaObra(
    obra: ObraEnRevision,
    uiState: DetalleSolicitudUiState,
    descargarFoto: suspend (String) -> ByteArray?,
    onCambiar: () -> Unit,
    onAbrirDocumentoObra: () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = c.surfaceContainerLowest, shadowElevation = 2.dp) {
        Column {
            FotoRemota(
                rememberFotoRemota(obra.fotoRuta, descargarFoto),
                Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(obra.titulo, style = MaterialTheme.typography.titleMedium)
                        Text("${obra.tecnica.etiqueta} · ${medidas(obra)}", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    }
                    // Ya resuelta, cada obra muestra su estado (en evaluación, aceptada, rechazada o no admitida)
                    if (!uiState.enRevision) ChipEstadoObra(obra.estado)
                }
                // Obra rechazada con documento → copia del archivo
                if (obra.estado == EstadoObra.RECHAZADA && obra.documentoRechazo.isNotEmpty()) {
                    FilaPdf(
                        titulo = "Documento de rechazo",
                        subtitulo = "Copia · Archivo de la galería",
                        onClick = onAbrirDocumentoObra,
                        cargando = uiState.abriendoObra == obra.id,
                        fondo = c.surfaceVariant
                    )
                }
                if (obra.nota.isNotBlank()) {
                    Column {
                        TituloSeccion("Nota del artista")
                        Text("“${obra.nota}”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                    }
                }
                Surface(color = c.surfaceVariant, shape = MaterialTheme.shapes.small) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                            Text(
                                " DESCRIPCIÓN · IA",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary
                            )
                        }
                        Text(
                            obra.descripcionIa ?: if (uiState.analizando) "Generando descripción…" else "Todavía sin descripción.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (obra.descripcionIa != null) c.onSurface else c.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                BloqueExperto(obra, uiState, onCambiar)
            }
        }
    }
}

@Composable
private fun BloqueExperto(obra: ObraEnRevision, uiState: DetalleSolicitudUiState, onCambiar: () -> Unit) {
    val c = MaterialTheme.colorScheme
    if (!uiState.enRevision) {
        val asignado = uiState.expertoAsignado(obra) ?: return
        FilaExperto(
            rotulo = "Experto asignado",
            nombre = asignado.nombre,
            tecnicas = asignado.tecnicas.joinToString(" · ") { it.etiqueta },
            afinidad = obra.candidatos.firstOrNull { it.uid == asignado.uid }?.afinidad ?: 0,
            carga = asignado.carga,
            cargaMaxima = CARGA_MAXIMA,
            onCambiar = null
        )
        return
    }
    if (!uiState.analisisListo) {
        Text(
            if (uiState.analizando) "Buscando el Experto más afín…" else "Experto: pendiente de análisis",
            style = MaterialTheme.typography.bodySmall,
            color = c.onSurfaceVariant
        )
        return
    }
    val experto = uiState.expertoDe(obra)
    if (experto == null) {
        Aviso(
            "Sin Experto disponible para ${obra.tecnica.etiqueta}",
            "Los Expertos que dominan esta técnica están ocupados o inactivos.",
            Icons.Outlined.PersonOff, c.errorContainer, c.onErrorContainer
        )
        return
    }
    val afinidad = obra.candidatos.firstOrNull { it.uid == experto.uid }?.afinidad ?: 0
    val cambiado = uiState.seleccion[obra.id] != obra.recomendadoUid
    FilaExperto(
        rotulo = if (cambiado) "Experto elegido por ti" else "Experto recomendado",
        nombre = experto.nombre,
        tecnicas = experto.tecnicas.joinToString(" · ") { it.etiqueta },
        afinidad = afinidad,
        carga = experto.carga,
        cargaMaxima = CARGA_MAXIMA,
        onCambiar = onCambiar
    )
}

private fun cm(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toInt().toString() else valor.toString().replace('.', ',')

private fun medidas(obra: ObraEnRevision): String =
    listOfNotNull(obra.altoCm, obra.anchoCm, obra.profundidadCm).joinToString(" × ") { cm(it) } + " cm"