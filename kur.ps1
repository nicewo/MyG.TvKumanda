# Derler ve kablosuz ADB'deki telefona kurar
Set-Location $PSScriptRoot
if(!$env:JAVA_HOME){ $env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName }
& .\gradlew.bat -q assembleDebug; if($LASTEXITCODE){exit 1}
$adb='C:\Program Files (x86)\Android\android-sdk\platform-tools\adb.exe'
$t=(& $adb mdns services | Select-String '_adb-tls-connect\S*\s+(\d+\.\d+\.\d+\.\d+:\d+)').Matches[0].Groups[1].Value
& $adb connect $t
& $adb -s $t install -r -g app\build\outputs\apk\debug\app-debug.apk
