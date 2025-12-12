# 📋 ANALYSE DU TP - CI/CD avec Jenkins pour RentHub Backend

## 🎯 OBJECTIF GLOBAL DU TP

Mettre en place un **pipeline CI/CD (Intégration Continue / Déploiement Continu)** pour automatiser :
- La compilation du projet Spring Boot
- L'exécution des tests
- La création d'une image Docker
- Le déploiement automatique dans un conteneur
- Le déclenchement automatique à chaque push sur GitHub

---

## 📦 PARTIE A : Installation et Configuration de Jenkins

### **Tâche 1-2 : Installation de Jenkins**
**Besoins :**
- Télécharger et installer Jenkins sur Windows
- Accéder au Dashboard via `http://localhost:8080`
- Terminer la configuration initiale (mot de passe admin, plugins)

**État actuel :** ✅ À faire (installation requise)

---

## 🔧 PARTIE B : Configuration de Maven dans Jenkins

### **Tâche 3-4 : Ajouter Maven comme outil**
**Besoins :**
- Configurer Maven dans Jenkins (version 3.9.6)
- Nommer l'installation "maven" (important pour le pipeline)
- Activer l'installation automatique

**État actuel :** 
- ✅ Projet utilise Maven (pom.xml présent)
- ✅ Java 17 configuré
- ⚠️ Maven doit être configuré dans Jenkins

---

## 🚀 PARTIE C : Préparation du Projet

### **Tâche 5 : Tester le projet localement**
**Besoins :**
- Vérifier que `mvn clean install` fonctionne
- S'assurer que les tests passent

**État actuel :**
- ✅ Projet Maven configuré
- ✅ Tests présents dans `src/test/`
- ⚠️ À vérifier : exécuter `mvn clean install` pour confirmer

### **Tâche 6 : Publier sur GitHub**
**Besoins :**
- Créer un dépôt GitHub personnel
- Pousser le code vers ce dépôt

**État actuel :**
- ⚠️ À faire : créer le dépôt et pousser le code

---

## 🔄 PARTIE D : Création du Pipeline Jenkins

### **Tâche 7-8 : Créer et configurer le Pipeline**
**Besoins :**
- Créer un job de type "Pipeline"
- Configurer le webhook GitHub
- Écrire le script Pipeline avec 4 étapes :
  1. **Git Clone** : Récupérer le code depuis GitHub
  2. **Build** : Exécuter `mvn clean install`
  3. **Create Docker Image** : Construire l'image Docker
  4. **Run** : Lancer le conteneur

**État actuel :**
- ❌ **Dockerfile manquant** (à créer)
- ✅ Projet Spring Boot prêt
- ✅ Port de l'application : 8080 (défini dans `application.yml`)

**Adaptations nécessaires pour RentHub :**
1. **Créer un Dockerfile** pour l'application Spring Boot
2. **Adapter le script Pipeline** :
   - URL du dépôt GitHub personnel
   - Nom de l'image Docker (ex: `votre-username/renthub-backend`)
   - Port de mapping (ex: `8585:8080` au lieu de `8585:8282`)
   - Gestion des dépendances (PostgreSQL, Keycloak, RabbitMQ)

---

## 🌐 PARTIE E : Test du Pipeline

### **Tâche 9 : Lancer un build manuel**
**Besoins :**
- Tester le pipeline manuellement
- Observer les étapes dans la Stage View
- Vérifier que le conteneur démarre correctement

**Points d'attention :**
- Le conteneur nécessite PostgreSQL, Keycloak, RabbitMQ
- Il faudra peut-être adapter le Dockerfile pour inclure ces dépendances ou utiliser docker-compose

---

## 🔗 PARTIE F : Automatisation avec ngrok et Webhook

### **Tâche 10-13 : Configuration de ngrok**
**Besoins :**
- Installer ngrok
- Créer un compte et récupérer l'authtoken
- Exposer Jenkins via un tunnel HTTPS public
- Obtenir une URL publique (ex: `https://xxxx-xxx-xxx-xxx.ngrok-free.app`)

**État actuel :** ⚠️ À faire

### **Tâche 14 : Créer le webhook GitHub**
**Besoins :**
- Configurer le webhook dans GitHub
- URL : `https://<url-ngrok>/github-webhook/`
- Événement : "Just the push event"

**État actuel :** ⚠️ À faire

### **Tâche 15-16 : Configuration GitHub dans Jenkins**
**Besoins :**
- Installer le plugin "GitHub Integration"
- Configurer l'URL Jenkins publiée (URL ngrok)

**État actuel :** ⚠️ À faire

