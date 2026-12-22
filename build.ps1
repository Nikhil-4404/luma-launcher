param([switch]$ReleaseOnly)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
. .\environment.ps1
if(!(Test-Path "$root\.local\gradle-8.13\bin\gradle.bat")){.\setup.ps1}
$dir="$root\.local\signing"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
if(!(Test-Path "$dir\luma.p12")){
    if(!(Test-Path "$dir\key.pass")){
        $bytes=New-Object byte[] 36
        $random=[Security.Cryptography.RandomNumberGenerator]::Create()
        $random.GetBytes($bytes)
        $random.Dispose()
        [Convert]::ToBase64String($bytes) | Set-Content "$dir\key.pass" -Encoding ascii
    }
    keytool.exe -genkeypair -storetype PKCS12 -keystore "$dir\luma.p12" -storepass:file "$dir\key.pass" -alias luma -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Luma Personal"
    if($LASTEXITCODE){throw 'Signing setup failed'}
}
$tasks = @(':app:assembleRelease')
if (!$ReleaseOnly) { $tasks = @(':app:testDebugUnitTest') + $tasks }
gradle.bat --no-daemon --console plain @tasks
if($LASTEXITCODE){throw 'Gradle build failed'}
$apk='app\build\outputs\apk\release\app-release.apk'
apksigner.bat verify --verbose $apk
if($LASTEXITCODE){throw 'Signature verification failed'}
# Android Home syncing uses the standard wallpaper permission.
$permissions = & aapt.exe dump permissions $apk
if ($LASTEXITCODE -or !$permissions) { throw 'Cannot inspect release permissions' }
if (!($permissions -match "name='android\.permission\.SET_WALLPAPER'")) {
    throw 'Missing SET_WALLPAPER permission for Home sync.'
}
Write-Output 'Verified Android Home wallpaper permission.'
# Service binding requirements appear on components, outside the uses-permission list.
$manifest = & aapt.exe dump xmltree $apk AndroidManifest.xml
if ($LASTEXITCODE -or !$manifest) { throw 'Cannot inspect the signed Android manifest' }
if ($manifest -match 'BIND_ACCESSIBILITY_SERVICE|android\.accessibilityservice\.AccessibilityService|BIND_NOTIFICATION_LISTENER_SERVICE|android\.permission\.(READ_SMS|RECEIVE_SMS)') {
    throw 'Unexpected accessibility service, notification listener or SMS access in the signed release.'
}
Write-Output 'Verified release has no accessibility service, notification listener or SMS read/receive permission.'
Copy-Item -LiteralPath $apk -Destination "$root\Luma.apk" -Force
Get-FileHash -LiteralPath "$root\Luma.apk"
