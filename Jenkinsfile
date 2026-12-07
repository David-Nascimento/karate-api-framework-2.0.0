// Pipeline declarativo de referência (Jenkins + Docker).
//
// Pré-requisitos no Jenkins (Manage Jenkins > Credentials), um conjunto por ambiente:
//   qa-api-url-des / qa-api-url-hml   -> "Secret text" com a URL da API
//   qa-admin-des   / qa-admin-hml     -> "Username with password" do administrador de testes
// Em DES as credenciais são opcionais (os testes criam os próprios usuários); em HML são obrigatórias.
pipeline {
  agent {
    docker { image 'maven:3.9-eclipse-temurin-17' }
  }

  options {
    timestamps()
    timeout(time: 30, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '30'))
  }

  parameters {
    // Adicione uma opção por arquivo src/test/resources/config/<ambiente>.json
    choice(name: 'AMBIENTE', choices: ['des', 'hml'], description: 'Ambiente alvo')
    string(name: 'TAGS', defaultValue: '~@wip --tags ~@defeito-conhecido', description: 'Filtro de tags do Karate, ex.: @smoke')
    string(name: 'THREADS', defaultValue: '4', description: 'Threads em paralelo')
  }

  stages {
    stage('Testes unitários do código de apoio') {
      steps {
        sh 'mvn -B -Dtest="DataFactoryTest,AmbienteTest" test'
      }
    }
    stage('Testes de API') {
      steps {
        withCredentials([
          string(credentialsId: "qa-api-url-${params.AMBIENTE}", variable: 'KARATE_BASE_URL'),
          usernamePassword(credentialsId: "qa-admin-${params.AMBIENTE}",
                           usernameVariable: 'QA_ADMIN_EMAIL', passwordVariable: 'QA_ADMIN_PASSWORD')
        ]) {
          sh "mvn -B test -Dkarate.env=${params.AMBIENTE} -Dkarate.threads=${params.THREADS} -Dkarate.options=\"--tags ${params.TAGS}\""
        }
      }
    }
  }

  post {
    always {
      junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml, target/karate-reports/*.xml'
      archiveArtifacts artifacts: 'target/karate-reports/**', allowEmptyArchive: true
    }
  }
}
