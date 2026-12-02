# Arquitectura técnica de SistemaRRHH

**Proyecto:** Sistema de Solicitud de Permisos — DWF901

**Fase:** 4, Sprint IV — Spring, calidad y liberación

**Alcance:** arquitectura de la aplicación web, API REST, persistencia y despliegue.

## 1. Visión general

SistemaRRHH permite gestionar solicitudes de permisos, vacaciones, incapacidades y constancias laborales. También incorpora autenticación, recuperación de contraseñas, consulta de historial y administración de usuarios. Sus cuatro roles son **EMPLEADO** (registra y consulta solicitudes), **JEFATURA** (revisa y resuelve solicitudes de su equipo), **RRHH** (gestiona constancias y procesos de Recursos Humanos) y **ADMIN** (administra usuarios y roles).

El sistema tiene dos interfaces que comparten la lógica de negocio y la base de datos:

- **Aplicación web Java:** pantallas JSF (`.xhtml`), con managed beans y servlets, desplegadas en Tomcat 9.
- **Cliente consumidor React + Vite:** interfaz independiente que llama a la API REST mediante JSON y tokens Bearer. La API se implementa con **Jersey (JAX-RS)**, no con Spring MVC.

El servidor utiliza Java 8, empaquetado como `SistemaRRHH.war`, y MySQL 8 como almacenamiento persistente. En Docker Compose, nginx entrega React y reenvía `/SistemaRRHH/` a Tomcat; así, cliente y API comparten el mismo origen.

## 2. Diagrama de capas

**Figura 1. Arquitectura por capas de SistemaRRHH.**

![Figura 1. Arquitectura por capas de SistemaRRHH](img/arquitectura.png)

<details>
<summary>Ver código Mermaid editable de la figura</summary>

```mermaid
flowchart TB
    subgraph Clientes
        R["Cliente React + Vite"]
        W["Navegador: JSF, Servlets y JSP"]
    end
    subgraph T["Tomcat 9: SistemaRRHH.war"]
        S["Spring Security: token Bearer y roles /api/*"]
        J["Recursos REST: Jersey / JAX-RS"]
        B["Managed Beans y Servlets"]
        V["Servicios de negocio @Service"]
        D["DAOs @Repository y Spring Data JPA"]
        H["JPA / Hibernate"]
        N["NotificacionService: correo asíncrono"]
        C["Contexto Spring: AppConfig"]
    end
    DB[("MySQL 8: sistema_permisos")]
    M["Servidor SMTP"]
    R -->|"JSON y Bearer"| S --> J --> V
    W --> B --> V
    B --> D
    V --> D --> H --> DB
    V --> N --> M
    C -.->|"Inyección de dependencias"| J
    C -.-> V
    C -.-> D
```

</details>

React consume los recursos REST; el filtro de Spring Security autentica y autoriza las peticiones antes de que Jersey las procese. Las pantallas JSF y los servlets utilizan sus propios controladores y beans. Los servicios aplican las reglas de negocio; los DAOs y JPA/Hibernate administran el acceso a MySQL. El contexto de Spring gestiona componentes de la API, servicios y repositorios, mientras que las notificaciones se envían de forma asíncrona a un servidor SMTP cuando están habilitadas.

## 3. Organización de paquetes

| Paquete | Responsabilidad |
| --- | --- |
| `com.permisos.model` | Entidades JPA que representan empleados, solicitudes, usuarios, constancias y otros datos del dominio. |
| `com.permisos.dao` | Operaciones de consulta y persistencia mediante `EntityManager`; clases identificadas con `@Repository`. |
| `com.permisos.service` | Reglas de negocio de solicitudes, vacaciones, constancias, usuarios y notificaciones; servicios identificados con `@Service` cuando corresponde. |
| `com.permisos.service.correo` | Configuración del correo, contrato del enviador y envío SMTP con JavaMail. |
| `com.permisos.bean` | Managed beans que atienden las pantallas JSF. |
| `com.permisos.controller` | Servlets y controladores de la aplicación web. |
| `com.permisos.validator` | Validadores utilizados por las vistas JSF. |
| `com.permisos.util` | Utilidades compartidas, como `JPAUtil` y el manejo seguro de contraseñas. |
| `com.rrhh.api.resource` | Recursos JAX-RS de autenticación, solicitudes, empleados, constancias, incapacidades y administración. |
| `com.rrhh.api.dto` y `com.rrhh.api.mapper` | Objetos de transferencia y conversión entre entidades y respuestas de la API. |
| `com.rrhh.api.exception` y `com.rrhh.api.validation` | Validación de entradas y transformación de errores en respuestas HTTP. |
| `com.rrhh.api.security` y `com.rrhh.api.filter` | Tokens Bearer, contexto de autenticación y filtros de la API. |
| `com.rrhh.repository` | Interfaces de Spring Data JPA, como `TipoSolicitudRepository`. |
| `com.rrhh.config` | Configuración del contenedor Spring y de la seguridad de la API. |

