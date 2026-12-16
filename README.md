# Sistema de objetos perdidos de la UNS

Producto integrador de la Unidad III · Sistemas de Información II · Sección 2.

Aplicación web para que la comunidad universitaria consulte los objetos encontrados en el campus y el
personal de atención registre su devolución. Usa Spring Boot 3.5, JPA (Hibernate), Thymeleaf,
Spring Security y una base de datos H2 en archivo, por lo que los datos se conservan al reiniciar.

## Requisitos

- JDK 17 o superior (probado con JDK 21).
- Maven 3.9 o superior (o el IDE con soporte Maven: NetBeans, IntelliJ IDEA, Eclipse, VS Code).

## Ejecutar localmente

```bash
mvn spring-boot:run
```

O bien compilar y ejecutar el JAR:

```bash
mvn clean package
java -jar target/objetos-perdidos-uns-1.0.0.jar
```

Abrir http://localhost:8080. La primera vez se cargan 16 objetos ficticios en distintos lugares del campus, 5 de ellos ya devueltos, para que el panel muestre indicadores.
La base de datos queda en la carpeta `data/`. Para empezar desde cero, detener la aplicación y borrar `data/`.

## Cuentas ficticias del piloto

| Usuario     | Contraseña | Perfil                      | Puede hacer                                             |
|-------------|------------|-----------------------------|---------------------------------------------------------|
| (sin cuenta)| —          | Visitante                   | Solo ve la pantalla de ingreso y puede crear su cuenta  |
| estudiante  | uns2026    | Comunidad universitaria     | Ver y filtrar el catálogo. No registra ni devuelve      |
| operador1   | uns2026    | Personal de atención        | Registrar objetos, registrar devoluciones, ver historial|
| operador2   | uns2026    | Personal de atención        | Igual que operador1 (para la prueba de concurrencia)    |

Todo el sistema exige iniciar sesión. Cualquier persona puede crear su cuenta en `/registro`
(perfil comunidad universitaria). Las cuentas se guardan en la tabla `usuario` con la contraseña cifrada con BCrypt.

## Datos de prueba

Con `app.datos-prueba.cargar=true` y la base vacía se cargan unas 12 semanas de operación simulada
(semilla fija, siempre los mismos datos): unos 75 objetos hallados sobre todo de lunes a viernes,
registrados en horario de oficina, más de la mitad devueltos entre 1 y 10 días después, y 8 reportes
de pérdida de 4 estudiantes (`estudiante`, `lvasquez`, `mrojas`, `jcastillo`, clave `uns2026`; los tres últimos ficticios).

Los pabellones, aulas y auditorios se tomaron del programa público de la Semana Nacional de la Ciencia 2023 de la UNS.
"Biblioteca central", "Comedor universitario", "Laboratorio de cómputo" y "Losa deportiva" son nombres genéricos
no confirmados, y el formato del código del receptor es ilustrativo.

## Funciones principales

- **«¡Es mío!»**: el estudiante reclama un objeto describiendo señas; el personal las compara con un *detalle reservado* que no se publica y aprueba o rechaza. Al registrar la devolución la solicitud pasa a Entregada.
- **Foto del objeto** al registrarlo o desde su ficha (JPG/PNG hasta 5 MB; se guarda como JPEG sin metadatos).
- **Destino final**: tras 90 días sin reclamar (`app.custodia.dias-destino`) el personal puede marcarlo como Donado o Desechado; queda en el historial.
- **App instalable (PWA)**: se instala en el celular desde Chrome (Instalar app) o Safari (Agregar a inicio), abre a pantalla completa con su ícono y muestra una página propia sin conexión.
- **Mi perfil** (`/perfil`, desde la tarjeta de usuario): datos de la cuenta, cambio de contraseña y actividad propia.
- **Panel** con indicadores (disponibles, devueltos, tasa y tiempo medio de devolución), gráficos por categoría y lugar.
- **Catálogo** en tarjetas con búsqueda por texto, filtros por categoría y lugar, y orden. Marca los objetos nuevos y los que llevan más de 21 días sin reclamar (`app.custodia.dias-alerta`).
- **Ficha del objeto** con línea de tiempo: hallazgo, registro y devolución.
- **Reportes de pérdida**: la comunidad reporta lo que perdió y el sistema sugiere objetos parecidos con un puntaje de coincidencia.
- **Atención**: registrar objetos y devoluciones, historial exportable a CSV, seguimiento de reportes.

