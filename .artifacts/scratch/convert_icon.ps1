Add-Type -AssemblyName System.Drawing

$srcPath = "D:\OrbitLab\OrbitLab\app\src\main\res\drawable\iconapp.jpeg"

if (-not (Test-Path $srcPath)) {
    Write-Error "Source image not found: $srcPath"
    exit 1
}

$srcImage = [System.Drawing.Image]::FromFile($srcPath)

function Make-Icon($size, $isRound, $outputPath) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality

    $g.Clear([System.Drawing.Color]::Transparent)

    if ($isRound) {
        $path = New-Object System.Drawing.Drawing2D.GraphicsPath
        $path.AddEllipse(0, 0, $size, $size)
        $g.SetClip($path)
    }

    # Draw scaled image into rectangle
    $g.DrawImage($srcImage, 0, 0, $size, $size)

    $dir = [System.IO.Path]::GetDirectoryName($outputPath)
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }

    $bmp.Save($outputPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
}

$baseResDir = "D:\OrbitLab\OrbitLab\app\src\main\res"

$densities = @(
    @{ folder = "mipmap-mdpi"; size = 48 },
    @{ folder = "mipmap-hdpi"; size = 72 },
    @{ folder = "mipmap-xhdpi"; size = 96 },
    @{ folder = "mipmap-xxhdpi"; size = 144 },
    @{ folder = "mipmap-xxxhdpi"; size = 192 }
)

foreach ($d in $densities) {
    $outSquare = Join-Path $baseResDir "$($d.folder)\ic_launcher.png"
    $outRound = Join-Path $baseResDir "$($d.folder)\ic_launcher_round.png"

    Make-Icon -size $d.size -isRound $false -outputPath $outSquare
    Make-Icon -size $d.size -isRound $true -outputPath $outRound
    Write-Host "Generated $($d.folder) icons ($($d.size)x$($d.size))"
}

$srcImage.Dispose()
