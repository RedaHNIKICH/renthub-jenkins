# 🐳 Guide d'utilisation du Dockerfile - RentHub Backend

## 📋 Fichiers créés

1. **Dockerfile** : Image Docker multi-stage optimisée
2. **.dockerignore** : Fichiers exclus de l'image Docker

---

## 🚀 Commandes Docker de base

### 1. Construire l'image Docker

```bash
docker build -t renthub-backend:latest .
```

Ou avec un tag personnalisé (pour Docker Hub) :

```bash
docker build -t votre-username/renthub-backend:latest .
```

### 2. Lancer le conteneur

```bash
docker run -d -p 8585:8080 --name renthub-backend renthub-backend:latest
```

**Explication :**
- `-d` : Mode détaché (en arrière-plan)
- `-p 8585:8080` : Mapping port hôte:port conteneur
- `--name renthub-backend` : Nom du conteneur

### 3. Vérifier que le conteneur tourne

```bash
docker ps
```

### 4. Voir les logs

```bash
docker logs renthub-backend
```

### 5. Arrêter le conteneur

```bash
docker stop renthub-backend
```

### 6. Supprimer le conteneur

```bash
docker rm renthub-backend
```

### 7. Arrêter et supprimer en une commande

```bash
docker rm -f renthub-backend
```

---

## ⚠️ Gestion des dépendances (PostgreSQL, Keycloak, RabbitMQ)

### Option 1 : Utiliser docker-compose (Recommandé)

L'application nécessite PostgreSQL, Keycloak et RabbitMQ. Pour le TP, vous pouvez :

1. **Lancer les services avec docker-compose** :
```bash
docker-compose up -d postgres keycloak rabbitmq
```

2. **Puis lancer l'application** :
```bash
docker run -d -p 8585:8080 \
  --name renthub-backend \
  --network renthub-backend_default \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres_renthub:5432/renthub \
  -e SPRING_RABBITMQ_HOST=rabbitmq_renthub \
  -e KEYCLOAK_AUTH_SERVER_URL=http://keycloak:8080 \
  renthub-backend:latest
```

### Option 2 : Variables d'environnement (pour le TP Jenkins)

Pour simplifier le pipeline Jenkins, vous pouvez utiliser `host.docker.internal` (Windows/Mac) :

```bash
docker run -d -p 8585:8080 \
  --name renthub-backend \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/renthub \
  -e SPRING_RABBITMQ_HOST=host.docker.internal \
  -e KEYCLOAK_AUTH_SERVER_URL=http://host.docker.internal:8081 \
  renthub-backend:latest
```

**Note :** Assurez-vous que PostgreSQL, Keycloak et RabbitMQ tournent sur votre machine locale.

### Option 3 : Mode standalone pour le TP

Pour le TP Jenkins, vous pouvez temporairement désactiver les dépendances en créant un profil Spring Boot spécifique.

---

## 🔧 Script Pipeline Jenkins adapté

Voici le script Pipeline adapté pour votre projet :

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
                        branches: [[name: 'main']], // ou 'master' selon votre branche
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
                bat 'docker build -t votre-username/renthub-backend:latest .'
            }
        }
        stage('Stop Old Container') {
            steps {
                script {
                    bat 'docker stop test-renthub || exit 0'
                    bat 'docker rm test-renthub || exit 0'
                }
            }
        }
        stage('Run') {
            steps {
                script {
                    bat 'docker run --name test-renthub -d -p 8585:8080 votre-username/renthub-backend:latest'
                }
            }
        }
    }
    post {
        always {
            echo 'Pipeline terminé'
        }
        success {
            echo '✅ Build réussi !'
        }
        failure {
            echo '❌ Build échoué !'
        }
    }
}
```

**Remplacez :**
- `VOTRE-USERNAME` : Votre nom d'utilisateur GitHub
- `VOTRE-REPO` : Le nom de votre dépôt GitHub
- `votre-username` : Votre nom d'utilisateur Docker Hub (si vous publiez l'image)

---

## 📦 Publier l'image sur Docker Hub (Optionnel)

Si vous voulez publier l'image sur Docker Hub :

```bash
# 1. Se connecter à Docker Hub
docker login

# 2. Taguer l'image
docker tag renthub-backend:latest votre-username/renthub-backend:latest

# 3. Publier
docker push votre-username/renthub-backend:latest
```

---

## 🧪 Tester l'image localement

1. **Construire l'image** :
```bash
docker build -t renthub-backend:test .
```

2. **Lancer le conteneur** :
```bash
docker run -d -p 8585:8080 --name renthub-test renthub-backend:test
```

3. **Vérifier les logs** :
```bash
docker logs -f renthub-test
```

4. **Tester l'endpoint health** (si les services sont disponibles) :
```bash
curl http://localhost:8585/actuator/health
```

---

## 🔍 Structure du Dockerfile

Le Dockerfile utilise une approche **multi-stage** :

1. **Stage 1 (build)** : Utilise Maven pour compiler et créer le JAR
2. **Stage 2 (runtime)** : Image légère avec seulement le JRE et le JAR

**Avantages :**
- Image finale plus petite (~200MB vs ~800MB)
- Sécurité améliorée (utilisateur non-root)
- Health check intégré
- Optimisation du cache Docker

---

## ⚙️ Variables d'environnement disponibles

Vous pouvez surcharger la configuration via des variables d'environnement :

```bash
docker run -d -p 8585:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host:5432/db \
  -e SPRING_DATASOURCE_USERNAME=user \
  -e SPRING_DATASOURCE_PASSWORD=pass \
  -e SPRING_RABBITMQ_HOST=host \
  -e KEYCLOAK_AUTH_SERVER_URL=http://host:8081 \
  renthub-backend:latest
```

---

## 🐛 Dépannage

### Le conteneur s'arrête immédiatement

Vérifiez les logs :
```bash
docker logs renthub-backend
```

### Erreur de connexion à PostgreSQL

Assurez-vous que PostgreSQL est accessible depuis le conteneur :
- Si services locaux : utilisez `host.docker.internal`
- Si docker-compose : utilisez le nom du service (`postgres_renthub`)

### Port déjà utilisé

Changez le port de mapping :
```bash
docker run -d -p 8586:8080 --name renthub-backend renthub-backend:latest
```

---

**Bon courage pour votre TP ! 🚀**

