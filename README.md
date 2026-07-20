# LuxeStay Backend API

API REST para plataforma de reserva de habitaciones hoteleras con soporte para reservas por noche y por bloque horario (Luxe Velocity).

## 📋 Descripción

Backend de LuxeStay implementado con **Spring Boot 4.0.6** y **PostgreSQL**. Proporciona endpoints para:
- Gestión de usuarios (autenticación, autorización con JWT y OAuth2)
- Búsqueda y disponibilidad de habitaciones
- Gestión de reservas (nightly y hourly)
- Procesamiento de pagos (MercadoPago)
- Generación de QR para check-in
- Notificaciones y auditoría

## 🛠 Stack Tecnológico

- **Java 21** - Lenguaje de programación
- **Spring Boot 4.0.6** - Framework web
- **Spring Security 6** - Autenticación y autorización
- **Spring Data JPA** - Persistencia ORM
- **PostgreSQL 15+** - Base de datos relacional
- **Lombok** - Reducción de boilerplate
- **Flyway** - Versionado de esquema BD
- **MercadoPago SDK** - Integración de pagos
- **Springdoc/OpenAPI** - Documentación automática de API
- **Maven** - Gestor de dependencias

## 📋 Requisitos Previos

- **Java 21** o superior
- **PostgreSQL 15+** instalado y corriendo
- **Maven 3.9+** (incluido en el proyecto vía Maven Wrapper `./mvnw`)
- Git

## 🚀 Instalación y Configuración

### 1. Clonar el repositorio

```bash
git clone https://github.com/Siequichh/luxeStay-backend.git
cd luxeStay-backend
```

### 2. Configurar variables de entorno

Copiar `.env.example` a `.env` y llenar los valores:

```bash
cp .env.example .env
```

**Variables requeridas:**

```env
# PostgreSQL (obligatorio)
DB_HOST=localhost
DB_PORT=5432
DB_NAME=luxestay
DB_USERNAME=postgres
DB_PASSWORD=tu_contraseña

# JWT (recomendado)
JWT_SECRET=tu_clave_secreta_minimo_256_bits

# MercadoPago (opcional, pagos no disponibles sin esto)
MP_ACCESS_TOKEN=
MP_TEST_ACCESS_TOKEN=TEST-...

# Google OAuth2 (opcional, login con Google no funciona sin esto)
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=

# Cloudinary (opcional, subir imágenes no funciona sin esto)
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=

# Gmail (opcional, emails no se envían sin esto)
MAIL_USERNAME=
MAIL_PASSWORD=

# URLs de frontend
FRONTEND_URL=http://localhost:5173
FRONTEND_ADMIN_URL=http://localhost:4200
```

Consultar `CREDENCIALES.md` en la raíz para obtener paso a paso de cada credencial.

### 3. Crear base de datos

```bash
# Opción A: Docker (recomendado)
docker compose up -d

# Opción B: PostgreSQL local
psql -U postgres -c "CREATE DATABASE luxestay;"
```

### 4. Correr la aplicación

```bash
./mvnw spring-boot:run
```

La API estará disponible en `http://localhost:8080`

## 📖 Documentación de API

Una vez corriendo, acceder a:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/v3/api-docs

## 📁 Estructura del Proyecto

```
src/main/java/com/luxeStay/utp/
├── config/              # Configuración (Security, Seeds, etc.)
├── domain/
│   ├── entity/          # Entidades JPA (User, Booking, Room, etc.)
│   ├── repository/      # Interfaces de repositorio (Spring Data JPA)
│   ├── service/         # Lógica de negocio
│   └── enumerate/       # Enumeraciones (BookingStatus, UserRole, etc.)
├── application/
│   ├── dto/             # Data Transfer Objects (request/response)
│   └── controller/      # Controladores REST
└── infrastructure/
    ├── controller/      # Controladores (otra organización)
    ├── exception/       # Excepciones personalizadas
    └── mapper/          # Mappers (Entity ↔ DTO)

src/main/resources/
├── application.yml      # Configuración principal
├── application-prod.yml # Override para producción
├── db/
│   ├── migration/       # Scripts de Flyway (V1__init_schema.sql)
│   └── seed/            # Datos iniciales (seed_data.sql)
```

## 🔐 Seguridad

