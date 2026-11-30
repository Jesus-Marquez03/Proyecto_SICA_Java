# SICA — Sistema Integrado de Control de Acceso

SICA es una aplicación académica de escritorio para administrar el acceso a Zona Acme. Controla usuarios, empresas, personas, visitas, incidentes y auditoría desde una interfaz JavaFX, con autorización RBAC almacenada en MySQL.

El proyecto prioriza una implementación clara y sustentable: Java estándar, JDBC, arquitectura hexagonal y separación MVC en la interfaz. No utiliza Spring Boot, Hibernate, JPA, Lombok, FXML ni bibliotecas visuales externas.

## Funcionalidades

La aplicación inicia maximizada directamente en la selección de los cuatro perfiles de acceso. Después de autenticar al usuario, el menú muestra solamente los módulos permitidos por su rol.

| Módulo | Responsabilidad |
| --- | --- |
| Dashboard | Indicadores de accesos, personas dentro, visitas pendientes, incidentes y actividad reciente. |
| Control de acceso | Búsqueda de personas, solicitudes, pases temporales, check-in, check-out y regularizaciones. |
| Visitas | Prerregistros y respuesta a solicitudes asignadas. |
| Personas | Registro, consulta, actualización y estado de acceso de trabajadores e invitados. |
| Empresas | Registro, consulta y actualización de empresas. |
| Incidentes | Registro y seguimiento de novedades de seguridad. |
| Reportes | Indicadores y consultas operativas por periodo. |
| Usuarios y roles | Administración de cuentas, roles, empresas y estado de usuarios. |
| Bitácora | Consulta de eventos de auditoría de solo lectura. |

La interfaz también incluye tablas copiables, notificaciones visuales de éxito, fotografías locales de demostración y animaciones de ingreso y cierre de sesión. Estas animaciones son únicamente visuales y no sustituyen la autenticación ni la autorización.

## Tecnologías y versiones

| Tecnología | Versión o configuración |
| --- | --- |
| Java | Compatible con Java 17; probado con JDK 21 |
| Maven | 3.10.0 en la verificación final |
| JavaFX | 17.0.17 (`javafx-controls`) |
| MySQL | 8.4 mediante Docker Compose |
| MySQL Connector/J | 9.2.0 |
| JUnit Jupiter | 5.11.4 |
| Maven Compiler Plugin | 3.13.0, `release` 17 |
| Maven Surefire Plugin | 3.5.2 |
| JavaFX Maven Plugin | 0.0.8 |

## Arquitectura

El módulo Maven se encuentra en `sica/` y utiliza el paquete base `com.proyecto.sica`.

```text
Proyecto_SICA_Java/
├── compose.yaml
├── .env.example
├── iniciar-sica.ps1
├── iniciar-sica.sh
├── database/
│   ├── schema.sql
│   ├── data.sql
│   ├── decisiones-bd.md
│   └── migrations/
└── sica/
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/proyecto/sica/
        │   │   ├── domain/entity
        │   │   ├── domain/repository
        │   │   ├── application/service
        │   │   ├── application/usecase
        │   │   ├── infrastructure/database
        │   │   ├── infrastructure/persistence
        │   │   ├── infrastructure/ui
        │   │   ├── config
        │   │   └── Main.java
        │   └── resources/
        └── test/
```

- **Dominio:** entidades y puertos de repositorio, sin dependencias de JavaFX, JDBC o MySQL.
- **Aplicación:** casos de uso, servicios de autenticación, autorización, sesión, validación y coordinación transaccional.
- **Infraestructura:** conexión, adaptadores JDBC, composición de dependencias y MVC de JavaFX.
- **Repository:** los casos de uso dependen de interfaces; JDBC implementa esas interfaces.
- **Inyección por constructor:** las dependencias se ensamblan en la configuración de la aplicación.
- **Transacciones:** las operaciones críticas y su auditoría se confirman o revierten juntas.

## Roles y permisos

Los permisos se consultan desde MySQL. Ocultar un botón no reemplaza la validación: cada operación protegida vuelve a autorizarse en la capa de aplicación.

| Rol | Responsabilidades principales |
| --- | --- |
| Superusuario | Todos los permisos, incluida la administración del sistema. |
| Supervisor de Seguridad | Usuarios, empresas, personas, estados de acceso, visitas, incidentes, reportes y auditoría; no configura roles y permisos. |
| Guarda de Seguridad | Consulta empresas y personas, registra o actualiza personas, solicita ingresos, registra entradas/salidas, regulariza salidas y registra o consulta incidentes. |
| Funcionario de Empresa | Consulta empresas/personas, prerregistra visitas, atiende solicitudes asignadas y consulta historial dentro de su ámbito. |

El funcionario solo puede aprobar o rechazar solicitudes que le correspondan y pertenezcan a su empresa. El guarda registra el movimiento físico, pero no obtiene automáticamente permiso para aprobar solicitudes.

