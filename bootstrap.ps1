# Downloads public build dependencies from Nothing's official GitHub repos.
# Run from the project root. Review URLs before executing.
$ErrorActionPreference = "Stop"
$base = "https://raw.githubusercontent.com/Nothing-Developer-Programme"
$downloads = @(
    @{
        Url = "$base/GlyphMatrix-Developer-Kit/main/glyph-matrix-sdk-2.0.aar"
        Destination = "app/libs/glyph-matrix-sdk-2.0.aar"
        MinimumBytes = 10000
    },
    @{
        Url = "$base/GlyphMatrix-Example-Project/main/gradle/wrapper/gradle-wrapper.jar"
        Destination = "gradle/wrapper/gradle-wrapper.jar"
        MinimumBytes = 20000
    },
    @{
        Url = "$base/GlyphMatrix-Example-Project/main/gradlew.bat"
        Destination = "gradlew.bat"
        MinimumBytes = 100
    }
)
$project = $PSScriptRoot
foreach ($item in $downloads) {
    $dest = Join-Path $project $item.Destination
    $dir = Split-Path $dest -Parent
    New-Item -ItemType Directory -Path $dir -Force | Out-Null

    if ((Test-Path $dest) -and ((Get-Item $dest).Length -ge $item.MinimumBytes)) {
        Write-Host "Already present: $($item.Destination)"
        continue
    }

    Write-Host "Downloading: $($item.Url)"
    Invoke-WebRequest -Uri $item.Url -OutFile $dest
    if ((Get-Item $dest).Length -lt $item.MinimumBytes) {
        Remove-Item $dest -Force
        throw "Downloaded file looks incomplete: $($item.Destination)"
    }
    Write-Host "Saved: $($item.Destination)"
}
Write-Host "Bootstrap completed. Open this project folder in Android Studio."
