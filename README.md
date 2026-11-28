# Secure Task Management Application (DevSecOps)

A secure Java 17 Spring Boot REST API for task management, packaged with Docker, deployable to Kubernetes (Minikube), and automated through a Jenkins DevSecOps CI/CD pipeline.

## Architecture & Security Controls

- **Application**: Spring Boot 3.3.5, Spring Data JPA (H2 in-memory DB), Bean Validation, Spring Security (HTTP Basic, BCrypt, stateless sessions, security headers, non-leaking error responses).
- **Observability**: Spring Boot Actuator exposing `/actuator/health/liveness` and `/actuator/health/readiness` for Kubernetes probes.
- **Container**: Multi-stage `Dockerfile` running as non-root `appuser` on `eclipse-temurin:17-jre-alpine`.
- **Orchestration**: Kubernetes `Deployment`, `Service` (NodePort `30080`), and `Secret` with resource limits and non-root security context.
- **CI/CD & DevSecOps**: Jenkins pipeline integrating Maven tests + JaCoCo, OWASP Dependency-Check, SonarQube + Quality Gate, Trivy container scan, Docker Hub push, Kubernetes deploy, and OWASP ZAP baseline scan.

## API Endpoints

All `/api/tasks/**` endpoints require HTTP Basic authentication (default demo credentials: `admin` / `Admin123!`, configurable via `APP_USERNAME` and `APP_PASSWORD`).

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/actuator/health` | Public health check |
| `GET` | `/api/tasks` | List all tasks (optional `?status=TODO\|IN_PROGRESS\|DONE`) |
| `GET` | `/api/tasks/{id}` | Get a task by ID |
| `POST` | `/api/tasks` | Create a new task |
| `PUT` | `/api/tasks/{id}` | Update an existing task |
| `DELETE` | `/api/tasks/{id}` | Delete a task |

## Quick Start (Local)

```bash
# Run unit & integration tests
mvn clean test

# Run the application
mvn spring-boot:run
```

Test the API:

```bash
curl -u admin:Admin123! -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"Deploy to Minikube","description":"Apply k8s manifests","priority":"HIGH"}'

curl -u admin:Admin123! http://localhost:8080/api/tasks
```

## Docker

```bash
docker build -t task-manager:1.0.0 .
docker run -d -p 8080:8080 --name task-manager task-manager:1.0.0
curl http://localhost:8080/actuator/health
```

## Kubernetes (Minikube)

```bash
minikube start
eval $(minikube docker-env)
docker build -t task-manager:1.0.0 .

kubectl apply -f k8s/secret.yaml
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl rollout status deployment/task-manager

minikube service task-manager-service --url
```

## Jenkins CI/CD Setup

Configure the following in Jenkins before running `Jenkinsfile`:
1. **Tools**: `JDK17` and `Maven3` in *Manage Jenkins → Tools*.
2. **SonarQube**: Server named `SonarQube` in *Manage Jenkins → System* + webhook for Quality Gate.
3. **Credentials**: `dockerhub-credentials` (Username/Password) in *Manage Jenkins → Credentials*.
4. **Environment**: Update `DOCKER_REPO` in `Jenkinsfile` to your Docker Hub username.
5. **CLI Tools on Agent**: `docker`, `trivy`, and `kubectl` installed on the Jenkins agent.
