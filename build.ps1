$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$tools=Join-Path $PSScriptRoot '.tools'
if(!(Test-Path $tools) -and (Test-Path ../.tools/android-35/android.jar)){
 $tools=(Resolve-Path ../.tools).Path
}
$env:JAVA_HOME=(Get-Item "$tools/jdk*/bin/java.exe").Directory.Parent.FullName
$env:Path="$env:JAVA_HOME\bin;$tools\android-15;$env:Path"
$platform="$tools\android-35\android.jar"
function Invoke-OdmtTool {
 $tool,$parameters=$args
 & $tool @parameters
 if($LASTEXITCODE){throw "$tool failed"}
}
$out="build/"+[guid]::NewGuid().ToString()
New-Item -ItemType Directory "$out/classes","$out/assets" | Out-Null
Copy-Item index.html "$out/assets/"
New-Item -ItemType Directory "$out/gen" | Out-Null
Invoke-OdmtTool aapt package -f -m -J "$out/gen" -M AndroidManifest.xml -S res -I $platform
$sources=@((Get-ChildItem -File src/*.java).FullName)+@((Get-ChildItem "$out/gen" -Recurse -Filter R.java).FullName)
Invoke-OdmtTool javac -encoding UTF-8 --release 8 -classpath $platform -d "$out/classes" @sources
Invoke-OdmtTool javac -encoding UTF-8 --release 8 -d $out src/Meter.java tests/MeterTest.java
Invoke-OdmtTool java -cp $out local.odmt.trips.MeterTest
Invoke-OdmtTool javac -encoding UTF-8 --release 8 -classpath "$tools/json.jar" -d $out src/TripTotal.java tests/TripTotalTest.java
Invoke-OdmtTool java -ea -cp "$out;$tools/json.jar" local.odmt.trips.TripTotalTest
Invoke-OdmtTool jar cf "$out/code.jar" -C "$out/classes" .
Invoke-OdmtTool d8.bat --min-api 26 --lib $platform --output $out "$out/code.jar"
Invoke-OdmtTool aapt package -f -M AndroidManifest.xml -A "$out/assets" -S res -I $platform -F "$out/base.apk"
Push-Location $out
try {Invoke-OdmtTool aapt add base.apk classes.dex} finally {Pop-Location}
Invoke-OdmtTool zipalign -f 4 "$out/base.apk" "$out/aligned.apk"
$key="$tools/odmt.p12"
$secret="$tools/odmt.dpapi"
try {
 if(!(Test-Path $key) -and !(Test-Path $secret)){
    if(Test-Path ODMT.apk){throw "Missing original signing key"}
    $env:ODMTPASS=[guid]::NewGuid().ToString('N')
    ConvertTo-SecureString $env:ODMTPASS -AsPlainText -Force | ConvertFrom-SecureString | Set-Content $secret
 }else{
    $secure=Get-Content $secret | ConvertTo-SecureString
    $env:ODMTPASS=[System.Net.NetworkCredential]::new('',$secure).Password
 }
 if(!(Test-Path $key)){
    if(Test-Path ODMT.apk){throw "Missing original signing key"}
    Invoke-OdmtTool keytool -genkeypair -alias odmt -keystore $key -storetype PKCS12 '-storepass:env' ODMTPASS -keyalg RSA -keysize 3072 -validity 10000 -dname CN=ODMT
 }
 Invoke-OdmtTool apksigner.bat sign --ks $key --ks-pass env:ODMTPASS --out "$out/ODMT.apk" "$out/aligned.apk"
}finally{$env:ODMTPASS=$null}
Invoke-OdmtTool apksigner.bat verify --verbose "$out/ODMT.apk"
Invoke-OdmtTool aapt dump permissions "$out/ODMT.apk"
Copy-Item "$out/ODMT.apk" ODMT.apk -Force
Get-FileHash ODMT.apk | Format-List
