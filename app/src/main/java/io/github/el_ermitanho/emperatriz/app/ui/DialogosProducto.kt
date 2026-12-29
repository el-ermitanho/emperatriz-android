package io.github.el_ermitanho.emperatriz.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperatriz.app.nucleo.Gemini
import io.github.el_ermitanho.emperatriz.app.nucleo.Numeros
import io.github.el_ermitanho.emperatriz.app.nucleo.Precio
import io.github.el_ermitanho.emperatriz.app.nucleo.Producto
import io.github.el_ermitanho.emperatriz.app.nucleo.Secciones
import io.github.el_ermitanho.emperatriz.app.nucleo.Texto
import io.github.el_ermitanho.emperatriz.app.nucleo.Unidades

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoProducto(p: Producto, e: Estado, vm: EmperatrizViewModel, a: Acciones) {
    var nombre by remember(p.id) { mutableStateOf(p.nombre) }
    var cantidad by remember(p.id) { mutableStateOf(Numeros.texto(p.cantidad)) }
    var unidad by remember(p.id) { mutableStateOf(p.unidad) }
    var seccion by remember(p.id) { mutableStateOf(p.seccion) }
    var proyecto by remember(p.id) { mutableStateOf(p.proyecto) }
    var notas by remember(p.id) { mutableStateOf(p.notas) }
    var enlace by remember(p.id) { mutableStateOf(p.enlace.orEmpty()) }
    var precio by remember(p.id) { mutableStateOf("") }
    var tienda by remember(p.id) { mutableStateOf(p.mejorPrecio?.tienda.orEmpty()) }

    fun editado() = p.copy(
        nombre = nombre.trim().ifEmpty { p.nombre },
        cantidad = Numeros.cantidad(cantidad)?.takeIf { it > 0 } ?: p.cantidad,
        unidad = Unidades.normalizar(unidad),
        seccion = seccion,
        proyecto = proyecto.trim(),
        notas = notas.trim(),
        enlace = enlace.trim().takeIf { it.startsWith("http") },
    )

    AlertDialog(
        onDismissRequest = { vm.abrir(null) },
        title = { Text(if (p.comprado) "${p.nombre} ✓" else p.nombre) },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Producto") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cantidad, { cantidad = it }, label = { Text("Cantidad") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(unidad, { unidad = it }, label = { Text("Unidad") }, modifier = Modifier.weight(1f), singleLine = true,
                        placeholder = { Text("kg, und, galón…") })
                }
                Text("Sección", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Secciones.CLAVES.forEach { s -> FilterChip(selected = seccion == s, onClick = { seccion = s }, label = { Text(Secciones.nombre(s)) }) }
                }
                OutlinedTextField(proyecto, { proyecto = it }, label = { Text("Proyecto (opcional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                val otros = e.datos.nombresProyectos.filter { Texto.simple(it) != Texto.simple(proyecto) }
                if (otros.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    otros.forEach { n -> FilterChip(selected = false, onClick = { proyecto = n }, label = { Text(n) }) }
                }
                OutlinedTextField(notas, { notas = it }, label = { Text("Notas (marca, medida, referencia)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(enlace, { enlace = it }, label = { Text("Enlace del producto") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (enlace.startsWith("http")) TextButton(onClick = { a.abrirEnlace(enlace) }) { Text("Abrir la página") }

                Titulo("Gemini")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.guardar(editado()); vm.buscarPrecios(p.id) }, enabled = e.ocupado == null) { Text("Buscar precios") }
                    OutlinedButton(onClick = { vm.guardar(editado()); vm.casero(p.id) }, enabled = e.ocupado == null) { Text("¿Cómo hacerlo en casa?") }
                }
                e.ocupado?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

                if (p.precios.isNotEmpty()) {
                    Titulo("Precios encontrados")
                    p.precios.sortedBy { it.precio ?: Double.MAX_VALUE }.forEach { FilaPrecio(it, a) }
                }

                Titulo(if (p.comprado) "Comprado" else "Lo compré")
                if (p.comprado) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.volverAComprar(p.id); vm.abrir(null) }) { Text("Volver a comprar") }
                        TextButton(onClick = { vm.desmarcar(p.id) }) { Text("Desmarcar") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(precio, { precio = it }, label = { Text("Precio pagado") }, modifier = Modifier.weight(1f), singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(tienda, { tienda = it }, label = { Text("Tienda") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Button(onClick = {
                        vm.guardar(editado())
                        vm.comprar(p.id, Numeros.precio(precio), tienda)
                        vm.abrir(null)
                    }) { Text("Marcar comprado") }
                }
                if (p.historial.isNotEmpty()) {
                    Titulo("Historial")
                    p.historial.reversed().forEach { c ->
                        Text(
                            listOfNotNull(c.fecha, Unidades.texto(c.cantidad, p.unidad), c.precio?.let { Numeros.dinero(it) }, c.tienda).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
                TextButton(onClick = { vm.quitar(p.id) }) { Text("Quitar de la lista", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { Button(onClick = { vm.guardar(editado()); vm.abrir(null) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = { vm.abrir(null) }) { Text("Cerrar") } },
    )
}

@Composable
private fun FilaPrecio(pr: Precio, a: Acciones) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pr.tienda + ": " + (pr.precio?.let { Numeros.dinero(it, pr.moneda) } ?: "sin precio") +
                    (pr.presentacion?.let { " · $it" } ?: ""),
                Modifier.weight(1f), fontWeight = FontWeight.Medium,
            )
            pr.enlace?.let { url -> TextButton(onClick = { a.abrirEnlace(url) }) { Text("Ver") } }
        }
        Text(
            listOfNotNull(pr.fecha?.let { "precio del $it" }, "consultado ${pr.consultado}", pr.nota).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

// ---------------- Precios (resultado de la búsqueda) ----------------

@Composable
fun DialogoPrecios(p: Producto?, b: Gemini.Busqueda, vm: EmperatrizViewModel, a: Acciones) {
    AlertDialog(
        onDismissRequest = vm::cerrarBusqueda,
        title = { Text(b.producto) },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                b.descripcion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                b.resumen?.let { Text(it, fontWeight = FontWeight.Medium) }
                if (b.precios.isEmpty()) Text("Gemini no encontró precios publicados para este producto. Prueba con un nombre más concreto (marca, tamaño) o con el enlace de la tienda.")
                b.precios.forEach { FilaPrecio(it, a) }
                if (b.fuentes.isNotEmpty()) {
                    Titulo("Fuentes")
                    b.fuentes.take(8).forEach { f -> TextButton(onClick = { a.abrirEnlace(f.enlace) }) { Text(f.titulo, maxLines = 1) } }
                }
                Text(
                    "Precios hallados por Gemini con la búsqueda de Google: pueden cambiar o no incluir promociones; confírmalos en la tienda." +
                        if (p != null && b.precios.isNotEmpty()) " Quedaron guardados en «${p.nombre}»." else "",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        confirmButton = { TextButton(onClick = vm::cerrarBusqueda) { Text("Listo") } },
    )
}

// ---------------- Hacerlo en casa ----------------
