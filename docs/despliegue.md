# Guía de despliegue de SistemaRRHH

**Proyecto:** Sistema de Gestión de Recursos Humanos — DWF901

**Fase:** 4, Sprint IV — Spring, calidad y liberación

**Alcance:** instalación, configuración, ejecución, pruebas y recuperación con Docker Compose.

> **Estado de la entrega:** despliegue local verificado. La publicación en un servidor externo, la URL pública y la validación del QR desde internet quedan pendientes hasta que se habilite el alojamiento.

## 1. Componentes del despliegue

SistemaRRHH se distribuye mediante Docker Compose con tres servicios:

| Servicio | Tecnología | Función |
| --- | --- | --- |
| `db` | MySQL 8.0 | Base `sistema_permisos` y volumen persistente `datos-mysql`. |
| `app` | Java 8, Tomcat 9 y Maven | Compilación y ejecución de `SistemaRRHH.war`; aplicación JSF y API REST. |
| `cliente` | React, Vite, Node 24 y nginx | Compilación del cliente y publicación de los archivos estáticos. |

nginx expone el **puerto 80** y dirige las rutas `/SistemaRRHH/` hacia Tomcat. React y la API comparten origen; MySQL (3306) y Tomcat (8080) no tienen puertos publicados al exterior en `docker-compose.yml`.

Rutas del sistema:

| Recurso | Ruta |
| --- | --- |
| Cliente React | `/` |
| Inicio de sesión JSF | `/SistemaRRHH/login.xhtml` |
| API REST | `/SistemaRRHH/api` |
| Verificación de API | `/SistemaRRHH/api/ping` |

La arquitectura y las responsabilidades de los componentes se explican en [arquitectura.md](arquitectura.md).

## 2. Requisitos previos

- Equipo local con **Docker Desktop**, WSL 2 cuando se utilice Windows, y Docker Compose.
- Servidor Linux con **Docker Engine y el plugin Docker Compose** para el alojamiento externo.
- Acceso al repositorio del proyecto y a los archivos `Dockerfile`, `docker-compose.yml`, `cliente/Dockerfile`, `cliente/nginx.conf` y `sistema_permisos.sql`.
- Puerto 80 disponible para nginx. Si Apache de WampServer está activo en Windows, detener **solo Apache** antes de probar `http://localhost/`.
- Credenciales de MySQL definidas fuera del control de versiones.

La compilación del WAR utiliza la imagen Maven con Java 8; la del cliente utiliza Node 24. No es necesario instalar ambos entornos manualmente en el servidor Docker.

## 3. Configuración local

Desde la raíz del repositorio, crear una copia privada de la plantilla de entorno:

**PowerShell (Windows):**

```powershell
Copy-Item .env.example .env
notepad .env
```

**Shell (Linux):**

```sh
cp .env.example .env
```

Configurar los valores requeridos, sin incluir contraseñas en documentación, commits ni capturas:

| Variable | Uso |
| --- | --- |
| `DB_ROOT_PASSWORD` | Contraseña administrativa de MySQL dentro de Docker. |
| `DB_USER` | Usuario que utiliza la aplicación para conectarse a MySQL. |
| `DB_PASSWORD` | Contraseña del usuario de aplicación. |
| `TOKEN_MINUTOS` | Duración del token Bearer; valor predeterminado: 30 minutos. |
| `MAIL_HABILITADO` | `false` si no se dispone de un servidor SMTP configurado. |

`docker-compose.yml` también admite `MAIL_HOST`, `MAIL_PUERTO`, `MAIL_USUARIO`, `MAIL_CLAVE` y `MAIL_REMITENTE`. El correo es opcional; no se necesita para comprobar las funcionalidades principales.

La aplicación recibe la conexión mediante `DB_URL`, `DB_USER` y `DB_PASSWORD`. En Docker, el host de MySQL es **`db`**, no `localhost`. `docker/setenv.sh` configura la zona horaria de Java con `-Duser.timezone=America/El_Salvador` y la vida del token. La URL JDBC conserva `serverTimezone=UTC` conforme a la configuración del proyecto.

Los archivos `.env`, `src/main/resources/db.properties` y `src/main/resources/mail.properties` están excluidos de Git. `.env.example` sí debe versionarse y nunca contener claves reales.

## 4. Construcción y ejecución

Desde la raíz del repositorio:

```sh
docker compose up -d --build
```

Comprobar el estado de los servicios:

```sh
docker compose ps
```

El resultado esperado es que `db` esté **healthy** y que `app` y `cliente` estén **up**. Para consultar el arranque de Tomcat:

```sh
docker compose logs -f app
```

Esperar el mensaje de inicio del servidor y salir del seguimiento de logs con `Ctrl+C` (esto no detiene el contenedor).

### Inicialización de la base de datos

El archivo `sistema_permisos.sql` se importa automáticamente al crearse **por primera vez** el volumen de MySQL. El esquema es administrado por el script, no por Hibernate (`hbm2ddl.auto=none`). La importación establece la conexión con `SET NAMES utf8mb4;` para conservar acentos y caracteres especiales de los datos iniciales.

