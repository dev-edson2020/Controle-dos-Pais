$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$folder=Join-Path $PSScriptRoot '..\artifacts'
New-Item -Path $folder -ItemType Directory -Force | Out-Null
$b = New-Object System.Drawing.Bitmap(64,64)
$g = [System.Drawing.Graphics]::FromImage($b)
$g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.Clear([System.Drawing.Color]::Transparent)
$shield = New-Object System.Drawing.Drawing2D.GraphicsPath
$shield.AddPolygon([System.Drawing.PointF[]]@(
    [System.Drawing.PointF]::new(32,3),[System.Drawing.PointF]::new(58,13),
    [System.Drawing.PointF]::new(58,32),[System.Drawing.PointF]::new(52,46),
    [System.Drawing.PointF]::new(32,61),[System.Drawing.PointF]::new(12,46),
    [System.Drawing.PointF]::new(6,32),[System.Drawing.PointF]::new(6,13)
))
$base=New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(18,56,73))
$mint=New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(130,236,208))
$g.FillPath($base,$shield)
$g.FillPolygon($mint,[System.Drawing.PointF[]]@(
    [System.Drawing.PointF]::new(14,27),[System.Drawing.PointF]::new(32,12),
    [System.Drawing.PointF]::new(50,27),[System.Drawing.PointF]::new(46,32),
    [System.Drawing.PointF]::new(32,20),[System.Drawing.PointF]::new(18,32)
))
$g.FillPolygon($mint,[System.Drawing.PointF[]]@(
    [System.Drawing.PointF]::new(23,32),[System.Drawing.PointF]::new(32,26),
    [System.Drawing.PointF]::new(41,32),[System.Drawing.PointF]::new(41,45),
    [System.Drawing.PointF]::new(35,45),[System.Drawing.PointF]::new(35,37),
    [System.Drawing.PointF]::new(29,37),[System.Drawing.PointF]::new(29,45),[System.Drawing.PointF]::new(23,45)
))
$icon=[System.Drawing.Icon]::FromHandle($b.GetHicon())
$stream=[System.IO.File]::Create((Join-Path $folder 'controle.ico'))
try {$icon.Save($stream)} finally {$stream.Dispose();$icon.Dispose();$g.Dispose();$b.Dispose();$shield.Dispose();$base.Dispose();$mint.Dispose()}
