package io.github.el_ermitanho.emperatriz.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperatriz.app.nucleo.Exportar
import io.github.el_ermitanho.emperatriz.app.nucleo.Gemini
import io.github.el_ermitanho.emperatriz.app.nucleo.Lista
import io.github.el_ermitanho.emperatriz.app.nucleo.Pedido
import io.github.el_ermitanho.emperatriz.app.nucleo.Secciones
import io.github.el_ermitanho.emperatriz.app.nucleo.Texto
import io.github.el_ermitanho.emperatriz.app.nucleo.Unidades

@Composable
internal fun desplazable(): Modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())

@Composable
internal fun Titulo(t: String) = Text(t, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))

// ---------------- Producto ----------------

@Composable
fun DialogoReceta(r: Gemini.Receta, vm: EmperatrizViewModel, a: Acciones) {
    val elegidos = remember(r) { mutableStateListOf<Gemini.Ingrediente>().apply { addAll(r.ingredientes) } }
    AlertDialog(
        onDismissRequest = vm::cerrarReceta,
        title = { Text(r.titulo) },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!r.factible) Text("No conviene hacerlo en casa.", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                val meta = listOfNotNull(r.dificultad?.let { "Dificultad: $it" }, r.tiempo?.let { "Tiempo: $it" }, r.costo?.let { "Costo aprox.: $it" })
                if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                r.comparacion?.let { Text(it, fontWeight = FontWeight.Medium) }
                if (r.ingredientes.isNotEmpty()) {
                    Titulo("Necesitas")
                    r.ingredientes.forEach { i ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = i in elegidos, onCheckedChange = { c -> if (c) elegidos.add(i) else elegidos.remove(i) })
                            Text("${Unidades.texto(i.cantidad, i.unidad)} ${i.nombre} · ${Secciones.nombre(i.seccion)}")
                        }
                    }
                }
                if (r.herramientas.isNotEmpty()) {
                    Titulo("Herramientas")
                    Text(r.herramientas.joinToString(", "))
                }
                if (r.pasos.isNotEmpty()) {
                    Titulo("Pasos")
                    r.pasos.forEachIndexed { n, paso -> Text("${n + 1}. $paso") }
                }
                if (r.advertencias.isNotEmpty()) {
                    Titulo("Cuidado")
                    r.advertencias.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
                if (r.fuentes.isNotEmpty()) {
                    Titulo("Fuentes")
                    r.fuentes.take(6).forEach { f -> TextButton(onClick = { a.abrirEnlace(f.enlace) }) { Text(f.titulo, maxLines = 1) } }
                }
            }
        },
        confirmButton = {
            if (r.factible && elegidos.isNotEmpty()) {
                Button(onClick = { vm.agregarIngredientes(elegidos.toList()); vm.cerrarReceta() }) { Text("Agregar ${elegidos.size} a la lista") }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    a.compartirTexto(r.titulo, textoReceta(r))
                }) { Text("Compartir") }
                TextButton(onClick = vm::cerrarReceta) { Text("Cerrar") }
            }
        },
    )
}

fun textoReceta(r: Gemini.Receta) = buildString {
    append(r.titulo).append('\n')
    listOfNotNull(r.dificultad, r.tiempo, r.costo).takeIf { it.isNotEmpty() }?.let { append(it.joinToString(" · ")).append('\n') }
    if (r.ingredientes.isNotEmpty()) {
        append("\nNecesitas:\n"); r.ingredientes.forEach { append("- ").append(Unidades.texto(it.cantidad, it.unidad)).append(' ').append(it.nombre).append('\n') }
    }
    if (r.pasos.isNotEmpty()) {
        append("\nPasos:\n"); r.pasos.forEachIndexed { i, p -> append(i + 1).append(". ").append(p).append('\n') }
    }
    if (r.advertencias.isNotEmpty()) {
        append("\nCuidado:\n"); r.advertencias.forEach { append("- ").append(it).append('\n') }
    }
}.trim()

// ---------------- Importar / exportar ----------------

@Composable
fun DialogoRespaldo(r: Pedido.Resultado, vm: EmperatrizViewModel) {
    AlertDialog(
        onDismissRequest = vm::cancelarImporte,
        title = { Text("Llegó un respaldo completo") },
        text = {
            Text(
                "Trae ${r.productos.size} productos y ${r.proyectos.size} proyectos. «Combinar» suma lo nuevo y actualiza lo que ya tienes " +
                    "(lo normal al pasar del PC al celular). «Reemplazar» deja la lista exactamente como en el respaldo.",
            )
        },
        confirmButton = { Button(onClick = { vm.confirmarImporte(false) }) { Text("Combinar") } },
        dismissButton = {
            Row {
                TextButton(onClick = { vm.confirmarImporte(true) }) { Text("Reemplazar todo", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = vm::cancelarImporte) { Text("Cancelar") }
            }
        },
    )
}

@Composable
fun DialogoImportar(vm: EmperatrizViewModel, a: Acciones, cerrar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Importar") },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pega lo que te dio Claude (el JSON, aunque venga con texto alrededor), un respaldo del PC o una lista " +
                        "(una cosa por línea o separadas por comas).",
                )
                OutlinedTextField(texto, { texto = it }, modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 10, label = { Text("Texto o JSON") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { a.pegar()?.let { texto = it } }) { Text("Pegar") }
                    OutlinedButton(onClick = { a.abrirArchivo(); cerrar() }) { Text("Abrir archivo…") }
                }
            }
        },
        confirmButton = { Button(onClick = { if (vm.agregarTexto(texto)) cerrar() }, enabled = texto.isNotBlank()) { Text("Importar") } },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )
}

@Composable
fun DialogoExportar(e: Estado, vm: EmperatrizViewModel, a: Acciones, cerrar: () -> Unit) {
    val hoy = vm.hoy()
    val d = e.datos
    val filtro = listOfNotNull(e.seccion?.let { Secciones.nombre(it) }, e.proyecto?.ifBlank { "General" }).joinToString(" · ")
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Exportar / enviar") },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Titulo("Para Claude")
                Text("Resumen + JSON: Claude lo analiza, lo cruza con tus otros proyectos y te devuelve un JSON que importas aquí.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { a.compartirTexto("Lista para Claude", Exportar.paraClaude(d, hoy)); cerrar() }) { Text("Enviar") }
                    OutlinedButton(onClick = { a.copiar(Exportar.paraClaude(d, hoy)); cerrar() }) { Text("Copiar") }
                }
                Titulo("Lista para compartir")
                Text("Texto con casillas por sección (WhatsApp, notas)" + if (filtro.isNotEmpty()) ", solo lo filtrado: $filtro." else ".")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { a.compartirTexto("Lista de compras", Exportar.texto(d, e.seccion, e.proyecto)); cerrar() }) { Text("Enviar") }
                    OutlinedButton(onClick = { a.copiar(Exportar.texto(d, e.seccion, e.proyecto)); cerrar() }) { Text("Copiar") }
                }
                Titulo("Archivos")
                Text("El respaldo JSON abre en la página del PC y en otro celular con La Emperatriz.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { a.compartirArchivo(archivo("respaldo", hoy, "json"), "application/json", d.aJson()); cerrar() }) { Text("Respaldo JSON") }
                    OutlinedButton(onClick = { a.compartirArchivo(archivo("lista", hoy, "csv"), "text/csv", Exportar.csv(d)); cerrar() }) { Text("Hoja (CSV)") }
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } },
    )
}

// ---------------- Proyectos ----------------
