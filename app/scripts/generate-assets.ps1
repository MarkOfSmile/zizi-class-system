# 生成 APP 占位图标（无外部依赖，Windows PowerShell 5.1+）。
# 用法：powershell -ExecutionPolicy Bypass -File .\scripts\generate-assets.ps1
Add-Type -AssemblyName System.Drawing

$assets = Join-Path $PSScriptRoot '..\assets'
$accent = '#C43E0A'
$paper = '#F6F5F1'
$white = '#FFFFFF'

function New-SolidIcon {
    param([string]$Path, [int]$Size, [string]$Background, [string]$Foreground, [string]$Text, [float]$FontSize)
    $bitmap = New-Object System.Drawing.Bitmap $Size, $Size
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    if ($Background -eq 'transparent') {
        $graphics.Clear([System.Drawing.Color]::Transparent)
    } else {
        $graphics.Clear([System.Drawing.ColorTranslator]::FromHtml($Background))
    }
    $font = New-Object System.Drawing.Font('Segoe UI', $FontSize, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $brush = New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml($Foreground))
    $format = New-Object System.Drawing.StringFormat
    $format.Alignment = [System.Drawing.StringAlignment]::Center
    $format.LineAlignment = [System.Drawing.StringAlignment]::Center
    $rect = New-Object System.Drawing.RectangleF 0, 0, $Size, $Size
    $graphics.DrawString($Text, $font, $brush, $rect, $format)
    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $brush.Dispose()
    $font.Dispose()
    $format.Dispose()
    $graphics.Dispose()
    $bitmap.Dispose()
}

function New-CircleIcon {
    param([string]$Path, [int]$Size, [string]$Background, [string]$Foreground, [string]$Text, [float]$FontSize)
    $bitmap = New-Object System.Drawing.Bitmap $Size, $Size
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $graphics.Clear([System.Drawing.Color]::Transparent)
    $margin = [int]($Size * 0.2)
    $diameter = $Size - ($margin * 2)
    $circleBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml($Background))
    $graphics.FillEllipse($circleBrush, $margin, $margin, $diameter, $diameter)
    $font = New-Object System.Drawing.Font('Segoe UI', $FontSize, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $textBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.ColorTranslator]::FromHtml($Foreground))
    $format = New-Object System.Drawing.StringFormat
    $format.Alignment = [System.Drawing.StringAlignment]::Center
    $format.LineAlignment = [System.Drawing.StringAlignment]::Center
    $rect = New-Object System.Drawing.RectangleF 0, 0, $Size, $Size
    $graphics.DrawString($Text, $font, $textBrush, $rect, $format)
    $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $circleBrush.Dispose()
    $textBrush.Dispose()
    $font.Dispose()
    $format.Dispose()
    $graphics.Dispose()
    $bitmap.Dispose()
}

New-SolidIcon -Path (Join-Path $assets 'icon.png') -Size 1024 -Background $accent -Foreground $white -Text 'S' -FontSize 560
New-CircleIcon -Path (Join-Path $assets 'splash-icon.png') -Size 1024 -Background $accent -Foreground $white -Text 'S' -FontSize 300
New-SolidIcon -Path (Join-Path $assets 'favicon.png') -Size 64 -Background $accent -Foreground $white -Text 'S' -FontSize 36
New-CircleIcon -Path (Join-Path $assets 'android-icon-foreground.png') -Size 1024 -Background $accent -Foreground $white -Text 'S' -FontSize 300
New-SolidIcon -Path (Join-Path $assets 'android-icon-background.png') -Size 1024 -Background $paper -Foreground $paper -Text '' -FontSize 1
New-SolidIcon -Path (Join-Path $assets 'android-icon-monochrome.png') -Size 1024 -Background 'transparent' -Foreground '#000000' -Text 'S' -FontSize 560

Write-Output 'assets generated'
