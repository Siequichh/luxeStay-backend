# Flujo de Trabajo con Flyway — LuxeStay Backend

<div style="background-color: #ff0000; color: white; padding: 20px; border-radius: 10px; margin: 20px 0; text-align: center; border: 5px solid #cc0000;">
  <h1 style="color: white; margin: 0; font-size: 32px;">⚠️ ADVERTENCIA CRÍTICA ⚠️</h1>
  <h2 style="color: white; margin: 10px 0;">NUNCA MODIFICAR MIGRACIONES YA EJECUTADAS EN PRODUCCIÓN</h2>
  <p style="font-size: 18px; margin: 10px 0;">
    Modificar archivos de migración después de aplicarlos en producción causará errores de checksum y fallará el despliegue.
  </p>
  <p style="font-size: 18px; margin: 10px 0; font-weight: bold;">
    ✅ SIEMPRE crea una NUEVA migración para corregir o modificar cambios existentes.
  </p>
  <p style="font-size: 16px; margin: 10px 0;">
    ❌ NO edites archivos V*.sql ya aplicados en producción<br>
    ✅ SÍ crea un nuevo archivo con versión superior para cambios adicionales
  </p>
</div>

> **🚨 REGLA DE ORO:** Una vez que una migración se ejecuta en producción, se convierte en INMUTABLE. Cualquier cambio requiere una NUEVA migración.

---

## ¿Qué es Flyway?

Flyway es una herramienta de **migración de bases de datos** que versiona y controla los cambios en la estructura de la base de datos de forma automática y consistente entre todos los miembros del equipo y ambientes (dev, staging, producción).

## ¿Por qué usamos Flyway?

✅ **Control de versiones para BD**: Al igual que Git para código, Flyway versiona cambios de BD
✅ **Sincronización automática**: Cada desarrollador obtiene automáticamente la estructura de BD correcta
✅ **Historial auditable**: Sabemos exactamente qué cambios se aplicaron y cuándo
✅ **Deploy seguro**: Las migraciones se aplican automáticamente en producción
✅ **Trabajo en equipo**: Evita conflictos cuando varios desarrolladores modifican la BD

---

## flyway_schema_history — La Tabla de Control

**Flyway crea esta tabla automáticamente** la primera vez que corre sobre una base de datos limpia. No necesitas crearla manualmente.

```sql
-- Ejemplo de lo que contiene:
SELECT version, description, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

 version | description          | installed_on        | success
---------|----------------------|---------------------|--------
 1       | init pgcrypto        | 2026-05-16 10:00:00 | t
 1.1.0   | add room images idx  | 2026-06-01 09:15:00 | t
```

Flyway usa esta tabla para saber qué migraciones ya aplicó y no repetirlas. **Nunca la modifiques a mano.**

---

## Arquitectura Actual de LuxeStay

LuxeStay usa un esquema **híbrido** que debes entender bien:

```
Arranque de Spring Boot
        ↓
1. Flyway corre primero
   └── V1__init_schema.sql → solo instala pgcrypto (extensión PostgreSQL)
        ↓
2. JPA/Hibernate corre (ddl-auto: create)
   └── Crea o recrea TODAS las tablas a partir de las entidades Java
       (users, hotels, rooms, bookings, payments, etc.)
        ↓
3. @PostConstruct: SeedDataInitializer
   └── Si la BD está vacía → inserta datos demo
       (usuarios, hotel "Hostal El Olivar", habitaciones, amenities)
        ↓
4. @PostConstruct: UbigeoDataInitializer
   └── Si no hay ubigeos → carga ubigeos.csv (~1800 distritos del Perú)
```

### ¿Por qué ddl-auto: create?

El proyecto está en **desarrollo inicial activo**. Con `ddl-auto: create`, Hibernate recrea las tablas en cada arranque a partir de las entidades Java, lo que permite iterar rápido sin escribir DDL manual.

**Cuando el esquema se estabilice**, se hará la transición:
1. Cambiar `ddl-auto: create` → `ddl-auto: validate`
2. Escribir la migración `V1.1.0__create_full_schema.sql` con todo el DDL actual
3. A partir de ese punto, **todos los cambios de esquema van por Flyway**

---

## Qué Va en Flyway vs Qué No

