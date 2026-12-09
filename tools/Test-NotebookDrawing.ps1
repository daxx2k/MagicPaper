$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$java=Join-Path $env:JAVA_HOME 'bin'
$sdk=$env:ANDROID_HOME; if(-not $sdk){$sdk=Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
$android=Join-Path $sdk 'platforms\android-33\android.jar'
$json=$env:JSON_JAR
if(-not $json -or -not (Test-Path $json)){throw 'Set JSON_JAR to the path of org.json json-20240303.jar.'}
$classes=Join-Path $project 'build\app-classes'
$out=Join-Path $project 'build\drawing-0.17-tests'
$flow=Join-Path $project 'build\reply-flow-0.17-tests'
$recorder=Join-Path $project 'build\recorder-0.17-tests'
New-Item -ItemType Directory -Force $out,$flow,$recorder | Out-Null
function Check {if($LASTEXITCODE -ne 0){throw 'Drawing verification failed.'}}
& "$java\javac.exe" -encoding UTF-8 -cp "$json;$android;$classes" -d $out "$project\tests\NotebookDrawingTest.java" "$project\tests\GenerativeDrawingTest.java" "$project\tests\NotebookConversationTest.java" "$project\tests\StrokeRevealTest.java" "$project\tests\NotebookMathTest.java" "$project\tests\AnnotationTest.java" "$project\tests\HandwritingSizeTest.java"
Check
& "$java\javac.exe" -encoding UTF-8 -cp "$json;$android;$classes" -d $out "$project\tests\RasterDetailTest.java"
Check
foreach($test in @('NotebookDrawingTest','GenerativeDrawingTest','NotebookConversationTest','StrokeRevealTest','NotebookMathTest','AnnotationTest','RasterDetailTest','HandwritingSizeTest')){
    & "$java\java.exe" -cp "$out;$json;$classes;$android" "com.davide.inkcompanion.$test"
    Check
}
$stubs=@(Get-ChildItem "$project\tools\reply-test-stubs" -Recurse -File -Filter '*.java' | ForEach-Object FullName)
& "$java\javac.exe" -encoding UTF-8 -cp "$json;$android;$classes" -d $flow @stubs "$project\LatencyProbe\tests\android\os\Looper.java" "$project\LatencyProbe\src\com\davide\magicpencil\pentest\TextReply.java" "$project\tests\ReplyDrawingFlowTest.java"
Check
& "$java\java.exe" -cp "$flow;$json;$classes;$android" com.davide.magicpencil.pentest.ReplyDrawingFlowTest
Check
& "$java\javac.exe" -encoding UTF-8 -cp "$json;$android;$classes" -d $recorder "$project\tools\recorder-test-stubs\android\content\Context.java" "$project\tools\recorder-test-stubs\android\util\AtomicFile.java" "$project\LatencyProbe\src\com\davide\magicpencil\pentest\StrokeRecorder.java" "$project\tests\RecorderStorageTest.java" "$project\tests\RecorderAnnotationTest.java" "$project\tests\RecorderSizeTest.java"
Check
& "$java\java.exe" -cp "$recorder;$json;$classes;$android" com.davide.magicpencil.pentest.RecorderStorageTest
Check
& "$java\java.exe" -cp "$recorder;$json;$classes;$android" com.davide.magicpencil.pentest.RecorderAnnotationTest
Check
& "$java\java.exe" -cp "$recorder;$json;$classes;$android" com.davide.magicpencil.pentest.RecorderSizeTest
Check
$native=Join-Path $project 'build\idle-indicator-test-classes'
New-Item -ItemType Directory -Force $native | Out-Null
$nativeStubs=@(Get-ChildItem "$project\LatencyProbe\tests\android" -Recurse -File -Filter '*.java' | ForEach-Object FullName)
& "$java\javac.exe" -encoding UTF-8 -d $native @nativeStubs "$project\LatencyProbe\src\com\davide\magicpencil\pentest\FastPenBridge.java" "$project\LatencyProbe\tests\com\davide\magicpencil\pentest\IdleIndicatorContractTest.java"
Check
& "$java\java.exe" -cp $native com.davide.magicpencil.pentest.IdleIndicatorContractTest
Check
