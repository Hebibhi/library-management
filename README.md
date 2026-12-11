# Library Management System

A Maven WAR project using Java 21, Jakarta Servlets, MySQL and Apache Tomcat 9.

## Features
- Add books with title, author, ISBN and copy count
- Search books by title, author or ISBN
- Delete a book when all copies are available
- Issue a book to a member
- Record a return and restore the available-copy count
- View issue history

## Requirements
- JDK 17
- Apache Maven 3.8+
- MySQL 8+
- Apache Tomcat 9 (Jakarta Servlet 6.0)

## 1. Create the database
Run `database/library_db.sql` in MySQL Workbench or the MySQL command line.

## 2. Configure database credentials
The default connection settings in `DBConnection.java` are:
- URL: `jdbc:mysql://localhost:3306/library_db?useSSL=false&serverTimezone=UTC`
- User: `root`
- Password: `root`

Change the defaults in `src/main/java/com/example/DBConnection.java`, OR pass JVM system properties to Tomcat:
- `-Ddb.url=jdbc:mysql://localhost:3306/library_db?useSSL=false&serverTimezone=UTC`
- `-Ddb.user=your_mysql_user`
- `-Ddb.password=your_mysql_password`

Do not commit real passwords to a public Git repository.

## 3. Build the WAR
From the folder containing `pom.xml`:
```bash
mvn clean package
```
The WAR will be created at:
`target/library-management-system.war`

## 4. Deploy to Tomcat
Copy the WAR into Tomcat's `webapps` directory and start/restart Tomcat.
Open:
`http://localhost:8080/library-management-system/`

The dashboard is available at:
`http://localhost:8080/library-management-system/library`

## 5. Jenkins pipeline (optional)
Use this simple pipeline in a Jenkins Pipeline job after configuring Maven and JDK tools:
```groovy
pipeline {
    agent any
    tools {
        jdk 'JDK17'
        maven 'Maven3'
    }
    stages {
        stage('Checkout') {
            steps { checkout scm }
        }
        stage('Build WAR') {
            steps { sh 'mvn clean package' }
        }
    }
    post {
        success { archiveArtifacts artifacts: 'target/*.war', fingerprint: true }
    }
}
```
Adjust tool names to match the names configured in your Jenkins installation.

## Notes
- This is a learning/demo application, not a production-ready system.
- Add authentication, role-based access, CSRF protection, validation and audit logging before real deployment.
- Tomcat 9 uses `jakarta.servlet` packages. Tomcat 9 uses `javax.servlet` and is not compatible with this source without changes.


## Runtime compatibility

This project is configured for Java 21 and Apache Tomcat 9. It uses the `javax.servlet` Servlet 4.0 API. Build the WAR with `mvn clean package`; the output is `target/library-management-system.war`.
