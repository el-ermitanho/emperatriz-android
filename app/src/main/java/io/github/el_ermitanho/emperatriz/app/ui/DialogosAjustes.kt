package io.github.el_ermitanho.emperatriz.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperatriz.app.nucleo.Gemini
import io.github.el_ermitanho.emperatriz.app.nucleo.Lista
import io.github.el_ermitanho.emperatriz.app.nucleo.Numeros
import io.github.el_ermitanho.emperatriz.app.nucleo.Texto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoProyectos(e: Estado, vm: EmperatrizViewModel, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var origen by remember { mutableStateOf("") }
    val d = e.datos
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Proyectos") },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Agrupa compras de un arreglo o plan (pintar la sala, el baño, una fiesta). Toca uno para ver solo sus compras y lo que lleva gastado.",
                )
                val activos = d.nombresProyectos
                activos.forEach { n ->
                    val ps = d.productos.filter { Texto.simple(it.proyecto) == Texto.simple(n) }
                    val c = Lista.costo(d, n)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            TextButton(onClick = { vm.filtrarProyecto(n); cerrar() }) { Text(n, fontWeight = FontWeight.Bold) }
                            Text(
                                "${ps.count { !it.comprado }} pendientes · ${ps.count { it.comprado }} comprados · pagado ${Numeros.dinero(c.pagado, e.lugar.moneda)}",
                                Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        TextButton(onClick = { vm.archivarProyecto(n, true) }) { Text("Archivar") }
                    }
                }
                val archivados = d.proyectos.filter { it.archivado }
                if (archivados.isNotEmpty()) {
                    Titulo("Archivados")
                    archivados.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.nombre, Modifier.weight(1f))
                            TextButton(onClick = { vm.archivarProyecto(p.nombre, false) }) { Text("Restaurar") }
                        }
                    }
                }
                Titulo("Nuevo proyecto")
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(notas, { notas = it }, label = { Text("Notas (medidas, colores, qué falta)") }, modifier = Modifier.fillMaxWidth())
                Text("Viene de", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Proyecto de la casa (Claude)", "El Emperador", "Otro").forEach { o ->
                        FilterChip(selected = origen == o, onClick = { origen = if (origen == o) "" else o }, label = { Text(o) })
                    }
                }
                Button(onClick = { vm.agregarProyecto(nombre, notas, origen); nombre = ""; notas = ""; origen = "" }, enabled = nombre.isNotBlank()) { Text("Crear") }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } },
    )
}

// ---------------- Ajustes ----------------

/** «Avisarme al terminar de conducir»: interruptor, permisos y el modo Conducción. */
@Composable
private fun AjustesConduccion(c: EstadoConduccion, vm: EmperatrizViewModel, a: Acciones) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Avisarme al terminar de conducir", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Switch(checked = c.activado, onCheckedChange = { si ->
            vm.avisarAlConducir(si)
            if (si && !c.notificaciones) a.pedirNotificaciones()
        })
    }
    Text(
        "Cuando se desactive el modo Conducción (Ajustes → Modos), te llega la notificación «¿Qué debes comprar?» con lo " +
            "pendiente; al tocarla se abre la lista. No avisa si no hay nada pendiente, ni más de una vez cada 30 minutos.",
        style = MaterialTheme.typography.bodyMedium,
    )
    if (!c.activado) return
    EstadoPermiso(
        "Acceso a No molestar", c.accesoNoMolestar,
        "Para enterarse, con la app cerrada, de que un modo se apagó. La Emperatriz no cambia tus modos.",
        "Dar acceso", a.pedirAccesoNoMolestar,
    )
    EstadoPermiso("Notificaciones", c.notificaciones, "Para mostrar el aviso.", "Permitir", a.pedirNotificaciones)
    Text(
        if (c.modoMarcado) "Modo Conducción reconocido: los demás modos (Hora de dormir…) no avisan."
        else "Ahora avisa al terminar cualquier modo (de 2 minutos a 6 horas). Si usas otros modos, activa el modo Conducción y toca «Este es mi modo Conducción».",
        style = MaterialTheme.typography.bodyMedium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = vm::marcarModoConduccion, enabled = c.modoActivo && c.accesoNoMolestar) { Text("Este es mi modo Conducción") }
        if (c.modoMarcado) TextButton(onClick = vm::olvidarModoConduccion) { Text("Olvidar") }
    }
    TextButton(onClick = vm::probarAvisoConduccion) { Text("Probar el aviso") }
}

@Composable
private fun EstadoPermiso(nombre: String, concedido: Boolean, para: String, boton: String, pedir: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text((if (concedido) "✓ " else "✗ ") + nombre + (if (concedido) ": concedido" else ": falta"),
                color = if (concedido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            Text(para, style = MaterialTheme.typography.labelSmall)
        }
        if (!concedido) Button(onClick = pedir) { Text(boton) }
    }
}

@Composable
fun DialogoAjustes(e: Estado, vm: EmperatrizViewModel, a: Acciones, cerrar: () -> Unit) {
    var clave by remember { mutableStateOf("") }
    var modelo by remember { mutableStateOf(e.modelo) }
    var pais by remember { mutableStateOf(e.lugar.pais) }
    var ciudad by remember { mutableStateOf(e.lugar.ciudad) }
    var moneda by remember { mutableStateOf(e.lugar.moneda) }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Ajustes") },
        text = {
            Column(desplazable(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Titulo("Clave de Gemini")
                Text(
                    if (e.hayClave) "Guardada (cifrada con el Android Keystore)." else "Sin clave: crea una gratis en aistudio.google.com/apikey.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(clave, { clave = it }, label = { Text(if (e.hayClave) "Cambiar clave" else "Pegar clave") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.guardarClave(clave); clave = "" }, enabled = clave.isNotBlank()) { Text("Guardar clave") }
                    OutlinedButton(onClick = { a.pegar()?.let { clave = it.trim() } }) { Text("Pegar") }
                    if (e.hayClave) TextButton(onClick = vm::borrarClave) { Text("Borrar") }
                }
                TextButton(onClick = { a.abrirEnlace("https://aistudio.google.com/apikey") }) { Text("Abrir aistudio.google.com/apikey") }
                OutlinedTextField(modelo, { modelo = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Titulo("Dónde compras (para los precios)")
                OutlinedTextField(ciudad, { ciudad = it }, label = { Text("Ciudad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pais, { pais = it }, label = { Text("País") }, singleLine = true, modifier = Modifier.weight(2f))
                    OutlinedTextField(moneda, { moneda = it }, label = { Text("Moneda") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text(
                    "A Gemini solo va el producto que consultas, la ciudad y el enlace (si lo hay). La lista se guarda solo en el celular.",
                    style = MaterialTheme.typography.labelSmall,
                )
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                AjustesConduccion(e.conduccion, vm, a)
            }
        },
        confirmButton = {
            Button(onClick = {
                vm.guardarAjustes(modelo, Gemini.Lugar(pais.ifBlank { "Colombia" }, ciudad, moneda.ifBlank { "COP" }))
                cerrar()
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )
}
