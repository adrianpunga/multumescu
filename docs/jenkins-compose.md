# Jenkins and Compose deployment

Create a Jenkins Pipeline job using Pipeline script from SCM and select the
Multumescu branch to deploy. The repository must be reachable from the Jenkins
checkout. The pipeline polls for new commits once a minute after its first run.
An SCM webhook can trigger builds when the Git host can reach Jenkins.

The Linux build agent needs the `ci-tools` label, JDK 25, a Docker-compatible API
for Testcontainers, and a `docker` command with Compose. On Windows, use a Linux
WSL agent with access to the selected container engine. On an Ubuntu VM, use a
Linux agent connected to that VM's container runtime.
Create a Jenkins Secret file credential named `multumescu-compose-env`. Its
contents follow the Compose environment format described in the README. Supply
a persistent `POSTGRES_PASSWORD` for this deployment. Jenkins injects the file
when it deploys the application.

The pipeline runs Maven verification, publishes test reports, builds one image
tagged with the Git revision and build number, deploys that image and checks
the UI and catalog API. The `multumescu-ci` Compose project keeps its own database
and photo volumes. The smoke checks run inside the Compose network. The application binds loopback
port 18081 and PostgreSQL binds loopback port 15433 on the container host. The regular local
Compose project can run alongside it.

The build and deployment use the same container engine. Prior image tags remain
available until removed by engine cleanup. To redeploy a prior image, set
`MULTUMESCU_IMAGE` to its tag and run the same Compose command with `--no-build`,
the same project, ports and environment file. Check schema compatibility before
redeploying an older image because Liquibase migrations persist in PostgreSQL.

Register the JDK 25 installation as jdk25 under Manage Jenkins, Tools.
For an Ubuntu 24.04 agent, the JDK package installation is typically
at /usr/lib/jvm/java-25-openjdk-amd64. The Jenkins agent itself can use JDK 21.
