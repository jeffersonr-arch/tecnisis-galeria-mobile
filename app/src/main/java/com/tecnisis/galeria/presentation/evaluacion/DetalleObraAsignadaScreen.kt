package com.tecnisis.galeria.presentation.evaluacion

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecnisis.galeria.domain.model.COMENTARIO_MAXIMO
import com.tecnisis.galeria.domain.model.EstadoEspecialista
import com.tecnisis.galeria.domain.model.EstadoObra
import com.tecnisis.galeria.domain.model.EtiquetaDetectada
import com.tecnisis.galeria.domain.model.ObraAsignada
import com.tecnisis.galeria.domain.model.PerfilEspecialista
import com.tecnisis.galeria.domain.model.Tecnica
import com.tecnisis.galeria.domain.model.TipoVeredicto
import com.tecnisis.galeria.presentation.asignadas.obraAsignadaEjemplo
import com.tecnisis.galeria.presentation.asignadas.textoMedidas
import com.tecnisis.galeria.presentation.componentes.Aviso
import com.tecnisis.galeria.presentation.componentes.BarraConVolver
import com.tecnisis.galeria.presentation.componentes.ChipColor
import com.tecnisis.galeria.presentation.componentes.ChipEstadoObra
import com.tecnisis.galeria.presentation.componentes.FilaEtiqueta
import com.tecnisis.galeria.presentation.componentes.FotoRemota
import com.tecnisis.galeria.presentation.componentes.TarjetaGaleria
import com.tecnisis.galeria.presentation.componentes.TituloSeccion
import com.tecnisis.galeria.presentation.componentes.iniciales
import com.tecnisis.galeria.presentation.componentes.rememberFotoRemota
import com.tecnisis.galeria.presentation.theme.TecnisisGaleriaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import com.tecnisis.galeria.presentation.componentes.FilaPdf
import com.tecnisis.galeria.presentation.componentes.abrirPdf

