# Eventia

Eventia es una aplicación Android para descubrir actividades y eventos de la ciudad, conocer los lugares donde se realizan, ubicarlos en un mapa, guardarlos como favoritos e inscribirse a los que tienen cupos limitados.

Los datos vienen de la API de la materia: `https://eventia.jmacboy.dev/api/`.

---

## Funcionalidades

### 1. Inicio y cuenta de usuario
- **Pantalla de inicio (splash):** al abrir la app se revisa si hay una sesión guardada. Si la hay, se entra directo al inicio; si no, se muestra el inicio de sesión.
- **Iniciar sesión:** con correo y contraseña. Antes de enviar se valida que el correo tenga un formato correcto y que la contraseña tenga al menos 8 caracteres. Si el servidor rechaza los datos, el mensaje aparece debajo del campo correspondiente.
- **Crear cuenta:** con nombre, correo y contraseña, con las mismas validaciones.
- **Continuar sin cuenta:** el catálogo, los lugares, el mapa y los favoritos se pueden usar sin registrarse. La cuenta solo se necesita para inscribirse a eventos.
- **Sesión persistente:** la sesión se guarda en el teléfono, así que al volver a abrir la app no hay que iniciar sesión otra vez.
- **Sesión expirada:** si el servidor indica que la sesión ya no es válida, la app la cierra y lleva al inicio de sesión sin cerrarse.

### 2. Explorar eventos (catálogo)
- **Lista de próximos eventos:** cada tarjeta muestra imagen, categoría, título, fecha y hora (en la hora local del teléfono) y lugar. Los eventos que ya pasaron no se muestran.
- **Imagen sustituta:** si un evento no tiene imagen o no carga, se muestra una imagen genérica.
- **Búsqueda por nombre:** la app espera a que el usuario deje de escribir (unos 300 ms) antes de buscar, para no consultar con cada letra.
- **Filtro por categoría:** con botones en la parte superior (Música, Arte, Deporte, etc.). La búsqueda y la categoría se combinan.
- **Limpiar filtros:** si no hay resultados, aparece el mensaje "Sin coincidencias" con un botón para quitar los filtros.
- **Actualizar:** deslizando hacia abajo o con el botón de actualizar. Si falla, la lista que ya se veía se mantiene y aparece un aviso.
- **Se conserva la posición:** al entrar a un evento y volver, la lista sigue donde estaba y con los mismos filtros. También se conserva al girar el teléfono.

### 3. Detalle del evento
- Muestra imagen grande, categoría, título, fecha completa, lugar, cupos disponibles con una barra de progreso y la descripción completa (con "Ver más" si es larga).
- **Ir al lugar:** tocando el nombre del lugar se abre su detalle.
- **Ubicación:** un mapa pequeño con la posición del evento. Si el evento no tiene coordenadas, se muestra la dirección.
- **Cómo llegar:** abre Google Maps u otra app de mapas con la ubicación. Si el teléfono no tiene ninguna, se muestra un aviso.
- **Favorito:** con el corazón de la barra superior.
- **Evento no disponible:** si el evento fue eliminado, se muestra "Este evento ya no está disponible" con un botón para volver.

### 4. Inscripción a eventos
- **Inscribirse ("Asistiré"):** con sesión iniciada, el usuario se inscribe y los cupos se actualizan al momento. El botón cambia a "Cancelar inscripción".
- **Cancelar inscripción:** libera el cupo.
- **Sin sesión:** el botón lleva al inicio de sesión y, al entrar, regresa al mismo evento.
- **Sin cupos:** si el evento se llenó, aparece el aviso "Sin cupos disponibles" y se actualizan los cupos del detalle.

### 5. Lugares
- En la pestaña **Lugares** de Explorar: lista de lugares con imagen, nombre, dirección y cantidad de eventos próximos, con búsqueda por nombre o dirección.
- **Detalle del lugar:** descripción, horario, dirección, mapa, botón "Cómo llegar" y la lista de sus próximos eventos. Desde ahí se puede abrir cualquier evento.

