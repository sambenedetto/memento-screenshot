# Compila la mod e lancia i test dentro Docker (nessun Java/Gradle sul PC).
# Uso: .\compila.ps1   ->  jar in build\libs\
$ErrorActionPreference = 'Continue'
docker volume create memento-gradle-cache | Out-Null
docker run --rm `
  -v "${PSScriptRoot}:/home/gradle/project" `
  -v memento-gradle-cache:/home/gradle/.gradle `
  -w /home/gradle/project `
  gradle:jdk25 gradle build --no-daemon --console=plain
exit $LASTEXITCODE