- **JWT**: Autenticación stateless con tokens de 24h
- **OAuth2 Google**: Login social integrado
- **BCrypt**: Hashing de contraseñas (cost 12)
- **RBAC**: 3 roles (ADMIN, HOTEL_MANAGER, USER)
- **CORS**: Configurado para orígenes autorizados
- **Auditoría**: Tabla `audit_logs` registra todas las acciones
- **Validación**: Spring Validation + validaciones custom

## 🏗️ Arquitectura

### Flujo de una Reserva (Booking)

1. **Frontend** → Selecciona habitación, fechas, horario
2. **Backend** (`BookingServiceImpl.create()`) → Valida:
   - Habitación existe y está activa
   - Chequea conflicto de fechas (lock pesimista en la fila de la habitación)
   - Calcula precio (base + fee 5% + IGV 18%)
   - Crea reserva en estado `PENDING`
3. **Pago** → Usuario paga vía MercadoPago
4. **PaymentController** → Webhook o polling verifica pago
5. **Confirmación** → Si `approved`, transición a `CONFIRMED`, genera QR

### Disponibilidad por Bloque Horario (Luxe Velocity)

Las reservas horarias usan 4 bloques diarios de 4 horas:
- 08:00 - 12:00
- 12:00 - 16:00
- 16:00 - 20:00
- 20:00 - 00:00

El chequeo de conflicto compara por hora (no por fecha) si ambas reservas son `HOURLY` del mismo día.

## 📊 Disponibilidad y Conflictos

La query `BookingRepository.existsConflict()` verifica:
```sql
SELECT COUNT(b) > 0 FROM Booking b
WHERE b.room.id = :roomId
  AND b.status IN ('CONFIRMED', 'PENDING')
  AND (
    (NOT (b.bookingType = HOURLY AND :bookingType = HOURLY AND b.checkInDate = :checkIn)
     AND b.checkInDate < :checkOut
     AND b.checkOutDate > :checkIn)
    OR
    (b.bookingType = HOURLY AND :bookingType = HOURLY
     AND b.checkInDate = :checkIn
     AND b.checkInTime < :checkOutTime
     AND b.checkOutTime > :checkInTime)
  )
```

Además, `BookingServiceImpl.create()` toma un **lock pesimista** (`SELECT ... FOR UPDATE`) sobre la fila de la habitación para serializar solicitudes concurrentes y evitar double-booking.

## 🧪 Testing

```bash
# Correr tests
./mvnw test

# Con cobertura
./mvnw test jacoco:report
```

## 🚢 Deployment

### En Render (Producción Actual)

1. Push a rama `main` o `master` del repositorio
2. Render detecta cambios automáticamente
3. Ejecuta `./mvnw clean package`
4. Inicia la aplicación con `java -jar target/utp-*.jar`

**Variables de entorno en Render**: Configurar en Dashboard → Environment

### Swagger/OpenAPI en Producción

Disponible en: `https://luxestay-backend-ubax.onrender.com/swagger-ui.html`

## 📝 Notas Importantes

- **Actuator**: Endpoints de monitoreo en `/actuator/health`, `/actuator/info`, `/actuator/metrics`
- **Seeders**: Al iniciar, `SeedDataInitializer` crea usuarios de prueba (email: `admin@luxestay.pe`, password: `Admin@2026`)
- **Flyway**: Versionado automático del esquema — cambios requieren nueva migración `V<n>__description.sql`
- **Pool de Conexiones**: HikariCP con máximo 10 conexiones (configurable en `application.yml`)

## 🤝 Contribuir

1. Crear rama de feature: `git checkout -b feature/mi-feature`
2. Commit: `git commit -m "feat: descripción"` (respetar conventional commits)
3. Push: `git push origin feature/mi-feature`
4. Abrir Pull Request

## 🎓 Proyecto Académico

Proyecto desarrollado para el curso **Integrador 2** de la carrera de **Ingeniería de Sistemas** en la **Universidad Tecnológica del Perú (UTP)**.

Integrantes del equipo:
- Backend: Implementación de API REST y lógica de negocio
- Frontend: Interfaz de usuario y experiencia
- Admin: Panel administrativo

## 📄 Licencia

Uso educativo - Proyecto de la Universidad Tecnológica del Perú
