# 📱 Moto Gestos para Android

> **Lleva los gestos clásicos de Motorola a cualquier teléfono Android.**  
> Enciende la linterna con dos sacudidas o abre la cámara con un doble giro de muñeca, incluso con la pantalla apagada.

---

## 📥 Descarga Directa

No necesitas clonar el repositorio ni compilar nada. Puedes descargar el instalador directamente:

- 👉 **[Descargar MotoGestos.apk (Directo desde el Repositorio)](https://raw.githubusercontent.com/LeandroCarlino/motogestos/main/MotoGestos.apk)**
- 📦 **[Ver Versiones en GitHub Releases](https://github.com/LeandroCarlino/motogestos/releases)**

*(Ultra liviano, construido 100% en Kotlin nativo sin dependencias externas).*

---

## ✨ Novedades en v1.1

- 🎨 **Interfaz oscura renovada:** Diseño moderno con tarjetas, iconos propios, icono adaptativo de la app y estado en vivo de los permisos.
- 🎚️ **Sensibilidad configurable (Linterna y Cámara):** Ajusta cuánta fuerza requiere cada gesto con barras deslizantes y perfiles rápidos (**Firme** / **Normal** / **Suave**) para evitar que la linterna se encienda accidentalmente.
- 📊 **Medidor de calibración en vivo:** Prueba tu movimiento dentro de la app y mira en tiempo real si la fuerza supera el umbral configurado.
- 🛡️ **Menos falsos disparos + Protección de bolsillo:** Nuevo algoritmo con inicialización de gravedad e histéresis entre sacudidas, más opción para ignorar gestos si el sensor de proximidad está tapado.
- 📳 **Vibración opcional:** Activa o desactiva la confirmación háptica al detectar un gesto.

---

## 🚀 Características Principales

- 🔦 **Doble hachazo (Agitar 2 veces):** Enciende o apaga la linterna al instante.
- 📷 **Doble giro de muñeca:** Abre la aplicación de cámara predeterminada del sistema.
- 💤 **Soporte con pantalla apagada:** Servicio en primer plano optimizado (`WakeLock` parcial) para detectar gestos en todo momento.
- 🔄 **Inicio automático:** El servicio se reactiva automáticamente al reiniciar el dispositivo (`BOOT_COMPLETED`).

---

## 🛠️ Instalación y Configuración

1. **Descarga el APK:** Toca el enlace de descarga directa superior desde tu móvil.
2. **Instala la app:** Abre el archivo descargado. Si Android lo solicita, permite la instalación desde fuentes desconocidas para tu navegador o gestor de archivos.
3. **Configura Moto Gestos:**
   - Activa el interruptor **"Servicio de gestos activo"**.
   - Ajusta la **Sensibilidad** de la linterna (si se activa sola al caminar o guardar el teléfono, muévela hacia **Firme** o usa el perfil **Firme**, y activa **Protección de bolsillo**).
   - Opcionalmente activa **Cámara rápida** y ajusta su sensibilidad de giro.
4. **Concede los permisos recomendados** (desde la sección inferior de la app, donde verás su estado `"Listo"` / `"Activar"`):
   - **Batería sin restricciones:** Indispensable para evitar que Android cierre el servicio en segundo plano.
   - **Mostrar sobre otras apps:** Necesario para lanzar la cámara desde el gesto de giro sobre la pantalla de bloqueo u otras apps.
   - **Notificaciones (Android 13+):** Requerido para mantener el servicio en primer plano.

---

## 🏗️ Compilación desde el código fuente

Si prefieres compilar el proyecto por tu cuenta:

```bash
# Clonar el repositorio
git clone https://github.com/LeandroCarlino/motogestos.git
cd motogestos

# Compilar APK Release con Gradle
gradle assembleRelease --no-daemon
```

El APK resultante se generará en `app/build/outputs/apk/release/app-release.apk`.

Además, el repositorio cuenta con **GitHub Actions** configurado en `.github/workflows/build.yml`, compilando automáticamente un APK nuevo en cada push.

---

## 📄 Licencia

Este proyecto es libre y de código abierto. ¡Siéntete libre de colaborar o personalizarlo!