## Flujos de visitas

### 1. Invitado prerregistrado

Un funcionario registra al invitado, empresa, anfitrión, fecha y motivo. La visita queda `APROBADA`, pero la persona todavía no está dentro. El guarda busca el documento y registra el check-in si todas las validaciones siguen vigentes.

### 2. Invitado no anunciado

El guarda crea una solicitud `PENDIENTE_APROBACION`. El funcionario asignado puede aprobarla o rechazarla. Una solicitud pendiente nunca autoriza el ingreso; solamente una respuesta aprobada permite el check-in.

### 3. Trabajador con carnet olvidado

El guarda crea una solicitud `PENDIENTE_APROBACION_OLVIDO`. Si el funcionario autorizado la aprueba, se genera un pase temporal de uso único y vigencia limitada al día correspondiente.

### 4. Salida olvidada

Si existe una visita anterior en estado `DENTRO`, el nuevo ingreso autorizado puede cerrar la anterior como `CERRADA_POR_SISTEMA` y crear el nuevo movimiento en una sola transacción. La regularización conserva responsable, motivo y auditoría; no se registra como una salida normal.

Las pantallas del guarda y del funcionario se actualizan periódicamente desde MySQL. Es polling controlado, no mensajería push.

## Requisitos

- JDK 17 o superior. Se recomienda JDK 21.
- Maven disponible en `PATH` o mediante `MAVEN_HOME`.
- Docker Engine y Docker Compose.
- Entorno gráfico para ejecutar JavaFX.
- Git, si se desea clonar o colaborar en el repositorio.

En Linux pueden ser necesarias las bibliotecas gráficas nativas de JavaFX y una sesión de escritorio. Un servidor sin entorno gráfico puede compilar y probar el proyecto, pero no abrir la interfaz.

## Configuración local

La configuración privada vive en `.env`, archivo ignorado por Git. Créelo una sola vez desde el ejemplo:

```powershell
# Windows PowerShell, desde la raíz
Copy-Item .env.example .env
```

```bash
# Linux, desde la raíz
cp .env.example .env
```

Edite `.env` y defina:

```dotenv
SICA_DB_HOST=localhost
SICA_DB_PORT=3307
SICA_DB_NAME=sica_db
SICA_DB_USER=sica_app
SICA_DB_PASSWORD=cambie_esta_clave
SICA_DB_ROOT_PASSWORD=cambie_esta_clave_root
```

No suba `.env`, contraseñas, hashes ni credenciales reales. Los iniciadores leen únicamente las claves esperadas, no ejecutan el archivo como código y no imprimen la contraseña.

## Primera instalación

### Windows 11

1. Instale JDK, Maven y Docker Desktop.
2. Clone el repositorio y cree `.env` desde `.env.example`.
3. Inicie Docker Desktop y espere a que el motor esté disponible.
4. Valide el entorno y la conexión sin abrir JavaFX:

```powershell
.\iniciar-sica.ps1 -SoloVerificar
```

5. Desde la raíz ejecute:

```powershell
.\iniciar-sica.ps1
```

### Linux

1. Instale JDK 17 o superior, Maven, Docker Engine y el complemento Docker Compose.
2. Compruebe que su usuario pueda usar Docker. El script no ejecuta `sudo` automáticamente.
3. Clone el repositorio, cree `.env` y valide la instalación:

```bash
bash iniciar-sica.sh --solo-verificar
```

4. Ejecute SICA:

```bash
bash iniciar-sica.sh
```

El script Bash requiere Bash 4 o posterior. Si se ejecuta directamente, conceda permiso una sola vez con `chmod +x iniciar-sica.sh`.

### Qué hacen los iniciadores

1. Localizan la raíz del repositorio, aunque el comando se invoque desde otro directorio.
2. Validan `.env`, Java, Maven, Docker y Compose.
3. Inician únicamente el servicio MySQL existente.
4. Esperan el estado saludable del contenedor.
5. Exportan las variables JDBC solo al proceso actual.
6. Ejecutan la comprobación de conexión.
7. Abren JavaFX con Maven.

El contenedor y su volumen permanecen activos al cerrar SICA. Los scripts no eliminan datos ni ejecutan `docker compose down -v`.

## Base de datos

La instalación inicial crea estas tablas relacionadas:

`roles`, `permisos`, `rol_permisos`, `usuarios`, `persona_estados_acceso`, `visita_estados`, `empresas`, `personas`, `visitas`, `incidentes` y `bitacora_auditoria`.

Las relaciones principales son:

- un usuario pertenece a un rol y, cuando corresponde, a una empresa;
- una persona puede pertenecer a una empresa y tiene un estado de acceso;
- una visita relaciona persona, empresa, anfitrión, aprobador y estado;
- un incidente pertenece a una visita y conserva el usuario responsable;
- la bitácora conserva acciones autenticadas e intentos de login fallidos.

