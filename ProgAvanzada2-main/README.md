# Sistema de Gestión de Solicitudes Académicas

Sistema de triage y gestión de solicitudes académicas para el Programa de Ingeniería de Sistemas y Computación. Desarrollado como proyecto universitario de Programación Avanzada — Hitos 1, 2 y 3.

---

## Stack Tecnológico

| Capa | Tecnología |
|---|---|
| Backend | Java 17 + Spring Boot 3.2.5 |
| Seguridad | Spring Security + JWT (JJWT 0.12.3) |
| Base de datos | H2 (archivo local, persiste entre reinicios) |
| ORM | Spring Data JPA / Hibernate |
| Frontend | Angular 17 (standalone components) |
| Build backend | Apache Maven 3.9.x |
| Build frontend | Node.js 18+ / npm |

---

## Requisitos Previos

- **Java 17+** instalado y configurado en `JAVA_HOME`
- **Maven 3.9+** (incluido en `entrega2-avanzada-main/Entrega 1/apache-maven-3.9.6/`)
- **Node.js 18+** y **npm**
- **Angular CLI 17**: `npm install -g @angular/cli@17`

---

## Cómo Levantar el Proyecto

### 1. Backend (Spring Boot)

```bash
# Desde la carpeta backend/
cd backend

# Con Maven instalado globalmente:
mvn spring-boot:run

# O con el Maven incluido en el proyecto:
../../../entrega2-avanzada-main/Entrega\ 1/apache-maven-3.9.6/bin/mvn spring-boot:run
```

**El backend queda disponible en:** `http://localhost:8081/api/v1`

> **Nota:** La primera vez que inicia, el `DataSeeder` crea automáticamente los perfiles, usuarios base y reglas del motor de decisiones. Los datos **persisten** entre reinicios gracias a la base de datos H2 en archivo (`backend/data/solicitudes_db.mv.db`).

---

### 2. Frontend (Angular)

```bash
# Desde la carpeta frontend/
cd frontend

# Instalar dependencias (solo la primera vez)
npm install

# Levantar servidor de desarrollo
ng serve --port 4200
```

**El frontend queda disponible en:** `http://localhost:4200`

---

## Usuarios de Prueba

| Email | Contraseña | Rol | Permisos |
|---|---|---|---|
| `maria.perez@universidad.edu.co` | `password123` | SOLICITANTE | Registrar y consultar solicitudes propias |
| `carlos.gestor@universidad.edu.co` | `password123` | GESTOR | Clasificar, asignar, resolver solicitudes |
| `admin@universidad.edu.co` | `admin123` | ADMINISTRADOR | Todo + gestión de usuarios |

---

## Estructura del Proyecto

```
ProgAvanzada2-main/
├── backend/                        ← API REST Spring Boot
│   ├── src/main/java/.../
│   │   ├── domain/                 ← Entidades JPA y repositorios
│   │   ├── application/            ← Servicios y DTOs
│   │   ├── infrastructure/
│   │   │   ├── security/           ← JWT, filtros, Spring Security
│   │   │   ├── ai/                 ← Motor de IA (ResumenIAService)
│   │   │   └── config/             ← DataSeeder (datos iniciales)
│   │   └── interfaces/rest/        ← Controladores REST
│   ├── src/main/resources/
│   │   └── application.yml         ← Configuración (puerto, BD, JWT)
│   └── data/                       ← Archivos H2 (generados al correr)
│       └── solicitudes_db.mv.db    ← Base de datos persistente
│
├── frontend/                       ← SPA Angular 17
│   └── src/app/
│       ├── components/
│       │   ├── login/              ← Pantalla de inicio de sesión
│       │   ├── navbar/             ← Barra de navegación con roles
│       │   ├── dashboard/          ← Panel con estadísticas
│       │   ├── solicitudes/        ← Lista, crear, detalle
│       │   └── admin/usuarios/     ← Gestión de usuarios (solo Admin)
│       ├── services/               ← AuthService, SolicitudService, UsuarioService
│       ├── guards/                 ← authGuard (protege rutas)
│       ├── interceptors/           ← jwtInterceptor (inyecta token)
│       └── models/                 ← Interfaces TypeScript
│
├── API/
│   └── openapi.yaml                ← Especificación OpenAPI 3.0
├── Diagrama UML/                   ← Diagramas de clases
└── Diagrama de estados/            ← Máquina de estados de solicitudes
```

