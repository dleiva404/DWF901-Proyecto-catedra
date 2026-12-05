# Guía de despliegue de SistemaRRHH

**Proyecto:** Sistema de Gestión de Recursos Humanos — DWF901

**Fase:** 4, Sprint IV — Spring, calidad y liberación

**Alcance:** instalación, configuración, ejecución, pruebas y recuperación con Docker Compose.

> **Estado de la entrega:** despliegue local verificado y VPS de OVHcloud actualizado a `main` el **5 de diciembre de 2026**. Se comprobaron React, JSF, la API, los perfiles de usuario, la persistencia de una constancia aprobada y su validación pública mediante código QR. También se verificó el respaldo con Docker local. La confirmación grupal del entorno de demostración continúa pendiente.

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

Se ejecutó `mvn test` desde IntelliJ y se obtuvo **BUILD SUCCESS: 207 pruebas, 0 fallos, 0 errores, 0 omitidas** (ejecución de la versión anterior, conservada como evidencia histórica).

**Versión actualizada de `main` (5 de diciembre de 2026):** se ejecutó la fase `test` de Maven desde IntelliJ IDEA en la rama local `feature/pruebas-fase4-sara`, basada en `main`. El resultado fue **BUILD SUCCESS: 214 pruebas, 0 fallos, 0 errores y 0 omitidas**. La ejecución finalizó a las 11:16:55 (UTC−06:00). La evidencia se presenta en la Figura 18.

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

Para reproducir el caso de Copro, se utilizó una **constancia laboral**: la constancia salarial no estaba disponible para David porque los datos de prueba no incluyen su salario. La imagen del QR confirma que fue generado; su funcionamiento con la dirección pública se verificó el 5 de diciembre de 2026 (sección 6.6).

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

**Estado:** VPS publicado y comprobado desde una computadora externa el **2 de diciembre de 2026**. El despliegue utiliza HTTP en el puerto 80, de acuerdo con la opción de demostración contemplada por la guía de la Fase 4. No se configuró un dominio ni se requiere HTTPS para esta demostración. No se deben utilizar datos personales reales ni contraseñas reutilizadas en este entorno HTTP.

**Alojamiento:** OVHcloud VPS, Ubuntu 26.04 LTS, acceso por SSH; aplicación y base de datos alojadas en contenedores Docker.

### 6.1 Direcciones públicas verificadas

| Componente | URL pública | Resultado observado |
| --- | --- | --- |
| Cliente React | `http://149.202.45.174/` | Pantalla de inicio de sesión visible y acceso al panel de empleado Juan Pérez. |
| Aplicación JSF | `http://149.202.45.174/SistemaRRHH/login.xhtml` | Pantalla de inicio de sesión visible. |
| API REST | `http://149.202.45.174/SistemaRRHH/api/ping` | HTTP 200; respuesta `{"status":"ok"}`. |

**Alcance de la validación pública:** el 2 de diciembre se comprobó el acceso a React, JSF, la API y el perfil EMPLEADO. El **5 de diciembre**, después de actualizar el VPS a `main`, se verificaron también **JEFATURA**, **RRHH** (incluido «Métricas y reportes») y **ADMIN en JSF**. Se aprobó una constancia laboral de David Leiva y se comprobó que su estado persistió después de detener y volver a levantar Docker Compose. Estas pruebas públicas se detallan en la sección 6.4.

### 6.2 Pasos ejecutados en el VPS

1. Se aprovisionó un VPS Ubuntu con IP pública `149.202.45.174` y se confirmó el acceso por SSH.
2. Se instalaron Docker Engine y el plugin de Compose con los paquetes disponibles en Ubuntu:

   ```sh
   sudo apt update
   sudo apt install -y docker.io docker-compose-v2 docker-buildx
   ```

