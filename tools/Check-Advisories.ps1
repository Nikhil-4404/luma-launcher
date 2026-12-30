# Maintainer-only online check. Send public Maven package names and versions to OSV.
$ErrorActionPreference='Stop'
[xml]$metadata=Get-Content -Raw -LiteralPath "$PSScriptRoot\..\gradle\verification-metadata.xml"
$queries=@(foreach($component in $metadata.'verification-metadata'.components.component){
    if(!($component.artifact.name -match '\.(aar|jar)$')){continue}
    $name=$component.group+':'+$component.name
    if($name -notmatch '^[\w.-]+:[\w.-]+$' -or $name -match 'cineproj|luma' -or $component.version -notmatch '^[\w.+-]+$'){
        throw 'Unexpected dependency coordinate. Review before querying OSV.'
    }
    @{package=@{ecosystem='Maven';name=$name}; version=$component.version}
})
if(!$queries.Count){throw 'Empty dependency list.'}
$matchesFound=0
for($i=0;$i -lt $queries.Count;$i+=75){
    $batch=@($queries[$i..([Math]::Min($i+74,$queries.Count-1))])
    $body=@{queries=$batch}|ConvertTo-Json -Depth 5 -Compress
    $reply=Invoke-RestMethod -Method Post -Uri 'https://api.osv.dev/v1/querybatch' -Body $body -ContentType 'application/json' -TimeoutSec 35 -MaximumRedirection 0
    if($reply.results.Count -ne $batch.Count){throw 'Incomplete advisory response.'}
    for($j=0;$j -lt $batch.Count;$j++){
        $result=$reply.results[$j]
        if($null -eq $result -or $result.next_page_token -or $result.error){throw 'Incomplete advisory result.'}
        if($result.vulns){
            $matchesFound++
            Write-Output "$($batch[$j].package.name) $($batch[$j].version) $($result.vulns.id -join ', ')"
        }
    }
}
if($matchesFound){throw "OSV matched $matchesFound packages. Review before publishing."}
Write-Output "OSV returned no matches for $($queries.Count) Maven library versions in the verification manifest."
