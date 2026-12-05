# Explicacion del codigo del Sistema de Gestion de Recursos Humanos

## 1. Objetivo del documento

Este documento explica la estructura, las responsabilidades y los principales flujos de ejecucion del proyecto **Sistema de Gestion de Recursos Humanos**. Esta orientado a desarrolladores que necesiten comprender el codigo, corregirlo, ampliarlo o presentarlo.

El sistema permite gestionar:

- Solicitudes de vacaciones y permisos.
- Incapacidades.
- Constancias laborales.
- Aprobaciones de Jefatura.
- Gestion de constancias por Recursos Humanos.
- Consulta de empleados y saldos de vacaciones.
- Autenticacion y control de acceso por roles.

El repositorio contiene una aplicacion Java tradicional basada en JSF y Servlets, una API REST y un cliente independiente desarrollado con React.

## 2. Arquitectura general

El proyecto esta dividido en dos aplicaciones principales:

```text
Navegador React
      |
      | HTTP JSON / Bearer
      v
API REST Jersey
      |
      | JPA/Hibernate
      v
MySQL
```

Tambien se conserva una interfaz web Java basada en JSF en `src/main/webapp`. Esta puede coexistir con la API dentro del mismo WAR, pero el cliente React no necesita JSF y consume directamente la API.

Los componentes principales son:

| Componente | Tecnologia | Ubicacion |
|---|---|---|
| Aplicacion Java y API REST | Java 8, JSF 2.2, Jersey 2.41 | `src/main/java` |
| Persistencia | JPA 2.2 e Hibernate 5.6 | `src/main/java/com/permisos/model` |
| Base de datos | MySQL 8 | `sistema_permisos.sql` |
| Servidor de aplicaciones | Apache Tomcat 9 | Despliegue del WAR |
| Cliente web REST | React 19 y Vite | `cliente/src` |
| Pruebas Java | JUnit 4 | `src/test/java` |

La construccion Java se gestiona con Maven y produce un archivo WAR llamado `SistemaRRHH.war`. El cliente React se gestiona con npm.

## 3. Estructura del repositorio

```text
DWF901-Proyecto-catedra/
├── src/
│   ├── main/
│   │   ├── java/
│   │   ├── resources/
│   │   └── webapp/
│   └── test/java/
├── cliente/
│   └── src/
├── docs/
├── pom.xml
├── sistema_permisos.sql
└── README.md
```

### 3.1. Codigo Java

El codigo Java esta organizado por responsabilidades:

- `com/permisos/model`: entidades JPA que representan las tablas.
- `com/permisos/dao`: consultas y operaciones de persistencia antiguas o compartidas.
- `com/permisos/service`: reglas de negocio y operaciones por rol.
- `com/permisos/validator`: validaciones reutilizables de fechas y motivos.
- `com/permisos/util`: acceso a JPA y utilidades de contrasenas.
- `com/permisos/bean`: modelos de presentacion para JSF.
- `com/permisos/controller`: Servlets utilizados por la interfaz web tradicional.
- `com/rrhh/api`: configuracion, filtros, seguridad, DTO, mapeadores y recursos REST.

### 3.2. Cliente React

```text
cliente/src/
├── ClienteRRHH.jsx
├── main.jsx
├── pages/
├── components/
├── services/
├── utils/
├── config.js
└── hojas de estilo CSS
```

- `pages/`: pantallas para login, solicitudes, jefatura, constancias e incapacidades.
- `components/`: elementos compartidos como Layout, Aviso, Chip y dialogos.
- `services/`: funciones para comunicarse con la API y mantener el token.
- `utils/formato.js`: utilidades de presentacion de fechas y estados.
- `config.js`: URL base de la API.

## 4. Configuracion y despliegue

### 4.1. Maven

El archivo `pom.xml` declara como artefacto Maven un proyecto de tipo `war`. Las dependencias principales son:

- MySQL Connector/J.
- Hibernate y JPA.
- JSF.
- Jersey y Jersey HK2.
- Jackson para JSON.
- Jackson JSR310 para `LocalDate` y `LocalDateTime`.
- PDFBox y ZXing para constancias PDF y codigos QR.
- JUnit 4 para pruebas.

El nombre final del WAR es `SistemaRRHH`, por lo que el contexto desplegado es `/SistemaRRHH`.

### 4.2. Registro de Servlets y Jersey

`src/main/webapp/WEB-INF/web.xml` registra:

- El servlet de JSF para rutas `*.xhtml`.
- El servlet Jersey para todas las rutas bajo `/api/*`.
- Paginas de error para errores 404 y 500.
- Una pagina para sesiones JSF vencidas.