---

## Persistencia de Datos

**Sí, los datos persisten entre reinicios.** La base de datos H2 se guarda en un archivo local:

```
backend/data/solicitudes_db.mv.db
```

Con la configuración `ddl-auto: update`, Hibernate actualiza el esquema sin borrar los datos. Si desea reiniciar desde cero, borre la carpeta `backend/data/` antes de iniciar.

---

## Flujo de una Solicitud

```
REGISTRADA → CLASIFICADA → EN_ATENCION → ATENDIDA → CERRADA
                 ↓                ↓
             RECHAZADA        CANCELADA
```

---

## Endpoints Principales

### Autenticación
| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/auth/login` | Inicia sesión, retorna JWT |

### Solicitudes
| Método | Endpoint | Rol requerido |
|---|---|---|
| GET | `/solicitudes` | Autenticado |
| POST | `/solicitudes` | Autenticado |
| GET | `/solicitudes/{id}` | Autenticado |
| POST | `/solicitudes/{id}/clasificar` | GESTOR / ADMIN |
| POST | `/solicitudes/{id}/asignar-gestor` | GESTOR / ADMIN |
| POST | `/solicitudes/{id}/registrar-solucion` | GESTOR / ADMIN |
| POST | `/solicitudes/{id}/cerrar` | GESTOR / ADMIN |
| POST | `/solicitudes/{id}/recalcular-prioridad` | GESTOR / ADMIN |
| GET | `/solicitudes/{id}/ia/resumen` | Autenticado |

### Usuarios (solo ADMINISTRADOR)
| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/usuarios` | Listar usuarios |
| POST | `/usuarios` | Crear usuario |
| PATCH | `/usuarios/{id}` | Activar / desactivar |

---

## Integración con IA (RF-09, RF-11)

El sistema incluye un **motor de resúmenes** en `ResumenIAService.java` que:

1. Recupera el historial completo de una solicitud
2. Lo procesa y genera un texto descriptivo del estado del trámite
3. **Funciona completamente sin conexión a internet** (RF-11 cumplido)

**Endpoint:** `GET /api/v1/solicitudes/{id}/ia/resumen`

Para conectar a un LLM real (OpenAI / Anthropic), reemplace el método `simularLlamadaLLM()` en `ResumenIAService.java` con una llamada HTTP al proveedor.

---

## Motor de Reglas (RF-03)

Las reglas de clasificación y priorización están almacenadas en la BD y son configurables:

```
Consultar reglas activas:    GET /api/v1/reglas-clasificacion
Consultar políticas:         GET /api/v1/politicas-prioridad
Ejecutar motor:              POST /api/v1/solicitudes/{id}/recalcular-prioridad
```

**Formato de condición:** `CAMPO=VALOR`
- `DESCRIPCION_CONTIENE=urgente` → prioridad URGENTE
- `TIPO=HOMOLOGACION` → prioridad ALTA
- `CATEGORIA=ACADEMICO` → categoría académica
- `MEDIO=PRESENCIAL` → medio presencial

---

## Consola H2 (desarrollo)

Accesible en: `http://localhost:8081/api/v1/h2-console`

- **JDBC URL:** `jdbc:h2:file:./data/solicitudes_db`
- **Usuario:** `sa`
- **Contraseña:** *(vacía)*

---

## Autores

Proyecto universitario — Programación Avanzada  
Ingeniería de Sistemas y Computación
