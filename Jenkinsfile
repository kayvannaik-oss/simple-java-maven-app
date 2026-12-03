pipeline {
    agent any

    environment {
        DOCKER_IMAGE = "kaydocker143/my-app"
        DOCKER_TAG = "${BUILD_NUMBER}"
        EC2_HOST = "54.89.169.194"
        EC2_USER = "ubuntu"
        APP_PORT = "8080"
        GIT_REPO = "https://github.com/kayvannaik-oss/simple-java-maven-app.git"
        GIT_BRANCH = "${env.BRANCH_NAME ?: 'complete-deployment'}"
    }

    tools {
        maven 'maven-version'
    }

    stages {

        stage('Loop Guard') {
            steps {
                script {
                    def lastMsg = sh(returnStdout: true, script: 'git log -1 --pretty=%B').trim()
                    if (lastMsg.contains('chore: bump version')) {
                        echo 'Version-bump commit detected — skipping pipeline to avoid loop.'
                        currentBuild.result = 'SUCCESS'
                        error('SKIP_BUILD')
                    }
                }
            }
        }

        stage('Build with Maven') {
            steps {
                withCredentials([string(credentialsId: 'github-token', variable: 'GIT_PAT')]) {
                    sh '''
                        mvn versions:set -DnextSnapshot=true -DgenerateBackupPoms=false
                        mvn versions:commit -DgenerateBackupPoms=false

                        git config user.email "jenkins@ci.local"
                        git config user.name  "Jenkins CI"
                        git add pom.xml
                        git commit -m "chore: bump version [skip ci] Jenkins #${BUILD_NUMBER}" || echo "No version change to commit"

                        git push https://x-access-token:${GIT_PAT}@github.com/kayvannaik-oss/simple-java-maven-app.git HEAD:${GIT_BRANCH}
                    '''
                }

                echo 'Building JAR file with Maven...'
                sh 'mvn clean package -DskipTests'
            }
        }

        stage('Build & Push Docker Image') {
            steps {
                echo 'Logging into Docker Hub...'
                withCredentials([usernamePassword(
                    credentialsId: 'DockerHub',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                    sh "docker build -t ${DOCKER_IMAGE}:${DOCKER_TAG} ."
                    sh "docker push ${DOCKER_IMAGE}:${DOCKER_TAG}"
                }
            }
        }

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
                        credentialsId: 'EC2-SSH-Key',
                        keyFileVariable: 'SSH_KEY',
                        usernameVariable: 'SSH_USER'
                    )
                ]) {
                    sh """
                        scp -i \$SSH_KEY -o StrictHostKeyChecking=no docker-compose.yml ${EC2_USER}@${EC2_HOST}:/home/${EC2_USER}/docker-compose.yml
                    """
                    sh """
                        ssh -i \$SSH_KEY -o StrictHostKeyChecking=no ${EC2_USER}@${EC2_HOST} '
                            echo \$DOCKER_PASS | docker login -u \$DOCKER_USER --password-stdin
                            export DOCKER_TAG=${DOCKER_TAG}
                            cd /home/${EC2_USER}
                            docker compose pull
                            docker compose up -d --remove-orphans
                            docker image prune -f
                        '
                    """
                }
            }
        }
    }

    post {
        success {
            echo '✅ Pipeline completed successfully! App is running on http://54.89.169.194:8080'
        }
        failure {
            echo '❌ Pipeline failed. Check the logs above.'
        }
    }
}
