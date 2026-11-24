# 🏭 WarehouseFlow - Inventory & Kardex Management API

RESTful API para la gestión integral de inventario en tiempo real y trazabilidad operativa de planta (Kardex), desarrollada con **Spring Boot 3**, **Java 21** y **PostgreSQL**.

El sistema modela la operativa real de un almacén industrial para controlar existencias de **Producto Terminado** (Mixes, Cremas), **Materias Primas** y **Material de Envase**, soportando ubicaciones dinámicas (incluidos palets mixtos o remontados con diferentes formatos) y auditoría inmutable de cada movimiento.

## 🚀 Características Principales

* **Arquitectura en capas:** Separación limpia entre Controladores, Servicios, Repositorios, Entidades JPA y objetos de transferencia (**DTOs**).
* **Soporte para Palets Mixtos / Remontados:** Gestión granular por referencia única (`SKU`) y formato de caja/unidad compartiendo una misma ubicación física (`location`).
* **Consultas avanzadas y clasificación jerárquica:**
    * Filtrado por macro-categoría (`FINISHED_GOOD`, `RAW_MATERIAL`, `PACKAGING`) y por familia de producto (`MIX`, `CREAM`, `BOXES`, `FLAVORS`, etc.).
    * Búsqueda libre insensible a mayúsculas/minúsculas por nombre o código `SKU`.
* **Trazabilidad de Movimientos (Kardex Inmutable):**
    * Registro auditado de entradas (`INBOUND`), salidas (`OUTBOUND`), regularizaciones (`ADJUSTMENT`) y mermas (`WASTE`) con stock previo, cantidad variada, stock resultante y motivo.
    * Operaciones atómicas mediante `@Transactional` con validación de stock negativo y actualización automática del estado del artículo (`AVAILABLE` / `DEPLETED`).
* **Gestión Global de Excepciones:** Respuestas de error estandarizadas (`400 Bad Request`) mediante `@RestControllerAdvice` para reglas de negocio, restricciones `@Valid` y payloads JSON inválidos.

## 🛠️ Stack Tecnológico

* **Lenguaje:** Java 21
* **Framework:** Spring Boot 3 (Web, Data JPA, Validation)
* **Persistencia:** Spring Data JPA / Hibernate
* **Base de Datos:** PostgreSQL
* **Utilidades:** Lombok, Maven, Docker

## 📋 Endpoints Principales

### Inventario (`/api/v1/inventory`)

| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/v1/inventory` | Listado completo del inventario registrado |
| `GET` | `/api/v1/inventory/{sku}` | Obtener el detalle de un artículo por su código `SKU` |
| `GET` | `/api/v1/inventory/search?query={texto}` | Búsqueda libre por coincidencia parcial en nombre o `SKU` |
| `GET` | `/api/v1/inventory/category/{category}` | Filtrar por macro-categoría (`FINISHED_GOOD`, `RAW_MATERIAL`, `PACKAGING`) |
| `GET` | `/api/v1/inventory/family/{subcategory}` | Filtrar por familia de producto (`MIX`, `CREAM`, `BOXES`, etc.) |
| `POST` | `/api/v1/inventory` | Crear una nueva referencia (genera entrada inicial en Kardex si stock > 0) |
| `PATCH` | `/api/v1/inventory/{sku}/stock?quantity={n}` | Realizar un ajuste directo de stock |

### Trazabilidad y Kardex (`/api/v1/inventory/.../movements`)

| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/v1/inventory/{sku}/movements` | Registrar un movimiento (`INBOUND`, `OUTBOUND`, `ADJUSTMENT`, `WASTE`) |
| `GET` | `/api/v1/inventory/{sku}/movements` | Consultar el historial completo de movimientos de una referencia |
| `GET` | `/api/v1/inventory/movements/recent` | Obtener los últimos 50 movimientos globales del almacén |

## 💻 Ejecución en Local

### Requisitos previos
* Java 21 instalado.
* Instancia de PostgreSQL corriendo en el puerto `5432` con la base de datos `warehouse_flow`.

1. **Clonar el repositorio:**
   ```bash
   git clone [https://github.com/Saul-3196/warehouse-flow.git](https://github.com/Saul-3196/warehouse-flow.git)
   cd warehouse-flow
   ```

2. **Configurar credenciales:**
   Verifica la conexión en `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/warehouse_flow
   spring.datasource.username=postgres
   spring.datasource.password=tu_password
   spring.jpa.hibernate.ddl-auto=update
   server.port=8081
   ```

3. **Arrancar la aplicación:**
   Ejecuta la clase principal `WarehouseFlowApplication.java` desde tu IDE o mediante terminal:
   ```bash
   ./mvnw spring-boot:run
   # O en Windows:
   ./mvnw.cmd spring-boot:run
   ```
   La API quedará escuchando en `http://localhost:8081/api/v1/inventory`.

## 🧪 Ejemplo de Uso (Registro de Movimiento)

**Petición (`POST /api/v1/inventory/PT-MIX-CHERRY-24/movements`):**
```json
{
  "type": "OUTBOUND",
  "quantity": 15,
  "reason": "Albarán salida #4092 - Cliente Norte"
}
```

**Respuesta (`201 Created`):**
```json
{
  "id": 2,
  "sku": "PT-MIX-CHERRY-24",
  "itemName": "Mix Cherry Sobres 9g (Caja 24 uds)",
  "type": "OUTBOUND",
  "quantity": 15.000,
  "unitOfMeasure": "BOX",
  "previousStock": 45.000,
  "newStock": 30.000,
  "reason": "Albarán salida #4092 - Cliente Norte",
  "createdAt": "2026-11-22T17:08:10.263029"
}
```

## 👤 Saúl Martínez

Desarrollado como proyecto de backend profesional para portafolio.