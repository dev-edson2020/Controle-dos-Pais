param(
    [string]$Jdk = "$HOME/.jdks/corretto-17.0.10",
    [string]$Tools = ".tools/build/android-15",
    [string]$Platform = ".tools/platform/android-35/android.jar"
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Invoke-BuildTool($exe) {
    & $exe @args
    if ($LASTEXITCODE -ne 0) { throw "Falha em $exe ($LASTEXITCODE)" }
}
$src = 'app/src/main'
$out = 'build/' + [guid]::NewGuid().ToString('N')
New-Item -ItemType Directory -Force "$out/classes" | Out-Null
$manifest = (Get-Content "$src/AndroidManifest.xml" -Raw).Replace('<manifest ', '<manifest package="br.local.controlepais.teste" ')
$manifest | Set-Content "$out/AndroidManifest.xml" -Encoding utf8
Invoke-BuildTool "$Tools/aapt2.exe" compile --dir "$src/res" -o "$out/resources.zip"
Invoke-BuildTool "$Tools/aapt2.exe" link -o "$out/base.apk" -I $Platform --manifest "$out/AndroidManifest.xml" -A "$src/assets" --min-sdk-version 28 --target-sdk-version 35 --version-code 12 --version-name 0.4.11 "$out/resources.zip"
Invoke-BuildTool "$Jdk/bin/javac.exe" -encoding UTF-8 -source 8 -target 8 -bootclasspath $Platform -classpath "$Tools/core-lambda-stubs.jar" -d "$out/classes" "$src/java/br/local/controlepais/MainActivity.java" "$src/java/br/local/controlepais/Session.java" "$src/java/br/local/controlepais/UpdateNotice.java"
Invoke-BuildTool "$Jdk/bin/jar.exe" cf "$out/classes.jar" -C "$out/classes" .
Invoke-BuildTool "$Jdk/bin/java.exe" -cp "$Tools/lib/d8.jar" com.android.tools.r8.D8 --lib $Platform --min-api 28 --output $out "$out/classes.jar"
Invoke-BuildTool "$Jdk/bin/jar.exe" uf "$out/base.apk" -C $out classes.dex
Invoke-BuildTool "$Tools/zipalign.exe" 4 "$out/base.apk" "$out/aligned.apk"
$key = '.tools/teste.jks'
if (!(Test-Path $key)) {
    Invoke-BuildTool "$Jdk/bin/keytool.exe" -genkeypair -keystore $key -alias androiddebugkey -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Android Debug,O=Android,C=BR'
}
$apk = "$out/teste.apk"
Invoke-BuildTool "$Jdk/bin/java.exe" -jar "$Tools/lib/apksigner.jar" sign --ks $key --ks-pass pass:android --out $apk "$out/aligned.apk"
Invoke-BuildTool "$Jdk/bin/java.exe" -jar "$Tools/lib/apksigner.jar" verify --verbose $apk
Invoke-BuildTool "$Tools/zipalign.exe" -c 4 $apk
Invoke-BuildTool "$Tools/aapt2.exe" dump badging $apk
Copy-Item $apk build/Controle-dos-Pais-v0.4.11-teste.apk -Force
