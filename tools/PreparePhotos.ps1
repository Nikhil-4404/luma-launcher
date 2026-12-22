# Package the selected CC0 photographs as portrait JPEGs and fast previews.
# Source files are kept in the project cache. Builds use the bundled outputs offline.
$ErrorActionPreference='Stop'
. "$PSScriptRoot\..\environment.ps1"
Add-Type -AssemblyName System.Drawing
$assets="$root\app\src\main\assets"
$inputFolder="$root\.local\v06\photos"
$codec=[System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object {$_.MimeType -eq "image/jpeg"}
function Write-PhotoSize([Drawing.Image]$image,[int]$height,[int]$center,[int]$quality,[string]$destination){
    $width=[int]($height*.45)
    $scale=[math]::Max($width/$image.Width,$height/$image.Height)
    $sw=[int]($width/$scale)
    $sh=[int]($height/$scale)
    $left=[int][math]::Clamp([double]($image.Width*$center/100-$sw/2),[double]0,[double]($image.Width-$sw))
    $top=[int](($image.Height-$sh)/2)
    $dest=[Drawing.Bitmap]::new($width,$height,[Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $canvas=[Drawing.Graphics]::FromImage($dest)
    $parameters=[Drawing.Imaging.EncoderParameters]::new(1)
    try{
        $canvas.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $canvas.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $canvas.DrawImage($image,[Drawing.Rectangle]::new(0,0,$width,$height),$left,$top,$sw,$sh,[Drawing.GraphicsUnit]::Pixel)
        $parameters.Param[0]=[Drawing.Imaging.EncoderParameter]::new([Drawing.Imaging.Encoder]::Quality,[long]$quality)
        $dest.Save($destination,$codec,$parameters)
    }finally{$parameters.Dispose();$canvas.Dispose();$dest.Dispose()}
}
$catalog=Import-Csv "$PSScriptRoot\photos.csv"
if($catalog.Count -ne 59 -or ($catalog.page|Sort-Object -Unique).Count -ne 59){throw 'Invalid photo set'}
$credits=foreach($slot in 0..59){
    if($slot -eq 55){
        [ordered]@{author="Luma";source="";license="Original"}
        continue
    }
    $row=$catalog | Where-Object {[int]$_.slot -eq $slot}
    if($row.page -notmatch '^[0-9]+$' -or $row.license -ne 'CC0' -or $row.source -notlike 'https://commons.wikimedia.org/wiki/File:*'){throw "Invalid record $slot"}
    $image=[Drawing.Image]::FromFile("$inputFolder\$($row.page).jpg")
    try{
        $height=[int]([math]::Floor([math]::Min(3200.0,[math]::Min($image.Height,$image.Width/.45))/20)*20)
        if($height -lt 2400){throw "Too small $slot"}
        Write-PhotoSize $image $height $row.center 88 "$assets\walls\$slot.jpg"
        Write-PhotoSize $image 600 $row.center 86 "$assets\thumbs\$slot.jpg"
    }finally{$image.Dispose()}
    [ordered]@{author=$row.author;source=$row.source;license=$row.license}
}
ConvertTo-Json -InputObject $credits -Compress | Set-Content "$assets\photo-credits.json" -Encoding utf8
Write-Output "Prepared 59 portrait photos and retained Autumn 1."
