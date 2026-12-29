# 📱 Moto Gestos para Android

> **Lleva los gestos clásicos de Motorola a cualquier teléfono Android.**  
> Enciende la linterna con dos sacudidas o abre la cámara con un doble giro de muñeca, incluso con la pantalla apagada.

---

## 📥 Descarga Directa

No necesitas clonar el repositorio ni compilar nada. Puedes descargar el instalador directamente:

- 👉 **[Descargar MotoGestos.apk (Última versión en GitHub Releases)](https://github.com/LeandroCarlino/motogestos/releases/latest/download/MotoGestos.apk)**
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

## 🛠️ Cómo instalar en Android (Paso a paso)

> **Requisitos:** Android **8.0 (Oreo)** o superior y acelerómetro (giroscopio opcional para el gesto de cámara).

### 1. Descarga el archivo APK
Desde el navegador de tu teléfono Android (Chrome, Firefox, Brave, etc.), toca aquí:
- 👉 **[Descargar MotoGestos.apk](https://github.com/LeandroCarlino/motogestos/releases/latest/download/MotoGestos.apk)**

*(Si el navegador muestra un aviso de que el archivo puede ser dañino, es normal con cualquier archivo `.apk` descargado fuera de Google Play; toca **"Descargar de todos modos"**).*

### 2. Permite la instalación de apps desconocidas
1. Abre el archivo `MotoGestos.apk` desde la notificación de descarga o desde tu app de **Archivos / Descargas**.
2. Si es la primera vez que instalas un APK desde ese navegador o gestor de archivos, Android te pedirá permiso:
   - Toca **Configuración** (o **Ajustes**).
   - Activa la opción **"Confiar en esta fuente"** / **"Permitir desde esta fuente"**.
   - Vuelve atrás y toca **Instalar**.
3. Si aparece un aviso de **Google Play Protect** ("No se reconoce al desarrollador de esta app"), toca **"Más detalles"** → **"Instalar de todos modos"**.

> 💡 **¿Actualizando desde una versión anterior?**  
> Si ya tenías instalada una versión previa y Android muestra *"No se instaló la app"* o conflicto de paquete, desinstala primero la versión anterior e instala el nuevo `MotoGestos.apk`.

### 3. Configuración inicial dentro de la app
1. Abre **Moto Gestos** y acepta el permiso de **Notificaciones** (en Android 13+).
2. Activa el interruptor principal **"Servicio de gestos activo"**.
3. Ajusta la **Sensibilidad** de la linterna con el deslizador o los perfiles (**Firme** / **Normal** / **Suave**) y pruébalo con el **medidor en vivo** antes de cerrar la app.
   - Si se activa sin querer al caminar o guardarlo, elige **Firme** y activa **Protección de bolsillo**.
4. *(Opcional)* Activa **Cámara rápida** y regula su sensibilidad de giro.
5. En la sección **Permisos recomendados** al final de la pantalla, asegúrate de dejar en **`Listo`**:
   - **Batería sin restricciones:** Evita que Android cierre los gestos cuando la pantalla está apagada.
   - **Mostrar sobre otras apps:** Necesario únicamente si usas el gesto de **Cámara rápida**.
   - **Notificaciones (Android 13+):** Mantiene activo el servicio en segundo plano.

> 🔋 **Nota para Xiaomi (MIUI/HyperOS), Samsung, Oppo o Huawei:**  
> Además de marcar *Batería sin restricciones*, si notas que los gestos dejan de responder tras varias horas, revisa en *Ajustes → Aplicaciones → Moto Gestos* que tenga habilitado el **Inicio automático** y el ahorro de batería en **Sin restricciones**.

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
