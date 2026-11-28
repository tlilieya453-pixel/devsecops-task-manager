/*
 * DevSecOps CI/CD Pipeline for Secure Task Manager (Linux Jenkins Agent)
 *
 * Required Jenkins Configuration:
 *   - Tools: JDK 'JDK17' (Manage Jenkins -> Tools)
 *   - Plugins: SonarQube Scanner, Pipeline Utility Steps, JUnit
 *   - System: SonarQube server named 'SonarQube' + Quality Gate webhook
 *   - Credentials: 'dockerhub-credentials' (Username with password) when PUSH_IMAGE=true
 *   - Agent CLI tools: docker, trivy, kubectl
 */
pipeline {
    agent any

    tools {
        jdk 'JDK17'
    }

    parameters {
        string(
            name: 'DOCKER_REPO',
            defaultValue: 'task-manager',
            description: 'Docker image repository (e.g. your-dockerhub-user/task-manager)'
        )
        booleanParam(
            name: 'PUSH_IMAGE',
            defaultValue: false,
            description: 'Push scanned image to Docker Hub (requires dockerhub-credentials)'
        )
        booleanParam(
            name: 'DEPLOY_K8S',
            defaultValue: false,
            description: 'Deploy to Kubernetes / Minikube cluster'
        )
        string(
            name: 'K8S_NAMESPACE',
            defaultValue: 'default',
            description: 'Target Kubernetes namespace'
        )
        string(
            name: 'APP_URL',
            defaultValue: 'http://localhost:30080',
            description: 'Target URL for OWASP ZAP dynamic scan after deployment'
        )
    }

    environment {
        IMAGE_TAG = "${env.BUILD_NUMBER}"
        // FULL_IMAGE is computed at runtime in a script step because
        // params.DOCKER_REPO is not available during environment block evaluation.
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'chmod +x mvnw'
                // Compute FULL_IMAGE once and export to env for all subsequent stages
                script {
                    env.FULL_IMAGE = "${params.DOCKER_REPO}:${env.IMAGE_TAG}"
                }
                echo "Build target image: ${env.FULL_IMAGE}"
            }
        }

        stage('Build & Unit Tests') {
            steps {
                sh './mvnw -B clean verify'
            }
            post {
                always {
                    junit '**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('OWASP Dependency-Check') {
            steps {
                sh './mvnw -B org.owasp:dependency-check-maven:check'
            }
            post {
                always {
                    archiveArtifacts artifacts: 'target/dependency-check-report/*', allowEmptyArchive: true
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh './mvnw -B sonar:sonar'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build') {
            steps {
                sh "docker build -t ${FULL_IMAGE} -t ${params.DOCKER_REPO}:latest ."
            }
        }

        stage('Trivy Image Scan') {
            steps {
                sh """
                    trivy image --no-progress --format table -o trivy-report.txt ${FULL_IMAGE}
                    trivy image --no-progress --exit-code 1 --severity CRITICAL ${FULL_IMAGE}
                """
            }
            post {
                always {
                    archiveArtifacts artifacts: 'trivy-report.txt', allowEmptyArchive: true
                }
            }
        }

        stage('Push to Docker Hub') {
            when {
                expression { return params.PUSH_IMAGE }
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                        docker push "${FULL_IMAGE}"
                        docker push "${params.DOCKER_REPO}:latest"
                        docker logout
                    '''
                }
            }
        }

        stage('Deploy to Kubernetes') {
            when {
                expression { return params.DEPLOY_K8S }
            }
            steps {
                sh """
                    kubectl apply -f k8s/secret.yaml -n ${params.K8S_NAMESPACE}
                    kubectl apply -f k8s/deployment.yaml -n ${params.K8S_NAMESPACE}
                    kubectl apply -f k8s/service.yaml -n ${params.K8S_NAMESPACE}
                    kubectl set image deployment/task-manager task-manager=${FULL_IMAGE} -n ${params.K8S_NAMESPACE}
                    kubectl rollout status deployment/task-manager -n ${params.K8S_NAMESPACE} --timeout=120s
                """
            }
        }

        stage('OWASP ZAP Dynamic Scan') {
            when {
                expression { return params.DEPLOY_K8S }
            }
            steps {
                sh """
                    docker run --rm --network host -v "\$(pwd):/zap/wrk/:rw" \
                      ghcr.io/zaproxy/zaproxy:stable zap-baseline.py \
                      -t ${params.APP_URL}/actuator/health \
                      -r zap-report.html || true
                """
            }
            post {
                always {
                    archiveArtifacts artifacts: 'zap-report.html', allowEmptyArchive: true
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }
    }
}
