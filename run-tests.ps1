$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$buildDir = Join-Path ([IO.Path]::GetTempPath()) ('tour-system-tests-' + [guid]::NewGuid().ToString('N'))
$previousConsoleOutputEncoding = [Console]::OutputEncoding
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)

try {
    New-Item -ItemType Directory -Path $buildDir | Out-Null
    $sourceFiles = @(
        Get-ChildItem -Path (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' |
            ForEach-Object { $_.FullName }
        Get-ChildItem -Path (Join-Path $projectRoot 'tests') -Recurse -Filter '*.java' |
            ForEach-Object { $_.FullName }
    )

    $gsonJar = Join-Path $projectRoot 'lib/gson-2.10.1.jar'
    if (-not (Test-Path -LiteralPath $gsonJar)) {
        throw "Required dependency was not found: $gsonJar"
    }

    & javac -encoding UTF-8 -cp $gsonJar -d $buildDir @sourceFiles
    if ($LASTEXITCODE -ne 0) {
        throw 'Java compilation failed.'
    }

    $classpath = "$buildDir;$gsonJar"
    foreach ($testClass in @('TourSystemTests', 'BookingTest', 'BookingQueryServiceTest', 'BookingServiceTest', 'PricingStrategyTest', 'ModuleAServiceTests', 'TourTest', 'TourOperationsEntityTest', 'TuanModuleTests', 'ModuleCTests')) {
        & java '-Dfile.encoding=UTF-8' -ea -cp $classpath $testClass
        if ($LASTEXITCODE -ne 0) {
            throw "Test suite failed: $testClass"
        }
    }
}
finally {
    if (Test-Path -LiteralPath $buildDir) {
        Remove-Item -LiteralPath $buildDir -Recurse -Force
    }
    [Console]::OutputEncoding = $previousConsoleOutputEncoding
}