## 4. Componentes Spring justificados

| Componente | Implementación en el proyecto | Problema que resuelve |
| --- | --- | --- |
| **Spring Core** | `AppConfig` utiliza `@ComponentScan`; servicios y DAOs emplean `@Service` y `@Repository`. `ContextLoaderListener` carga el contexto desde `web.xml`, y `jersey-spring5` integra los recursos REST mediante `@Autowired`. | Centraliza la creación e inyección de dependencias y facilita sustituir colaboradores en pruebas. |
| **Spring Data JPA** | `@EnableJpaRepositories` registra `com.rrhh.repository`; `TipoSolicitudRepository` extiende `JpaRepository`. Comparte el `EntityManagerFactory` de `JPAUtil`. | Reduce el código repetitivo de consultas y operaciones CRUD, sin eliminar los DAOs JPA existentes. |
| **Spring Security** | `SecurityConfig` define la cadena de seguridad para `/api/**`; `BearerTokenFilter` valida los tokens de `TokenService`. Incluye reglas por rol, respuestas JSON 401/403 y configuración CORS. | Concentra autenticación y autorización de la API REST y evita distribuir reglas de acceso entre recursos. |
| **Correo asíncrono** | `NotificacionService` y `SmtpEnviadorCorreo` son componentes gestionados por Spring; JavaMail envía avisos mediante un ejecutor, una vez confirmada la operación. | Permite notificar aprobaciones, rechazos y recuperación de contraseñas sin retrasar ni invalidar la transacción principal cuando falla el correo. |

**Alcance de Spring:** la API ya utilizaba Jersey/JAX-RS desde la Fase 3, por lo que se integró Spring sin sustituirla por Spring MVC. El proyecto tampoco incorpora Spring JDBC: el acceso persistente utiliza JPA/Hibernate. La matriz detallada de permisos corresponde a la documentación de seguridad de David; su implementación está centralizada en [`SecurityConfig.java`](../src/main/java/com/rrhh/config/SecurityConfig.java). Para el funcionamiento del correo y las contraseñas, véase [`manual-correo-y-contrasena.md`](manual-correo-y-contrasena.md).

## 5. Flujo de una petición: aprobación de solicitud

Ejemplo: una persona con rol **JEFATURA** aprueba una solicitud existente desde el cliente React.

1. El usuario inicia sesión por `POST /SistemaRRHH/api/auth/login`. El servidor valida las credenciales y entrega un token Bearer temporal.
2. React envía `POST /SistemaRRHH/api/solicitudes/{id}/aprobar` con el encabezado `Authorization: Bearer ...`.
3. La cadena de Spring Security intercepta `/api/*`. `BearerTokenFilter` valida el token y recupera la identidad y el rol desde `TokenService`.
4. `SecurityConfig` permite la operación únicamente al rol **JEFATURA**. Si faltan credenciales o permisos, responde con el error HTTP correspondiente.
5. Jersey invoca `SolicitudResource.aprobar`, que obtiene la identidad autenticada y delega a `SolicitudService.aprobar`.
6. El servicio abre una transacción JPA con `EntityManager`, bloquea la solicitud para evitar conflictos, valida que pertenezca al equipo de la jefatura y comprueba que esté pendiente.
7. Si procede, actualiza el estado, registra `historial_solicitud` y, cuando corresponde, descuenta el saldo de vacaciones. Solo entonces confirma la transacción.
8. Después del *commit*, `NotificacionService` programa el aviso por correo. Si `MAIL_HABILITADO=false`, lo omite sin afectar la aprobación.
9. El recurso devuelve **HTTP 204 No Content** al cliente. El frontend puede volver a consultar las solicitudes para mostrar su estado actualizado.

En este flujo, la transacción concreta se controla con `EntityManager.getTransaction()` desde `SolicitudService`, aunque `AppConfig` también dispone de un gestor de transacciones Spring para los componentes que lo requieran.

## 6. Modelo de datos

MySQL 8 almacena las personas, los permisos, los usuarios y las constancias en el esquema `sistema_permisos`. Entre las tablas principales se encuentran `empleados`, `departamentos`, `sucursales_areas`, `usuarios`, `roles`, `jefaturas`, `tipos_solicitud`, `solicitudes`, `historial_solicitud`, `vacaciones_empleado`, `incapacidades`, `salarios_empleado`, `constancias` y `recuperacion_contrasena`.

**Figura 2. Relaciones principales del modelo de datos.**

