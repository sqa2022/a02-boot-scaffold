param(
    [string]$ApiJar = "$HOME/.m2/repository/jakarta/validation/jakarta.validation-api/3.0.2/jakarta.validation-api-3.0.2.jar"
)

$ErrorActionPreference = 'Stop'
$jar = (Resolve-Path -LiteralPath $ApiJar).Path
$base = 'f45d060c47553f0ef8134ea25fd079b62b51ae02'
$src = 'a02-framework/a02-spring-boot-starter-core/src/main/java/com/a02/boot/framework/core/validation'
Push-Location "$PSScriptRoot/../.."
try {
    $out = (New-Item -ItemType Directory -Force -Path target/id-card-bench).FullName
    $before = git show "${base}:$src/IdCardValidator.java"
    if ($LASTEXITCODE) { throw "Fetch the base commit $base first." }
    $original = ($before -join "`n").Replace('IdCardValidator', 'Original')
    [IO.File]::WriteAllText("$out/Original.java", $original)

    javac -encoding UTF-8 -cp $jar -d $out "$out/Original.java" "$src/IdCardValidator.java" "$src/IdCard.java" "$PSScriptRoot/Compare.java"
    if ($LASTEXITCODE) { throw 'Compilation failed.' }

    $cp = $out + [IO.Path]::PathSeparator + $jar
    java -Xms128m -Xmx128m -cp $cp Compare
    if ($LASTEXITCODE) { throw 'The two implementations disagree.' }

    'java,mode,old_ns,new_ns,old_bytes,new_bytes'
    foreach ($round in 1..5) {
        foreach ($mode in 15, 18, 0) {
            java -Xms128m -Xmx128m -cp $cp Compare $mode
            if ($LASTEXITCODE) { throw "Failed at round $round, mode $mode." }
        }
    }
} finally {
    Pop-Location
}
