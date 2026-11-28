<#
.SYNOPSIS
    Builds the application and runs it on a private Tomcat 11 instance.

.DESCRIPTION
    Your Tomcat installation is not modified: the script creates its own
    configuration folder (.tomcat) inside the project, with its own HTTP port,
    and deploys target\rms.war there. Press Ctrl+C to stop the server.

.EXAMPLE
    .\run.ps1                       # build, then open http://localhost:8095/rms
.EXAMPLE
    .\run.ps1 -Port 8090 -SkipBuild
#>
param(
    [string]$TomcatHome = "C:\apache-tomcat-11.0.27\apache-tomcat-11.0.27",
    [int]$Port = 8095,
    [switch]$SkipBuild
)
$ErrorActionPreference = "Stop"
$project = $PSScriptRoot

if (-not (Test-Path "$TomcatHome\bin\bootstrap.jar")) {
    throw "Tomcat not found in '$TomcatHome'. Pass the folder with -TomcatHome."
}
$listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($listener) {
    throw "Port $Port is already in use (process $($listener.OwningProcess)). If the app is already running, open http://localhost:$Port/rms - otherwise choose another port with -Port."
}

# ---- 1. build the WAR -------------------------------------------------------
if (-not $SkipBuild) {
    $mvn = $null
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { $mvn = $cmd.Source }
    if (-not $mvn) {
        $bundled = "C:\Program Files\NetBeans-23\netbeans\java\maven\bin\mvn.cmd"
        if (Test-Path $bundled) { $mvn = $bundled }
    }
    if (-not $mvn) { throw "Maven was not found. Build the project in NetBeans, then run .\run.ps1 -SkipBuild" }
    Write-Host "Building with $mvn ..."
    & $mvn -q -B -f "$project\pom.xml" package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "The build failed." }
}
$war = Join-Path $project "target\rms.war"
if (-not (Test-Path $war)) { throw "target\rms.war was not found. Build the project first." }

# ---- 2. private Tomcat base with its own port --------------------------------
$base = Join-Path $project ".tomcat"
foreach ($dir in "conf", "logs", "temp", "webapps", "work") {
    New-Item -ItemType Directory -Force -Path (Join-Path $base $dir) | Out-Null
}
Copy-Item "$TomcatHome\conf\*" "$base\conf" -Recurse -Force
$serverXml = Join-Path $base "conf\server.xml"
$xml = Get-Content $serverXml -Raw
$xml = $xml -replace 'port="8080"', "port=""$Port""" -replace '<Server port="8005"', '<Server port="-1"'
Set-Content -Path $serverXml -Value $xml -Encoding UTF8

Remove-Item "$base\webapps\rms", "$base\webapps\rms.war", "$base\work\Catalina" -Recurse -Force -ErrorAction SilentlyContinue
Copy-Item $war "$base\webapps\rms.war"

# ---- 3. start ----------------------------------------------------------------
$java = "java"
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) { $java = "$env:JAVA_HOME\bin\java.exe" }
Write-Host ""
Write-Host "Starting Tomcat - open http://localhost:$Port/rms   (Ctrl+C stops the server)"
Write-Host ""
& $java "-Dcatalina.home=$TomcatHome" "-Dcatalina.base=$base" "-Djava.io.tmpdir=$base\temp" `
    "-Djava.util.logging.config.file=$base\conf\logging.properties" `
    "-Djava.util.logging.manager=org.apache.juli.ClassLoaderLogManager" `
    -cp "$TomcatHome\bin\bootstrap.jar;$TomcatHome\bin\tomcat-juli.jar" `
    org.apache.catalina.startup.Bootstrap start
