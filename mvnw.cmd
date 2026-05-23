@ECHO OFF
SETLOCAL

SET "BASEDIR=%~dp0"
IF "%BASEDIR:~-1%"=="\" SET "BASEDIR=%BASEDIR:~0,-1%"

SET "WRAPPER_JAR=%BASEDIR%\.mvn\wrapper\maven-wrapper.jar"
SET "WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain"
SET "DOWNLOAD_URL=https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"

IF "%JAVA_HOME%"=="" (
    SET "JAVA_EXE=java.exe"
) ELSE (
    SET "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)

IF NOT EXIST "%WRAPPER_JAR%" (
    ECHO Descargando maven-wrapper.jar...
    powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object System.Net.WebClient).DownloadFile('%DOWNLOAD_URL%', '%WRAPPER_JAR%')"
    IF NOT EXIST "%WRAPPER_JAR%" (
        ECHO ERROR: No se pudo descargar maven-wrapper.jar
        EXIT /B 1
    )
)

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%BASEDIR%" %WRAPPER_LAUNCHER% %*

ENDLOCAL