3. Se obtuvo la rama de trabajo que contiene los archivos del despliegue:

   ```sh
   git clone --branch feature/despliegue-arquitectura-sara --single-branch https://github.com/dleiva404/DWF901-Proyecto-catedra.git
   cd DWF901-Proyecto-catedra
   ```

   **Actualización del VPS a `main` (5 de diciembre de 2026):** después de integrar el PR de despliegue y las funcionalidades recientes del equipo, se conservó el archivo `.env` y se cambió el repositorio del servidor desde `feature/despliegue-arquitectura-sara` a `main`. Dado que el clon original tenía únicamente una rama, primero se recuperó la referencia remota de `main` y luego se creó su rama de seguimiento.

   ```sh
   # Dentro de DWF901-Proyecto-catedra, sin compartir ni subir el archivo privado:
   cp .env "$HOME/.sistemarrhh-env-respaldo"
   chmod 600 "$HOME/.sistemarrhh-env-respaldo"
   git remote set-branches --add origin main
   git fetch origin
   git switch -c main --track origin/main
   git pull --ff-only
   sudo docker compose up -d --build
   ```

   El despliegue conservó el volumen de MySQL y las contraseñas de los usuarios de prueba. No se ejecutó `docker compose down -v`. La actualización incorporó el módulo de métricas y reportes disponible en `main`.

4. Se creó el archivo privado de entorno en el servidor, sin registrarlo en Git:

   ```sh
   cp .env.example .env
   chmod 600 .env
   nano .env
   ```

   Se definieron las credenciales de MySQL, manteniendo `MAIL_HABILITADO=false`.

5. Antes de exponer la página al público, se limitó temporalmente el enlace del puerto web a `127.0.0.1:80:80` en la copia del VPS. Se levantaron los contenedores:

   ```sh
   sudo docker compose up -d --build
   sudo docker compose ps
   ```

6. Se confirmó la API desde el propio servidor con `curl -i http://127.0.0.1/SistemaRRHH/api/ping`. Se cambiaron las contraseñas iniciales de los ocho usuarios mediante la API, con el puerto web aún limitado a localhost (procedimiento en 6.3).
7. Tras cambiar las claves, se restituyó la publicación del cliente en `80:80`, se ejecutó `sudo docker compose up -d` y se verificó que `cliente` publicara `0.0.0.0:80->80/tcp`; `app` y `db` permanecieron en la red interna de Docker. MySQL reportó estado `healthy`.
8. Desde un navegador externo se comprobaron React, JSF, la respuesta de la API y el inicio de sesión del empleado Juan Pérez en React.
9. Tras actualizar el VPS el 5 de diciembre, `sudo docker compose ps` mostró `db` **healthy** y `app` y `cliente` **Up**; `curl -i http://127.0.0.1/SistemaRRHH/api/ping` devolvió **HTTP 200** y `{"status":"ok"}`. En MySQL se confirmó la existencia de la tabla `recuperacion_contrasena` y el rol `ADMIN` de `carlos.cornejo`.
10. Se repitieron las comprobaciones de los perfiles RRHH (`ana`, métricas), ADMIN (`carlos.cornejo`, panel de usuarios **JSF**), EMPLEADO (`juan`) y JEFATURA (`carlos`) desde el VPS. Luego, `sudo docker compose restart app` y el ciclo `sudo docker compose down` / `sudo docker compose up -d` se completaron correctamente, sin usar `-v`.
11. Se solicitó una constancia laboral con `david.leiva` y se aprobó con `ana`; después de repetir el ciclo de detención y arranque de Docker Compose, la constancia continuó en estado **APROBADA**. También se comprobó que `ana` pudo volver a ingresar con su contraseña actualizada.

La aplicación quedó en tres servicios: **`db`** (MySQL 8, volumen persistente), **`app`** (Tomcat 9, WAR Java 8) y **`cliente`** (nginx y React). No se publicaron los puertos 3306 ni 8080 desde Docker. La ruta `/SistemaRRHH/` sigue siendo reenviada a Tomcat por nginx y conserva el encabezado `Host` para construir enlaces con la dirección del servidor.

### 6.3 Cambio y resguardo de contraseñas

Se actualizaron las credenciales de los usuarios de demostración `juan`, `carlos`, `ana`, `carlos.cornejo`, `david.leiva`, `moises.garcia`, `alcyr.figueroa` y `nelson.solano`, **antes de publicar el puerto 80**.

