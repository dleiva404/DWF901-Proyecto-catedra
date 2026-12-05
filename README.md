# Sistema de Gestión de Recursos Humanos

### Proyecto de Cátedra DWF901 | Universidad Don Bosco

Aplicación web para la gestión de solicitudes de Recursos Humanos, desarrollada como parte de la asignatura **Desarrollo de Aplicaciones Web con Framework (DWF901)** de la Universidad Don Bosco.

El proyecto integra una aplicación Java con **JSF**, una **API REST** implementada con Jersey y Jackson y un **cliente consumidor independiente** desarrollado con React y Vite. Permite gestionar solicitudes, vacaciones, constancias e incapacidades, con autenticación y autorización según el perfil del usuario.

## Tecnologías

| Componente | Tecnología |
| --- | --- |
| Backend y aplicación web | Java, JSF 2.2 y Servlets |
| API REST | JAX-RS con Jersey 2.41 |
| Serialización de datos | Jackson (JSON) |
| Acceso a datos | JPA, Hibernate y MySQL |
| Spring Core | Inyección de dependencias con `@ComponentScan`, `@Service`, `@Repository` y `@Autowired` |
| Spring Data JPA | Repositorios JPA integrados con la persistencia existente |
| Spring Security | Autenticación Bearer y autorización por rutas y roles en `/api/*` |
| Notificaciones | JavaMail; envío asíncrono opcional de correos |
| Base de datos | MySQL 8 |
| Cliente consumidor | React, Vite y Node.js 24 |
| Servidor de aplicaciones | Apache Tomcat 9 |
| Despliegue | Docker Compose, imágenes de MySQL 8 y Tomcat 9, nginx para React |
| Gestión de dependencias | Maven (proyecto WAR) y npm (cliente) |
| Autenticación | Tokens Bearer opacos y autorización por rol |
| Pruebas y documentación | Postman, matriz Excel y contrato REST |
| Control de versiones | Git y GitHub |

En desarrollo local, el backend se despliega en Tomcat y el cliente se ejecuta mediante Vite. Con Docker Compose, nginx sirve el cliente React y redirige `/SistemaRRHH/` a Tomcat; la API REST continúa implementada con Jersey (JAX-RS), integrada con Spring sin utilizar Spring MVC.

## Funcionalidades

### Autenticación y control de acceso

- Inicio y cierre de sesión mediante la API REST.
- Cambio de contraseña con sesión y recuperación por correo mediante un código de un solo uso.
- Emisión y validación de un token Bearer para las operaciones protegidas.
- Restricción de recursos y operaciones según el rol del usuario.
- Manejo de respuestas HTTP ante ausencia de token, token inválido o permisos insuficientes.
- Avisos por correo cuando se crea una solicitud pendiente, se aprueba o rechaza una solicitud, y se aprueba o rechaza una constancia.

### Solicitudes de Recursos Humanos

- Registro de solicitudes de vacaciones y permisos.
- Consulta de solicitudes propias, filtros e historial.
- Consulta del saldo de vacaciones.
- Cancelación de solicitudes pendientes, según las reglas del contrato REST.
- Validación de datos y estados de las solicitudes.

### Jefatura y aprobaciones

- Consulta de solicitudes correspondientes al perfil de Jefatura.
- Aprobación o rechazo de solicitudes.
- Registro de motivos de rechazo y validación de permisos.
- Métricas y reportes de solicitudes (por estado, tipo y mes) con descarga en PDF y Excel: Jefatura ve su departamento y RRHH toda la empresa.

### Constancias e incapacidades

- Solicitud, consulta y seguimiento de constancias.
- Aprobación o rechazo de constancias por Recursos Humanos.
- Descarga de constancias en PDF, cuando corresponde.
- Registro y consulta de incapacidades conforme a las operaciones autorizadas.

### Administración de usuarios (ADMIN)

- Panel **Usuarios del sistema** en la aplicación JSF para consultar usuarios y su estado.
- Asignación de roles y activación o desactivación de cuentas, sujetas a las validaciones y permisos del servidor.
- Acceso restringido al perfil `ADMIN`; el panel administrativo está disponible en **JSF**, no como módulo del cliente React.

### Cliente consumidor REST

- Pantallas para iniciar sesión y utilizar los módulos habilitados según el rol.
- Consumo de servicios REST desde una aplicación React independiente.
- Presentación de estados de carga, validaciones y mensajes de respuesta de la API.

## Roles y permisos

El sistema contempla cuatro roles, cuyas operaciones son autorizadas en el servidor:

| Rol | Funciones principales |
| --- | --- |
| `EMPLEADO` | Registrar y consultar solicitudes propias, revisar vacaciones, solicitar constancias y registrar incapacidades. |
| `JEFATURA` | Consultar solicitudes del ámbito autorizado, aprobarlas o rechazarlas y consultar métricas de su departamento. |
| `RRHH` | Consultar información autorizada de empleados, constancias e incapacidades, gestionar constancias y consultar métricas de toda la empresa. |
| `ADMIN` | Administrar usuarios, roles y estado de las cuentas desde el panel **Usuarios del sistema** de JSF. |

La autenticación y autorización de la API se gestionan con Spring Security. El panel `ADMIN` es funcional en la aplicación JSF; **no se presenta como un módulo administrativo del cliente React**. La autorización efectiva siempre se comprueba en el servidor.

## Instalación y ejecución

### Requisitos previos

- JDK que permita compilar el proyecto con nivel de lenguaje **Java 8** (configurado en `pom.xml`).
- **Apache Maven**.
- **Apache Tomcat 9**.
- **MySQL 8** y MySQL Workbench u otro cliente compatible.
- **Node.js y npm** para el cliente React (el README de `cliente/` utiliza Node.js 24).
- **Git** y un navegador actualizado.
- **IntelliJ IDEA** u otro IDE compatible (opcional).
- **Postman** para importar las solicitudes REST (opcional).

### 1. Clonar el repositorio

```bash
git clone https://github.com/dleiva404/DWF901-Proyecto-catedra.git
cd DWF901-Proyecto-catedra
```

### 2. Preparar la base de datos

El archivo [`sistema_permisos.sql`](sistema_permisos.sql), ubicado en la raíz del repositorio, contiene el esquema y los datos iniciales de la base de datos **`sistema_permisos`**.

**Advertencia:** el script comienza con `DROP DATABASE IF EXISTS sistema_permisos;`. **Ejecutarlo elimina la base existente y sus registros antes de recrearla.** Utilizarlo únicamente en una instalación de pruebas nueva o después de realizar y comprobar un respaldo. No ejecutarlo sobre una base con datos que deban conservarse.

Para preparar un entorno de pruebas nuevo:

1. Iniciar el servicio de MySQL.
2. Abrir `sistema_permisos.sql` en MySQL Workbench o en un cliente compatible.
3. Confirmar que la instancia y la base de destino son las correctas.
4. Ejecutar el script únicamente si es seguro recrear `sistema_permisos`.
5. Verificar que las tablas y los registros iniciales se hayan creado.

### 3. Configurar la conexión local

Copiar `src/main/resources/db.properties.example` como `src/main/resources/db.properties` y adaptar los valores **solo en el entorno local** (ese archivo no se sube al repositorio). En un servidor se pueden definir las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD`, que tienen prioridad:

```properties
db.url=jdbc:mysql://localhost:3306/sistema_permisos
db.user=USUARIO_LOCAL
db.password=CLAVE_LOCAL
```

Los valores mostrados son ejemplos, **no credenciales reales**. Evitar publicar contraseñas o sobrescribir la configuración local de otros integrantes. La configuración general de la API (incluidos los orígenes CORS y la duración de los tokens) está en `src/main/resources/api.properties`.

### 3.1. Configurar correo para notificaciones (opcional)

Copiar `src/main/resources/mail.properties.example` como `src/main/resources/mail.properties` y configurar una cuenta dedicada al proyecto. Para Gmail, activar la verificación en dos pasos y usar una clave de aplicación. El archivo real está ignorado por Git; nunca subir contraseñas ni claves de aplicación. También se pueden definir `MAIL_HABILITADO`, `MAIL_HOST`, `MAIL_PUERTO`, `MAIL_USUARIO`, `MAIL_CLAVE` y `MAIL_REMITENTE` como variables de entorno; estas prevalecen sobre `-Dmail.*` y `mail.properties`. El correo está deshabilitado por defecto (`mail.habilitado=false`); reiniciar Tomcat después de cambiar la configuración.

Para una base ya creada, ejecutar únicamente [la migración de recuperación de contraseñas](docs/sql/recuperacion_contrasena.sql). No volver a ejecutar `sistema_permisos.sql` sobre una base que contenga datos: ese script elimina y recrea la base.

### 4. Compilar y ejecutar la API REST

Abrir el repositorio como proyecto Maven en IntelliJ IDEA o ejecutar, desde su carpeta raíz:

```bash
mvn clean package
```

Desplegar el WAR resultante en **Tomcat 9** usando el contexto `/SistemaRRHH`. En IntelliJ IDEA puede utilizarse la configuración de Tomcat o SmartTomcat definida para el proyecto.

Con Tomcat iniciado, verificar el servicio desde un navegador o Postman:

```text
http://localhost:8080/SistemaRRHH/api/ping
```

La URL base de la API es:

```text
http://localhost:8080/SistemaRRHH/api
```

Si cambia el puerto o contexto de Tomcat, ajustar también las URL del cliente y de Postman.

### 5. Ejecutar el cliente consumidor

Con la API y MySQL activos, abrir **otra terminal** desde la raíz del repositorio y ejecutar:

```bash
cd cliente
npm ci
npm run dev
```

Abrir **http://localhost:5500** en el navegador. La dirección de la API utilizada por React se define en `cliente/src/config.js` y los orígenes permitidos se configuran en `src/main/resources/api.properties`.

Para información específica del frontend, consultar el [README del cliente](cliente/README.md).

### Ejecución con Docker

Docker Compose permite ejecutar conjuntamente **MySQL 8, Tomcat 9 con `SistemaRRHH.war` y el cliente React servido por nginx**. El archivo `.env` contiene las credenciales locales y debe permanecer fuera de Git.

Desde la raíz del repositorio:

```bash
cp .env.example .env
# Configurar contraseñas en .env antes de iniciar los contenedores.
docker compose up -d --build
docker compose ps
```

En Windows, el primer comando puede sustituirse por `Copy-Item .env.example .env` en PowerShell.

| Servicio | Dirección local |
| --- | --- |
| Cliente React | `http://localhost/` |
| Aplicación JSF | `http://localhost/SistemaRRHH/login.xhtml` |
| API REST | `http://localhost/SistemaRRHH/api/ping` |