En la practica, Jersey busca recursos y filtros dentro del paquete `com.rrhh.api`.

### 4.3. Conexion a MySQL

La clase `JPAUtil` crea una unica `EntityManagerFactory` al cargar la aplicacion. Para ello lee `db.properties` y reemplaza los valores de conexion en la unidad de persistencia `SistemaRRHHPU` definida en `persistence.xml`.

Cada operacion obtiene un `EntityManager`, realiza su transaccion y lo cierra al finalizar. Esto evita compartir sesiones JPA entre solicitudes concurrentes.

La unidad de persistencia usa Hibernate con `hbm2ddl.auto=none`: el esquema no se crea ni modifica automaticamente. La base debe prepararse ejecutando `sistema_permisos.sql`.

### 4.4. Configuracion de la API

`ApiConfig` carga `api.properties` y permite sobrescribir algunos valores mediante propiedades del sistema.

Las opciones incluyen:

- Duracion de los tokens.
- Origenes permitidos para CORS.

El cliente React usa como URL base la configuracion de `cliente/src/config.js`, normalmente `http://localhost:8080/SistemaRRHH/api`.

## 5. Modelo de datos

El script `sistema_permisos.sql` crea la base `sistema_permisos` y sus tablas principales.

### 5.1. Usuarios y empleados

Las tablas principales son:

- `sucursales_areas`.
- `departamentos`.
- `empleados`.
- `roles`.
- `usuarios`.
- `jefaturas`.

Un usuario representa una cuenta de acceso y se relaciona con un empleado y un rol. Un empleado pertenece a un departamento y puede estar asociado a una jefatura.

Los roles iniciales son `ADMIN`, `EMPLEADO`, `JEFATURA` y `RRHH`.

### 5.2. Solicitudes

La tabla `solicitudes` representa vacaciones, incapacidades y ausencias. Sus estados son:

- `PENDIENTE`
- `APROBADA`
- `RECHAZADA`
- `CANCELADA`

Tambien guarda las fechas solicitadas, los dias calculados, el motivo y los datos de la respuesta de Jefatura.

La tabla `historial_solicitud` registra el estado anterior, el estado nuevo, el comentario y el usuario que realizo el cambio.

### 5.3. Vacaciones

`vacaciones_empleado` almacena por empleado y por ano:

- Dias asignados.
- Dias utilizados.
- Dias disponibles.

El saldo disponible no reduce automaticamente los dias pendientes. El servicio calcula por separado los dias pendientes para decidir cuanto puede solicitarse.

### 5.4. Incapacidades y constancias

- `incapacidades` esta relacionada uno a uno con una solicitud y conserva informacion del documento medico.
- `constancias` contiene solicitudes de constancias laborales, su estado y el token usado para su verificacion.
- `salarios_empleado` almacena el salario utilizado como referencia al emitir constancias.

## 6. Entidades JPA

Las entidades usan anotaciones JPA para relacionarse con las tablas.

Ejemplos:

- `Usuario` representa `usuarios`.
- `Empleado` representa `empleados`.
- `Solicitud` representa `solicitudes`.
- `VacacionesEmpleado` representa `vacaciones_empleado`.
- `HistorialSolicitud` representa `historial_solicitud`.
- `Constancia` representa `constancias`.

Las relaciones entre entidades suelen usar carga diferida (`FetchType.LAZY`). Por esta razon, los servicios que construyen respuestas REST utilizan `JOIN FETCH` o cargan las relaciones antes de cerrar el `EntityManager`.

Las entidades contienen metodos getters y setters simples. Las reglas de negocio no deben residir dentro de estas clases: pertenecen a los servicios.

## 7. Arquitectura backend por capas

Un flujo REST sigue generalmente esta secuencia:

```text
Filtro HTTP
  -> Recurso JAX-RS
  -> Validacion API
  -> Servicio
  -> Entidad JPA
  -> DAO o EntityManager
  -> MySQL
  -> Mapper
  -> DTO JSON
```

### 7.1. Recursos REST

Las clases terminadas en `Resource` responden a las rutas HTTP. Ejemplos:

- `AuthResource`: login y logout.
- `SolicitudResource`: solicitudes.
- `VacacionesResource`: saldo de vacaciones.
- `IncapacidadResource`: incapacidades.
- `ConstanciaResource`: constancias y PDF.
- `EmpleadoResource`: consulta de empleados.
- `TipoSolicitudResource`: catalogo de tipos.

Los recursos se encargan principalmente de:

