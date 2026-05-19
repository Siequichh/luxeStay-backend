# LuxeStay — Backend API

Documentación de implementación de la API REST construida con Spring Boot.

---

## Tecnologías utilizadas

| Tecnología | Versión | Propósito |
|---|---|---|
| Java | 21 | Lenguaje base |
| Spring Boot | 4.0.6 | Framework principal |
| Spring Data JPA | — | Acceso a base de datos |
| Spring Security | — | Autenticación y autorización |
| Spring OAuth2 Client | — | Login con Google |
| PostgreSQL | — | Base de datos relacional |
| Flyway | — | Migraciones de base de datos |
| Lombok | — | Reducción de código boilerplate |
| MapStruct | 1.6.3 | Mapeo entre entidades y DTOs |
| Auth0 JWT | 4.4.0 | Generación y validación de tokens |
| SpringDoc OpenAPI | 3.0.2 | Documentación Swagger automática |
| Maven | — | Gestión de dependencias y build |

---

## Estructura del proyecto

```
com/luxeStay/utp/
├── application/
│   └── dto/
│       ├── admin/      # AdminCreateUserRequest, UserSummaryResponse
│       ├── auth/       # LoginRequest, RegisterRequest, JwtResponse
│       ├── booking/    # BookingRequest, BookingResponse, GuestDetailRequest
│       ├── hotel/      # HotelResponse, UpdateHotelRequest
│       ├── room/       # RoomResponse, RoomSearchRequest
│       └── ubigeo/     # UbigeoResponse (departamentos, provincias, distritos)
│
├── config/
│   ├── JpaAuditingConfig.java       # Habilita @EnableJpaAuditing
│   ├── UbigeoDataInitializer.java   # Carga CSV ubigeos al arrancar (@Order 1)
│   ├── UbigeoImportService.java     # Lógica de parseo e inserción del CSV
│   └── SeedDataInitializer.java     # Datos semilla de prueba (@Order 2)
│
├── domain/
│   ├── audit/
│   │   └── AuditableEntity.java     # @MappedSuperclass con campos de auditoría
│   ├── entity/                      # 15 entidades JPA
│   ├── enumerate/                   # 13 enums de dominio
│   ├── repository/                  # Interfaces Spring Data JPA
│   └── service/                     # Lógica de negocio
│
└── infrastructure/
    ├── controller/                  # Controladores REST
    ├── exception/                   # Excepciones personalizadas
    ├── mapper/                      # MapStruct mappers
    └── util/converter/              # 14 conversores JPA para enums
```

---

## Entidades de dominio

| Entidad | Descripción |
|---|---|
| `User` | Usuario del sistema (cliente, manager, admin) |
| `Hotel` | Establecimiento hotelero |
| `Room` | Habitación individual de un hotel |
| `Booking` | Reserva de una habitación |
| `GuestDetail` | Datos de los huéspedes por reserva |
| `Payment` | Pago asociado a una reserva |
| `Review` | Valoración de una habitación |
| `Amenity` | Servicio o comodidad (wifi, piscina, etc.) |
| `RoomAmenity` | Relación habitación–amenidad |
| `RoomTag` | Etiquetas descriptivas de habitaciones |
| `Ubigeo` | Jerarquía geográfica peruana (dep./prov./dist.) |
| `AuditLog` | Registro de acciones para trazabilidad |
| `Notification` | Notificaciones al usuario |
| `RefreshToken` | Token de refresco de sesión JWT |
| `PasswordResetToken` | Token para restablecimiento de contraseña |

---

## Auditoría automática (`AuditableEntity`)

Todas las entidades del dominio extienden `AuditableEntity`, una clase `@MappedSuperclass` que provee cuatro campos de auditoría populados automáticamente por Spring Data JPA:

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {
    @CreatedDate   LocalDateTime createdAt;
    @CreatedBy     String        createdBy;
    @LastModifiedDate LocalDateTime modifiedAt;
    @LastModifiedBy   String        modifiedBy;
}
```

`JpaAuditingConfig.java` habilita la funcionalidad con `@EnableJpaAuditing`.

### Entidades que extienden AuditableEntity
Todas las entidades del dominio, incluyendo `Ubigeo`. Antes de la corrección, `Ubigeo` duplicaba estos cuatro campos manualmente; ahora los hereda automáticamente.

---

## Jerarquía geográfica peruana (Ubigeo)

### Fuente de datos
CSV oficial RENIEC: `resources/data/init/ubigeos.csv`
- **1 893 registros** correspondientes a todos los distritos del Perú.
- Separador: punto y coma (`;`).
- Columnas clave: `id_ubigeo`, `ubigeo_reniec` (código 6 dígitos), `ubigeo_inei`, `departamento_inei`, `departamento`, `provincia_inei`, `provincia`, `distrito`.

### Proceso de carga
```
ApplicationReadyEvent
        │
        ├─ @Order(1) → UbigeoDataInitializer.init()
        │    └─ if (count == 0) → UbigeoImportService.importFromCsv()
        │         └─ saveAll(1 893 registros en un solo batch)
        │
        └─ @Order(2) → SeedDataInitializer.init()
             └─ Ejecuta seed_data.sql (usuarios, hotel de prueba, etc.)
