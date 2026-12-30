[CmdletBinding()]
param([switch]$Personal,[switch]$ReleaseOnly,[switch]$Offline)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
. .\environment.ps1
. .\tools\ReleaseChecks.ps1
if($ReleaseOnly -and !$Personal){throw 'Official builds require tests. Use -Personal for local previews.'}
$dir="$root\.local\signing"
if($Personal){
    $dir="$root\.local\development"
    if(!(Test-Path -LiteralPath $dir)){
        New-Item -ItemType Directory -Path $dir | Out-Null
        [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(36)) | Set-Content "$dir\key.pass" -Encoding ascii
        & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -storetype PKCS12 -keystore "$dir\luma.p12" -storepass:file "$dir\key.pass" -alias luma -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Luma Independent Build"
        if($LASTEXITCODE){throw 'Development key setup failed.'}
    }
    $signer=Get-LumaKeyFingerprint $dir
    if($signer -eq $LumaSigner){throw 'Development builds require a separate certificate.'}
}else{
    Assert-LumaOfficialKey $dir
    $previous=Get-ChildItem -LiteralPath "$root\Releases" -Filter 'Luma-*.apk' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.BaseName -match '^Luma-\d+\.\d+\.\d+$' -and $_.BaseName -ne "Luma-$LumaVersion" } |
        Sort-Object { [version]$_.BaseName.Substring(5) } -Descending | Select-Object -First 1
    $signer=$LumaSigner
}
$gradle="$root\.local\gradle-9.9.4\bin\gradle.bat"
if(!(Test-Path $gradle) -or !(Test-Path "$LumaTools\apksigner.bat") -or !(Test-Path "$env:ANDROID_HOME\platforms\android-36\android.jar")){
    if($Offline){throw 'Offline tools missing. Run setup.ps1 first.'}
    .\setup.ps1
}
if(!$Personal -and $previous){
    Assert-LumaSignature $previous.FullName
    $old=& "$LumaTools\aapt.exe" dump badging $previous.FullName
    if($LASTEXITCODE -or $old[0] -notmatch "^package: name='app\.cineproj\.luma' versionCode='(\d+)' " -or
       [int]$Matches[1] -ge $LumaCode -or [version]$previous.BaseName.Substring(5) -ge [version]$LumaVersion){
        throw 'Expected an upgrade from the last local Luma release.'
    }
}
$before=Get-LumaBuildDigest
$tasks=@('--no-daemon','--no-build-cache','--no-configuration-cache','--dependency-verification','strict','--console','plain')
if($Offline){$tasks+='--offline'}
if(!$ReleaseOnly){$tasks+=':app:testDebugUnitTest'}
& $gradle @tasks :app:assembleRelease
if($LASTEXITCODE){throw 'Build failed.'}
if($before -ne (Get-LumaBuildDigest)){throw 'Build inputs changed. Review the changes and build again.'}

# AGP builds without credentials. Only sign the package that passed the final manifest check.
$unsigned="$root\app\build\outputs\apk\release\app-release-unsigned.apk"
Assert-LumaPackage $unsigned
if(!$Personal){Assert-LumaOfficialKey $dir}
$stage="$root\.local\packages\$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory -Path $stage -Force | Out-Null
$name=if($Personal){'Luma-local.apk'}else{"Luma-$LumaVersion.apk"}
$signed="$stage\$name"
& "$LumaTools\apksigner.bat" sign --ks "$dir\luma.p12" --ks-key-alias luma --ks-pass "file:$dir\key.pass" --v4-signing-enabled false --out $signed $unsigned
if($LASTEXITCODE){throw 'APK signing failed.'}
Assert-LumaSignature $signed $signer
Assert-LumaPackage $signed
$sha=(Get-FileHash -Algorithm SHA256 -LiteralPath $signed).Hash.ToLowerInvariant()
if($Personal){
    Copy-Item -LiteralPath $signed -Destination "$root\Luma-local.apk" -Force
}else{
    $release="$root\Releases"
    New-Item -ItemType Directory -Path $release -Force | Out-Null
    $dest="$release\$name"
    if(Test-Path -LiteralPath $dest){
        if((Get-FileHash -LiteralPath $dest).Hash -ne $sha){throw "Version $LumaVersion already has a different APK. Preserved it. New candidate at $signed"}
    }else{[IO.File]::Copy($signed,$dest)}
    if((Get-FileHash -LiteralPath $dest).Hash -ne $sha){throw 'Release copy failed verification.'}
    "$sha  $name" | Set-Content "$dest.sha256" -Encoding ascii
    [ordered]@{
        package='app.cineproj.luma'; version=$LumaVersion; versionCode=$LumaCode
        apk=$name; sha256=$sha; certificateSha256=$signer; buildInputsSha256=$before
    } | ConvertTo-Json | Set-Content "$dest.json" -Encoding utf8
    Copy-Item -LiteralPath $dest -Destination "$root\Luma.apk" -Force
}
Write-Output "$name  SHA-256 $sha"