En un volumen nuevo, Compose aplica `schema.sql`, `data.sql` y las migraciones montadas en orden. Las migraciones disponibles son:

1. `002_usuarios_seguridad.sql`
2. `003_personas_empresas.sql`
3. `004_control_visitas.sql`
4. `005_incidentes_auditoria.sql`
5. `006_reportes.sql`
6. `007_fotografias_personas_demo.sql`
7. `008_ampliacion_personas_demo.sql`
8. `009_fotografias_profesionales.sql`
9. `010_corregir_fotografias_profesionales.sql`

MySQL solo ejecuta automáticamente los archivos de inicialización cuando crea un volumen vacío. En una base ya existente deben aplicarse únicamente las migraciones pendientes y en orden; no se debe recrear el volumen para actualizarla.

Para iniciar MySQL manualmente:

```powershell
docker compose up -d mysql
docker compose ps
```

## Datos académicos

`data.sql` incluye roles, permisos, relaciones RBAC, estados, empresas y un conjunto pequeño de personas y visitas ficticias. No contiene contraseñas en texto plano.

Los cuatro usuarios académicos se crean de forma explícita e idempotente:

```powershell
.\iniciar-sica.ps1 -InicializarDemo
```

```bash
bash iniciar-sica.sh --inicializar-demo
```

Las cuentas corresponden a:

| Rol | Correo académico |
| --- | --- |
| Superusuario | `superusuario@sica.example` |
| Supervisor de Seguridad | `supervisor@sica.example` |
| Guarda de Seguridad | `guarda@sica.example` |
| Funcionario de Empresa | `funcionario@sica.example` |

Las contraseñas de demostración no se publican en este repositorio. Deben entregarse o establecerse localmente para la sustentación. El inicializador genera hashes PBKDF2-HMAC-SHA256 con sal aleatoria individual y 600 000 iteraciones; nunca almacena la contraseña en texto plano.

## Fotografías

Las 12 personas académicas usan retratos locales en:

```text
sica/src/main/resources/images/personas-demo/
```

La base guarda referencias `classpath:/images/personas-demo/...`, por lo que funcionan sin conexión a internet. La migración 010 corrige instalaciones anteriores que conservaban URLs remotas.

Las personas creadas desde la interfaz pueden utilizar una URL HTTPS opcional. La vista previa se carga sin bloquear el hilo gráfico y muestra un estado claro cuando no existe una fotografía válida.

## Compilar, probar y ejecutar

Ejecute Maven desde la carpeta que contiene `pom.xml`:

```powershell
cd sica
mvn clean compile
mvn test
```

Comprobar JDBC:

```powershell
mvn exec:java "-Dexec.args=--verificar-conexion"
```

Abrir JavaFX:

```powershell
mvn javafx:run
```

En Bash, los mismos objetivos funcionan así:

```bash
cd sica
mvn clean compile
mvn test
mvn exec:java -Dexec.args=--verificar-conexion
mvn javafx:run
```

La ejecución habitual recomendada sigue siendo un solo comando desde la raíz:

```powershell
.\iniciar-sica.ps1
```

```bash
bash iniciar-sica.sh
```

## Pruebas

La suite combina pruebas unitarias con dobles en memoria, pruebas de servicios y casos de uso, validaciones JavaFX y verificaciones de integración controladas. Cubre, entre otros puntos:

- hash y verificación de contraseñas;
- autenticación, sesión, RBAC y auditoría;
- usuarios, empresas, personas y estados de acceso;
- cuatro flujos de visitas, concurrencia y rollback;
- incidentes, reportes y filtros de bitácora;
- componentes JavaFX, tablas copiables, notificaciones y fotografías.

Las pruebas que necesitan MySQL requieren el contenedor saludable y la configuración local. Nunca deben borrar el volumen ni datos ajenos al proyecto.

Verificación final de entrega en Windows 11, JDK 21.0.13 y Maven 3.10.0: **102 pruebas ejecutadas, 0 fallos, 0 errores y 0 omitidas**.

## Seguridad y alcance

- JDBC utiliza `PreparedStatement` y `try-with-resources`.
- Las conexiones se abren por operación; no existe una conexión global permanente.
- Las contraseñas no se registran en consola ni auditoría.
- La bitácora es de solo lectura desde la aplicación, aunque un administrador de MySQL conserva control directo sobre la base.
- Los cambios críticos comparten transacción con su evento de auditoría.
- La desactivación conserva el historial; no se eliminan físicamente usuarios, personas, incidentes ni auditoría desde la interfaz.
- SICA es una aplicación académica de escritorio. No implementa biometría real, servicios web, correo, PDF ni mensajería push.

## Repositorio

Repositorio oficial: <https://github.com/Jesus-Marquez03/Proyecto_SICA_Java>

- `main`: versión estable de entrega.
- `develop`: integración de módulos verificados.
- `feature/*`: trabajo aislado siguiendo Git Flow y Conventional Commits.
