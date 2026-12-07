param(
    [string]$MavenCommand = "mvn",
    [Parameter(Mandatory = $true)][string]$H2Jar
)
$ErrorActionPreference = "Stop"
$taskVerifyRoot = (Resolve-Path (Join-Path $PSScriptRoot "../../../..")).Path
$taskH2Path = (Resolve-Path -LiteralPath $H2Jar).Path
$taskJava = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/java.exe" } else { "java" }
Push-Location -LiteralPath $taskVerifyRoot
try {
    & $MavenCommand clean package dependency:build-classpath "-Dmdep.outputFile=target/interact-classpath.txt"
    if ($LASTEXITCODE -ne 0) { throw "编译或单元测试失败" }
    $taskDependencies = (Get-Content -LiteralPath "target/interact-classpath.txt" -Raw).Trim()
    $taskClasspath = "target/test-classes;target/classes;$taskH2Path;$taskDependencies"
    & $taskJava "-Dfile.encoding=UTF-8" -cp $taskClasspath org.junit.runner.JUnitCore com.cms.interact.ModuleDDatabaseCheck
    if ($LASTEXITCODE -ne 0) { throw "D 模块隔离集成检查失败" }
} finally {
    Pop-Location
}
