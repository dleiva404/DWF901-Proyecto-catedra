# Justificación de Spring y seguridad

**Proyecto:** SistemaRRHH · **Materia:** DWF901 · **Fase 4 (Sprint IV)**

Este documento explica **por qué** el proyecto usa Spring, **qué problema resuelve cada componente** y **cómo se protege el sistema**. La estructura general está en [arquitectura.md](arquitectura.md), el detalle de cada operación en el [contrato REST](contrato-api-rest.md) y las pruebas en la [matriz de pruebas](DWF901%20Matriz%20de%20Pruebas.xlsx).

## 1. Punto de partida

En la Fase 3 la API REST ya estaba hecha con Jersey (JAX-RS) y la aplicación web con JSF y servlets. Todas las clases creaban sus dependencias con `new`, las reglas de acceso por rol estaban repartidas entre los recursos y el acceso a datos usaba JPA directamente. En la Fase 4 se incorporó Spring para ordenar esas tres áreas **sin reescribir lo que ya funcionaba**.

## 2. Qué se usó de Spring y por qué

| Componente | Dónde está | Problema que resuelve |
| --- | --- | --- |
| **Spring Core (inyección de dependencias)** | `AppConfig` con `@ComponentScan` sobre `com.permisos.dao`, `com.permisos.service` y `com.rrhh.api.security`. Los servicios y DAOs llevan `@Service` o `@Repository`. `ContextLoaderListener` carga el contexto desde `web.xml` y `jersey-spring5` permite usar `@Autowired` en los recursos REST. | Los recursos ya no crean sus servicios. Spring los construye una sola vez y los entrega, lo que facilita cambiarlos por versiones de prueba. |
| **Spring Data JPA** | `@EnableJpaRepositories` sobre `com.rrhh.repository`. `TipoSolicitudRepository` extiende `JpaRepository` y declara `findByActivoTrueOrderByNombre` y `findByNombre`. Comparte el `EntityManagerFactory` de `JPAUtil`. | Spring genera la implementación: no hay clase ni consulta escrita a mano para el catálogo de tipos de solicitud. |
| **Spring Security** | `SecurityConfig` define una cadena de filtros para `/api/**`. `BearerTokenFilter` autentica con el token y `ApiAuthenticationEntryPoint` y `ApiAccessDeniedHandler` devuelven los errores 401 y 403 en JSON. | Toda la autenticación y la autorización de la API quedan en **un solo archivo** y no se reparten entre los recursos. |
| **Gestor de transacciones Spring** | `AppConfig` declara `JpaTransactionManager` con `@EnableTransactionManagement`. | Queda disponible para los componentes que lo necesiten. Las operaciones críticas (aprobar, crear solicitud) controlan su transacción con `EntityManager`. |
| **Componentes de correo** | `NotificacionService` y `SmtpEnviadorCorreo` son beans de Spring. El envío usa un ejecutor aparte. | Los avisos se mandan **después** de guardar los datos y un fallo del correo no revierte la operación. |

### 2.1 Qué no se usó y por qué

- **Spring MVC:** no se adoptó porque la API ya estaba hecha con Jersey. Cambiarla habría obligado a reescribir todos los recursos sin aportar funciones nuevas. Jersey y Spring conviven mediante `jersey-spring5`.
- **JWT:** el token es un identificador aleatorio guardado en el servidor (sección 4). Es más simple para este tamaño de sistema y permite cerrar la sesión de verdad.
- **Anotaciones `@PreAuthorize`:** las reglas se concentraron en `SecurityConfig` para poder leer la matriz completa en una sola pantalla. Un permiso olvidado no deja un endpoint abierto, porque lo no declarado se deniega.
- **Spring JDBC:** el acceso a datos ya usa JPA e Hibernate.

## 3. Dos canales de acceso