**Importante:** si el volumen ya existe, reiniciar los contenedores no vuelve a ejecutar el script. La recreación destructiva se explica en la sección 8.

## 5. Pruebas del despliegue local

Se ejecutó `mvn test` desde IntelliJ y se obtuvo **BUILD SUCCESS: 207 pruebas, 0 fallos, 0 errores, 0 omitidas**.

También se realizaron las siguientes comprobaciones con Docker Compose:

| Prueba | Procedimiento | Resultado local |
| --- | --- | --- |
| Disponibilidad de la API | Abrir `http://localhost/SistemaRRHH/api/ping`. | **Correcto:** respuesta JSON `{"status":"ok"}`. |
| Cliente consumidor | Abrir `http://localhost/`. | **Correcto:** pantalla de acceso React. |
| Aplicación Java | Abrir `http://localhost/SistemaRRHH/login.xhtml`. | **Correcto:** pantalla de acceso JSF. |
| Rol EMPLEADO | Iniciar sesión con el usuario de prueba `juan` en ambas interfaces. | **Correcto:** acceso a solicitudes y constancias; nombre «Juan Pérez» con tildes. |
| Rol JEFATURA | Iniciar sesión con `carlos`. | **Correcto:** acceso a solicitudes de empleados en React y JSF. |
| Rol RRHH | Iniciar sesión con `ana`. | **Correcto:** acceso a gestión de constancias en React y JSF. |
| Rol ADMIN | Iniciar sesión con `carlos.cornejo` en **JSF**. | **Correcto:** módulo «Usuarios del sistema» con ocho usuarios activos. |
| Constancia laboral | Solicitar con `david.leiva` (Copro), aprobar con `ana` y descargar el PDF. | **Correcto:** constancia aprobada, PDF con logo de Copro y código QR. |
| Reinicio de Tomcat | Ejecutar `docker compose restart app` e iniciar sesión nuevamente. | **Correcto:** la aplicación volvió a responder. |
| Persistencia de MySQL | Ejecutar `docker compose down` y luego `docker compose up -d`; consultar la constancia de David. | **Correcto:** la constancia continuó en estado «Aprobada». |

Para reproducir el caso de Copro, se utilizó una **constancia laboral**: la constancia salarial no estaba disponible para David porque los datos de prueba no incluyen su salario. La imagen del QR confirma que fue generado; **su destino público se verificará después de publicar el sistema**.

El panel ADMIN se validó en JSF, que es la interfaz contemplada para ese módulo. El cliente React no expone el panel administrativo y puede mostrar una respuesta de autorización al intentar usar funciones de empleado con ese perfil; esto no modifica el resultado de la prueba del módulo en JSF.

### Evidencias de la ejecución local

Las siguientes capturas corresponden a las comprobaciones efectivamente realizadas; no contienen contraseñas ni variables de entorno:

**Figura 1.** Docker Desktop con el proyecto activo.

![Docker Desktop con SistemaRRHH en ejecución](img/evidencias/docker_desktop_contenedores.webp)

**Figura 2.** Cliente React: sesión del empleado Juan Pérez.

![Cliente React con sesión de empleado](img/evidencias/cliente_react_empleado_juan_perez.webp)

**Figura 3.** Aplicación JSF: sesión del empleado Juan Pérez.

![Aplicación JSF con sesión de empleado](img/evidencias/aplicacion_jsf_empleado_juan_perez.webp)

**Figura 4.** Administración de usuarios desde JSF.

![Módulo de administración de usuarios](img/evidencias/jsf_admin_usuarios.webp)

**Figura 5.** Constancia laboral aprobada con logo de Copro y código QR.

![Constancia de Copro con logo y código QR](img/evidencias/constancia_copro_logo_qr.webp)

**Figura 6.** Constancia aprobada después de detener y levantar nuevamente Docker Compose.

![Persistencia de la constancia aprobada](img/evidencias/persistencia_constancia_copro.webp)

## 6. Publicación en un servidor virtual

**Estado: pendiente de ejecución y validación.** El entorno local funciona; la dirección pública todavía no se ha comprobado.

**URL pública:** pendiente de asignar tras el aprovisionamiento del VPS.

Procedimiento de publicación previsto para el servidor Linux seleccionado por el grupo:

1. Verificar que el VPS esté aprovisionado, que disponga de IP pública y que se pueda administrar por SSH.
2. Instalar Docker Engine y Docker Compose siguiendo las instrucciones oficiales para la versión de Ubuntu del servidor.
3. Obtener la versión del repositorio que contenga los archivos de despliegue; no copiar `.env` ni claves locales al repositorio.
4. Crear `.env` en el servidor a partir de `.env.example` con contraseñas nuevas y privadas.
5. **Antes de permitir acceso general**, restringir el puerto web desde el firewall y cambiar las contraseñas predeterminadas de los ocho usuarios de prueba por contraseñas diferentes y seguras.
6. Ejecutar `docker compose up -d --build` y comprobar `docker compose ps` y los logs de `app`.
7. Permitir públicamente solo el puerto **80** (o **443** si se configura HTTPS). Mantener **3306** y **8080** sin acceso externo; restringir SSH a los administradores.
8. Probar la URL pública, la API, el acceso por perfiles y la descarga de constancias. Escanear el QR desde otro dispositivo para verificar que use la **dirección pública**, nunca `localhost:8080`.
9. Registrar aquí la URL final y el resultado de las pruebas, sin publicar contraseñas ni tokens.

