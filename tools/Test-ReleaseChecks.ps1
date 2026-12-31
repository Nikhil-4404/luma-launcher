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
'Unreviewed privacy text' | Set-Content -LiteralPath "$test\PRIVACY.md"
Assert-Rejected { $root=$test; Assert-LumaPackage $other } 'Packaged privacy notice differs'
Assert-Rejected { function Get-LumaApkPolicy { 'Unexpected test permission' }; Assert-LumaPackage $other } 'APK policy changed'
Write-Output "Test-only APK for isolated emulator update rejection — $other"

# Exercise recovery in a disposable project which trusts only the test certificate.
$fixture="$test\recovery"
New-Item -ItemType Directory -Path "$fixture\tools","$fixture\.local\signing" -Force | Out-Null
Copy-Item -LiteralPath "$root\environment.ps1" -Destination $fixture
Copy-Item -LiteralPath "$PSScriptRoot\SigningBackup.ps1" -Destination "$fixture\tools"
Copy-Item -LiteralPath "$test\luma.p12","$test\key.pass" -Destination "$fixture\.local\signing"
$testId=Get-LumaKeyFingerprint $test
(Get-Content -LiteralPath "$PSScriptRoot\ReleaseChecks.ps1" -Raw).Replace($LumaSigner,$testId) |
    Set-Content -LiteralPath "$fixture\tools\ReleaseChecks.ps1"
$backup="$fixture\tools\SigningBackup.ps1"
& $backup -Portable | Out-Null
$code=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes("$fixture\.local\recovery-code.dpapi"),$null,'CurrentUser')
Rename-Item -LiteralPath "$fixture\.local" -NewName 'original-profile'
& {
    function Read-Host { ConvertTo-SecureString $answerText -AsPlainText -Force }
    $answerText='0'*64
    Assert-Rejected { & $backup -Restore -Portable } 'Recovery code, signing identity or archive'
    if(Test-Path "$fixture\.local\signing\luma.p12"){throw 'Invalid code wrote credentials.'}
    $answerText=[Convert]::ToHexString($code)
    & $backup -Restore -Portable | Out-Null
    foreach($file in 'key.pass','luma.p12'){
        if((Get-FileHash "$test\$file").Hash -ne (Get-FileHash "$fixture\.local\signing\$file").Hash){throw 'Recovery mismatch.'}
    }
    $archive="$fixture\Recovery\Luma-signing-v1.lumabackup"
    $bad=[IO.File]::ReadAllBytes($archive)
    $bad[-1]=$bad[-1] -bxor 1
    [IO.File]::WriteAllBytes($archive,$bad)
    Assert-Rejected { & $backup -Restore -Portable } 'Recovery code, signing identity or archive'
}
[Array]::Clear($code)
Write-Output 'Test key restored byte-for-byte from the portable archive without the original profile files.'
