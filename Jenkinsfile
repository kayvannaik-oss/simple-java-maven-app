pipeline {
    agent any
    
    environment {
        DOCKER_IMAGE = "kaydocker143/my-app"  // Change this to your Docker Hub repo
        DOCKER_TAG = "${BUILD_NUMBER}"
        EC2_HOST = "54.234.92.12"
        EC2_USER = "ubuntu"  // Change if using ubuntu user
        APP_PORT = "8080"
    }
    tools {
        maven 'maven-version'   // Must match the Name in Global Tool Configuration exactly
    }
    stages {
        
        // STAGE 1: Build the JAR file using Maven
        stage('Build with Maven') {
           stage('Build with Maven') {
            steps {
                echo 'Building JAR file with Maven...'
                sh 'mvn clean package -DskipTests'
            }
        }
        }
        
        // STAGE 2: Build Docker image and push to Docker Hub
        stage('Build & Push Docker Image') {
            steps {
                echo 'Logging into Docker Hub...'
                withCredentials([usernamePassword(
                    credentialsId: 'DockerHub',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                    
                    echo 'Building Docker image...'
                    sh "docker build -t ${DOCKER_IMAGE}:${DOCKER_TAG} ."
                    
                    echo 'Pushing Docker image to Docker Hub...'
                    sh "docker push ${DOCKER_IMAGE}:${DOCKER_TAG}"
                }
            }
        }
        
        // STAGE 3: Deploy to EC2 instance via SSH
        stage('Deploy to EC2') {
            steps {
                echo 'Deploying to EC2 instance...'
                withCredentials([
                    usernamePassword(
                        credentialsId: 'DockerHub',
                        usernameVariable: 'DOCKER_USER',
                        passwordVariable: 'DOCKER_PASS'
                    ),
                    sshUserPrivateKey(
                        credentialsId: 'EC2-SSH-Key',  // You need to add this SSH key credential in Jenkins
                        keyFileVariable: 'SSH_KEY',
                        usernameVariable: 'SSH_USER'
                    )
                ]) {
                    sh """
                        ssh -i \$SSH_KEY -o StrictHostKeyChecking=no ${EC2_USER}@${EC2_HOST} '
                            echo \$DOCKER_PASS | docker login -u \$DOCKER_USER --password-stdin
                            docker pull ${DOCKER_IMAGE}:${DOCKER_TAG}
                            docker stop my-app || true
                            docker rm my-app || true
                            docker run -d --name my-app -p ${APP_PORT}:${APP_PORT} ${DOCKER_IMAGE}:${DOCKER_TAG}
                        '
                    """
                }
            }
        }
    }
    
    post {
        success {
            echo '✅ Pipeline completed successfully! App is running on http://54.234.92.12:8080'
        }
        failure {
            echo '❌ Pipeline failed. Check the logs above.'
        }
    }
}
