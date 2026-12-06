pipeline {
    agent { label 'ci-tools' }

    tools { jdk 'jdk25' }

    triggers {
        pollSCM('H/1 * * * *')
    }

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timestamps()
        timeout(time: 45, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15'))
        skipStagesAfterUnstable()
    }

    environment {
        COMPOSE_PROJECT_NAME = 'multumescu-ci'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    def revision = sh(script: 'git rev-parse --short=12 HEAD', returnStdout: true).trim()
                    env.MULTUMESCU_IMAGE = "multumescu-backend:${revision}-${env.BUILD_NUMBER}"
                }
            }
        }

        stage('Verify') {
            steps {
                sh 'sh ./mvnw -B -ntp clean verify'
            }
            post {
                always {
                    junit testResults: '**/target/surefire-reports/TEST-*.xml,**/target/failsafe-reports/TEST-*.xml'
                }
            }
        }

        stage('Build image') {
            steps {
                sh 'docker build --tag "$MULTUMESCU_IMAGE" .'
            }
        }

        stage('Deploy and verify') {
            steps {
                withCredentials([file(credentialsId: 'multumescu-compose-env', variable: 'MULTUMESCU_ENV_FILE')]) {
                    sh '''
                        set -eu
                        set +x
                        export MULTUMESCU_PORT=18081 POSTGRES_PORT=15433
                        docker compose --env-file "$MULTUMESCU_ENV_FILE" -f compose.yaml -f compose.app.yaml up -d --no-build

                        docker run --rm --network "${COMPOSE_PROJECT_NAME}_default" node:24-alpine node -e '
                            const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
                            async function verify() {
                                for (let attempt = 0; attempt < 30; attempt++) {
                                    try {
                                        const ui = await fetch("http://app:8080/", {signal: AbortSignal.timeout(3000)});
                                        const api = await fetch("http://app:8080/api/v1/listings?size=1", {signal: AbortSignal.timeout(3000)});
                                        if (ui.ok && (await ui.text()).includes("<div id=\\"root\\">") &&
                                            api.ok && Array.isArray((await api.json()).content)) return;
                                    } catch {}
                                    await sleep(2000);
                                }
                                process.exitCode = 1;
                            }
                            verify();
                        ' && exit 0

                        echo 'Multumescu did not pass the UI and catalog smoke checks.' >&2
                        docker compose --env-file "$MULTUMESCU_ENV_FILE" \
                            -f compose.yaml -f compose.app.yaml ps >&2
                        exit 1
                    '''
                }
            }
        }
    }
}
