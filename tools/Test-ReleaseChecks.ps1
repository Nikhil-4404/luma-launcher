# Exercise release failures with an unrelated key and the unsigned Gradle output.
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
. "$PSScriptRoot\ReleaseChecks.ps1"
function Assert-Rejected([scriptblock]$Check,[string]$Message) {
    try { & $Check } catch {
        if($_.Exception.Message -notlike "$Message*"){throw}
        Write-Output "Rejected as expected — $Message"
        return
    }
    throw "Guard failed — $Message"
}
$test="$root\.local\release-tests\$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory -Path $test -Force | Out-Null
Assert-Rejected { Assert-LumaOfficialKey $test } 'Missing signing material'
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(36)) | Set-Content "$test\key.pass" -Encoding ascii
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -storetype PKCS12 -keystore "$test\luma.p12" -storepass:file "$test\key.pass" -alias luma -keyalg RSA -keysize 2048 -validity 7 -dname 'CN=Luma Test Only'
if($LASTEXITCODE){throw 'Test key generation failed.'}
Assert-Rejected { Assert-LumaOfficialKey $test } 'Wrong signing certificate'
$unsigned="$root\app\build\outputs\apk\release\app-release-unsigned.apk"
$other="$test\wrong.apk"
& "$LumaTools\apksigner.bat" sign --ks "$test\luma.p12" --ks-key-alias luma --ks-pass "file:$test\key.pass" --v4-signing-enabled false --out $other $unsigned
if($LASTEXITCODE){throw 'Test signing failed.'}
Assert-LumaSignature $other (Get-LumaKeyFingerprint $test)
Assert-Rejected { Assert-LumaSignature $other } 'Invalid APK signature'
Assert-Rejected { $LumaCode++; Assert-LumaPackage $other } 'Unexpected package name'
Assert-Rejected { function Get-LumaApkPolicy { 'Unexpected test permission' }; Assert-LumaPackage $other } 'APK policy changed'
Write-Output "Test-only APK for isolated emulator update rejection — $other"