Para reproducir el procedimiento sin exponer contraseñas, se debe mantener el servicio web accesible solo desde localhost durante la operación y, por cada usuario:

1. Autenticarse con `POST /SistemaRRHH/api/auth/login` usando la contraseña vigente y obtener el token de sesión.
2. Enviar `POST /SistemaRRHH/api/auth/cambiar-contrasena` con el encabezado `Authorization: Bearer <token>` y un cuerpo JSON que contenga los campos `actual` y `nueva`.
3. Utilizar contraseñas nuevas, únicas y seguras; comprobar el acceso con la nueva contraseña y, únicamente después, habilitar el puerto 80 público.

Las nuevas credenciales se generaron de manera individual y se guardaron en un archivo privado **fuera del repositorio**, con permisos restringidos. **No se incluyen contraseñas, tokens ni archivos `.env` en GitHub o en esta documentación.** Deben compartirse únicamente por un canal privado entre las personas autorizadas del equipo.

### 6.4 Evidencias del entorno público

Las capturas siguientes se obtuvieron desde el navegador durante la validación del VPS; no exponen contraseñas.

**Figura 7.** Acceso público al cliente React.

![Pantalla de inicio de sesión de React desde la IP pública](img/evidencias/vps_react_login.png)

**Figura 8.** Acceso público a la aplicación JSF.

![Pantalla de inicio de sesión JSF desde la IP pública](img/evidencias/vps_jsf_login.webp)

**Figura 9.** Respuesta de la API desde la IP pública.

![Respuesta del endpoint de verificación de la API pública](img/evidencias/vps_api_ping.webp)

**Figura 10.** Inicio de sesión con el rol EMPLEADO en React desde el VPS.

![Panel de solicitudes de Juan Pérez en React publicado](img/evidencias/vps_react_empleado_juan.webp)

### 6.5 Verificaciones realizadas tras actualizar a `main` (5 de diciembre de 2026)

| Comprobación en el VPS | Resultado observado |
| --- | --- |
| `docker compose ps` y API `/ping` | **Correcto:** tres servicios activos, `db` healthy y HTTP 200 con `{"status":"ok"}`. |
| Esquema y rol ADMIN | **Correcto:** tabla `recuperacion_contrasena` existente; `carlos.cornejo` figura como ADMIN en MySQL. |
| RRHH (`ana`) en React | **Correcto:** pantalla «Métricas y reportes», totales y opciones de descarga de PDF y Excel. Los totales se mostraron en cero para los datos de la prueba. |
| ADMIN (`carlos.cornejo`) en JSF | **Correcto:** «Usuarios del sistema», ocho usuarios activos y opciones de administración. |
| EMPLEADO (`juan`) en React | **Correcto:** panel «Mis solicitudes», saldo de vacaciones y acceso a constancias. |
| JEFATURA (`carlos`) en React | **Correcto:** bandeja «Solicitudes de empleados» y menú «Métricas y reportes». |
| Reinicio de Tomcat | **Correcto:** `sudo docker compose restart app` terminó sin errores. |
| Persistencia de cuentas | **Correcto:** después de `docker compose down` y `up -d`, `ana` pudo iniciar sesión con su contraseña ya cambiada. |
| Persistencia de constancia | **Correcto:** la constancia laboral de David Leiva, aprobada por RRHH, continuó **APROBADA** tras otro ciclo `down` / `up -d`. |

**Figura 11.** RRHH: módulo de métricas y reportes desde el VPS actualizado.

![Métricas y reportes de RRHH en el VPS](img/evidencias/vps_main_metricas_rrhh.webp)

**Figura 12.** ADMIN: módulo de usuarios del sistema desde JSF en el VPS.

![Administrador en JSF con ocho usuarios](img/evidencias/vps_main_admin_jsf.webp)

**Figura 13.** EMPLEADO: panel de Juan Pérez desde React.

![Panel EMPLEADO después de actualizar el VPS](img/evidencias/vps_main_empleado_juan.webp)

