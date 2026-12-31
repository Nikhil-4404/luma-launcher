#requires -Version 7.4
[CmdletBinding()]
param([switch]$Restore,[switch]$Portable,[switch]$ShowRecoveryCode)
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
. "$PSScriptRoot\ReleaseChecks.ps1"
$keys="$root\.local\signing"
$store="$root\Recovery\luma-$LumaSigner.dpapi"
$names='luma.p12','key.pass'
$scope=[Security.Cryptography.DataProtectionScope]::CurrentUser
function Write-NewRecoveryFile([string]$path,[byte[]]$data){
    $file=[IO.File]::Open($path,'CreateNew','Write')
    try{$file.Write($data);$file.Flush($true)}finally{$file.Dispose()}
}
$portableFile="$root\Recovery\Luma-signing-v1.lumabackup"
$codeFile="$root\.local\recovery-code.dpapi"
if($ShowRecoveryCode){
    if($Restore -or !(Test-Path -LiteralPath $portableFile)){throw 'Create the portable archive first.'}
    Add-Type -AssemblyName System.Windows.Forms
    $key=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($codeFile),$null,$scope)
    try{
        # Keep the code out of console output, transcripts and command history.
        $code=[Convert]::ToHexString($key) -replace '(.{8})(?!$)','$1 '
        [Windows.Forms.MessageBox]::Show("Store this recovery code separately from the archive. Keep it private.$([Environment]::NewLine)$code",'Luma signing recovery') | Out-Null
    }finally{[Array]::Clear($key);$code=$null}
    return
}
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
            $content=$memory.ToArray()
            try{$protected=[Security.Cryptography.ProtectedData]::Protect($content,$null,$scope)}finally{[Array]::Clear($content)}
            New-Item -ItemType Directory -Path "$root\Recovery" -Force|Out-Null
            Write-NewRecoveryFile $store $protected
        }finally{$memory.Dispose()}
    }
}
if(!$Portable){
    $bytes=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($store),$null,$scope)
}else{
    if($Restore){
        $answer=Read-Host 'Enter the 64-digit hexadecimal Luma recovery code' -AsSecureString
        try{
            $key=[Convert]::FromHexString(([Net.NetworkCredential]::new('',$answer).Password -replace '\s',''))
        }catch{throw 'Invalid recovery code.'}finally{$answer.Dispose()}
    }else{
        if(!(Test-Path -LiteralPath $codeFile)){
            if(Test-Path -LiteralPath $portableFile){throw 'Existing archive requires its original recovery code.'}
            $raw=[Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
            try{Write-NewRecoveryFile $codeFile ([Security.Cryptography.ProtectedData]::Protect($raw,$null,$scope))}
            finally{[Array]::Clear($raw)}
        }
        $key=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($codeFile),$null,$scope)
    }
    try{
        if($key.Length -ne 32){throw 'Invalid recovery code length.'}
        $aes=[Security.Cryptography.AesGcm]::new($key,16)
        $aad=[Text.Encoding]::ASCII.GetBytes("Luma-v1-$LumaSigner")
        if(!$Restore -and !(Test-Path -LiteralPath $portableFile)){
            $plain=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($store),$null,$scope)
            try{
                $nonce=[Security.Cryptography.RandomNumberGenerator]::GetBytes(12)
                $tag=[byte[]]::new(16)
                $cipher=[byte[]]::new($plain.Length)
                $aes.Encrypt($nonce,$plain,$cipher,$tag,$aad)
                Write-NewRecoveryFile $portableFile ($nonce+$tag+$cipher)
            }finally{[Array]::Clear($plain)}
        }
        # Authenticate the saved archive before parsing or restoring either credential.
        $length=(Get-Item -LiteralPath $portableFile).Length
        if($length -le 28 -or $length -gt 3MB){throw 'Invalid archive length.'}
        $payload=[IO.File]::ReadAllBytes($portableFile)
        $bytes=[byte[]]::new($payload.Length-28)
        try{$aes.Decrypt([byte[]]$payload[0..11],[byte[]]$payload[28..($payload.Length-1)],[byte[]]$payload[12..27],$bytes,$aad)}
        catch{throw 'Recovery code, signing identity or archive does not match.'}
    }finally{if($aes){$aes.Dispose()};[Array]::Clear($key)}
}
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
if($Portable){Write-Output 'Verified encrypted portable archive. Store the recovery code separately using -ShowRecoveryCode.'}
else{Write-Output 'Verified same-profile recovery archive for the official signing identity.'}