```

**Importante**: el orden garantiza que los ubigeos estén disponibles cuando el seed intenta referenciarlos por `reniec_code`.

### Código RENIEC vs INEI
El campo almacenado y usado para búsquedas es `reniec_code` (columna 1 del CSV), no el código INEI (columna 2). Ejemplo para San Isidro – Lima:
- RENIEC: `140124` ← valor correcto
- INEI: `150131` ← no usar

---

## Roles y endpoints principales

### Autenticación (`/api/v1/auth`)
| Método | URL | Descripción |
|---|---|---|
| POST | `/auth/login` | Autenticación por credenciales → JWT |
| POST | `/auth/register` | Registro de nuevo usuario |
| POST | `/auth/refresh` | Renovar access token |
| GET | `/auth/oauth2/callback` | Callback OAuth2 (Google) |

### Administración (`/api/v1/admin`) — solo rol `ADMIN`
| Método | URL | Descripción |
|---|---|---|
| GET | `/admin/hotels` | Listar todos los hoteles |
| PUT | `/admin/hotels/{id}` | Actualizar datos de un hotel |
| PATCH | `/admin/hotels/{id}/manager/{userId}` | Asignar manager a hotel |
| DELETE | `/admin/hotels/{id}/manager` | Quitar manager de hotel |
| GET | `/admin/users` | Listar todos los usuarios |

### Hotel Manager (`/api/v1/manager`) — rol `HOTEL_MANAGER`
| Método | URL | Descripción |
|---|---|---|
| GET | `/manager/hotels` | Hoteles asignados al manager autenticado |
| PUT | `/manager/hotels/{id}` | Actualizar su propio hotel |

### Habitaciones (`/api/v1/rooms`)
| Método | URL | Descripción |
|---|---|---|
| GET | `/rooms/search` | Búsqueda con filtros (fechas, tipo, precio, etc.) |
| GET | `/rooms/{id}` | Detalle de una habitación |

### Ubigeo (`/api/v1/ubigeo`)
| Método | URL | Descripción |
|---|---|---|
| GET | `/ubigeo/departments` | Listado de 25 departamentos |
| GET | `/ubigeo/provinces?depCode=` | Provincias de un departamento |
| GET | `/ubigeo/districts?depCode=&provCode=` | Distritos de una provincia |

---

## DTO de Hotel

### `HotelResponse`
```java
public record HotelResponse(
    Long    id,           String  name,           String  description,
    String  address,
    Long    ubigeoId,     String  reniecCode,
    String  departmentCode,  String  departmentName,   // para pre-popular dropdowns
    String  provinceCode,    String  provinceName,
    String  districtName,
    Long    managerId,    String  managerName,
    String  timezone,     Short   starRating,     boolean active,
    int     roomTypeCount, int    roomCount
)
```

`departmentCode` y `provinceCode` se añadieron para que el panel admin pueda pre-popular los selects en cascada al editar un hotel.

### `UpdateHotelRequest`
```java
public record UpdateHotelRequest(
    String name,
    String description,
    String address,
    String reniecCode,   // deriva ubigeoId automáticamente en el backend
    Short  starRating
)
```

---

## Búsqueda de habitaciones (`RoomSearchRequest`)

```java
public record RoomSearchRequest(
    @NotNull @FutureOrPresent LocalDate checkIn,   // acepta fecha de hoy
    @NotNull @Future          LocalDate checkOut,
    ...
)
```

La validación `@FutureOrPresent` (en lugar de `@Future`) permite que el usuario realice una búsqueda con check-in el mismo día.

---

## Datos semilla (`SeedDataInitializer`)

Ejecutado con `@Order(2)` tras la carga del CSV de ubigeos. El archivo `seed_data.sql` inserta:

- Usuarios de prueba (admin, manager, cliente)
- Un hotel de demostración referenciado por código RENIEC real:

```sql
INSERT INTO hotels (name, ..., ubigeo_id, ...)
SELECT 'Hostal El Olivar', ...,
    (SELECT id FROM ubigeo WHERE reniec_code = '140124' LIMIT 1),
    ...
WHERE NOT EXISTS (SELECT 1 FROM hotels WHERE name = 'Hostal El Olivar');
```

Los `INSERT` son idempotentes (usan `WHERE NOT EXISTS`) para evitar duplicados en reinicios.

---

## Seguridad

- **JWT**: tokens de 24 horas de vida; refresh token de 7 días.
- **Spring Security**: filtro personalizado que valida el Bearer token en cada petición.
- **OAuth2**: integración con Google; el callback devuelve un JWT propio de la aplicación.
- **CORS**: orígenes permitidos configurados en `application.yml`:
  - `http://localhost:5173` (frontend usuario)
  - `http://localhost:4200` (panel admin)

---

## Configuración (`application.yml`)

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/luxestay
  jpa:
    hibernate:
      ddl-auto: validate    # Flyway gestiona el esquema
  flyway:
    enabled: true

jwt:
  expiration: 86400000      # 24 horas
  refresh-expiration: 604800000  # 7 días

springdoc:
  swagger-ui:
    path: /swagger-ui.html
```

---

## Documentación de la API

Swagger UI disponible en: `http://localhost:8080/swagger-ui.html`

Generado automáticamente por SpringDoc OpenAPI a partir de las anotaciones de los controladores.

---

## Comandos de desarrollo

```bash
./mvnw spring-boot:run     # Iniciar servidor en localhost:8080
./mvnw clean package       # Compilar y generar JAR/WAR
./mvnw test                # Ejecutar pruebas unitarias
```

> En Windows usar `mvnw.cmd` en lugar de `./mvnw`.