- Leer parametros de ruta y consulta.
- Validar el formato basico del JSON.
- Obtener el usuario desde el `SecurityContext`.
- Invocar servicios.
- Traducir los resultados a DTO.
- Configurar codigos HTTP y cabeceras.

No deben exponer directamente entidades JPA ni contrasenas.

### 7.2. DTO y mappers

Los DTO se encuentran en `com/rrhh/api/dto`. Sirven como contratos JSON independientes de las entidades JPA.

Los mapper convierten una entidad en su DTO correspondiente:

- `SolicitudMapper`.
- `EmpleadoMapper`.
- `ConstanciaMapper`.
- `IncapacidadMapper`.
- `HistorialSolicitudMapper`.
- `SaldoVacacionesMapper`.

Esta separacion impide que se envien relaciones internas, contrasenas, rutas de archivos o datos que no pertenecen al contrato REST.

### 7.3. Servicios

Los servicios contienen las decisiones del sistema.

Los principales son:

- `SolicitudEmpleadoService`: operaciones propias del empleado.
- `SolicitudService`: aprobaciones, rechazos, consultas por rol e historial.
- `ReglasSolicitud`: validacion general de fechas, motivos y rangos.
- `ReglasVacaciones`: calculo de dias y reglas de saldo.
- `ConstanciaService`: solicitudes y aprobaciones de constancias.
- `IncapacidadEmpleadoService`: registro y consulta de incapacidades.
- `ConstanciaPdfGenerador`: construccion del PDF.

Los servicios deben devolver entidades o objetos de dominio y lanzar excepciones de negocio, no construir respuestas HTTP.

### 7.4. DAO

Los DAO ejecutan operaciones JPA o JPQL sobre las entidades. Algunos son utilizados directamente por recursos de menor complejidad y otros son usados por servicios.

Ejemplos:

- `UsuarioDAO`: autenticacion y ultimo acceso.
- `SolicitudDAO`: operaciones antiguas y consultas de solicitudes.
- `ConstanciaDAO`: persistencia de constancias.
- `IncapacidadDAO`: persistencia de incapacidades.
- `EmpleadoDAO`: consulta de empleados.

## 8. Autenticacion y autorizacion

### 8.1. Login

El frontend llama a `POST /auth/login` mediante `iniciarSesion` en `cliente/src/services/auth.js`.

El backend:

1. Valida que existan usuario y contrasena.
2. Busca el usuario activo en `UsuarioDAO`.
3. Comprueba el hash PBKDF2 mediante `PasswordUtil`.
4. Busca su rol y empleado.
5. Registra el ultimo acceso.
6. Crea una sesion en memoria mediante `TokenService`.
7. Devuelve un token opaco, la duracion y los datos del usuario.

El token no contiene informacion del usuario. Es una cadena UUID almacenada en un `ConcurrentHashMap`.

Como el mapa existe solo en memoria, reiniciar Tomcat invalida todas las sesiones activas.

### 8.2. Uso del token

El cliente guarda el token y el usuario en `sessionStorage`.

`apiRequest`, ubicado en `cliente/src/services/api.js`, agrega a cada peticion protegida:

```text
Authorization: Bearer <token>
```

El filtro `AuthFilter`:

- Permite peticiones `OPTIONS` para CORS.
- Permite recursos publicos como `/ping` y `/auth/login`.
- Extrae el token.
- Comprueba que exista y no haya vencido.
- Construye un `ApiPrincipal` y lo coloca en el `SecurityContext`.

Si no existe la cabecera o el token es invalido, responde `401`.

### 8.3. Roles

`ApiRoleFilter` lee las anotaciones `@RequiresRole` y comprueba si el principal posee alguno de los roles permitidos.

Un usuario autenticado con un rol insuficiente recibe `403`. Aunque el filtro impida la operacion, los servicios y recursos tambien verifican propiedad de datos y alcance de Jefatura.

Esto es importante para evitar que un empleado consulte o modifique recursos ajenos mediante un identificador conocido.

## 9. Manejo de errores

Las excepciones de negocio se separan de las respuestas HTTP.

Ejemplos:

- `ValidacionException`: dato invalido.
- `RecursoNoEncontradoException`: recurso inexistente o ajeno.
- `AccesoDenegadoException`: acceso no permitido.
- `ConflictoException`: estado incompatible con la operacion.
- `ReglaNegocioException`: regla de negocio incumplida.

`TraductorErroresServicio` y `ApiExceptionMapper` convierten estas excepciones en una respuesta JSON uniforme mediante `ApiError`.

La respuesta contiene:

- Codigo HTTP.
- Mensaje orientado al usuario.
- Ruta.
- Campo de errores adicionales cuando corresponde.

