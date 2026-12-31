# These release expectations are independent of the generated APK.
$LumaVersion='1.0.0'
$LumaCode=25
$LumaSigner='cc6bb1bedbe2e46e16cf22de0a0effe7097cc60a64c1a8ea69d637f30ed9d4bb'
$LumaTools="$env:ANDROID_HOME\build-tools\36.0.0"

function Get-LumaKeyFingerprint([string]$Directory) {
    foreach($name in 'luma.p12','key.pass'){
        if(!(Test-Path -LiteralPath "$Directory\$name" -PathType Leaf)){throw 'Missing signing material. Restore the original credentials.'}
    }
    $info=& "$env:JAVA_HOME\bin\keytool.exe" '-J-Duser.language=en' '-J-Duser.country=US' -list -v -keystore "$Directory\luma.p12" -storetype PKCS12 -alias luma -storepass:file "$Directory\key.pass"
    if($LASTEXITCODE -or !($info -match 'PrivateKeyEntry')){throw 'Cannot verify the private key.'}
    $digest=($info -match '^\s*SHA256:\s*' | Select-Object -First 1) -replace '^\s*SHA256:\s*|:',''
    if($digest -notmatch '^[A-F0-9]{64}$'){throw 'Missing certificate fingerprint.'}
    $digest.ToLowerInvariant()
}

function Assert-LumaOfficialKey([string]$Directory) {
    if((Get-LumaKeyFingerprint $Directory) -ne $LumaSigner){throw 'Wrong signing certificate. Official packaging stopped.'}
}

function Get-LumaApkPolicy([string]$Path) {
    $aapt="$LumaTools\aapt.exe"
    $manifest=& $aapt dump xmltree $Path AndroidManifest.xml
    if($LASTEXITCODE -or !$manifest){throw 'Cannot inspect AndroidManifest.xml'}
    # Keep the complete component tree, permissions, export flags and startup entries.
    # Check version fields separately. Resource IDs can move between builds.
    $manifest -notmatch ' A: android:version(Code|Name)\(' -replace ' \(line=\d+\)$','' -replace ' \(Raw: .*\)$','' -replace '\(0x[0-9a-f]+\)=','=' -replace '=@0x[0-9a-f]+$','=@resource'
    $resources=& $aapt dump --values resources $Path
    if($LASTEXITCODE -or !$resources){throw 'Missing resource table'}
    foreach($attr in 'fullBackupContent','dataExtractionRules'){
        $row=@($manifest -match "android:$attr\(")
        if($row.Count -ne 1 -or $row[0] -notmatch '=@(0x[0-9a-f]+)$'){throw "Missing $attr"}
        $entry=@($resources|Select-String "^\s+resource $($Matches[1]) " -Context 0,1)
        if($entry.Count -ne 1 -or $entry[0].Context.PostContext[0] -notmatch '"(res/[^"]+\.xml)"'){throw "Unexpected $attr resource"}
        $rules=& $aapt dump xmltree $Path $Matches[1]
        if($LASTEXITCODE -or !$rules){throw "Cannot read $attr rules"}
        $rules -replace ' \(line=\d+\)$','' -replace ' \(Raw: .*\)$',''
    }
    $entries=& $aapt list $Path
    if($LASTEXITCODE -or !$entries){throw 'Cannot list APK entries'}
    $entries -match '(^lib/|\.(dex|so|apk|jar|p12|pfx|jks|pass|keystore|pem|key|dpapi|lumabackup)$)' | Sort-Object
}

function Assert-LumaPackage([string]$Path) {
    $info=& "$LumaTools\aapt.exe" dump badging $Path
    if($LASTEXITCODE -or !$info -or !$info[0].StartsWith("package: name='app.cineproj.luma' versionCode='$LumaCode' versionName='$LumaVersion' ")){
        throw 'Unexpected package name, version or version code.'
    }
    $archive=[IO.Compression.ZipFile]::OpenRead($Path)
    try{
        $notice=@($archive.Entries | Where-Object FullName -CEQ 'assets/PRIVACY.md')
        if($notice.Count -ne 1 -or $notice[0].Length -lt 1 -or $notice[0].Length -gt 64KB){throw 'Missing or invalid privacy notice.'}
        $stream=$notice[0].Open()
        try{$hash=(Get-FileHash -InputStream $stream -Algorithm SHA256).Hash}finally{$stream.Dispose()}
        if($hash -ne (Get-FileHash -LiteralPath "$root\PRIVACY.md" -Algorithm SHA256).Hash){throw 'Packaged privacy notice differs from PRIVACY.md.'}
    }finally{$archive.Dispose()}
    $baseline=Get-Content -LiteralPath "$PSScriptRoot\release-policy.txt"
    $actual=Get-LumaApkPolicy $Path
    if(($actual -join [char]10) -cne ($baseline -join [char]10)){
        Compare-Object $baseline $actual -CaseSensitive | Select-Object -First 12 | Out-Host
        throw 'APK policy changed. Review manifest, backup rules and executable entries before signing.'
    }
    & "$LumaTools\zipalign.exe" -c -P 16 4 $Path
    if($LASTEXITCODE){throw 'APK alignment check failed.'}
}

function Assert-LumaSignature([string]$Path,[string]$Expected=$LumaSigner) {
    $report=& "$LumaTools\apksigner.bat" verify --verbose --print-certs $Path
    if($LASTEXITCODE -or $report -notcontains 'Number of signers: 1' -or
        $report -notcontains "Signer #1 certificate SHA-256 digest: $Expected" -or
        !($report -match '^Verified using v[23] scheme .*: true$')){throw 'Invalid APK signature or unexpected signer.'}
}

function Get-LumaBuildDigest {
    [xml]$metadata=Get-Content -Raw -LiteralPath "$root/gradle/verification-metadata.xml"
    $config=$metadata.'verification-metadata'.configuration
    $artifacts=$metadata.'verification-metadata'.components.component.artifact
    if($config.'verify-metadata' -ne 'true' -or $config.'trusted-artifacts' -or !$artifacts){
        throw 'Strict Gradle dependency verification is required.'
    }
    foreach($artifact in $artifacts){
        if(@($artifact.sha256).Count -ne 1 -or $artifact.sha256.value -notmatch '^[a-f0-9]{64}$' -or $artifact.sha256.'also-trust'){
            throw "Expected one reviewed SHA-256 for $($artifact.name)."
        }
    }
    $paths=@('PRIVACY.md','app/build.gradle','app/rules.pro','app/gradle.lockfile','build.gradle','settings.gradle','gradle.properties',
             'buildscript-gradle.lockfile','gradle/verification-metadata.xml','tools/release-policy.txt',
             'build.ps1','setup.ps1','environment.ps1','tools/ReleaseChecks.ps1')
    $paths+=Get-ChildItem -LiteralPath "$root/app/src" -File -Recurse -Force | ForEach-Object { $_.FullName.Substring($root.Length+1).Replace('\','/') }
    $lines=foreach($p in ($paths|Sort-Object)){ "$((Get-FileHash -LiteralPath "$root/$p" -Algorithm SHA256).Hash)  $p" }
    [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData([Text.Encoding]::UTF8.GetBytes(($lines -join [char]10))))
}
