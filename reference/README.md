# TinyPrice · proyecto de práctica

Abre **esta carpeta** en Android Studio. Los comandos se ejecutan aquí desde Bash con JDK 25, Android SDK 37, Build Tools 37.0.0 y Gradle Wrapper 9.6.0. Usa un emulador o un teléfono Android API 23 o posterior. En Windows puedes usar Git Bash y `./gradlew.bat`.

## 1. Instalar la demo sin credenciales

```bash
./gradlew :app:installDebug -PuseLocalSearch=false
```

Abre TinyPrice y elige **Nintendo Switch OLED**. La demo muestra tres ofertas de ejemplo. Para compilar sin dispositivo, sustituye `installDebug` por `assembleDebug`. La demo es la opción predeterminada de esta referencia y de la variante release.

## 2A. [Docker local](https://epanchanaf.github.io/tinyprice-codelab/?modo=local#step-9)

Necesitas Docker con Compose v2.24 o posterior. Crea una copia privada de la plantilla.

```bash
git check-ignore supabase/.env.local && cp -n supabase/.env.local.example supabase/.env.local
```

En el editor, añade tu clave personal a `TINYFISH_API_KEY` en la copia. Ajusta `TINYFISH_AGENT_MAX_CANDIDATES` a 2 para empezar. Las verificaciones de Agent pueden consumir créditos. El servidor solo publica su puerto en la interfaz local del equipo.

```bash
docker compose -f docker-compose.edge-functions.yml up -d --force-recreate
curl http://127.0.0.1:9000/health
./gradlew :app:installDebug -PuseLocalSearch=true
```

El último comando corresponde al emulador. En un teléfono conectado por USB usa en su lugar los siguientes comandos.

```bash
adb reverse tcp:9000 tcp:9000
./gradlew :app:installDebug -PuseLocalSearch=true -PlocalEdgeUrl=http://127.0.0.1:9000
```

Al terminar, ejecuta `docker compose -f docker-compose.edge-functions.yml down` y, si usaste el teléfono, `adb reverse --remove tcp:9000`.

## 2B. [Supabase Cloud](https://epanchanaf.github.io/tinyprice-codelab/?modo=nube#step-9)

Prepara Node.js 22 o 24 y un proyecto dedicado. En **Edge Functions → Secrets**, guarda `TINYFISH_API_KEY`, `TINYFISH_AGENT_MAX_CANDIDATES` con valor 2 y `LAB_ACCESS_TOKEN` con 32 caracteres aleatorios en hexadecimal minúsculo. Genera el código con un gestor de contraseñas. Sustituye `YOUR_PROJECT_REF` por el identificador del proyecto.

```bash
npx --yes supabase@2.122.1 login
npx --yes supabase@2.122.1 projects list
PROJECT_REF=YOUR_PROJECT_REF
npx --yes supabase@2.122.1 functions deploy search-products --project-ref "$PROJECT_REF" --use-api
./gradlew :app:installDebug -PcloudProjectRef="$PROJECT_REF"
```

Abre la app e introduce **solo el código de laboratorio**. La app lo guarda en memoria y lo envía por HTTPS. La función lo verifica antes de llamar a TinyFish. El paso 13 prueba los códigos HTTP 401 y 400 sin consumir créditos. El paso 16 explica cómo retirar el despliegue.

La configuración de aula usa `verify_jwt = false` con un control de acceso propio. Despliega únicamente `search-products`. El enrutador `main` es exclusivo de Docker. Para producción, incorpora autenticación por usuario, cuotas y límites compartidos.

## 2C. [Google Cloud Run](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-9)

El servidor Deno usa la lógica común de Search y Agent. Esta modalidad no necesita una cuenta de Supabase. Para comprobar el contenedor sin configurar un proyecto en Google Cloud, ejecuta lo siguiente desde esta carpeta.

```bash
docker build --platform linux/amd64 -f google-cloud/Dockerfile -t tinyprice-local:lab .
docker run --rm -p 127.0.0.1:9080:8181 -e PORT=8181 tinyprice-local:lab
```

Desde otra terminal, comprueba que `curl -i http://127.0.0.1:9080/health` devuelve 200. Detén el contenedor con Ctrl+C. El [paso 12](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-11) incluye también una prueba de acceso sin red.

1. Prepara un proyecto exclusivo, con facturación autorizada y alertas. Un presupuesto de alertas no detiene el consumo y TinyFish se factura por separado.
2. En el [paso 11](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-10), crea el repositorio en Artifact Registry, la identidad de ejecución y los secretos `tinyprice-api` y `tinyprice-lab-token`. El segundo es un código aleatorio de 32 caracteres hexadecimales en minúscula.
3. Sigue el [paso 13](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-12) para subir la imagen, desplegar en privado y verificar IAM y el código. Abre el acceso a Android únicamente durante la práctica y si la política de tu proyecto lo permite.
4. Usa la URL HTTPS del servicio en `SERVICE_URL`, sin añadir la ruta de búsqueda. La app recibe el código del laboratorio al abrirse.

```bash
./gradlew :app:installDebug -PcloudRunUrl="$SERVICE_URL"
```

5. Revisa métricas, cuota de TinyFish y facturación. Sigue el [paso 16](https://epanchanaf.github.io/tinyprice-codelab/?modo=google#step-15) para restablecer IAM, borrar el servicio, las imágenes del repositorio dedicado, los secretos y la cuenta de ejecución. Verifica el inventario y vuelve a comprobar los cargos cuando se actualice el informe.

## 3. Verificar

```bash
./gradlew :app:testDebugUnitTest
docker compose -f docker-compose.edge-functions.yml config --quiet
deno test --allow-env=LAB_ACCESS_TOKEN,TINYFISH_API_KEY,TINYFISH_AGENT_MAX_CANDIDATES tests/ google-cloud/server_test.ts
```

La segunda comprobación requiere Docker Compose y la tercera usa Deno 2 con respuestas simuladas. Con un dispositivo conectado puedes ejecutar `./gradlew :app:connectedDebugAndroidTest -PuseLocalSearch=false`.

Las tres entradas comparten [la búsqueda y la verificación de ofertas](supabase/functions/_shared/search-products.ts). Las tiendas, el stock y los precios reales pueden cambiar. La demo y las pruebas usan datos controlados.

El código propio de la app de referencia se distribuye bajo la [licencia MIT](LICENSE).