Los errores internos no exponen detalles al cliente. El detalle se conserva en el log del servidor.

## 10. Flujo de una solicitud de vacaciones

Este ejemplo muestra el recorrido completo de una solicitud creada desde React.

### 10.1. Frontend

`MisSolicitudes.jsx` recoge:

- Tipo de solicitud.
- Fecha inicial.
- Fecha final.
- Motivo.

Antes de enviar realiza validaciones basicas de campos obligatorios, longitud y orden de fechas.

Luego llama a `crearSolicitud`, que construye una peticion `POST /solicitudes` mediante `apiRequest`.

### 10.2. Filtros y recurso

`AuthFilter` valida el token y llena el usuario autenticado en el `SecurityContext`.

`ApiRoleFilter` comprueba que el rol pueda acceder al recurso.

`SolicitudResource` valida el formato de los datos y obtiene el id del empleado autenticado.

### 10.3. Servicio

`SolicitudEmpleadoService.crear`:

1. Calcula los dias laborales mediante las reglas de solicitudes.
2. No cuenta domingos.
3. Verifica que las fechas sean validas y no pertenezcan al pasado.
4. Comprueba que el tipo exista.
5. Rechaza incapacidades en este endpoint.
6. Si son vacaciones, calcula el saldo disponible y pendiente.
7. Abre una transaccion JPA.
8. Bloquea el registro de vacaciones si corresponde.
9. Guarda la solicitud con estado `PENDIENTE`.
10. Confirma la transaccion.

### 10.4. Persistencia y respuesta

La entidad `Solicitud` se convierte en `SolicitudDTO` mediante `SolicitudMapper`.

El servidor devuelve `201 Created`, una cabecera `Location` y el objeto creado.

Si ocurre una regla de negocio, el servicio lanza una excepcion; el traductor REST la convierte en una respuesta `409` y el frontend la muestra como mensaje.

## 11. Flujo de aprobacion de Jefatura

Cuando una Jefatura aprueba una solicitud:

1. `SolicitudResource` recibe `POST /solicitudes/{id}/aprobar`.
2. `ApiRoleFilter` exige el rol `JEFATURA`.
3. `SolicitudService.aprobar` bloquea la fila de la solicitud.
4. Comprueba que no sea una solicitud propia.
5. Comprueba que el empleado pertenezca al departamento de la Jefatura.
6. Comprueba que la solicitud este `PENDIENTE`.
7. Si son vacaciones, bloquea y actualiza el saldo del empleado.
8. Cambia el estado a `APROBADA`.
9. Registra fecha, jefatura y comentario.
10. Crea una entrada en `historial_solicitud`.
11. Confirma toda la transaccion.

Si algo falla, la transaccion completa se revierte.

El rechazo es similar, pero exige un motivo y cambia el estado a `RECHAZADA`.

## 12. Flujo de constancias y PDF

Una constancia pasa por los siguientes estados:

1. El empleado la solicita.
2. El sistema obtiene su salario de referencia.
3. RRHH aprueba o rechaza la solicitud.
4. Si esta aprobada, el propietario o RRHH puede descargar el PDF.

`ConstanciaPdfGenerador` usa PDFBox para crear el documento y ZXing para incluir un codigo QR.

El recurso `/constancias/{id}/pdf` verifica primero que el usuario sea el propietario o tenga rol RRHH y que la constancia este aprobada.

## 13. Manejo de concurrencia

Las operaciones que cambian estados o consumen recursos utilizan bloqueos pesimistas JPA:

- Cancelacion de solicitudes.
- Aprobacion y rechazo.
- Descuento de vacaciones.

El bloqueo evita que dos operaciones cambien al mismo tiempo una fila que debe presentar un unico resultado valido.

Las transacciones revierten sus cambios si ocurre una excepcion.

## 14. Cliente React

### 14.1. Coordinacion de la sesion

`main.jsx` monta `ClienteRRHH`.

`ClienteRRHH.jsx` mantiene:

- Usuario actual.
- Seccion visible.
- Estado de salida.
- Mensaje de sesion vencida.

El usuario se recupera de `sessionStorage`. Si no existe, se muestra la pantalla de login.

Al recibir `401`, `apiRequest` elimina el token y dispara el evento `sesion-expirada`. El componente principal responde mostrando el login nuevamente.

### 14.2. Navegacion por rol

Segun el rol, el cliente muestra o oculta opciones:

- `EMPLEADO`: solicitudes propias, constancias e incapacidades.
- `JEFATURA`: aprobacion y rechazo de solicitudes del departamento.
- `RRHH`: gestion de constancias.