### ✅ Va en Flyway (migraciones V*.sql)

- Extensiones de PostgreSQL (`pgcrypto`, `uuid-ossp`, etc.)
- DDL una vez que el esquema esté estabilizado:
  - `CREATE TABLE`, `ALTER TABLE`, `DROP TABLE`
  - `CREATE INDEX`, `DROP INDEX`
  - Constraints, secuencias
- Cambios de datos estructurales que acompañan cambios de esquema

### ❌ NO va en Flyway

- **Datos semilla** (usuarios demo, hotel, habitaciones) → van en `SeedDataInitializer` / `db/seed/seed_data.sql`
- **Datos de referencia geográfica** (ubigeos) → van en `UbigeoDataInitializer`
- **Passwords hasheados** → se generan en Java con `BCryptPasswordEncoder`, nunca en SQL

---

## Cómo Funciona Flyway en el Proyecto

### Ejecución Automática

```
1. Spring Boot inicia
   ↓
2. Flyway se conecta a PostgreSQL
   ↓
3. Crea flyway_schema_history si no existe (primera vez)
   ↓
4. Verifica qué migraciones ya fueron aplicadas
   ↓
5. Aplica SOLO las migraciones nuevas que faltan, en orden
   ↓
6. Registra cada migración exitosa en flyway_schema_history
   ↓
7. Spring Boot continúa iniciando (JPA, @PostConstruct, etc.)
```

### Ubicación de Migraciones

```
luxeStay-backend/
└── src/
    └── main/
        └── resources/
            └── db/
                ├── migration/              ← Migraciones Flyway
                │   └── V1__init_schema.sql ← Actual: solo pgcrypto
                └── seed/
                    └── seed_data.sql       ← Datos demo (NO es Flyway)
```

---

## Convención de Nombres

### Formato

```
V{VERSION}__{DESCRIPCION}.sql
```

**Componentes:**
- `V` → Siempre en mayúscula
- `{VERSION}` → Número o semver: `1`, `2` ó `1.1.0`, `1.2.0`
- `__` → Dos guiones bajos (obligatorio)
- `{DESCRIPCION}` → Palabras separadas por guiones bajos, en inglés
- `.sql` → Extensión obligatoria

### Convención de Versión en LuxeStay

Usamos **semver** para migraciones a partir de V1.1.0:

```
V{MAJOR}.{MINOR}.{PATCH}__{descripcion}.sql
```

| Tipo | Cuándo | Ejemplo |
|------|--------|---------|
| **MAJOR** (V2.0.0) | Reestructura completa de esquema | `V2.0.0__migrate_to_new_schema.sql` |
| **MINOR** (V1.2.0) | Nueva tabla o nuevas columnas | `V1.2.0__add_promotions_table.sql` |
| **PATCH** (V1.1.1) | Índices, constraints, ajustes menores | `V1.1.1__add_index_booking_status.sql` |

### Ejemplos Correctos ✅

```
V1__init_schema.sql                        ← Ya existe (pgcrypto)
V1.1.0__create_full_schema.sql             ← Cuando se estabilice el DDL
V1.2.0__add_promotions_table.sql           ← Nueva funcionalidad
V1.2.1__add_index_on_check_in_date.sql     ← Índice de optimización
V1.3.0__add_loyalty_points.sql             ← Otra nueva funcionalidad
V2.0.0__refactor_booking_schema.sql        ← Cambio mayor
```

### Ejemplos Incorrectos ❌

```
V1.2.0__cambios.sql            ❌ Descripción vaga
V1.4__add_feature.sql          ❌ Falta el tercer número (PATCH)
v1.5.0__add_feature.sql        ❌ 'v' en minúscula
V1.6.0-add-feature.sql         ❌ Guiones en lugar de underscores
V1.3.0__duplicate.sql x2       ❌ VERSIÓN DUPLICADA (falla al arrancar)
V1.7.0_add_feature.sql         ❌ Solo un underscore
```

---

## Flujo de Trabajo del Desarrollador

### Escenario 1: Nueva Tabla (cuando ya estemos en ddl-auto: validate)

1. **Verifica la última versión**
   ```bash
   ls luxeStay-backend/src/main/resources/db/migration/ | sort
   # Última: V1.2.0__add_promotions_table.sql
   ```

