package io.github.el_ermitanho.emperatriz.app

import android.app.Application

class EmperatrizApp : Application() {
    override fun onCreate() {
        // Antes que nada: traer los datos de la app vieja si migrar-apps.bat los dejó listos.
        Migracion.importar(this)
        super.onCreate()
    }
}