**Figura 14.** JEFATURA: bandeja del departamento desde React.

![Panel JEFATURA después de actualizar el VPS](img/evidencias/vps_main_jefatura_carlos.webp)

**Figura 15.** Constancia laboral de David Leiva en estado aprobado antes del último reinicio.

![Constancia laboral aprobada](img/evidencias/vps_main_constancia_aprobada.webp)

**Figura 16.** La misma constancia continuó aprobada tras detener y volver a levantar los contenedores.

![Persistencia de constancia aprobada en el VPS](img/evidencias/vps_main_constancia_persistente.webp)

**Cierre de verificaciones:** el QR público fue comprobado desde un teléfono con datos móviles (sección 6.6) y se completó el ensayo de respaldo con Docker local. Solo queda pendiente la confirmación grupal del entorno de demostración.

### 6.6 Verificación pública del QR y respaldo con Docker local

El **5 de diciembre de 2026** se descargó desde React el PDF de la constancia laboral aprobada de David Leiva, emitida por Copro para Banco Agrícola. Se escaneó el código QR desde un teléfono con datos móviles, que abrió la dirección pública `149.202.45.174` y mostró el mensaje **«Constancia auténtica»** con los datos correspondientes. La dirección no apuntó a `localhost` ni a `127.0.0.1`.

**Figura 17.** Verificación pública de la constancia laboral de David Leiva.

![Verificación de constancia auténtica desde el VPS público](img/evidencias/vps_main_qr_publico_recortado.webp)

*Nota.* La captura muestra la dirección pública y el resultado de la validación, sin exponer el token completo.

También se verificó el entorno de respaldo en Windows mediante `docker compose up -d`. Los servicios `app` y `cliente` quedaron en estado **running**, mientras que `db` mostró **healthy**. El ensayo de Docker local se completó; la confirmación grupal del VPS permanece pendiente.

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

El volumen `datos-mysql` conserva usuarios, solicitudes y constancias entre estos dos comandos. **En el VPS se comprobó el 5 de diciembre de 2026:** la constancia laboral de David Leiva continuó aprobada después de detener y levantar nuevamente los contenedores. Las sesiones de usuario no persisten al reiniciar Tomcat, porque los tokens se almacenan en memoria.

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

## 9. Verificaciones para cerrar el despliegue

- [x] VPS accesible y Docker Compose funcionando desde una copia recién clonada de la rama del proyecto.
- [x] URL pública registrada; React, JSF y API comprobados desde un navegador externo.
- [x] Contraseñas iniciales de los ocho usuarios cambiadas antes de abrir el acceso público.
- [x] Solo el puerto web 80 publicado por Docker; MySQL (3306) y Tomcat (8080) permanecen internos.
- [x] Inicio de sesión del empleado Juan Pérez comprobado en React desde el VPS.
- [x] Código QR de la constancia de Copro verificado con la dirección pública desde un teléfono con datos móviles (5 de diciembre de 2026).
- [x] Prueba de los demás roles y persistencia repetida en el servidor público (5 de diciembre de 2026: RRHH, JEFATURA, EMPLEADO y ADMIN en JSF; constancia aprobada tras reinicio).
- [ ] Confirmación grupal del entorno de demostración (ensayo con Docker local completado el 5 de diciembre de 2026).
- [x] Pruebas automatizadas de Maven ejecutadas sobre la versión actualizada: 214 pruebas, sin fallos, errores ni omisiones (5 de diciembre de 2026).

### Evidencia de pruebas automatizadas

**Figura 18.** Resultado de las 214 pruebas automatizadas de Maven.

![Ejecución de Maven con 214 pruebas y BUILD SUCCESS](img/evidencias/f4_maven_214_pruebas.webp)

*Nota.* Ejecución de Maven desde IntelliJ IDEA el 5 de diciembre de 2026; se muestran los totales y el resultado final sin fallos.

La documentación de los módulos Spring, el modelo de datos y las decisiones arquitectónicas se encuentra en [arquitectura.md](arquitectura.md).