```mermaid
erDiagram
    SUCURSALES_AREAS ||--o{ EMPLEADOS : contiene
    DEPARTAMENTOS ||--o{ EMPLEADOS : agrupa
    EMPLEADOS ||--o{ USUARIOS : tiene
    ROLES ||--o{ USUARIOS : asigna
    EMPLEADOS ||--o{ JEFATURAS : ejerce
    DEPARTAMENTOS ||--o{ JEFATURAS : asigna
    EMPLEADOS ||--o{ SOLICITUDES : presenta
    TIPOS_SOLICITUD ||--o{ SOLICITUDES : clasifica
    SOLICITUDES ||--o{ HISTORIAL_SOLICITUD : registra
    USUARIOS ||--o{ HISTORIAL_SOLICITUD : modifica
    EMPLEADOS ||--o{ VACACIONES_EMPLEADO : acumula
    SOLICITUDES ||--o| INCAPACIDADES : documenta
    EMPLEADOS ||--o{ SALARIOS_EMPLEADO : registra
    EMPLEADOS ||--o{ CONSTANCIAS : solicita
    USUARIOS ||--o{ CONSTANCIAS : resuelve
    USUARIOS ||--o{ RECUPERACION_CONTRASENA : solicita
```

Las relaciones se establecen mediante claves foráneas: una solicitud pertenece a un empleado y a un tipo; su historial conserva los cambios de estado y el usuario responsable. Las constancias pertenecen a un empleado y pueden registrar el usuario de RRHH que las resolvió. Las incapacidades complementan una solicitud y las vacaciones se controlan por empleado y año.

El esquema **no se genera automáticamente con Hibernate**: `hibernate.hbm2ddl.auto=none`. Las tablas, restricciones y datos iniciales se crean mediante [`sistema_permisos.sql`](../sistema_permisos.sql), con codificación `utf8mb4`. Los scripts de [`docs/sql/`](sql/) corresponden a actualizaciones incrementales cuando ya existe una base con datos.

## 7. Decisiones de arquitectura y límites conocidos

| Decisión o límite | Justificación y consecuencia |
| --- | --- |
| **Jersey con Spring, sin Spring MVC** | Conserva los recursos JAX-RS construidos en la Fase 3 y permite integrar servicios gestionados por Spring sin reescribir la API. |
| **JSF y servlets fuera del contenedor Spring** | Parte de los beans y servlets crea servicios y DAOs con `new`. Es una integración parcial reconocida; la migración a inyección completa queda fuera de esta fase. |
| **Token Bearer opaco almacenado en memoria** | `TokenService` mantiene sesiones temporales en memoria, no usa JWT. Permite invalidar tokens al cerrar sesión, pero reiniciar Tomcat cierra sesiones y limita el despliegue a una instancia sin almacenamiento compartido. |
| **Esquema administrado por SQL** | `hbm2ddl.auto=none` impide que Hibernate modifique la estructura; el script inicial y las migraciones incrementales quedan bajo control del equipo. |
| **Contraseñas protegidas** | `PasswordUtil` usa PBKDF2-HMAC-SHA256 con sal y 600 000 iteraciones. No se almacenan contraseñas en texto plano. |
| **Secretos fuera del repositorio** | Credenciales de MySQL y SMTP se proporcionan mediante variables de entorno o archivos locales ignorados por Git. |
| **Correo opcional** | El envío SMTP permanece deshabilitado por defecto; un fallo al enviar no revierte la operación de negocio. |
| **Un solo origen web en Docker** | nginx sirve React y funciona como proxy de Tomcat en `/SistemaRRHH/`; se evita configurar CORS para dominios distintos mientras se mantenga ese diseño. |

## 8. Configuración y despliegue

La distribución con Docker Compose utiliza tres servicios: `db` (MySQL 8), `app` (Tomcat 9 con `SistemaRRHH.war`) y `cliente` (nginx con el cliente React compilado). El volumen `datos-mysql` mantiene los datos entre reinicios. El puerto **80** se publica a través de nginx; los puertos **3306** (MySQL) y **8080** (Tomcat) permanecen internos.

| Variable o configuración | Uso |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión JDBC con MySQL; en Docker, el host de la base es `db`. |
| `DB_ROOT_PASSWORD` | Credencial del administrador MySQL para inicializar el contenedor. |
| `MAIL_HABILITADO`, `MAIL_HOST`, `MAIL_PUERTO`, `MAIL_USUARIO`, `MAIL_CLAVE`, `MAIL_REMITENTE` | Configuración opcional del correo SMTP. |
| `TOKEN_MINUTOS` / `-Dapi.token.minutos` | Duración de los tokens Bearer; por defecto, 30 minutos. |
| `-Dapi.cors.origenes` | Orígenes permitidos cuando React y la API se publican en dominios distintos. |
| `-Duser.timezone=America/El_Salvador` | Hora local de la JVM para validar fechas de solicitudes. |
| `VITE_API_BASE_URL` | Dirección de la API que React incorpora durante su compilación; en Docker se usa `/SistemaRRHH/api`. |

Las configuraciones sensibles se colocan en `.env` (no versionado), a partir de `.env.example`. La prioridad de configuración de base de datos y correo es: **variable de entorno → propiedad de Java → archivo local**. El procedimiento de instalación, las pruebas, la URL pública y los pasos de recuperación se detallan en [`docs/despliegue.md`](despliegue.md).
