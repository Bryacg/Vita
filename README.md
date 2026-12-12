# 🎮 VitaGame

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84.svg)](https://developer.android.com/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Room](https://img.shields.io/badge/Room-2.6.1-orange.svg)](https://developer.android.com/training/data-storage/room)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

> **Educación sobre hábitos alimentarios saludables mediante gamificación.**
> Registra tus comidas, completa retos generados con IA, juega minijuegos y sube de nivel.

VitaGame es una aplicación Android nativa desarrollada como **trabajo de titulación (Propuesta
Tecnológica)** en la Facultad de Ciencias Informáticas de la Universidad Técnica de Manabí. Combina
seguimiento nutricional, retos diarios y semanales, un chatbot nutricional y minijuegos hechos en
Godot, con un sistema de XP, niveles, rachas y logros que refuerza la motivación del usuario.

---

## 📑 Tabla de contenidos

1. [¿Cómo funciona?](#-cómo-funciona)
2. [Características](#-características)
3. [Sistema de gamificación](#-sistema-de-gamificación)
4. [Arquitectura](#️-arquitectura)
5. [Modelo de datos](#-modelo-de-datos)
6. [Integración con Godot](#-integración-con-godot)
7. [Sincronización en la nube](#️-sincronización-en-la-nube)
8. [Tecnologías](#-tecnologías)
9. [Configuración del proyecto](#️-configuración-del-proyecto)
10. [Estructura del proyecto](#-estructura-del-proyecto)
11. [Limitaciones conocidas y roadmap](#-limitaciones-conocidas-y-roadmap)
12. [Licencia](#-licencia)

---

## 🔍 ¿Cómo funciona?

El usuario recorre este ciclo, y cada acción alimenta el mismo contador de XP:

```mermaid
flowchart LR
    A[Inicio de sesión<br/>Email o Google] --> B[Perfil biométrico<br/>peso, altura, edad]
    B --> C[Home]
    C --> D[Registrar comida<br/>texto o voz]
    C --> E[Retos diarios<br/>y semanales]
    C --> F[Minijuegos Godot]
    D -->|+3 a +20 XP| G[(XP total<br/>Room)]
    E -->|+80 XP al completar| G
    F -->|+170 XP| G
    G --> H[Nivel, racha<br/>y logros]
    H --> I[Pantalla Progreso<br/>gráficos e IMC]
```

**Paso a paso:**

1. **Acceso.** El usuario acepta los términos de protección de datos e inicia sesión con
   correo/contraseña o con Google (Credential Manager + Firebase Auth). Al entrar, la app intenta *
   *restaurar su respaldo desde la nube** (máximo 5 segundos de espera). Si es su primera vez, se le
   lleva a completar el perfil biométrico.
2. **Registro de comidas.** Escribe o dicta lo que comió. La IA (Gemini) estima las calorías y un
   clasificador local asigna una categoría nutricional (*Muy saludable, Saludable, Regular, Poco
   sano*). Según la categoría se suma XP.
3. **Retos.** Al abrir la pantalla de Retos, la app genera con Gemini 4 retos diarios para ese día
   y, los lunes, 4 retos semanales. Cada toque en el botón avanza el reto en 1; mantener presionado
   lo completa al instante.
4. **Minijuegos.** Los juegos están hechos en Godot y se instalan como APK independientes. La app
   verifica que estén instalados antes de otorgar XP y abrirlos.
5. **Progreso.** Cada vez que se gana XP se actualiza el registro del día, se recalcula la racha, se
   sincroniza el XP total y el nivel del usuario, y la UI se actualiza automáticamente (Room +
   Flow).
6. **Chatbot.** Un botón flotante abre el "Chef IA", que responde usando el contexto del usuario (
   nivel, biometría, gustos y alergias).
7. **Recordatorios.** WorkManager programa notificaciones de hidratación y caminata a la hora que el
   usuario configure en su perfil.
8. **Respaldo en la nube.** Cada vez que la app pasa a segundo plano (`onStop`) se programa un
   `SyncWorker` que sube todos los datos del usuario a Cloud Firestore. Al cerrar sesión se respalda
   primero y solo entonces se borran los datos locales; al volver a iniciar sesión (incluso en otro
   dispositivo) se restauran. Ver [Sincronización en la nube](#️-sincronización-en-la-nube).

---

## 📱 Características

### 🏠 Home
- Cabecera con nombre, nivel, XP total y racha.
- Formulario de registro de alimentos con **dictado por voz** (`es-EC`) y estimación de calorías con
  IA.
- Banner de feedback tras registrar una comida (categoría y XP ganada).
- Lista de comidas del día con total de kcal y opción de eliminar.
- "Reto del día": prioriza el reto que ya tiene avance.

### 🎯 Retos
- **Diarios:** 4 retos generados por IA cada día. Vencen a las 23:59:59.
- **Semanales:** 4 retos generados **solo los lunes**. Vencen el domingo a las 23:59:59.
- Estados: `ACTIVO` → `PROGRESSO` → `COMPLETED` o `EXPIRED`.
- Los retos vencidos se marcan como expirados automáticamente al abrir la pantalla.

### 🎮 Minijuegos (Godot)
- **Atrapa Saludable** (`com.example.atrapasalud`)
- **Nutri Defensores** (`com.example.velocidad`)
- Si el juego no está instalado **no se otorga XP** y se muestra un error.

### 🤖 Chef IA
- Chat con burbujas, historial guardado en Room.
- Cada mensaje se enriquece con un prompt que incluye nombre, nivel, peso, altura, edad, género,
  alimentos que gustan/disgustan y **alergias** (el bot tiene prohibido sugerirlas).

### 📊 Progreso
- Tarjetas de nivel, XP, comidas registradas y logros.
- Indicador de **IMC** con categorías.
- Gráfico de barras de **XP de los últimos 7 días**.
- Gráfico de líneas de **calorías de los últimos 7 días**.

### 👤 Perfil
- Datos biométricos editables.
- Preferencias alimentarias: *Gusta, Disgusta, Alérgico*.
- Colección de logros.
- Recordatorios configurables de **agua** (por defecto 09:00) y **caminata** (por defecto 17:30).
- Cierre de sesión: **primero respalda en la nube** y solo si el respaldo funciona borra los datos
  locales (si falla, muestra un error y no borra nada).

---

## 🎯 Sistema de gamificación

Todas las constantes viven en `domain/model/GameConfig.kt`.

### Economía de XP

| Acción                       | XP   |
|------------------------------|------|
| Comida *Muy saludable*       | +20  |
| Comida *Saludable*           | +15  |
| Comida *Regular*             | +8   |
| Comida *Poco sana*           | +3   |
| Comida que supera 700 kcal   | +2   |
| Completar un reto            | +80  |
| Abrir un minijuego instalado | +170 |

### Clasificación nutricional

`NutritionClassifier` decide la categoría en este orden:

1. **Límite calórico:** si la ingesta es ≥ 700 kcal, se fuerza a *Poco sano* (puntaje 20).
2. **Palabras clave:** busca coincidencias en diccionarios (frutas y verduras, proteínas magras,
   harinas, ultraprocesados).
3. **Respaldo por calorías:** ≤150 *Muy saludable*, ≤300 *Saludable*, ≤500 *Regular*, más *Poco
   sano*.

| Categoría     | `healthyScore` |
|---------------|----------------|
| Muy saludable | 90             |
| Saludable     | 70             |
| Regular       | 50             |
| Poco sano     | 20             |

### Niveles

El nivel se calcula por **rangos fijos de XP total** (`LevelCalculator`):

| Nivel | Título         | XP            |
|-------|----------------|---------------|
| 1     | Aprendiz       | 0 – 500       |
| 2     | Explorador     | 501 – 1 500   |
| 3     | Entusiasta     | 1 501 – 3 000 |
| 4     | Especialista   | 3 001 – 5 000 |
| 5     | Nutri-Guerrero | 5 001 – 7 500 |
| 6     | Maestro        | 7 501+        |

### Rachas

Al ganar XP por primera vez en el día:
- Si existe registro de **ayer**, la racha es `racha de ayer + 1`.
- Si no existe, la racha **vuelve a 1**.

### Logros

Se **evalúan en tiempo real** a partir del estado del usuario (`AchievementRules`):

| Logro              | Condición                                   |
|--------------------|---------------------------------------------|
| Nivel Principiante | Alcanzar el nivel 2                         |
| Maestro Gourmet    | Registrar 3 o más preferencias alimentarias |
| Perfil Completo    | Registrar peso en el perfil biométrico      |
| Racha de Agua      | Activar el recordatorio de hidratación      |

### Flujo de XP

```mermaid
sequenceDiagram
    participant UI as Pantalla
    participant VM as ViewModel
    participant UC as AgregarXpUseCase
    participant P as ProgresoRepository
    participant U as UserRepository
    UI->>VM: acción (comida, reto, juego)
    VM->>UC: invoke(uid, xp)
    UC->>P: ¿existe registro de hoy?
    alt Día nuevo
        UC->>P: insertar registro (xp, racha, nivel)
    else Ya existe
        UC->>P: sumar XP al registro de hoy
    end
    UC->>P: getTotalXpDeSiempre()
    UC->>U: updateUserXpAndLevel(total, nivel)
    U-->>UI: Flow actualiza Home y Perfil
```

---

## 🏗️ Arquitectura

**Clean Architecture + MVVM** con inyección de dependencias (Hilt) y un enfoque **offline-first**:
Room es la fuente de verdad local.

```mermaid
flowchart TB
    subgraph UI[ui/ — Presentación]
        S[Screens + Composables]
        VM[ViewModels<br/>StateFlow]
    end
    subgraph D[domain/ — Negocio puro]
        UC[Use Cases]
        M[Models]
        RI[Repository interfaces]
    end
    subgraph DA[data/ — Datos]
        RP[Repository impl]
        L[(Room<br/>DAOs + Entities)]
        R[Remote:<br/>Firebase Auth, Firestore, Gemini]
        MP[Mappers]
    end
    S --> VM --> UC --> RI
    RP -.implementa.-> RI
    RP --> L
    RP --> R
    RP --> MP
```

| Capa       | Responsabilidad                                                                                                                 |
|------------|---------------------------------------------------------------------------------------------------------------------------------|
| **UI**     | Composables sin lógica de negocio. Cada pantalla tiene su `ViewModel` con un `StateFlow<UiState>`.                              |
| **Domain** | Modelos, interfaces de repositorio y casos de uso. No depende de Android (salvo casos puntuales).                               |
| **Data**   | Implementaciones de repositorios, DAOs de Room, fuentes remotas (Firebase Auth, Firestore y Gemini) y mappers `Entity ↔ Model`. |
| **DI**     | Módulos Hilt: `AuthModule`, `DatabaseModule`, `NetworkModule`, `RepositoryModule`, `WorkMarkerModule`.                          |
| **Work**   | Workers de WorkManager: recordatorios (`HydrationReminderWorker`, `WalkReminderWorker`) y respaldo en la nube (`SyncWorker`).   |

**Reactividad:** `UserDao.getUserStream()` y `ProgressDao.getProgresoStream()` devuelven `Flow`.
Home y Progreso se suscriben con `combine(...)`, así que al ganar XP la pantalla se actualiza sola.

---

## 🗄️ Modelo de datos

Base de datos Room `vita_database`, **versión 2** (migración `MIGRATION_1_2` agrega `chat_message`).

```mermaid
erDiagram
    users ||--o| profile : tiene
    users ||--o{ progress : registra
    users ||--o{ meal : consume
    users ||--o{ challenge : recibe
    users ||--o{ achievement : desbloquea
    users ||--o{ game_result : juega
    users ||--o{ food_preference : define
    food ||--o{ food_preference : referencia

    users {
        string idUsuario PK
        string email
        string name
        string lastName
        int currentLevel
        int currentXp
    }
    profile {
        long id PK
        string userId FK
        float height
        float weight
        int age
        string gender
    }
    progress {
        long id PK
        string userId FK
        int level
        int xp
        float weight
        float bmi
        long date
        int streakDays
    }
    meal {
        long id PK
        string userId FK
        string name
        int calories
        int healthyScore
        long date
    }
    challenge {
        long id PK
        string userId FK
        string name
        string type
        int targetValue
        int currentValue
        string status
        long deadline
    }
    food_preference {
        long id PK
        string userId FK
        long foodId FK
        string preferenceType
    }
    food {
        long id PK
        string name
        string category
    }
    achievement {
        long id PK
        string userId FK
        string name
        boolean unlocked
    }
    game_result {
        long id PK
        string userId FK
        string name
        int xpEarned
        long date
    }
```

> `chat_message` (`id`, `userId`, `sender`, `content`, `timestamp`) no tiene clave foránea.

**Decisiones de diseño:**

- `progress` guarda **un registro por día** (fecha a las 00:00). El XP total se obtiene con
  `SUM(xp)` y se copia a `users.currentXp` para que Home cargue sin recalcular.
- El IMC se guarda ya calculado (desnormalización) para no recalcularlo al graficar.
- Todas las tablas hijas usan `ForeignKey.CASCADE` hacia `users`.
- Las preferencias alimentarias se leen con un `JOIN` (`PreferenceConAlimento`) para evitar el
  problema N+1.

---

## 🎮 Integración con Godot

Los minijuegos son **proyectos Godot exportados como APK independientes**. Vita los lanza por
*package name*:

1. `GameViewModel.solicitarAbrirJuego(packageName)` comprueba con `getLaunchIntentForPackage` que el
   juego existe.
2. Si **no** está instalado → muestra el error y **no otorga XP**.
3. Si está instalado → guarda un `GameResult`, suma `+170 XP` y emite el evento de navegación.
4. `GameScreen` abre el juego con `ActivityResultContracts.StartActivityForResult`.

Los paquetes deben declararse en `<queries>` del `AndroidManifest.xml` (visibilidad de paquetes en
Android 11+). **Si agregas un juego nuevo, añade su paquete ahí.**

**Decisión de diseño: XP anticipada y desacoplada.** La comunicación entre apps (JNI /
`BroadcastReceiver`) resultó poco fiable en dispositivos con gestión agresiva de procesos en segundo
plano (notablemente MIUI), por lo que la XP no depende del resultado que devuelva el juego. Los
scripts de Godot (`godot/GODOT_ATRAPA.gd`) aún envían `GANASTE` / `PERDISTE` por broadcast con la
acción `com.example.vita.GAME_RESULT`, pero la app **no usa ese resultado para dar XP** (
ver [roadmap](#-limitaciones-conocidas-y-roadmap)).

---

## ☁️ Sincronización en la nube

VitaGame es **offline-first**: Room es la fuente de verdad y Cloud Firestore funciona como *
*respaldo y restauración** de los datos del usuario (`SyncRepositoryImpl`, expuesto por la interfaz
`SyncRepository`).

### Estructura en Firestore

```
users/{uid}                      ← documento raíz
 ├─ usuario        (fila de la tabla users)
 ├─ recordatorios  (preferencias de agua y caminata)
 └─ actualizado    (timestamp del último respaldo completo)
users/{uid}/profile/{id}
users/{uid}/progress/{id}
users/{uid}/meal/{id}
users/{uid}/achievement/{id}
users/{uid}/challenge/{id}
users/{uid}/game_result/{id}
users/{uid}/chat_message/{id}
users/{uid}/food/{id}
users/{uid}/food_preference/{id}
```

### Cuándo se sincroniza

| Momento                          | Qué ocurre                                                                                                                                                                             |
|----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Iniciar sesión / registrarse** | `ObtenerSesionUseCase` llama a `restaurar(uid)` con un tope de 5 s. Si no hay internet se continúa sin bloquear al usuario.                                                            |
| **Abrir Home**                   | `ObtenerOCrearProgresoUseCase` vuelve a intentar `restaurar(uid)` para asegurar que el usuario existe en Room antes de crear registros (evita el error de FK `SQLITE 787`).            |
| **Salir de la app**              | `MainActivity.onStop()` encola `SyncWorker` (WorkManager, requiere red). El worker ejecuta `restaurar` y luego `respaldar`; si falla, reintenta.                                       |
| **Cerrar sesión**                | `SignOutUseCase` hace `restaurar` + `respaldar` con un tope de 20 s. Solo si tienen éxito se cierra la sesión, se borran los datos locales y se olvida el indicador de sincronización. |

### Reglas de seguridad de los datos

```mermaid
flowchart TD
    A[restaurar uid] --> B{¿Ya sincronizado<br/>en este dispositivo?}
    B -->|Sí| Z[No hace nada]
    B -->|No| C[Lee la nube<br/>Source.SERVER]
    C -->|Sin internet| X[Falla: no marca como sincronizado]
    C --> D{¿Existe respaldo?}
    D -->|No| F[Marca dispositivo como sincronizado]
    D -->|Sí| E[Descarga TODO antes<br/>de tocar Room]
    E --> G[Reemplaza en una sola<br/>transacción de Room]
    G --> H[Restaura recordatorios<br/>y reprograma WorkManager]
    H --> F
```

- **Nunca respalda antes de restaurar.** `respaldar` exige que el dispositivo ya esté marcado como
  sincronizado (`sync_prefs`); si no, lanza un error. Así un dispositivo nuevo y vacío no puede
  sobrescribir el respaldo existente.
- **Lectura desde el servidor.** Se usa `Source.SERVER` para que la falta de internet produzca un
  error y no se interprete como "no hay respaldo".
- **Foto consistente.** El respaldo lee todas las tablas dentro de una transacción de Room.
- **Espejo exacto.** Por cada tabla se borran en la nube los documentos que ya no existen localmente
  y se escriben los locales, en lotes de 400 operaciones (el límite de Firestore es 500).
- **Documento raíz al final.** Se escribe en último lugar: su presencia indica un respaldo completo.
- **Alimentos.** Al restaurar no se reutilizan los `id` antiguos de `food`: se busca por nombre o se
  inserta uno nuevo y se reasignan los `foodId` de `food_preference`.
- **Exclusión mutua.** Un `Mutex` evita que `restaurar` y `respaldar` se ejecuten a la vez.
- **Sin contraseñas.** Solo se sube la fila de `users` (sin credenciales; la autenticación la
  gestiona Firebase Auth).

> ⚠️ **Reglas de Firestore:** configura las reglas para que cada usuario solo acceda a su propio
> árbol:
>
> ```
> rules_version = '2';
> service cloud.firestore {
>   match /databases/{database}/documents {
>     match /users/{uid}/{document=**} {
>       allow read, write: if request.auth != null && request.auth.uid == uid;
>     }
>   }
> }
> ```

---

## 🚀 Tecnologías

| Área                    | Tecnología                                                   |
|-------------------------|--------------------------------------------------------------|
| Lenguaje                | Kotlin 2.0.21                                                |
| UI                      | Jetpack Compose + Material 3 (BOM 2025.04.01)                |
| Navegación              | Navigation Compose (rutas `String` en `Routes.kt`)           |
| DI                      | Hilt 2.52                                                    |
| Persistencia            | Room 2.6.1 (KSP)                                             |
| Asincronía              | Coroutines + Flow                                            |
| Autenticación           | Firebase Auth + Credential Manager (Google ID)               |
| Nube                    | Cloud Firestore (respaldo y restauración)                    |
| IA                      | Google Generative AI SDK 0.9.0 (Gemini)                      |
| Tareas en segundo plano | WorkManager 2.10.0                                           |
| Gráficos                | Canvas propio + Vico `2.0.0-alpha.28` (dependencia incluida) |
| Red                     | Retrofit 2.11.0 + OkHttp 4.12.0                              |
| Juegos                  | Godot Engine (APK independientes) + `godot_lib.aar`          |
| SDK                     | `minSdk 24`, `targetSdk 35`, `compileSdk 35`, JDK 17         |

---

## 🛠️ Configuración del proyecto

### Requisitos
- Android Studio reciente (con soporte para Kotlin 2.0 y AGP 8.7)
- JDK 17
- Proyecto de Firebase con Authentication habilitado (Email/Password y Google)
- Claves de API de Gemini (Google AI Studio)

### 1. Clonar
```bash
git clone https://github.com/tu-usuario/vitagame.git
cd vitagame
```

### 2. Firebase
1. Crea un proyecto en [Firebase Console](https://console.firebase.google.com/).
2. Registra la app Android con el package `com.example.vita`.
3. Agrega el **SHA-1** de tu keystore de debug (sin él, Google Sign-In falla).
4. Descarga `google-services.json` y colócalo en `app/`.
5. Habilita **Authentication → Email/Password y Google**.
6. Crea la base de datos de **Cloud Firestore** y publica
   las [reglas de seguridad](#️-sincronización-en-la-nube) para que cada usuario acceda solo a sus
   datos.
7. Copia el *Web client ID* en `FirebaseAuthDataSource.WEB_CLIENT_ID`.

### 3. `local.properties`
Crea (o edita) `local.properties` en la raíz:

```properties
# Modelo de Gemini a usar (ej. gemini-1.5-flash)
modelName=TU_MODELO

# Claves de API (Google AI Studio). Se usan dos para separar cuotas.
apiChatb=TU_API_KEY_CHATBOT
apiRetos=TU_API_KEY_RETOS
```

`app/build.gradle.kts` las lee y las expone como `BuildConfig.MODEL_NAME`, `BuildConfig.API_CHAT` y
`BuildConfig.API_RETOS`.

| Clave      | La usa                               |
|------------|--------------------------------------|
| `apiChatb` | Chatbot **y** estimación de calorías |
| `apiRetos` | Generación de retos                  |

### 4. Minijuegos (opcional)
Instala en el dispositivo los APK de Godot:
- `com.example.atrapasalud`
- `com.example.velocidad`

Sin ellos la app funciona, pero los juegos mostrarán "no está instalado".

### 5. Compilar
```bash
./gradlew assembleDebug      # genera el APK
./gradlew installDebug       # instala en el dispositivo conectado
```

> ⚠️ **Nunca subas** `local.properties` ni `google-services.json` a un repositorio público. Verifica
> que estén en `.gitignore`.

---

## 📂 Estructura del proyecto

```
app/src/main/java/com/example/vita/
├── core/                    DateTimeUtils (inicio/fin de día, semana, rachas)
├── data/
│   ├── local/
│   │   ├── dao/             UserDao, ProfileDao, ProgressDao, MealDao, FoodDao,
│   │   │                    FoodPreferenceDao, ChallengeDao, ArchivementDao,
│   │   │                    GameDao, ChatMessageDao
│   │   ├── db/              AppDatabase, Migrations
│   │   ├── entities/        Entidades Room + PreferenceConAlimento
│   │   └── datasource/      GodotGameDataSource
│   ├── mapper/              Entity ↔ Domain
│   ├── remote/
│   │   ├── firebase/        FirebaseAuthDataSource
│   │   ├── gemini/          GeminiRetosDataSource, GeminiCaloriasDataSource
│   │   └── godot/           GodotVitaPlugin, GameResultReceiver
│   └── repository/          Implementaciones de repositorios (incl. SyncRepositoryImpl)
├── di/                      Módulos Hilt
├── domain/
│   ├── model/               User, Progress, Meal, Challenger, GameConfig,
│   │                        LevelCalculator, NutritionClassifier…
│   ├── repository/          Interfaces
│   └── usecase/             auth, chat, comida, progreso, retos,
│                            achievement, juegos, perfil, godot
├── ui/
│   ├── components/          Cards, hero headers, formularios
│   ├── charts/              BmiIndicator, WeeklyXpChart, WeeklyCaloriesLineChart
│   ├── navigation/          Routes, AppNavigation
│   ├── screens/             Login, CreateAcount, Home, Retos, Game,
│   │                        Progress, Profile, ChatBot
│   └── theme/               Color, Theme, Type
└── work/                    ReminderScheduler, HydrationReminderWorker,
                             WalkReminderWorker, SyncWorker
godot/                       Scripts y manifest de los minijuegos
```

---

## ⚠️ Limitaciones conocidas y roadmap

**Estado actual**

- El XP de minijuegos se otorga **al abrir** el juego, no al ganarlo. El resultado (`GANASTE`/
  `PERDISTE`) que envía Godot aún no se procesa.
- Se puede repetir "Jugar ahora" para sumar XP sin límite.
- Los retos semanales usan `+80 XP` al completarse; `GameConfig.XP_RETO_SEMANAL` (400) todavía no se
  aplica.
- El respaldo en la nube es un **espejo completo** (la última copia sube y reemplaza a la anterior);
  no hay fusión de cambios si se usa la misma cuenta en dos dispositivos a la vez.
- Restaurar y respaldar requieren internet; sin conexión la app funciona con los datos locales y
  reintenta después.
- El chatbot, la estimación de calorías y la generación de retos requieren conexión a internet.
- El registro de comidas depende de lo que el usuario declare (sesgo de autodeclaración).

**Próximos pasos**

- [ ] Dar XP solo cuando el minijuego devuelva `GANASTE` (registrar `GameResultReceiver` y procesar
  el resultado).
- [ ] Límite diario o *cooldown* de XP por minijuego.
- [ ] Aplicar `XP_RETO_SEMANAL` a los retos semanales.
- [ ] Resolución de conflictos en la sincronización (fusión por fecha de modificación en lugar de
  espejo completo).
- [ ] Reglas de Firestore versionadas en el repositorio.
- [ ] Pruebas unitarias de casos de uso (`AgregarXpUseCase`, `NutritionClassifier`).
- [ ] Reconocimiento visual de alimentos para reducir el error de registro manual.

---

## 📄 Licencia

Distribuido bajo la licencia **Apache 2.0**. Consulta el archivo `LICENSE` para más información.

```
Copyright 2025-2026 VitaGame Team
```

---

<p align="center">
  <strong>💚 Hecho para promover hábitos alimentarios saludables</strong>
</p>