2. **Crea el archivo de migración**
   ```bash
   # En Windows (PowerShell):
   New-Item luxeStay-backend/src/main/resources/db/migration/V1.3.0__add_loyalty_points.sql
   ```

3. **Escribe el SQL**
   ```sql
   -- V1.3.0__add_loyalty_points.sql

   CREATE TABLE IF NOT EXISTS loyalty_points (
       id          BIGSERIAL PRIMARY KEY,
       user_id     BIGINT        NOT NULL,
       points      INTEGER       NOT NULL DEFAULT 0,
       earned_at   TIMESTAMP     NOT NULL DEFAULT NOW(),
       created_at  TIMESTAMP     NOT NULL,
       modified_at TIMESTAMP     NOT NULL,
       created_by  VARCHAR(100),
       modified_by VARCHAR(100),
       CONSTRAINT fk_loyalty_user FOREIGN KEY (user_id) REFERENCES users(id)
   );

   CREATE INDEX IF NOT EXISTS idx_loyalty_user ON loyalty_points(user_id);
   ```

4. **Prueba localmente**
   ```bash
   # Reinicia el backend (Maven)
   mvn spring-boot:run -Dspring-boot.run.profiles=dev

   # Verifica en los logs:
   # "Migrating schema public to version 1.3.0 - add loyalty points"
   # "Successfully applied 1 migration to schema public"
   ```

5. **Verifica en la BD**
   ```sql
   SELECT version, description, installed_on, success
   FROM flyway_schema_history ORDER BY installed_rank;
   ```

6. **Commit**
   ```bash
   git add luxeStay-backend/src/main/resources/db/migration/V1.3.0__add_loyalty_points.sql
   git commit -m "feat: add loyalty points table migration"
   ```

---

### Escenario 2: Agregar Columna a Tabla Existente

```sql
-- V1.3.1__add_cancellation_fee_to_bookings.sql

ALTER TABLE bookings ADD COLUMN IF NOT EXISTS cancellation_fee NUMERIC(10,2);
```

Si la columna debe ser `NOT NULL` y ya hay datos:
```sql
-- V1.3.1__add_cancellation_fee_to_bookings.sql

-- 1. Agrega nullable primero
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS cancellation_fee NUMERIC(10,2);

-- 2. Rellena existentes con un valor por defecto
UPDATE bookings SET cancellation_fee = 0.00 WHERE cancellation_fee IS NULL;

-- 3. Aplica NOT NULL
ALTER TABLE bookings ALTER COLUMN cancellation_fee SET NOT NULL;
```

---

### Escenario 3: Tu Compañero Agregó una Migración

```bash
git pull origin main
# Nueva migración visible: V1.4.0__add_hotel_gallery.sql

# Simplemente reinicia el backend:
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# Flyway la detecta y aplica automáticamente.
```

✅ No necesitas hacer nada más. Flyway es automático.

---

### Escenario 4: Resetear la BD Local (SOLO DESARROLLO)

Útil cuando quieres empezar desde cero en local:

```bash
# 1. Conéctate a PostgreSQL y elimina la BD
psql -U postgres
DROP DATABASE IF EXISTS luxestay;
CREATE DATABASE luxestay;
\q

# 2. Reinicia el backend — Flyway + JPA recrean todo desde cero
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Al reiniciar:
- Flyway recrea `flyway_schema_history` y aplica V1 (pgcrypto)
- JPA recrea todas las tablas (`ddl-auto: create`)
- `SeedDataInitializer` recarga los datos demo
- `UbigeoDataInitializer` recarga los ubigeos

---

## Reglas de Oro (NUNCA ROMPER)

### ❌ NUNCA Modifiques una Migración Ya Aplicada en Producción

Con `validate-on-migrate: false` (nuestra config actual), Flyway no valida checksums al migrar, pero cambiar migraciones aplicadas sigue siendo una mala práctica que causa inconsistencias entre ambientes.

✅ **CORRECTO:**
```bash
# Crea una NUEVA migración para corregir
V1.2.1__fix_room_category_constraint.sql
```

---

### ❌ NUNCA Uses la Misma Versión Dos Veces

```
❌ INCORRECTO:
V1.3.0__add_promotions.sql
V1.3.0__add_loyalty.sql     ← Flyway falla al arrancar

