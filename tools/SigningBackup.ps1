# Local recovery against accidental deletion. Requires the same Windows profile.
[CmdletBinding()]
param([switch]$Restore)
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
. "$PSScriptRoot\ReleaseChecks.ps1"
$keys="$root\.local\signing"
$store="$root\Recovery\luma-$LumaSigner.dpapi"
$names='luma.p12','key.pass'
$scope=[Security.Cryptography.DataProtectionScope]::CurrentUser
if(!$Restore){
    Assert-LumaOfficialKey $keys
    if(!(Test-Path -LiteralPath $store)){
        $memory=[IO.MemoryStream]::new()
        try{
            $zip=[IO.Compression.ZipArchive]::new($memory,'Create',$true)
            try{
                foreach($name in $names){
                    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$keys\$name",$name) | Out-Null
                }
            }finally{$zip.Dispose()}
            $protected=[Security.Cryptography.ProtectedData]::Protect($memory.ToArray(),$null,$scope)
            New-Item -ItemType Directory -Path "$root\Recovery" -Force|Out-Null
            $file=[IO.File]::Open($store,'CreateNew','Write')
            try{$file.Write($protected)}finally{$file.Dispose()}
        }finally{$memory.Dispose()}
    }
}
$bytes=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($store),$null,$scope)
$zip=[IO.Compression.ZipArchive]::new([IO.MemoryStream]::new($bytes),'Read')
try{
    foreach($name in $names){
        $entry=$zip.GetEntry($name)
        if(!$entry -or $entry.Length -lt 1 -or $entry.Length -gt 1MB){throw 'Invalid signing backup.'}
        $path="$keys\$name"
        if(Test-Path -LiteralPath $path){
            $stream=$entry.Open()
            try{$hash=(Get-FileHash -InputStream $stream).Hash}finally{$stream.Dispose()}
            if($hash -ne (Get-FileHash -LiteralPath $path).Hash){throw 'Backup mismatch. No existing credential will be replaced.'}
        }elseif(!$Restore){throw 'Missing original credential.'}
    }
    if($Restore){
        New-Item -ItemType Directory -Path $keys -Force|Out-Null
        foreach($name in $names){
            if(!(Test-Path -LiteralPath "$keys\$name")){
                [IO.Compression.ZipFileExtensions]::ExtractToFile($zip.GetEntry($name),"$keys\$name",$false)
            }
        }
        Assert-LumaOfficialKey $keys
    }
}finally{$zip.Dispose();[Array]::Clear($bytes)}
Write-Output 'Verified same-profile recovery archive for the official signing identity.'
