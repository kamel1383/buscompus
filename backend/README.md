# BusCampus API

Spring Boot 4 / Java 17+ / H2 / JWT. Port 8000.

## Lancer
    ./mvnw spring-boot:run          (Windows : mvnw.cmd spring-boot:run)

Comptes de demo (modifiables via BUSCAMPUS_STUDENT_PASSWORD / BUSCAMPUS_ADMIN_PASSWORD) :
- etudiant / etudiant123   (role ETUDIANT)
- adminbus / admin12345    (role BUS_ADMIN)

## Tester
    curl -X POST http://127.0.0.1:8000/api/auth/login -H "Content-Type: application/json" -d '{"username":"etudiant","password":"etudiant123"}'
    curl http://127.0.0.1:8000/api/lignes

## Endpoints administrateur (JWT avec le rôle BUS_ADMIN)

- `POST   /api/lignes`       : ajouter une ligne (201)
- `PUT    /api/lignes/{id}`  : modifier une ligne, ses arrêts et ses départs (200)
- `DELETE /api/lignes/{id}`  : supprimer une ligne (204)

Un JWT étudiant reçoit 403 sur ces trois routes.