Para detener el entorno conservando los datos de MySQL, ejecutar `docker compose down`. **No utilizar `docker compose down -v` si se quieren conservar los datos**, porque elimina el volumen persistente.

La [guía de despliegue](docs/despliegue.md) incluye configuración, verificación de los tres servicios, pruebas, recuperación ante fallos y el procedimiento para el entorno público. La [arquitectura técnica](docs/arquitectura.md) explica los componentes Spring y las decisiones de diseño.

## Usuarios y credenciales de prueba

El archivo SQL incluye cuentas iniciales con contraseñas almacenadas mediante **hash**, utilizadas durante las pruebas del proyecto.

| Perfil de prueba | Usuario |
| --- | --- |
| Empleado | `juan` |
| Jefatura | `carlos` |
| Recursos Humanos | `ana` |

**Las contraseñas de las cuentas de prueba se obtienen del equipo responsable por un canal privado.** No se publican contraseñas, tokens activos ni valores locales de conexión en el README. Los usuarios disponibles pueden variar si la base de pruebas se ha modificado.

Las cuentas cargadas desde `sistema_permisos.sql` traen una contraseña inicial de demostración. Hay que cambiarla en cualquier entorno accesible desde internet; el entorno público ya usa contraseñas distintas.

## Estructura del proyecto

```text
DWF901-Proyecto-catedra/
├── cliente/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── src/
│   ├── package.json
│   ├── vite.config.js
│   └── README.md
├── docker/
│   └── setenv.sh
├── docs/
│   ├── arquitectura.md
│   ├── despliegue.md
│   ├── img/
│   │   └── arquitectura.png
│   ├── contrato-api-rest.md
│   ├── endpoints-empleado.md
│   ├── DWF901_SprintIII_Postman_Limpio_Entrega.json
│   ├── DWF901 Matriz de Pruebas.xlsx
│   ├── prueba-api.ps1
│   └── prueba-constancias.ps1
├── src/
│   └── main/
│       ├── java/
│       ├── resources/
│       └── webapp/
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── pom.xml
├── sistema_permisos.sql
└── README.md
```

- **`src/main/java/`:** código Java, lógica del servidor y recursos REST.
- **`src/main/resources/`:** configuración de conexión, persistencia y API.
- **`src/main/webapp/`:** vistas y recursos de la aplicación JSF, además de la configuración web.
- **`cliente/`:** cliente consumidor React + Vite, independiente del WAR.
- **`docs/`:** manuales de arquitectura y despliegue, diagramas, contrato de API, pruebas, matriz, colección Postman y scripts de comprobación.
- **`Dockerfile`, `docker-compose.yml` y `docker/`:** construcción y orquestación del despliegue reproducible.

## API REST

El servidor publica los recursos bajo el prefijo `/SistemaRRHH/api`.

