$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$tools = Join-Path $sdk 'build-tools\35.0.0'
$android = Join-Path $sdk 'platforms\android-33\android.jar'
$out = Join-Path $project 'build'
New-Item -ItemType Directory -Force -Path "$out\app-classes","$out\dex" | Out-Null
# Remove compiled classes from earlier source layouts before packaging a recovery build.
$classRoot = [System.IO.Path]::GetFullPath((Join-Path $out 'app-classes'))
$expectedRoot = [System.IO.Path]::GetFullPath((Join-Path $project 'build\app-classes'))
if ($classRoot -ne $expectedRoot) { throw 'Unexpected class output directory.' }
Get-ChildItem -LiteralPath $classRoot -Filter '*.class' -Recurse -File | ForEach-Object {
    if (-not $_.FullName.StartsWith($classRoot + '\',[System.StringComparison]::OrdinalIgnoreCase)) { throw 'Class file is outside the build directory.' }
    Remove-Item -LiteralPath $_.FullName -Force
}
$activitySource = Get-Content -LiteralPath (Join-Path $project 'LatencyProbe\src\com\davide\magicpencil\pentest\PenTestActivity.java') -Raw
if ([regex]::Matches($activitySource, 'replies\s*=\s*new TextReply\s*\(').Count -ne 1) {
    throw 'The pen activity must have exactly one AI reply controller.'
}
function Check { if ($LASTEXITCODE -ne 0) { throw "Build failed (exit $LASTEXITCODE)" } }
$javaFiles = @(Get-ChildItem -LiteralPath "$project\src" -Recurse -Filter '*.java' | ForEach-Object FullName)
$probeSources = Join-Path $project 'LatencyProbe\src'
$javaFiles += @(Get-ChildItem -LiteralPath $probeSources -Recurse -Filter '*.java' | ForEach-Object FullName)
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath $android -d "$out\app-classes" @javaFiles
Check
& "$env:JAVA_HOME\bin\jar.exe" cf "$out\app-classes.jar" -C "$out\app-classes" .
Check
& "$tools\d8.bat" --lib $android --min-api 26 --output "$out\dex" "$out\app-classes.jar"
Check
& "$tools\aapt2.exe" compile --dir "$project\res" -o "$out\resources.zip"
Check
& "$tools\aapt2.exe" link -I $android --manifest "$project\AndroidManifest.xml" -o "$out\unsigned.apk" "$out\resources.zip"
Check
Push-Location "$out\dex"
try { & "$env:JAVA_HOME\bin\jar.exe" uf "$out\unsigned.apk" classes.dex; Check } finally { Pop-Location }
& "$tools\zipalign.exe" -f 4 "$out\unsigned.apk" "$out\aligned.apk"
Check
$keystore = Join-Path $project 'debug.keystore'
if (-not (Test-Path -LiteralPath $keystore)) {
    & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore $keystore -storepass android -keypass android -alias androiddebugkey -dname 'CN=Ink Companion Development' -keyalg RSA -keysize 2048 -validity 10000
    Check
}
& "$tools\apksigner.bat" sign --ks $keystore --ks-pass pass:android --out "$project\MagicPencil.apk" "$out\aligned.apk"
Check
& "$tools\apksigner.bat" verify --verbose "$project\MagicPencil.apk"
Check
Write-Output "APK: $project\MagicPencil.apk"
