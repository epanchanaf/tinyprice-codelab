# TinyPrice Codelab

Construye un comparador de ofertas con Android, Kotlin, Compose, TinyFish Search y Agent. La guía mantiene 16 pasos con archivos completos, pruebas y puntos de comprobación. La app de práctica y el servidor están en [reference](reference/README.md).

| Ruta | Servidor | Requisitos adicionales |
| --- | --- | --- |
| [Local](https://epanchanaf.github.io/tinyprice-codelab/?modo=local#step-0) | Supabase Edge Runtime en el equipo | Docker con Compose v2.24 o posterior |
| [Supabase Cloud](https://epanchanaf.github.io/tinyprice-codelab/?modo=nube#step-0) | Edge Function en un proyecto personal | Supabase, Node.js 22 o 24 y npm |
| [Google Cloud](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-0) | Contenedor Deno en Cloud Run | Google Cloud CLI, Docker y un proyecto con facturación autorizada |

Los pasos 1 a 9 son comunes. El selector **Local / Supabase / Google Cloud** adapta las instrucciones de servidor, conexión y diagnóstico. El progreso y el tema se guardan en el navegador. La app de demostración funciona sin cuenta. Las búsquedas reales requieren una clave personal de TinyFish y pueden consumir créditos.

### Google Cloud y control de costos

Antes de desplegar, configura el [presupuesto del paso 10](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-9). Puedes probar el contenedor sin facturación en el [paso 12](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-11). El [paso 15](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-14) incluye una calculadora de verificaciones de Agent. Al terminar, sigue la [lista de limpieza del paso 16](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-15).

## Ejecutar la guía en tu equipo

```bash
git clone https://github.com/epanchanaf/tinyprice-codelab.git
cd tinyprice-codelab
python3 -m http.server 4173 --bind 127.0.0.1
```

Abre [la guía local](http://127.0.0.1:4173/). Para usar los comandos de la práctica, abre **otra terminal** en `tinyprice-codelab/reference`. También puedes abrir `index.html` directamente. El navegador puede limitar la copia al portapapeles desde un archivo.

Si vienes de [IATinyFish](https://github.com/epanchanaf/IATinyFish), ejecuta `git submodule update --init --recursive` desde su raíz y abre `codelab-tinyprice/reference` como proyecto independiente en Android Studio. El paso 5 incluye una alternativa para programar las capas manualmente.

## Mantenimiento

- `index.html` contiene las lecciones y los archivos de ejemplo.
- `app.js` gestiona la modalidad, el temario, el progreso, el tema y el portapapeles.
- `styles.css` contiene el diseño adaptable y los estilos de impresión.
- `assets/` incluye las ilustraciones SVG originales, la captura de la demo y las fuentes locales con sus licencias. La interfaz usa Google Sans variable, con Manrope como alternativa y DM Mono para el código.
- `reference/` contiene un proyecto Gradle completo y tres entradas de servidor con lógica compartida.

Antes de publicar, ejecuta `python3 scripts/verify_codelab.py` desde la raíz del codelab con Python 3.9 o superior y Bash. Comprueba el orden del temario, compara los bloques de archivo con `reference/` y revisa la sintaxis de los comandos sin ejecutarlos. Para validar el comportamiento, sigue las pruebas del paso 15 en cada modalidad.

GitHub Pages publica la raíz de la rama `main`. Mantén las claves, los códigos y los entornos privados fuera del repositorio. La guía nunca pide que introduzcas una credencial en el navegador del codelab.
