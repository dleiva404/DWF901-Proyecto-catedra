# Notas de versión — Fase 4

**Proyecto:** SistemaRRHH · **Etapa:** Fase 4, Sprint IV (Spring, calidad y liberación) · **Fecha:** 5 de diciembre de 2026

Esta versión incorpora Spring a la API, agrega las funciones nuevas de la fase (correo, recuperación de contraseña, traslape de fechas, panel de administración y métricas), deja el sistema listo para desplegarse con Docker y publica la documentación final. Los cambios se listan por responsable.

## José González

- Se añadieron notificaciones por correo para solicitudes aprobadas, rechazadas y pendientes de revisión, además de constancias aprobadas o rechazadas.
- Se agregó el cambio autenticado de contraseña y la recuperación pública por código de un solo uso, con vigencia de 30 minutos.
- Se incorporaron configuración SMTP local ignorada por Git, almacenamiento de hashes de recuperación y reglas de acceso para las nuevas rutas.

## David Leiva

- El contenedor Spring, Spring Data JPA y Spring Security de la API ya están integrados en la base de `main`; las rutas protegidas mantienen sus reglas centralizadas en `SecurityConfig`.
- Se agregaron las métricas y reportes de solicitudes en el servidor: `GET /api/metricas/solicitudes`, `/pdf` y `/excel`, con filtros de estado, tipo, departamento y fechas. RRHH ve toda la empresa y Jefatura solo su departamento; Empleado y Admin reciben `403`.
- Se incorporó Spring Core con los DAOs, los servicios y `TokenService` como beans que se inyectan en los recursos REST con `jersey-spring5`. Además se retiraron las credenciales que estaban en los datos del repositorio.
- Se redactó `docs/seguridad.md`, que justifica el uso de Spring y explica la autenticación, los roles, las contraseñas y las limitaciones de seguridad.

## Carlos Calderón

- Se agregó la validación de traslape de fechas en solicitudes e incapacidades: no se permite crear fechas que choquen con otra solicitud PENDIENTE o APROBADA.
- Las empresas del grupo y los logos de las constancias se centralizaron en una sola clase (`EmpresasGrupo`), de modo que cada constancia lleva el logo de la empresa correcta.
- Se creó el panel de administración de TI en la API (`/api/admin/**`, solo rol ADMIN): crear usuarios, cambiar el rol, activar y desactivar cuentas.
- Se agregó la pantalla «Usuarios del sistema» en JSF. El rol ADMIN ya no entra a las pantallas de aprobación.

## Sara

- Se configuró el despliegue con Docker Compose: MySQL 8, Tomcat 9 con el WAR y el cliente React servido por nginx.
- Se documentó la arquitectura (`docs/arquitectura.md`) y la guía de despliegue (`docs/despliegue.md`), incluido el despliegue público en un servidor VPS con solo el puerto 80 abierto.
- Se actualizó el README con Spring y con la ejecución en Docker.
- Se ejecutaron las pruebas de la fase (214, sin fallos) y se documentaron las evidencias.

## Lily Pérez

- Se agregó al cliente React la pantalla «Métricas y reportes», con filtros, gráficos y descarga de reportes. También se ajustó su diseño para pantallas pequeñas.
- Se elaboró el informe de evidencias de la pantalla de métricas (casos M-01 a M-12).

## Documentación incluida

- [Manual de usuario](Manual%20de%20usuario%20-%20DWF.pdf): funciones de Empleado, Jefatura, Recursos Humanos y Administrador.
- [Manual técnico](Manual%20tecnico%20-%20DWF.pdf).
- [Justificación de Spring y seguridad](seguridad.md).
- [Arquitectura](arquitectura.md) y [guía de despliegue](despliegue.md).
- [Contrato de la API REST v1.4](contrato-api-rest.md).
- [Informe de evidencias de métricas](Informe%20Evidencias%20Metricas%20-%20DWF.pdf) y [matriz de pruebas](DWF901%20Matriz%20de%20Pruebas.xlsx).

## Calidad y pruebas

- La compilación con Maven ejecuta 214 pruebas automatizadas sin fallos.
- La API devuelve `401` sin token o con token inválido y `403` cuando el rol no tiene permiso; se comprobó con Empleado, Jefatura, RRHH y Admin.
- Las pruebas de la pantalla de métricas están documentadas en el informe de evidencias (casos M-01 a M-12).

## Cómo actualizar una instalación existente

1. Descargar la rama `main` actualizada.
2. En una base ya creada, ejecutar los scripts [`recuperacion_contrasena.sql`](sql/recuperacion_contrasena.sql) (recuperación de contraseña) y [`admin_ti.sql`](sql/admin_ti.sql) (rol ADMIN para `carlos.cornejo`). Opcionalmente [`empresas_demo.sql`](sql/empresas_demo.sql) para ver un logo distinto en cada constancia.
3. Copiar `mail.properties.example` como `mail.properties` si se quieren activar los avisos por correo.
4. Con Docker, reconstruir con `docker compose up -d --build`.
5. Cambiar las contraseñas de las cuentas de demostración antes de abrir el sistema a internet.

## Limitaciones conocidas

- Los tokens de sesión se guardan en memoria: se pierden al reiniciar Tomcat y limitan el sistema a una instancia.
- El servidor público atiende por HTTP, sin certificado.
- El inicio de sesión no bloquea después de varios intentos fallidos.
- La integración de JSF y los servlets con Spring es parcial.
- En la pantalla JSF, el rol ADMIN todavía puede crear una solicitud, aunque la API se lo niega con `403`.