Estas restricciones de interfaz no sustituyen las restricciones del servidor. El backend aplica nuevamente los roles y limita el acceso a los datos.

### 14.3. Servicios React

Los archivos de `cliente/src/services` separan cada conjunto de operaciones:

- `auth.js`: login y logout.
- `solicitudes.js`: CRUD REST de solicitudes.
- `empleados.js`: consulta de empleados.
- `vacaciones.js`: saldo de vacaciones.
- `incapacidades.js`: registro y consulta.
- `constancias.js`: solicitudes y PDF.

`apiRequest` centraliza los errores, el metodo HTTP, las cabeceras y las respuestas vacias `204`.

## 15. Validaciones

El proyecto valida datos en varias capas:

### Frontend

El cliente evita operaciones incompletas mediante validacion de formularios y comprobaciones basicas.

Estas validaciones mejoran la experiencia, pero no son una barrera de seguridad.

### API

`ValidadorApi` valida campos obligatorios, numeros positivos, fechas y formatos.

### Servicio

Las clases `ReglasSolicitud`, `ReglasVacaciones`, `FechaValidator`, `RangoFechasValidator` y `MotivoValidator` aplican reglas de negocio.

Ejemplos:

- Motivos con longitud minima y maxima.
- Fechas no pasadas.
- Fecha final posterior o igual a la inicial.
- Al menos un dia entre lunes y sabado.
- No superar el saldo de vacaciones.
- No contar domingos.

## 16. Pruebas

Las pruebas Java se encuentran en `src/test/java`.

Incluyen pruebas unitarias y de integracion para:

- Validadores de fechas y motivos.
- Registros de solicitudes.
- Reglas de vacaciones.
- Resumen de vacaciones.
- Manejo de excepciones.
- Filtros de solicitudes.
- Seguridad y tokens.
- Validacion de la API.
- Traduccion de errores.
- Recursos REST.

Las clases JUnit pueden ejecutarse con Maven mediante:

```bash
mvn test
```

Tambien existen colecciones Postman y scripts de comprobacion en `docs/`.

## 17. Interfaz JSF y Servlets tradicionales

Ademas de la API, el repositorio conserva una aplicacion tradicional:

- `com/permisos/bean`: estado y acciones de las paginas JSF.
- `com/permisos/controller`: Servlets como login, solicitudes, historial y constancias.
- `src/main/webapp/*.xhtml`: vistas JSF.
- `src/main/webapp/vistas/*.jsp`: vistas JSP.

Esta parte convive con el cliente React dentro del mismo proyecto WAR. La API REST es la via principal del frontend nuevo.

Las clases JSF no deben confundirse con los recursos REST:

- Bean y Servlet atienden la aplicacion web tradicional.
- Resource atiende JSON bajo `/api`.

## 18. Recomendaciones para modificar el proyecto

Al agregar una funcion, conviene seguir este orden:

1. Definir la entidad o campos necesarios.
2. Modificar la tabla o el script SQL si el esquema cambia.
3. Crear o actualizar la entidad JPA.
4. Implementar la operacion en un servicio.
5. Crear el DTO y el mapper de la API.
6. Crear o modificar el recurso JAX-RS.
7. Aplicar filtros de autenticacion y rol.
8. Consumir el endpoint desde un servicio React.
9. Crear la pantalla o componente correspondiente.
10. Agregar pruebas unitarias o de integracion.
11. Actualizar el contrato REST y esta explicacion.

### 19. Convenciones utiles

- Mantener las entidades libres de reglas HTTP.
- No exponer entidades JPA directamente desde los recursos.
- Usar parametros enlazados en consultas JPQL.
- Mantener transacciones cortas.
- Bloquear filas solo en operaciones que puedan competir.
- Validar propiedad y alcance en el servidor.
- Devolver `404` cuando sea necesario ocultar la existencia de recursos ajenos.
- No guardar contrasenas en texto plano.
- No publicar credenciales reales ni tokens.
- Mantener la interfaz React separada del paquete Java.

## 20. Archivos de referencia

- [`README.md`](../README.md): instalacion, tecnologias y resumen general.
- [`pom.xml`](../pom.xml): dependencias y empaquetado Maven.
- [`sistema_permisos.sql`](../sistema_permisos.sql): esquema y datos iniciales.
- [`contrato-api-rest.md`](contrato-api-rest.md): contrato HTTP de los endpoints.
- [`endpoints-empleado.md`](endpoints-empleado.md): documentacion adicional de endpoints.
- [`cliente/README.md`](../cliente/README.md): ejecucion y estructura del frontend.