@Composable
fun DetalleObraAsignadaRoute(
    onVolver: () -> Unit,
    viewModel: DetalleObraAsignadaViewModel = viewModel(factory = DetalleObraAsignadaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(uiState.aviso) {
        val aviso = uiState.aviso ?: return@LaunchedEffect
        snackbar.showSnackbar(aviso)
        viewModel.onAvisoMostrado()
    }

    // El documento ya está en la caché; se abre con la app de PDF del celular
    val contexto = LocalContext.current
    LaunchedEffect(uiState.pdfParaAbrir) {
        val ruta = uiState.pdfParaAbrir ?: return@LaunchedEffect
        viewModel.onPdfAbierto(abrirPdf(contexto, ruta))
    }

    // Mientras se guarda el veredicto no se sale (se cortaría a la mitad)
    BackHandler(enabled = uiState.guardando) { }

    DetalleObraAsignadaScreen(
        uiState = uiState,
        snackbarHostState = snackbar,
        onVolver = { if (!uiState.guardando) onVolver() },
        descargarFoto = viewModel::descargarFoto,
        onAceptar = viewModel::onAceptar,
        onRechazar = viewModel::onRechazar,
        onVerDocumento = viewModel::onVerDocumento
    )

    val tipo = uiState.dialogo
    val obra = uiState.obra
    if (tipo != null && obra != null) {
        DialogoVeredicto(
            rechazar = tipo == TipoVeredicto.RECHAZAR,
            tituloObra = obra.titulo,
            nombreSocio = obra.socioVisible,
            comentario = uiState.comentario,
            maximo = COMENTARIO_MAXIMO,
            mostrarError = uiState.mostrarErrorComentario,
            guardando = uiState.guardando,
            error = uiState.errorDialogo,
            onComentario = viewModel::onComentario,
            onConfirmar = viewModel::onConfirmar,
            onCancelar = viewModel::onCerrarDialogo
        )
    }
}

@Composable
fun DetalleObraAsignadaScreen(
    uiState: DetalleObraAsignadaUiState,
    snackbarHostState: SnackbarHostState,
    onVolver: () -> Unit,
    descargarFoto: suspend (String) -> ByteArray?,
    onAceptar: () -> Unit,
    onRechazar: () -> Unit,
    onVerDocumento: () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    Scaffold(
        containerColor = c.background,
        topBar = { BarraConVolver("Evaluar obra", onVolver) },
        bottomBar = {
            if (uiState.puedeEvaluar) BarraVeredicto(ocupado = uiState.guardando, onRechazar = onRechazar, onAceptar = onAceptar)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val obra = uiState.obra
        when {
            uiState.cargando -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            obra == null -> Text(
                uiState.errorCarga ?: "No se pudo cargar la obra",
                color = c.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(padding)
                    .padding(24.dp)
            )

            else -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FotoRemota(
                    rememberFotoRemota(obra.fotoRuta, descargarFoto),
                    Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )
                Cabecera(obra)
                if (obra.estado.tieneVeredicto) TarjetaVeredicto(obra, uiState.abriendoDocumento, onVerDocumento)
                TarjetaEtiquetas(uiState.etiquetas)
                DescripcionIa(obra.descripcionIa)
                TarjetaPersonas(obra, uiState.ficha)
            }
        }
    }
}

// ---------- Previews ----------

private val fichaEjemplo = PerfilEspecialista(
    "c", "Carmen Villanueva", setOf(Tecnica.OLEO, Tecnica.ACRILICO, Tecnica.TECNICA_MIXTA), EstadoEspecialista.ACTIVO, 3
)

private val etiquetasEjemplo = EstadoEtiquetas.Listas(
    listOf(
        EtiquetaDetectada("Cielo", 91, true),
        EtiquetaDetectada("Barco", 78, true),
        EtiquetaDetectada("Atardecer", 66, true),
        EtiquetaDetectada("Patrón", 57, true),
        EtiquetaDetectada("Brig", 52, false)
    )
)

@Composable
private fun VistaPrevia(obra: ObraAsignada, etiquetas: EstadoEtiquetas = etiquetasEjemplo) {
    TecnisisGaleriaTheme {
        DetalleObraAsignadaScreen(
            uiState = DetalleObraAsignadaUiState(cargando = false, obra = obra, ficha = fichaEjemplo, etiquetas = etiquetas),
            snackbarHostState = remember { SnackbarHostState() },
            onVolver = {}, descargarFoto = { null }, onAceptar = {}, onRechazar = {}
        )
    }
}

@Preview(name = "Por evaluar · claro", showBackground = true, heightDp = 1500)
@Preview(name = "Por evaluar · nocturno", showBackground = true, heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetallePorEvaluarPreview() = VistaPrevia(obraAsignadaEjemplo("1", "Mañana en Paracas", Tecnica.OLEO))

@Preview(name = "Analizando la foto", showBackground = true, heightDp = 1300)
@Composable
private fun DetalleAnalizandoPreview() =
    VistaPrevia(obraAsignadaEjemplo("1", "Mañana en Paracas", Tecnica.OLEO), EstadoEtiquetas.Analizando)

@Preview(name = "Sin etiquetas y obra antigua", showBackground = true, heightDp = 1300)
@Composable
private fun DetalleSinEtiquetasPreview() =
    VistaPrevia(obraAsignadaEjemplo("1", "Mañana en Paracas", Tecnica.OLEO, socio = null), EstadoEtiquetas.SinResultados)

@Preview(name = "Ya aceptada", showBackground = true, heightDp = 1500)
@Composable
private fun DetalleAceptadaPreview() = VistaPrevia(
    obraAsignadaEjemplo("1", "Mañana en Paracas", Tecnica.OLEO, EstadoObra.ACEPTADA, comentario = "Buen manejo de la luz y de la textura del agua.")
)

@Preview(name = "Ya rechazada · nocturno", showBackground = true, heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetalleRechazadaPreview() = VistaPrevia(
    obraAsignadaEjemplo("1", "Mañana en Paracas", Tecnica.OLEO, EstadoObra.RECHAZADA, comentario = "La pintura presenta craquelado en la esquina inferior.")
)

@Preview(name = "Rechazada con documento · claro", showBackground = true, heightDp = 1500)
@Preview(name = "Rechazada con documento · nocturno", showBackground = true, heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetalleRechazadaConDocumentoPreview() = VistaPrevia(
    obraAsignadaEjemplo(
        "1", "Telar de Ocongate", Tecnica.TEXTIL, EstadoObra.RECHAZADA,
        comentario = "Los bordes del tejido están deshilachados; no está en condiciones de exhibirse.", documento = true
    )
)