✅ CORRECTO:
V1.3.0__add_promotions.sql
V1.3.1__add_loyalty.sql
```

---

### ❌ NUNCA Borres una Migración Aplicada

```bash
❌ INCORRECTO:
rm V1.2.0__add_promotions_table.sql
# Flyway tiene V1.2.0 en flyway_schema_history pero el archivo ya no existe.
# Con ignore-migration-patterns: "*:missing" se ignora, pero es una bomba de tiempo.
```

✅ Si necesitas revertir, crea una nueva migración:
```sql
-- V1.4.0__remove_promotions_table.sql
DROP TABLE IF EXISTS promotions;
```

---

### ✅ SIEMPRE Usa `IF NOT EXISTS` / `IF EXISTS`

```sql
CREATE TABLE IF NOT EXISTS my_table (...);
ALTER TABLE my_table ADD COLUMN IF NOT EXISTS my_column VARCHAR(50);
CREATE INDEX IF NOT EXISTS idx_my_index ON my_table(my_column);
DROP TABLE IF EXISTS old_table;
```

---

### ✅ SIEMPRE Prueba Localmente Antes de Hacer Commit

```
1. Reinicia el backend con la nueva migración
2. Confirma en los logs que se aplicó sin errores
3. Verifica flyway_schema_history: success = true
4. Verifica que tu código funciona con el cambio
5. ENTONCES haz commit y push
```

---

## Configuración Actual de Flyway

### application-dev.yml

```yaml
spring:
  flyway:
    enabled: true
    baseline-on-migrate: true     # Permite arrancar sobre BD existentes
    baseline-version: 0
    locations: classpath:db/migration
    schemas: public
    validate-on-migrate: false    # No valida checksums (útil en desarrollo activo)
    out-of-order: false
    ignore-migration-patterns:
      - "*:missing"               # Ignora migraciones en historial sin archivo (borradas)
      - "*:future"                # Ignora migraciones con versión mayor a las conocidas
```

### application-prod.yml

Igual que dev, con la intención de cambiar a `validate-on-migrate: true` cuando el esquema se estabilice.

### Deshabilitar Flyway Temporalmente (solo debug)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dspring.flyway.enabled=false
```

---

## Plan de Transición: create → validate

Cuando el esquema de LuxeStay esté estabilizado:

**Paso 1:** Exportar el DDL actual de la BD:
```bash
pg_dump --schema-only -U postgres luxestay > schema_dump.sql
```

**Paso 2:** Crear `V1.1.0__create_full_schema.sql` con el DDL completo (limpio, sin `IF NOT EXISTS` redundantes si la BD es nueva).

**Paso 3:** En `application-dev.yml` y `application-prod.yml`:
```yaml
jpa:
  hibernate:
    ddl-auto: validate        # ← cambiar de create a validate
flyway:
  validate-on-migrate: true   # ← activar validación de checksums
```

**Paso 4:** A partir de ese punto, todos los cambios de esquema van en nuevas migraciones (V1.2.0, V1.3.0, etc.).

---

## Casos Especiales

### Agregar un Valor a un Enum (AttributeConverter)

En LuxeStay los enums se almacenan como códigos `VARCHAR(2)` vía `AttributeConverter`. No se usan tipos `ENUM` de PostgreSQL. Para agregar un nuevo valor:

1. Agrega la constante al enum Java
2. No necesitas migración de BD (es solo un VARCHAR)
3. Si el nuevo código debe aparecer en datos existentes, sí crea una migración de datos:

```sql
-- V1.2.1__migrate_booking_status_values.sql
UPDATE bookings SET status = '06' WHERE status = '03' AND ...;
```

### Índices de Performance

Para índices nuevos en tablas existentes, usa `PATCH`:
```sql
-- V1.1.1__add_performance_indexes.sql

CREATE INDEX IF NOT EXISTS idx_bookings_user_id ON bookings(user_id);
CREATE INDEX IF NOT EXISTS idx_bookings_room_id ON bookings(room_id);
CREATE INDEX IF NOT EXISTS idx_bookings_check_in ON bookings(check_in_date);
CREATE INDEX IF NOT EXISTS idx_rooms_status ON rooms(status);
```