| Canal | Quién lo usa | Cómo se protege |
| --- | --- | --- |
| **API REST** (`/SistemaRRHH/api/*`) | Cliente React | Spring Security: token Bearer y roles por ruta. |
| **Aplicación web** (JSF, servlets y JSP) | Navegador | Sesión web creada en el inicio de sesión. Cada bean y servlet revisa que haya usuario y rol antes de actuar. Ejemplo: `AdminUsuariosBean` solo deja pasar al rol ADMIN. |

La cadena de Spring Security está limitada a `/api/*`. Los dos canales usan las **mismas reglas de negocio** porque ambos llaman a las clases de `com.permisos.service`.

## 4. Autenticación en la API

1. El cliente envía `POST /api/auth/login` con usuario y contraseña.
2. `ServicioAutenticacion` busca un usuario **activo** y compara la contraseña con su hash. Si el usuario no existe, está inactivo o la contraseña es incorrecta, la respuesta es el mismo mensaje: `Usuario o contraseña incorrectos.` Así no se revela qué usuarios existen.
3. `TokenService` genera un token aleatorio con `UUID.randomUUID()` y lo guarda en memoria junto con la identidad y el rol. Dura **30 minutos** (`TOKEN_MINUTOS`).
4. En cada petición el cliente envía `Authorization: Bearer <token>`. `BearerTokenFilter` lo busca en `TokenService` y deja al usuario autenticado con su rol.
5. `POST /api/auth/logout` y el cambio de contraseña invalidan el token en uso.

**Por qué un token opaco en memoria:** se revoca al instante, no necesita firmas ni claves y el servidor decide siempre la duración. El costo es que los tokens se pierden al reiniciar Tomcat y no se puede usar más de una instancia (sección 9).

## 5. Autorización por rol

`SecurityConfig` declara cada ruta con su rol. **La última regla es `anyRequest().denyAll()`**: si una ruta nueva no se declara, la API responde 403.

| Rutas | Quién puede |
| --- | --- |
| `GET /ping`, `POST /auth/login`, `/auth/recuperar`, `/auth/restablecer` | Cualquiera, sin token |
| `POST /auth/logout`, `POST /auth/cambiar-contrasena` | Cualquier usuario con sesión |
| Tipos, saldo de vacaciones, solicitudes (crear, listar, detalle, historial, cancelar), constancias (crear, listar, detalle, PDF) e incapacidades | EMPLEADO, JEFATURA y RRHH |
| `POST /solicitudes/{id}/aprobar` y `/rechazar` | Solo JEFATURA |
| `POST /constancias/{id}/aprobar` y `/rechazar` | Solo RRHH |
| `GET /empleados` y `GET /empleados/{id}` | Solo RRHH |
| `GET /metricas/**` (consulta, PDF y Excel) | JEFATURA y RRHH |
| `GET` y `POST /admin/**` (usuarios, roles, activar, desactivar) | Solo ADMIN |
| Cualquier otra ruta | Denegada |

### 5.1 Segunda barrera: los datos que se ven

Tener el rol no basta. Los servicios también revisan **de quién es la información**:

- Un empleado solo ve y cancela lo suyo. Si pide un registro ajeno recibe **404**, para no confirmar que existe.
- Una jefatura solo aprueba o rechaza solicitudes de su departamento. Si intenta con otro departamento recibe **403**. Nunca puede resolver una solicitud propia.
- RRHH ve las constancias, incapacidades y métricas de toda la empresa. Una jefatura ve las métricas de su departamento.
- `ReglasAdmin` impide que un administrador se desactive o se quite su rol e impone que siempre quede un ADMIN activo.

## 6. Contraseñas

- Se guardan con **PBKDF2-HMAC-SHA256**, sal aleatoria y **600 000 iteraciones** (`PasswordUtil`). No se almacenan en texto plano.
- Una contraseña nueva tiene de 8 a 128 caracteres y no puede ser igual al nombre de usuario.
- **Recuperación:** se genera un código de un solo uso que dura 30 minutos. En la tabla `recuperacion_contrasena` solo se guarda su hash.
- Las cuentas de demostración traen una contraseña inicial en `sistema_permisos.sql`. En el servidor público las ocho cuentas se cambiaron **antes de abrir el puerto 80** (ver [despliegue.md](despliegue.md), sección 6.3).