| Ruta o grupo de rutas | Responsabilidad |
| --- | --- |
| `/ping` | Comprobar la disponibilidad del servicio. |
| `/auth/login`, `/auth/logout` | Iniciar y cerrar sesión. |
| `/auth/cambiar-contrasena` | Cambiar la contraseña de la sesión autenticada. |
| `/auth/recuperar`, `/auth/restablecer` | Solicitar y completar la recuperación por correo. |
| `/tipos-solicitud` | Consultar el catálogo de tipos de solicitud. |
| `/vacaciones/saldo` | Consultar los días de vacaciones. |
| `/solicitudes` | Registrar y consultar solicitudes. |
| `/solicitudes/{id}` | Consultar o cancelar solicitudes, según operación y permisos. |
| `/solicitudes/{id}/aprobar`, `/solicitudes/{id}/rechazar` | Resolver solicitudes desde Jefatura. |
| `/empleados`, `/empleados/{id}` | Consultar empleados según permisos. |
| `/incapacidades`, `/incapacidades/{id}` | Registrar o consultar incapacidades. |
| `/constancias`, `/constancias/{id}` | Solicitar y consultar constancias. |
| `/constancias/{id}/aprobar`, `/constancias/{id}/rechazar` | Gestionar constancias desde RRHH. |
| `/metricas/solicitudes`, `/pdf`, `/excel` | Consultar métricas y descargar reportes (Jefatura y RRHH). |
| `/admin/usuarios`, `/admin/roles` y acciones | Administrar usuarios y roles (solo Admin). |
| `/constancias/{id}/pdf` | Descargar una constancia en PDF autorizada. |

Los detalles de métodos HTTP, parámetros, validaciones, códigos de respuesta y autorización se encuentran en el [contrato REST v1.4](docs/contrato-api-rest.md).

**Nota de seguridad:** a diferencia de un JWT, el token Bearer de esta implementación es **opaco** y se conserva en memoria del servidor. Su duración configurada es de 30 minutos; al reiniciar el servidor, los tokens emitidos dejan de ser válidos.

## Validaciones y pruebas

Durante el Sprint III se documentaron casos funcionales, negativos, de límite y de seguridad mediante Postman y una matriz de resultados.

Documentación disponible:

- [Colección Postman — Sprint III](docs/DWF901_SprintIII_Postman_Limpio_Entrega.json).
- [Matriz de pruebas REST — Excel](docs/DWF901%20Matriz%20de%20Pruebas.xlsx).
- [Contrato de la API REST](docs/contrato-api-rest.md).
- [Manual de correo y contraseñas](docs/manual-correo-y-contrasena.md).
- [Arquitectura técnica — Fase 4](docs/arquitectura.md).
- [Guía de despliegue — Fase 4](docs/despliegue.md).
- [Seguridad y justificación de Spring — Fase 4](docs/seguridad.md).
- [Manual de usuario — Fase 4](docs/Manual%20de%20usuario%20-%20DWF.pdf).
- [Manual técnico — Fase 4](docs/Manual%20tecnico%20-%20DWF.pdf).
- [Informe de evidencias de métricas y reportes — Fase 4](docs/Informe%20Evidencias%20Metricas%20-%20DWF.pdf).
- [Notas de versión de la Fase 4](docs/Notas%20version%20Fase%20IV.md).
- [Migración de recuperación de contraseñas](docs/sql/recuperacion_contrasena.sql).
- [Documentación de endpoints de Empleado](docs/endpoints-empleado.md).
- Scripts de comprobación: [`prueba-api.ps1`](docs/prueba-api.ps1) y [`prueba-constancias.ps1`](docs/prueba-constancias.ps1).

Para importar la colección en Postman:

1. Seleccionar **Import** y elegir el archivo JSON.
2. Revisar la variable `baseUrl` y configurar **localmente** los usuarios y contraseñas de prueba autorizados.
3. Ejecutar el login correspondiente al perfil de Empleado, Jefatura o RRHH para generar los tokens.
4. Ejecutar las solicitudes y contrastar las respuestas con la matriz y el contrato.

## Consideraciones técnicas

- **Protección de datos:** no incorporar a GitHub contraseñas, tokens reales, respaldos locales o datos personales de prueba que no deban publicarse.
- **Base de datos:** la ejecución de `sistema_permisos.sql` es destructiva respecto de una instalación existente; realizar un respaldo antes de recrearla.
- **Separación de componentes:** el backend utiliza Tomcat y MySQL; el cliente React es independiente y se entrega mediante nginx en Docker Compose.
- **Alcance de la entrega:** este repositorio contiene el proyecto académico y los manuales de la Fase 4. La publicación para demostración no equivale a una plataforma de producción sin revisiones adicionales de seguridad y operación.

## Información académica

**Institución:** Universidad Don Bosco  
**Asignatura:** Desarrollo de Aplicaciones Web con Framework (DWF901)  
**Proyecto:** Sistema de Gestión de Recursos Humanos  
**Etapa:** Fase 4, Sprint IV — Spring, calidad y liberación

**Año:** 2026

---

Proyecto de cátedra desarrollado en equipo por estudiantes de la Universidad Don Bosco.