### **Tâche 17-18 : Test du déclenchement automatique**
**Besoins :**
- Modifier le code (ex: un contrôleur)
- Pousser vers GitHub
- Vérifier que le build se déclenche automatiquement

**Adaptation pour RentHub :**
- Modifier un endpoint existant (ex: dans `VehicleController`, `ClientController`, etc.)
- Tester le déclenchement automatique

---

## ⚠️ POINTS CRITIQUES À RÉSOUDRE

### 1. **Dockerfile manquant** ❌
**Problème :** Le projet n'a pas de Dockerfile pour créer l'image Docker.

**Solution nécessaire :**
- Créer un Dockerfile multi-stage pour optimiser la taille
- Utiliser une image Java 17
- Copier le JAR généré par Maven
- Exposer le port 8080

### 2. **Dépendances externes** ⚠️
**Problème :** L'application nécessite :
- PostgreSQL (port 5432)
- Keycloak (port 8081)
- RabbitMQ (port 5672)

**Solutions possibles :**
- **Option A** : Utiliser docker-compose dans le pipeline (plus complexe)
- **Option B** : Créer une image Docker qui inclut tout (non recommandé)
- **Option C** : Adapter le pipeline pour lancer docker-compose au lieu d'un simple conteneur
- **Option D** : Utiliser des variables d'environnement pour pointer vers des services externes

### 3. **Configuration de l'application** ⚠️
**Problème :** `application.yml` pointe vers `localhost` pour les services.

**Solution :** 
- Créer un `application-docker.yml` pour les conteneurs
- Ou utiliser des variables d'environnement dans le Dockerfile

### 4. **Port de l'application** ✅
- Application Spring Boot : port **8080** (défini dans `application.yml`)
- Mapping Docker suggéré : `8585:8080` (port hôte:port conteneur)

---

## 📝 RÉSUMÉ DES TÂCHES À RÉALISER

### ✅ Prérequis (déjà disponibles)
- [x] Projet Spring Boot avec Maven
- [x] Tests unitaires présents
- [x] Java 17 configuré
- [x] Port 8080 configuré

### ⚠️ À créer/faire
- [ ] **Créer un Dockerfile** pour l'application
- [ ] **Créer un dépôt GitHub** et pousser le code
- [ ] **Installer Jenkins** sur Windows
- [ ] **Configurer Maven** dans Jenkins
- [ ] **Créer le pipeline Jenkins** avec le script adapté
- [ ] **Installer et configurer ngrok**
- [ ] **Configurer le webhook GitHub**
- [ ] **Tester le déclenchement automatique**

### 🔧 Adaptations du script Pipeline

Le script du TP doit être adapté ainsi :

```groovy
pipeline {
    agent any
    tools {
        maven 'maven'
    }
    stages {
        stage('Git Clone') {
            steps {
                script {
                    checkout([$class: 'GitSCM',
                        branches: [[name: 'main']], // ou 'master'
                        userRemoteConfigs: [[url: 'https://github.com/VOTRE-USERNAME/VOTRE-REPO.git']]
                    ])
                }
            }
        }
        stage('Build') {
            steps {
                bat 'mvn clean install'
            }
        }
        stage('Create Docker Image') {
            steps {
                bat 'docker build -t votre-username/renthub-backend .'
            }
        }
        stage('Run') {
            steps {
                script {
                    // Arrêter et supprimer le conteneur s'il existe
                    bat 'docker stop test-renthub || true'
                    bat 'docker rm test-renthub || true'
                    // Lancer le nouveau conteneur
                    bat 'docker run --name test-renthub -d -p 8585:8080 votre-username/renthub-backend'
                }
            }
        }
    }
}
```

---

## 🎓 OBJECTIFS PÉDAGOGIQUES

Ce TP permet de comprendre :
1. **CI (Intégration Continue)** : Automatisation du build et des tests
2. **CD (Déploiement Continu)** : Automatisation du déploiement
3. **Pipeline as Code** : Définition du pipeline dans un script
4. **Webhooks** : Déclenchement automatique via GitHub
5. **Docker** : Containerisation de l'application
6. **ngrok** : Exposition d'un service local sur Internet

---

## 🚨 PROCHAINES ÉTAPES RECOMMANDÉES

1. **Créer le Dockerfile** (priorité haute)
2. **Tester le build Maven localement** (`mvn clean install`)
3. **Créer le dépôt GitHub** et pousser le code
4. **Installer Jenkins** et suivre les étapes du TP
5. **Adapter le script Pipeline** avec les bonnes valeurs
6. **Configurer ngrok et le webhook** pour l'automatisation

---

**Date de création :** $(date)
**Projet :** RentHub Backend
**Version Java :** 17
**Framework :** Spring Boot 3.4.1

