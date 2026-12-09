# AetherLedger

Enterprise Service Request and Workflow Management Platform.

## Overview

AetherLedger is a full-stack application designed to manage internal enterprise service requests through a structured and auditable workflow.

## Features

- User registration and authentication
- Role-based access control
- BCrypt password hashing
- CSRF protection
- Service request creation and assignment
- Controlled workflow transitions
- Audit history tracking
- Search and filtering
- Operational analytics dashboard
- Persistent database storage
- Optimistic locking

## Technology Stack

- Java 19
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- H2 Database
- Maven
- HTML, CSS and JavaScript
- REST APIs
- Git

## Architecture

Frontend → REST Controllers → Service Layer → Repository Layer → Database

## Request Lifecycle

OPEN → IN_PROGRESS → RESOLVED → CLOSED

## User Roles

- ADMIN: Manage, assign and monitor service requests.
- USER: Create requests, view authorized requests and perform permitted workflow transitions.

## Running Locally

Requirements: Java 19 and Maven.

Set the administrator password in Windows CMD:

```cmd
set "AETHER_ADMIN_PASSWORD=YourChosenPassword"
mvn spring-boot:run
```

Open http://localhost:8080

Administrator email: admin@aetherledger.local

Use the password configured during the first startup.

## Limitations

- Designed for local execution.
- Uses an embedded H2 database.
- Request filtering is performed in memory.
- Production deployment and comprehensive automated security testing are outside the current scope.

## Author

Nhiki