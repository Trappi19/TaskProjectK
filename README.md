# TaskProject — Application Android (Kotlin)

Application mobile Android du projet TaskProject, version Kotlin/Jetpack Compose de l'application web de gestion de tâches (style Trello).

## Stack technique

- **Langage** : Kotlin
- **UI** : Jetpack Compose + Material Design 3 (thème dark gold)
- **Base de données** : MariaDB via JDBC direct (`mariadb-java-client 3.4.1`)
- **Architecture** : MVVM (ViewModel + StateFlow)
- **Navigation** : Navigation Compose
- **Session** : EncryptedSharedPreferences
- **Notifications** : WorkManager (local uniquement)
- **Auth** : BCrypt (implémentation inline)

## Configuration de la base de données

Copier et remplir le fichier de config :

```
cp app/src/main/java/com/example/taskproject/data/db/DatabaseConfig.kt.example \
   app/src/main/java/com/example/taskproject/data/db/DatabaseConfig.kt
```

Puis remplir les constantes dans `DatabaseConfig.kt` :

```kotlin
object DatabaseConfig {
    const val HOST = "192.168.x.x"   // IP de ta Freebox / serveur MariaDB
    const val PORT = 3306
    const val DATABASE = "taskproject"
    const val USER = "sevan"
    const val PASSWORD = "rootroot"
}
```

> `DatabaseConfig.kt` est dans le `.gitignore` — ne jamais le commiter.

## Prérequis

- Android Studio Hedgehog ou supérieur
- minSdk 31 (Android 12)
- Accès réseau à la base MariaDB (même réseau local ou VPN)
- MariaDB avec le schéma du projet web TaskProject existant

## Fonctionnalités

- **Auth** : Connexion / inscription avec BCrypt
- **Projets** : Création, archivage, couleurs personnalisées
- **Kanban** : Colonnes personnalisées, tickets avec drag-and-drop, filtres (priorité, statut, assigné)
- **Tickets** : Statut, priorité, date d'échéance, récurrence, labels, sous-tâches, commentaires, rappels
- **Dashboard** : Stats par statut/priorité, progression des projets, activité récente
- **Calendrier** : Vue mensuelle avec tickets par jour d'échéance
- **Tâches personnelles** : Gestion indépendante des projets, groupées par priorité
- **Notifications** : Centre de notifications avec marquage lu/tout lu
- **Recherche** : Recherche globale tickets + projets avec debounce 300ms
- **Profil** : Modification du profil et changement de mot de passe
- **Administration** : Gestion des utilisateurs (toggle admin, suppression)

## Structure du projet

```
app/src/main/java/com/example/taskproject/
├── data/
│   ├── db/          # DatabaseHelper, DAOs, BCrypt
│   └── model/       # Data classes (Ticket, Project, User, …)
├── ui/
│   ├── components/  # Composants réutilisables
│   ├── navigation/  # NavGraph + Navigation Compose
│   ├── screens/     # Écrans (kanban, dashboard, calendar, …)
│   └── theme/       # Couleurs, typographie
├── util/            # DateUtils, SessionManager
├── viewmodel/       # ViewModels (Auth, Kanban, Dashboard, …)
└── workers/         # ReminderWorker (WorkManager)
```

## Lancer l'application

1. Cloner le dépôt
2. Configurer `DatabaseConfig.kt` (voir ci-dessus)
3. Ouvrir dans Android Studio
4. S'assurer que le téléphone/émulateur a accès à la base MariaDB
5. Build & Run