## Ejecutar las pruebas

```bash
mvn test
```

| Prueba | Clase | Qué verifica |
|---|---|---|
| P1 | PruebasMinimasTest | Registro con código único y estado Disponible |
| P2 | PruebasMinimasTest | Filtro del catálogo por categoría y por lugar |
| P3 | PruebasMinimasTest | Usuario sin permiso de atención: devolución rechazada, objeto sigue Disponible |
| P4 | PruebasMinimasTest | Dos operadores devuelven el mismo objeto a la vez: una sola devolución |
| P5 | ReinicioTest | Tras reiniciar, el historial conserva la devolución y el objeto sigue fuera del catálogo |
| P6 | PruebasMinimasTest | Segunda devolución secuencial rechazada |
| P7 | PruebasMinimasTest | Sin sesión no se accede al registro |
| P8 | PruebasMinimasTest | Sin sesión ninguna página es accesible: se redirige al ingreso |
| P9 | PruebasMinimasTest | Registro de cuenta: perfil comunidad, contraseña cifrada, sin duplicados, ingreso correcto |
| P10 | PruebasMinimasTest | Búsqueda en el catálogo por texto de la descripción o por código |
| P11 | PruebasMinimasTest | Indicadores del panel y ficha del objeto con su actividad |
| P12 | PruebasMinimasTest | Reporte de pérdida: coincidencias automáticas y privacidad del reporte |
| P13 | PruebasMinimasTest | Exportación del historial a CSV (solo personal, fórmulas neutralizadas) |
| P14 | PruebasMinimasTest | Orden del catálogo, marca de custodia larga y alerta en el panel |
| P15 | PruebasMinimasTest | Perfil propio: cambiar nombre y contraseña solo con la clave actual correcta |
| P16 | PruebasMinimasTest | «¡Es mío!»: solicitud con señas, privacidad, aprobación y paso a Entregada al registrar la devolución |
| P17 | PruebasMinimasTest | Foto del objeto: se normaliza a JPEG (máx. 1200 px) y se rechaza lo que no es imagen |
| P18 | PruebasMinimasTest | Destino final: donar/desechar solo tras 90 días; sale del catálogo y cierra solicitudes |
| P19 | PruebasMinimasTest | App instalable: manifest, service worker y página sin conexión accesibles sin sesión |

## Cómo se garantiza la devolución única

1. `ObjetoRepositorio.bloquearPorCodigo` lee el objeto con bloqueo pesimista (`SELECT ... FOR UPDATE`):
   el segundo operador espera a que termine la transacción del primero.
2. Al obtener el bloqueo, el servicio vuelve a comprobar el estado y lanza `ObjetoNoDisponibleException` si ya es «Devuelto».
3. Respaldo en la base de datos: restricción única `uk_devolucion_objeto` sobre `devolucion.objeto_id` y columna `@Version`.

## Estructura

```
src/main/java/pe/edu/uns/objetosperdidos
├── config/        Seguridad (perfiles) y datos de prueba
├── dominio/       Entidades JPA: ObjetoEncontrado, Devolucion, Categoria, EstadoObjeto
├── repositorio/   Repositorios Spring Data JPA
├── servicio/      Reglas de negocio, autorización y transacciones
└── web/           Controladores MVC
src/main/resources/templates   Vistas Thymeleaf
src/test/java                  Pruebas mínimas P1–P7
```

## Consola de base de datos

Con la aplicación en ejecución: http://localhost:8080/h2-console, JDBC URL `jdbc:h2:file:./data/objetosperdidos`, usuario `sa`, sin contraseña.
