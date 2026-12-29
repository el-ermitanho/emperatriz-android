package io.github.el_ermitanho.emperatriz.app.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ListaTest {
    private val hoy = "2026-12-29"
    private fun p(nombre: String, id: String = nombre, unidad: String = "", cantidad: Double = 1.0, seccion: String = "mercado", proyecto: String = "") =
        Producto(id = id, nombre = nombre, unidad = unidad, cantidad = cantidad, seccion = seccion, proyecto = proyecto, creado = hoy)
    private fun datos(vararg ps: Producto) = Lista.agregar(Datos(), ps.toList(), hoy)

    @Test fun ajustarVaPorPasosYNuncaBajaDeUno() {
        var d = datos(p("Arroz", unidad = "kg"), p("Sal", unidad = "g", cantidad = 200.0), p("Pan"))
        d = Lista.ajustar(d, "Arroz", hoy, 1)
        d = Lista.ajustar(d, "Sal", hoy, -1)
        repeat(3) { d = Lista.ajustar(d, "Pan", hoy, -1) }
        assertEquals(listOf(1.5, 100.0, 1.0), d.productos.map { it.cantidad })
    }

    @Test fun desmarcarQuitaSoloLaCompraDeHoy() {
        val comprado = Lista.comprar(datos(p("Pan")), "Pan", "2026-12-28")
        assertEquals(1, Lista.desmarcar(comprado, "Pan", hoy).productos[0].historial.size)
        assertEquals(0, Lista.desmarcar(comprado, "Pan", "2026-12-28").productos[0].historial.size)
    }

    @Test fun comprarDosVecesNoDuplicaElHistorial() {
        val una = Lista.comprar(datos(p("Pan")), "Pan", hoy, 3000.0, " ")
        assertEquals(una.productos, Lista.comprar(una, "Pan", hoy).productos)
        assertEquals(null, una.productos[0].historial.single().tienda)
    }

    @Test fun losPreciosNuevosReemplazanLosDeLaMismaTienda() {
        val viejos = (1..12).map { Precio(tienda = "Tienda $it", precio = 100.0, consultado = hoy) }
        val d = Lista.guardarPrecios(datos(p("Pan")), "Pan", viejos, hoy)
        val r = Lista.guardarPrecios(d, "Pan", listOf(Precio(tienda = "TIENDA 1", precio = 50.0, consultado = hoy)), hoy).productos[0].precios
        assertEquals(12, r.size)
        assertEquals(50.0, r.single { Texto.simple(it.tienda) == "tienda 1" }.precio!!, 0.0)
    }

    @Test fun losProyectosNoSeRepiten() {
        val d = Lista.agregarProyecto(datos(p("Tornillos", proyecto = "Baño")), "Cocina", hoy = hoy)
        assertEquals(listOf("Baño", "Cocina"), d.proyectos.map { it.nombre })
        assertSame(d, Lista.agregarProyecto(d, " bano ", hoy = hoy))
        assertSame(d, Lista.agregarProyecto(d, "  ", hoy = hoy))
        assertTrue(Lista.archivarProyecto(d, "Baño", true, hoy).proyectos[0].archivado)
    }

    @Test fun limpiarSoloBorraLoComprado() {
        val d = Lista.comprar(datos(p("Pan"), p("Sal")), "Pan", hoy)
        assertEquals(listOf("Sal"), Lista.limpiarComprados(d, hoy).productos.map { it.nombre })
        assertEquals(listOf("Pan"), Lista.quitar(d, "Sal", hoy).productos.map { it.nombre })
    }

    @Test fun frecuentesPideDosComprasYOrdena() {
        fun veces(d: Datos, id: String, n: Int) = (1..n).fold(d) { x, _ -> Lista.comprar(Lista.volverAComprar(x, id, hoy), id, hoy) }
        var d = datos(p("Pan"), p("Sal"), p("Té"))
        d = veces(veces(veces(d, "Pan", 2), "Sal", 3), "Té", 1)
        assertEquals(listOf("Sal", "Pan"), Lista.frecuentes(d).map { it.nombre })
        assertEquals(1, Lista.frecuentes(d, max = 1).size)
    }
}