El proxy nginx conserva el encabezado `Host` mediante `proxy_set_header Host $http_host;`, necesario para generar enlaces que utilicen el servidor público. En la configuración actual se emplea un único origen y no es necesario modificar CORS. Si el frontend y la API se publicaran en orígenes distintos, habría que configurar `-Dapi.cors.origenes` y `VITE_API_BASE_URL`, según la guía del proyecto. Para un dominio con HTTPS y terminación TLS externa, también debe revisarse la detección del protocolo en Tomcat antes de validar el QR.

### Cambio de contraseñas antes de publicar

Cambiar las contraseñas de los ocho usuarios de prueba: `juan`, `carlos`, `ana`, `carlos.cornejo`, `david.leiva`, `moises.garcia`, `alcyr.figueroa` y `nelson.solano`.

Para cada usuario, acceder de forma **no expuesta públicamente** con sus credenciales iniciales y utilizar la operación autenticada `POST /SistemaRRHH/api/auth/cambiar-contrasena`, con un token Bearer válido y los campos `actual` y `nueva`. Utilizar una contraseña distinta y segura por usuario. Compartirlas únicamente a través de un canal privado del equipo. No registrar contraseñas ni tokens en Git, capturas, logs compartidos o documentación.

Los tokens de acceso viven en memoria: reiniciar `app` invalida las sesiones existentes, lo que obliga a iniciar sesión nuevamente. La configuración está prevista para una sola instancia de Tomcat.

## 7. Reinicio y persistencia

Reiniciar únicamente Tomcat:

```sh
docker compose restart app
```

Detener los contenedores **conservando** la base de datos:

```sh
docker compose down
```

Levantarlos de nuevo sin reconstruir las imágenes:

```sh
docker compose up -d
```

El volumen `datos-mysql` conserva usuarios, solicitudes y constancias entre estos dos comandos. Las sesiones de usuario no persisten al reiniciar Tomcat, porque los tokens se almacenan en memoria.

## 8. Diagnóstico y recuperación

### Consultar el estado y los logs

```sh
docker compose ps
docker compose logs --tail=100 app
docker compose logs --tail=100 db
```

- **Puerto 80 ocupado:** en Windows, Apache de WampServer puede interceptar `http://localhost/` o impedir el acceso esperado a nginx. Detener Apache y comprobar nuevamente la API y el cliente.
- **Error de conexión a MySQL (`Access denied`):** verificar que `DB_USER` y `DB_PASSWORD` de `.env` correspondan al usuario creado en el primer arranque. Si los permisos de ese usuario no permiten acceder a la base recreada por el script, la guía contempla como solución temporal utilizar `DB_USER=root` y `DB_PASSWORD` igual a `DB_ROOT_PASSWORD`, dejando constancia de ese motivo.
- **Tildes incorrectas (`PÃ©rez`):** confirmar que `sistema_permisos.sql` empiece con `SET NAMES utf8mb4;` y que la importación se ejecute sobre un volumen nuevo. Cambiar la configuración después de haber importado los datos no corrige registros almacenados incorrectamente.
- **API sin respuesta:** verificar `app`, sus logs y el proxy `/SistemaRRHH/` definido en `cliente/nginx.conf`.
- **Sesión cerrada después de reiniciar:** es el comportamiento esperado debido a los tokens en memoria.

### Recreación completa de la base de datos

**Advertencia: este procedimiento elimina definitivamente los datos del volumen de MySQL usado por Docker.** No ejecutarlo en un entorno con información que se necesite conservar.

```sh
docker compose down -v
docker compose up -d --build
```

El script `sistema_permisos.sql` se ejecutará nuevamente al inicializar el volumen vacío. Esta operación **no afecta** una instancia de MySQL local externa a Docker, como la utilizada desde MySQL Workbench.

## 9. Verificaciones pendientes para cerrar el despliegue

- [ ] VPS accesible y Docker Compose funcionando desde una copia recién clonada del repositorio.
- [ ] URL pública registrada y probada desde un dispositivo externo.
- [ ] Contraseñas iniciales cambiadas antes de abrir el acceso general.
- [ ] Acceso público limitado al puerto 80 o 443; puertos de MySQL y Tomcat internos.
- [ ] Código QR de la constancia de Copro verificado con la URL pública.
- [ ] Prueba de inicio de sesión y persistencia repetida en el servidor público.
- [ ] Confirmación grupal del entorno de demostración y respaldo con Docker local.

La documentación de los módulos Spring, el modelo de datos y las decisiones arquitectónicas se encuentra en [arquitectura.md](arquitectura.md).