## 7. Errores y respuestas

Spring Security responde siempre con el mismo formato JSON que el resto de la API:

| Situación | Código | Mensaje |
| --- | --- | --- |
| Falta el token | 401 | `Autenticación requerida` |
| Token falso, mal escrito o vencido | 401 | `Token inválido o vencido` |
| El rol no tiene permiso | 403 | `No tiene permisos para esta operación` |

El registro de operaciones (`RegistroOperacionesFilter`) anota solo el método, la ruta, el código de respuesta y el usuario. **Nunca escribe el token ni la contraseña.** Si hiciera falta mostrar un token, `TokenService.enmascarar` deja visibles solo los primeros caracteres.

## 8. Otras decisiones de seguridad

| Decisión | Razón |
| --- | --- |
| **CSRF desactivado en la API** | La API no usa sesiones ni cookies: la identidad viaja en un encabezado que el navegador no agrega solo. Sin cookies no hay ataque CSRF. |
| **Sesión sin estado** (`STATELESS`) | Spring no crea sesiones HTTP en la API. |
| **CORS restringido** | Solo se aceptan los orígenes de `api.properties` o `-Dapi.cors.origenes`, los métodos GET, POST, DELETE y OPTIONS y los encabezados `Authorization` y `Content-Type`. En Docker, nginx sirve React y la API desde el mismo origen. |
| **Secretos fuera de Git** | `db.properties`, `mail.properties` y `.env` están ignorados. Las plantillas `.example` no traen valores reales. Las variables de entorno tienen prioridad. |
| **Puertos internos** | En el despliegue solo se publica el puerto 80. MySQL (3306) y Tomcat (8080) quedan dentro de la red de Docker. |
| **Esquema controlado por SQL** | `hibernate.hbm2ddl.auto=none` evita que Hibernate cambie la base al arrancar. |

## 9. Cómo se comprobó

| Comprobación | Resultado |
| --- | --- |
| Pruebas automáticas de Maven (`mvn test`) | 214 pruebas, 0 fallos. Incluyen los recursos de la API, los tokens, los errores 401 y 403 y las reglas de negocio. |
| Consulta sin token (`GET /api/metricas/solicitudes`) | HTTP 401 `Autenticación requerida` |
| Consulta con token inventado | HTTP 401 `Token inválido o vencido` |
| EMPLEADO y ADMIN frente a métricas | HTTP 403 `No tiene permisos para esta operación` |
| Menú por rol en React | Empleado no ve Métricas. Jefatura y RRHH sí. |
| Protecciones del administrador en JSF | No puede desactivarse ni quitarse el rol |

Las capturas y los códigos HTTP están en la [matriz de pruebas](DWF901%20Matriz%20de%20Pruebas.xlsx) (hoja «Seguridad») y en `docs/img/evidencias/`.

## 10. Limitaciones conocidas

Se listan para que el equipo sepa qué no cubre esta versión:

- **Tokens en memoria:** se pierden al reiniciar Tomcat y limitan el sistema a una instancia. Con varias instancias habría que guardarlos en la base o usar JWT.
- **Sin HTTPS:** el servidor público atiende por HTTP en el puerto 80. En un uso real habría que poner un certificado en nginx.
- **Sin bloqueo por intentos fallidos:** el inicio de sesión no limita cuántas veces se puede intentar una contraseña.
- **JSF y servlets fuera de Spring:** la web mantiene su propio control de sesión y todavía crea algunos servicios con `new`. La integración con Spring es parcial.
- **ADMIN en la web JSF:** la API le responde 403 en `/solicitudes`, pero la pantalla JSF todavía le permitió crear una solicitud durante las pruebas (observación OBS-03 de la matriz).
- **Contraseñas de demostración:** son de uso académico. En cualquier entorno accesible desde internet deben cambiarse, como se hizo en el servidor público.
