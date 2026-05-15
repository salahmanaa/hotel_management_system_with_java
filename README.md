# 🏨 Système de Gestion Hôtelière (Hotel Management System)

Un système complet de gestion hôtelière développé en Java, offrant à la fois une interface graphique intuitive (GUI) et une interface en ligne de commande (CLI). L'application s'appuie sur une base de données PostgreSQL robuste pour gérer les réservations, les chambres, les clients et les paiements.

## ✨ Fonctionnalités Principales

- **Gestion des Chambres** : Visualisation en temps réel de la disponibilité et du statut de toutes les chambres de l'hôtel.
- **Réservation de Chambres** : Système de réservation complet incluant la création de profils clients et le traitement des paiements.
- **Modification de Séjour** : Possibilité de transférer un client vers une autre chambre pendant son séjour.
- **Annulation** : Gestion simplifiée des annulations de réservations avec mise à jour immédiate de la disponibilité.
- **Suivi des Paiements** : Tableau de bord intégré pour suivre les statistiques des transactions (succès, échecs, volume total).
- **Double Interface** : Choix entre une interface graphique moderne et interactive (Java Swing) ou une interface console (CLI) selon les besoins.

## 🛠️ Technologies Utilisées

- **Langage** : Java 17
- **Base de Données** : PostgreSQL (Driver JDBC 42.6.0)
- **Gestionnaire de Dépendances** : Maven 3.11.0
- **Interface Graphique** : Java Swing / AWT

## 🚀 Guide d'Installation

### 1. Prérequis
- Java Development Kit (JDK) 17 ou supérieur
- Apache Maven
- PostgreSQL installé et en cours d'exécution

### 2. Configuration de la Base de Données

Ouvrez un terminal ou votre outil d'administration PostgreSQL (comme pgAdmin) et créez la base de données :

```sql
CREATE DATABASE hotel_db;
```

Ensuite, exécutez les scripts SQL fournis dans le dossier `database/` pour initialiser le schéma et les données :

```bash
# Structure principale (chambres, clients, réservations)
psql -U postgres -d hotel_db -f database/schema.sql 

# Structure des paiements
psql -U postgres -d hotel_db -f database/payment-schema.sql
```

> **⚠️ IMPORTANT :** 
> N'oubliez pas de configurer vos identifiants de connexion. Ouvrez le fichier `src/DatabaseConnection.java` et modifiez le mot de passe (`"votre_mot_de_passe"`) pour qu'il corresponde à celui de votre installation PostgreSQL locale.

### 3. Compilation du Projet

À la racine du projet (là où se trouve le fichier `pom.xml`), exécutez la commande Maven suivante pour nettoyer les anciens builds et compiler le code :

```bash
mvn clean compile
```

## 🎮 Exécution de l'Application

Le projet propose deux modes d'exécution configurés via Maven.

### Mode Interface Graphique (GUI)
Pour lancer l'application avec son interface visuelle complète (Mode par défaut) :
```bash
mvn exec:java
```
*Ou spécifiquement : `mvn exec:java@gui`*

### Mode Console (CLI)
Pour lancer l'application en mode texte dans votre terminal :
```bash
mvn exec:java@console
```

## 📂 Structure du Projet

```text
├── database/
│   ├── schema.sql              # Schéma SQL pour l'hôtel et les réservations
│   └── payment-schema.sql      # Schéma SQL pour le système de paiement
├── src/
│   ├── Main.java               # Point d'entrée de l'application console
│   ├── HotelManagementGUI.java # Point d'entrée de l'interface graphique (GUI)
│   ├── HotelDAO.java           # Gestion de l'accès aux données de l'hôtel
│   ├── PaymentDAO.java         # Gestion de l'accès aux données financières
│   ├── DatabaseConnection.java # Configuration de la connexion PostgreSQL
│   └── ...                     # Modèles de données (Room, Hotel, ClientTask, etc.)
├── pom.xml                     # Configuration Maven (dépendances et plugins)
└── README.md                   # Documentation du projet
```

## 🤝 Contribution

Les contributions, signalements de bugs et demandes de nouvelles fonctionnalités sont les bienvenus ! N'hésitez pas à proposer vos améliorations via des Pull Requests ou en ouvrant des Issues.

---

**Développé pour simplifier la gestion hôtelière au quotidien.** 🎉