### Rollback Manual

Flyway Community no tiene rollback automático. Opciones:

**Opción 1:** Nueva migración que revierte
```sql
-- V1.3.1__revert_loyalty_points.sql
DROP TABLE IF EXISTS loyalty_points;
```

**Opción 2:** Resetear BD local (solo desarrollo, ver Escenario 4)

---

## Preguntas Frecuentes

### ¿Debo crear flyway_schema_history manualmente?

**No.** Flyway la crea automáticamente la primera vez que corre sobre una BD limpia. Solo asegúrate de que el usuario de BD tenga permisos de `CREATE TABLE`.

### ¿Por qué tenemos validate-on-migrate: false?

Durante el desarrollo activo, el contenido de V1 cambió varias veces. Con `validate-on-migrate: true` Flyway fallaría si el archivo local difiere del checksum guardado. Una vez estabilizado el esquema, se activará la validación.

### ¿Qué pasa si Flyway falla al arrancar?

```
1. Lee el error en los logs: "Migration V1.2.0 failed"
2. Revisa el archivo SQL correspondiente
3. Si la migración NO se aplicó parcialmente:
   → Corrige el archivo y reinicia
4. Si ya se aplicó parcialmente:
   → Revisa flyway_schema_history: success = false
   → Haz el rollback manual de lo que se ejecutó parcialmente
   → Crea V1.2.1 para corregir y continuar
```

### ¿Dos desarrolladores crean la misma versión?

```bash
# Dev A: V1.3.0__add_promotions.sql  ← llegó primero al repo
# Dev B: V1.3.0__add_loyalty.sql     ← debe renombrar

# Dev B:
mv V1.3.0__add_loyalty.sql V1.3.1__add_loyalty.sql
git add .
git commit --amend --no-edit
git push --force-with-lease origin feature/loyalty
```

### ¿Puedo usar PL/pgSQL en las migraciones?

Sí, pero ten cuidado con el **punto y coma dentro de bloques DO $$**. Spring's `ScriptUtils` (usado en tests) no lo maneja bien. En Flyway en producción funciona correctamente.

```sql
-- Seguro en Flyway directo, problemático en ScriptUtils:
DO $$
BEGIN
    IF NOT EXISTS (...) THEN
        ALTER TABLE users ADD COLUMN ...;
    END IF;
END $$;
```

Para scripts de seed (`db/seed/`), usa SQL plano sin bloques PL/pgSQL.

---

## Comandos Útiles

### Ver Migraciones Aplicadas

```bash
# Conectar a PostgreSQL local
psql -U postgres -d luxestay

# Dentro de psql:
SELECT version, description, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

\q
```

### Listar Migraciones Existentes

```bash
# PowerShell
Get-ChildItem luxeStay-backend/src/main/resources/db/migration/ | Sort-Object Name

# Git Bash / WSL
ls luxeStay-backend/src/main/resources/db/migration/ | sort
```

### Arrancar el Backend

```bash
# Perfil dev (con BD local)
mvn spring-boot:run -pl luxeStay-backend -Dspring-boot.run.profiles=dev

# O desde el directorio del backend:
cd luxeStay-backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## Estado Actual de Migraciones

| Versión | Archivo | Descripción | Estado |
|---------|---------|-------------|--------|
| 1 | `V1__init_schema.sql` | Instala extensión pgcrypto | ✅ Aplicada |
| — | — | *(Siguientes versiones irán aquí)* | — |

> **Nota:** Las tablas actuales son gestionadas por JPA (`ddl-auto: create`), no por Flyway. La primera migración DDL real será `V1.1.0__create_full_schema.sql` cuando el esquema se estabilice.

---

## Recursos

- **Documentación oficial Flyway**: https://flywaydb.org/documentation/
- **Migraciones del proyecto**: `luxeStay-backend/src/main/resources/db/migration/`
- **Seed data**: `luxeStay-backend/src/main/resources/db/seed/seed_data.sql`

---

**Última actualización**: 2026-05-16
**Proyecto**: LuxeStay Backend
**Stack**: Spring Boot 3 · PostgreSQL · Flyway · JPA/Hibernate
