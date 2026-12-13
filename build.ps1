param([string]$SdkRoot=(Join-Path $PSScriptRoot '..\sdk'),[string]$KeyDir=(Join-Path $PSScriptRoot '..\private-njmu-key'))
$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
function Check-Exit { if ($LASTEXITCODE -ne 0) {throw "Build step failed: $LASTEXITCODE"} }
function Locate([string]$leaf) {
    $f=Get-ChildItem -LiteralPath $SdkRoot -Filter $leaf -File -Recurse | Select-Object -First 1
    if (!$f) {throw "Missing SDK file: $leaf"}
    return $f.FullName
}
$jar=Locate 'android.jar'
$aapt=Locate 'aapt2.exe'
$align=Locate 'zipalign.exe'
$d8=Locate 'd8.jar'
$sign=Locate 'apksigner.jar'
$dir=Join-Path $PSScriptRoot ('out\'+[guid]::NewGuid().ToString())
$null=New-Item -ItemType Directory -Path "$dir\gen","$dir\classes","$dir\dex","$dir\test" -Force
javac -encoding UTF-8 -d "$dir\test" src\local\njmu\wifi\Policy.java src\local\njmu\wifi\Provider.java tests\PolicyTest.java
Check-Exit
java -cp "$dir\test" local.njmu.wifi.PolicyTest
Check-Exit
& $aapt compile --dir res -o "$dir\res.zip"
Check-Exit
& $aapt link -o "$dir\unsigned.apk" -I $jar --manifest AndroidManifest.xml --java "$dir\gen" "$dir\res.zip"
Check-Exit
$src=@(Get-ChildItem src,"$dir\gen" -Recurse -Filter *.java | ForEach-Object FullName)
javac -encoding UTF-8 --release 8 -cp $jar -d "$dir\classes" @src
Check-Exit
jar cf "$dir\classes.jar" -C "$dir\classes" .
Check-Exit
java -cp $d8 com.android.tools.r8.D8 --min-api 26 --lib $jar --output "$dir\dex" "$dir\classes.jar"
Check-Exit
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive=[IO.Compression.ZipFile]::Open("$dir\unsigned.apk",'Update')
try { $null=[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,"$dir\dex\classes.dex",'classes.dex') }
finally { $archive.Dispose() }
& $align -f 4 "$dir\unsigned.apk" "$dir\aligned.apk"
Check-Exit
$null=New-Item -ItemType Directory -Path $KeyDir -Force
$key=Join-Path $KeyDir 'njmu.p12'
if (!$env:NJMU_SIGN_PASS) {
$secret=Join-Path $KeyDir 'password.dpapi'
if (!(Test-Path $secret)) {
    if (Test-Path $key) {throw 'Missing protected password.'}
    $bytes=New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $p=ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force
    ConvertFrom-SecureString $p | Set-Content -LiteralPath $secret -Encoding ASCII
}
$p=Get-Content -LiteralPath $secret | ConvertTo-SecureString
$env:NJMU_SIGN_PASS=[Net.NetworkCredential]::new('signer',$p).Password
}
try {
    if (!(Test-Path $key)) {
        keytool -genkeypair -alias njmu -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity 10000 -storetype PKCS12 -keystore $key -storepass:env NJMU_SIGN_PASS -dname 'CN=Campus WiFi Personal Build' -noprompt
        Check-Exit
    }
    java -jar $sign sign --ks $key --ks-key-alias njmu --ks-pass env:NJMU_SIGN_PASS --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$dir\release.apk" "$dir\aligned.apk"
    Check-Exit
} finally { Remove-Item Env:NJMU_SIGN_PASS -ErrorAction SilentlyContinue }
java -jar $sign verify --verbose --print-certs "$dir\release.apk"
Check-Exit
& $align -c 4 "$dir\release.apk"
Check-Exit
& $aapt dump badging "$dir\release.apk"
Check-Exit
Copy-Item "$dir\release.apk" 'NJMU-WiFi-1.2.apk' -Force
Get-FileHash NJMU-WiFi-1.2.apk