### 6. Mapa
- Muestra un marcador por cada evento que tiene una ubicación válida. Los eventos sin coordenadas no generan marcadores ni errores.
- **Filtro por categoría y búsqueda** en la parte superior: el mapa solo muestra los eventos que cumplen el filtro.
- **Resumen del evento:** al tocar un marcador aparece una hoja inferior con imagen, título, fecha y lugar, y el botón "Ver detalle".
- **Mi ubicación (opcional):** con el botón de ubicación, la app pide permiso; si se acepta, centra el mapa en el usuario y muestra la distancia a cada evento. Si se rechaza, el mapa sigue funcionando.
- Usa mapas de OpenStreetMap, que no necesitan clave de API.

### 7. Favoritos
- Se marcan y desmarcan con el corazón desde el catálogo, el detalle o el detalle del lugar.
- Se guardan en el teléfono y siguen ahí después de cerrar la app.
- **Funcionan sin Internet**, incluido el detalle básico de cada favorito.
- **Deshacer:** al quitar un favorito desde su pantalla aparece la opción "Deshacer" para recuperarlo.

### 8. Perfil
- Muestra nombre y correo del usuario.
- **Mis inscripciones:** separadas en las pestañas **Próximos** y **Pasados**.
- **Cerrar sesión.**
- Sin sesión, invita a iniciar sesión o registrarse.

### 9. Funcionamiento sin conexión
- Una franja inferior avisa cuando no hay conexión.
- El último catálogo descargado queda guardado. Si se abre la app sin Internet, se muestran esos datos con el aviso "Sin conexión · datos de hace X". La búsqueda y los filtros también funcionan sobre esos datos.
- Al volver la conexión, una actualización reemplaza los datos guardados.

### 10. Experiencia de uso
- Navegación con barra inferior de cuatro destinos: **Explorar, Mapa, Favoritos y Perfil**, y flecha de retroceso en los detalles.
- Todas las pantallas que consultan datos muestran estado de **carga**, **lista vacía** y **error con botón Reintentar**.
- Mensajes en español, tema claro y oscuro, y diseño que se adapta a tablets.
- Accesibilidad básica: descripciones en íconos y botones de al menos 48 dp.

---

## Información técnica

### Cómo ejecutar
1. Abrir la carpeta `Eventia` en Android Studio y esperar el *Gradle Sync*.
2. Ejecutar `app` en un emulador o teléfono con Android 8.0 (API 26) o superior.
3. La URL de la API está en `app/build.gradle.kts` (`API_BASE_URL`).

### Tecnologías y versiones
Android Studio Ladybug o superior · JDK 17 · Kotlin 2.1.0 · AGP 8.7.3 · Gradle 8.11.1 · compileSdk 35, minSdk 26 · Jetpack Compose (BOM 2024.12.01) con Material 3 · Navigation Compose 2.8.5 · Hilt 2.54 · Room 2.6.1 · DataStore 1.1.1 · Retrofit 2.11.0 + Gson · Coil 2.7.0 · osmdroid 6.1.20. Todas las versiones están en `gradle/libs.versions.toml`.

### Arquitectura
MVVM con patrón Repository e inyección de dependencias con Hilt:
- `ui/`: pantallas en Compose, navegación y componentes reutilizables.
- ViewModels: un estado por pantalla (carga, contenido, vacío, error) expuesto con StateFlow.
- `domain/`: modelos propios e interfaces de los repositorios.
- `data/`: Retrofit (red), Room (favoritos y caché), DataStore (sesión) y los repositorios que deciden de dónde salen los datos.
- `di/`: módulos de Hilt.

### Limitaciones conocidas
- Algunos campos de la API que el enunciado no detalla (descripción y horario de lugares, formato de "mis inscripciones") se leen con nombres alternativos; si la API usa otros, se ajustan en `data/remote/dto/Dtos.kt`.
- Sin Internet, el mapa solo muestra las zonas que ya se habían cargado antes.
