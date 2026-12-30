[CmdletBinding(DefaultParameterSetName='Local')]
param([Parameter(ParameterSetName='Draft')][switch]$ForPublication,
      [Parameter(ParameterSetName='Download')][string]$Downloaded)
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
. "$PSScriptRoot\ReleaseChecks.ps1"
Set-Location -LiteralPath $root
$name="Luma-$LumaVersion.apk"
$approved="$root\Releases\$name"
$path=if($Downloaded){(Resolve-Path -LiteralPath $Downloaded).Path}else{$approved}
Assert-LumaSignature $path
Assert-LumaPackage $path
$sha=(Get-FileHash -LiteralPath $path).Hash.ToLowerInvariant()
if((Get-Content -LiteralPath "$approved.sha256" -Raw).TrimEnd() -cne "$sha  $name" -or
   (Get-FileHash -LiteralPath $approved).Hash -ne $sha){throw 'APK digest differs from the approved release.'}
$expected=[ordered]@{
    package='app.cineproj.luma'; version=$LumaVersion; versionCode=$LumaCode
    apk=$name; sha256=$sha; certificateSha256=$LumaSigner; buildInputsSha256=Get-LumaBuildDigest
}
$record=Get-Content -Raw -LiteralPath "$approved.json" | ConvertFrom-Json -AsHashtable
foreach($field in $expected.Keys){
    if($record[$field] -cne $expected[$field]){throw "Release record mismatch for $field."}
}
Write-Output "Verified $name with the official certificate and SHA-256 $sha"
if(!$ForPublication){return}

$dirty=git status --porcelain --untracked-files=all
if($LASTEXITCODE -or $dirty){throw 'Publication requires a clean, reviewed commit.'}
$origin=git remote get-url origin
if($LASTEXITCODE -or $origin -cne 'https://github.com/Nikhil-4404/luma-launcher.git'){throw 'Unexpected origin.'}
$head=git rev-parse HEAD
if($LASTEXITCODE -or $head -notmatch '^[a-f0-9]{40}$'){throw 'Missing source commit.'}
$tag="refs/tags/v$LumaVersion"
$local=git rev-parse --verify "$tag^{}"
if($LASTEXITCODE -or $local -ne $head){throw 'Local tag does not match HEAD.'}
$remote=git ls-remote --exit-code origin refs/heads/main "$tag^{}"
if($LASTEXITCODE -or $remote -cnotcontains "$head$([char]9)refs/heads/main" -or $remote -cnotcontains "$head$([char]9)$tag^{}"){
    throw 'Remote main and the annotated version tag must both match the reviewed commit.'
}
& "$PSScriptRoot\Check-Advisories.ps1"
$expected['sourceCommit']=$head
$expected|ConvertTo-Json|Set-Content -LiteralPath "$root\Releases\Luma-$LumaVersion-verification.json" -Encoding utf8
Write-Output "Created the draft verification record for $head. No upload performed."
