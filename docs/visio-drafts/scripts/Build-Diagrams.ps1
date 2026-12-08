# Build eldercare course Visio diagrams (ER / entity attrs / sequence / flow)
param(
  [ValidateSet("entity","er","seq","flow","all")]
  [string]$Mode = "all",
  [int]$EntityFrom = 0,
  [int]$EntityTo = 30
)
$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $ScriptDir "Visio-Common.ps1")

$OutRoot = "D:\depstop\vue作业\2024010857-蒋顺\docs\visio-drafts"
$Bridge = "C:\Users\jiangshun\Documents\visio-drafts"
$dataPath = Join-Path $ScriptDir "diagram-data.json"
$data = Get-Content -Raw -Encoding UTF8 $dataPath | ConvertFrom-Json

New-Item -ItemType Directory -Force -Path (Join-Path $OutRoot "entity") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $OutRoot "er") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $OutRoot "seq") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $OutRoot "flow") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $Bridge "entity") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $Bridge "er") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $Bridge "seq") | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $Bridge "flow") | Out-Null

$logPath = Join-Path $OutRoot "build-batch.log"
function Log($m) {
  $line = "$(Get-Date -Format 'HH:mm:ss') $m"
  Add-Content -Path $logPath -Value $line -Encoding UTF8
  Write-Output $line
}

function Copy-ToBridge($src) {
  $name = Split-Path -Leaf $src
  $rel = $src.Substring($OutRoot.Length).TrimStart("\")
  $dest = Join-Path $Bridge $rel
  $destDir = Split-Path -Parent $dest
  if (-not (Test-Path $destDir)) { New-Item -ItemType Directory -Force -Path $destDir | Out-Null }
  Copy-Item -Force $src $dest
}

$visio = Get-VisioApp
if ($visio -is [Array]) { $visio = $visio[-1] }
Log "Visio ready"

function Add-Rect($page, $doc, $cx, $cy, $w, $h, $text, $fontPt) {
  $shape = $page.DrawRectangle($cx - $w/2, $cy - $h/2, $cx + $w/2, $cy + $h/2)
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 1.0
  Set-SongTi $shape $fontPt $doc
  return $shape
}

function Add-Oval($page, $doc, $cx, $cy, $w, $h, $text, $fontPt, $underline) {
  $shape = $page.DrawOval($cx - $w/2, $cy - $h/2, $cx + $w/2, $cy + $h/2)
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 0.75
  Set-SongTi $shape $fontPt $doc
  if ($underline) { Set-UnderlineText $shape }
  return $shape
}

function Add-Diamond($page, $doc, $cx, $cy, $w, $h, $text, $fontPt) {
  # diamond via polyline: top, right, bottom, left
  $pts = @(
    $cx, $cy + $h/2,
    $cx + $w/2, $cy,
    $cx, $cy - $h/2,
    $cx - $w/2, $cy,
    $cx, $cy + $h/2
  )
  $shape = $page.DrawPolyline([ref]$pts, 0)
  # DrawPolyline may not take ref array well - fallback DrawPolygon
  if (-not $shape) { throw "diamond failed" }
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 0.75
  Set-SongTi $shape $fontPt $doc
  return $shape
}

function Add-DiamondSafe($page, $doc, $cx, $cy, $w, $h, $text, $fontPt) {
  # Use four lines + text box approach via Drop if Basic Shapes available; else rotated square is wrong.
  # Draw closed path with DrawSpline? Simplest: DrawLine diamond outline as Shape via DrawPolyLine with SAFEARRAY.
  $xy = New-Object double[] 10
  $xy[0] = $cx;             $xy[1] = $cy + $h/2
  $xy[2] = $cx + $w/2;      $xy[3] = $cy
  $xy[4] = $cx;             $xy[5] = $cy - $h/2
  $xy[6] = $cx - $w/2;      $xy[7] = $cy
  $xy[8] = $cx;             $xy[9] = $cy + $h/2
  $shape = $page.DrawPolyline($xy, 0)
  try { $shape.CellsU("Geometry1.NoFill").FormulaU = "0" } catch {}
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 0.75
  Set-SongTi $shape $fontPt $doc
  return $shape
}

function Add-Rounded($page, $doc, $cx, $cy, $w, $h, $text, $fontPt) {
  $shape = $page.DrawRectangle($cx - $w/2, $cy - $h/2, $cx + $w/2, $cy + $h/2)
  try { $shape.CellsU("Rounding").FormulaU = "0.15 in" } catch {}
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 1.0
  Set-SongTi $shape $fontPt $doc
  return $shape
}

function Add-Parallelogram($page, $doc, $cx, $cy, $w, $h, $text, $fontPt) {
  $skew = $w * 0.18
  $xy = New-Object double[] 10
  $xy[0] = $cx - $w/2 + $skew; $xy[1] = $cy + $h/2
  $xy[2] = $cx + $w/2 + $skew; $xy[3] = $cy + $h/2
  $xy[4] = $cx + $w/2 - $skew; $xy[5] = $cy - $h/2
  $xy[6] = $cx - $w/2 - $skew; $xy[7] = $cy - $h/2
  $xy[8] = $xy[0]; $xy[9] = $xy[1]
  $shape = $page.DrawPolyline($xy, 0)
  try { $shape.CellsU("Geometry1.NoFill").FormulaU = "0" } catch {}
  $shape.Text = $text
  Set-WhiteFill $shape
  Set-BlackLine $shape 1.0
  Set-SongTi $shape $fontPt $doc
  return $shape
}

function Connect-Points($page, $x1, $y1, $x2, $y2, $arrowEnd, $dashed, $label, $doc) {
  $line = $page.DrawLine($x1, $y1, $x2, $y2)
  Set-BlackLine $line 0.75
  if ($dashed) { $line.CellsU("LinePattern").FormulaU = "2" }
  if ($arrowEnd -gt 0) {
    $line.CellsU("EndArrow").FormulaU = "$arrowEnd"
    try { $line.CellsU("EndArrowSize").FormulaU = "2" } catch {}
  }
  if ($label) {
    $mx = ($x1+$x2)/2; $my = ($y1+$y2)/2 + 0.12
    $t = $page.DrawRectangle($mx-0.35, $my-0.1, $mx+0.35, $my+0.1)
    $t.Text = $label
    $t.CellsU("LinePattern").FormulaU = "0"
    $t.CellsU("FillPattern").FormulaU = "0"
    Set-SongTi $t 8 $doc
  }
  return $line
}

function Build-EntityAttr($ent) {
  $n = $ent.fields.Count
  # page size scales with field count
  $radius = [Math]::Max(2.8, 0.42 * $n)
  $pageW = [Math]::Max(8.5, $radius * 2 + 2.5)
  $pageH = [Math]::Max(8.5, $radius * 2 + 2.5)
  $pack = New-BlankPage $visio $pageW $pageH $false
  $doc = $pack.Doc; $page = $pack.Page
  $cx = $pageW/2; $cy = $pageH/2
  $ew = [Math]::Min(2.2, 0.35 + 0.18 * $ent.entity.Length)
  $eh = 0.55
  $entityShape = Add-Rect $page $doc $cx $cy $ew $eh $ent.entity 12

  $pkSet = @{}
  foreach ($p in @($ent.pks)) { $pkSet[$p] = $true }

  for ($i=0; $i -lt $n; $i++) {
    $ang = (2 * [Math]::PI * $i / $n) - [Math]::PI/2
    $ax = $cx + $radius * [Math]::Cos($ang)
    $ay = $cy + $radius * [Math]::Sin($ang)
    $fname = [string]$ent.fields[$i]
    $isPk = $pkSet.ContainsKey($fname)
    $ow = [Math]::Min(1.85, 0.55 + 0.09 * $fname.Length)
    $oh = 0.42
    $ov = Add-Oval $page $doc $ax $ay $ow $oh $fname 9 $isPk
    # line entity to attribute (no arrow)
    Connect-Points $page $cx $cy $ax $ay 0 $false $null $doc | Out-Null
  }

  $base = Join-Path $OutRoot ("entity\" + $ent.fileBase)
  $paths = Save-VisioOutputs $doc $page $base
  Copy-ToBridge $paths.Vsdx
  if (Test-Path $paths.Png) { Copy-ToBridge $paths.Png }
  Close-Doc $doc
  Log ("OK entity " + $ent.fileBase + " fields=" + $n)
}

function Build-OverallER {
  $pageW = 22; $pageH = 16.5
  $pack = New-BlankPage $visio $pageW $pageH $true
  $doc = $pack.Doc; $page = $pack.Page
  $shapes = @{}
  foreach ($prop in $data.erPositions.PSObject.Properties) {
    $name = $prop.Name
    $xy = @($prop.Value)
    # JSON array becomes Object[]
    if ($xy.Count -ge 2) { $x = [double]$xy[0]; $y = [double]$xy[1] } else { continue }
    $w = [Math]::Max(1.15, 0.28 * $name.Length + 0.4)
    $shapes[$name] = Add-Rect $page $doc $x $y $w 0.48 $name 10
  }
  foreach ($rel in $data.erRels) {
    $a = [string]$rel.a; $b = [string]$rel.b
    if (-not $shapes.ContainsKey($a) -or -not $shapes.ContainsKey($b)) { Log "skip rel $a-$b"; continue }
    $sa = $shapes[$a]; $sb = $shapes[$b]
    $ax = $sa.CellsU("PinX").ResultIU; $ay = $sa.CellsU("PinY").ResultIU
    $bx = $sb.CellsU("PinX").ResultIU; $by = $sb.CellsU("PinY").ResultIU
    $mx = ($ax+$bx)/2; $my = ($ay+$by)/2
    $dx = $bx-$ax; $dy = $by-$ay
    $len = [Math]::Sqrt($dx*$dx+$dy*$dy)
    if ($len -lt 0.1) { $len = 0.1 }
    # offset diamond slightly perpendicular if needed
    $dw = [Math]::Max(0.7, 0.2 * ([string]$rel.name).Length + 0.35)
    $dh = 0.45
    $dia = Add-DiamondSafe $page $doc $mx $my $dw $dh ([string]$rel.name) 8
    Connect-Points $page $ax $ay $mx $my 0 $false $null $doc | Out-Null
    Connect-Points $page $mx $my $bx $by 0 $false $null $doc | Out-Null
    # cardinality labels near ends
    $card = [string]$rel.card
    $parts = $card.Split(":")
    $cA = $parts[0]; $cB = if ($parts.Count -gt 1) { $parts[1] } else { "" }
    $t1x = $ax + ($mx-$ax)*0.28; $t1y = $ay + ($my-$ay)*0.28
    $t2x = $bx + ($mx-$bx)*0.28; $t2y = $by + ($my-$by)*0.28
    $la = $page.DrawRectangle($t1x-0.15,$t1y-0.1,$t1x+0.15,$t1y+0.1)
    $la.Text = $cA; $la.CellsU("LinePattern").FormulaU = "0"; $la.CellsU("FillPattern").FormulaU = "0"; Set-SongTi $la 9 $doc
    $lb = $page.DrawRectangle($t2x-0.15,$t2y-0.1,$t2x+0.15,$t2y+0.1)
    $lb.Text = $cB; $lb.CellsU("LinePattern").FormulaU = "0"; $lb.CellsU("FillPattern").FormulaU = "0"; Set-SongTi $lb 9 $doc
  }
  $base = Join-Path $OutRoot "er\图3-2-系统总体E-R图"
  $paths = Save-VisioOutputs $doc $page $base
  Copy-ToBridge $paths.Vsdx
  if (Test-Path $paths.Png) { Copy-ToBridge $paths.Png }
  Close-Doc $doc
  Log "OK overall ER"
}

function Build-Sequence($seq) {
  $objs = @($seq.objects)
  $msgs = @($seq.messages)
  $n = $objs.Count
  $pageW = [Math]::Max(11, 1.8 + 2.1 * $n)
  $pageH = [Math]::Max(8, 1.5 + 0.55 * ($msgs.Count + 2))
  $pack = New-BlankPage $visio $pageW $pageH $true
  $doc = $pack.Doc; $page = $pack.Page
  $xs = @()
  $topY = $pageH - 0.7
  $bottomY = 0.5
  for ($i=0; $i -lt $n; $i++) {
    $x = 1.2 + $i * (($pageW - 1.6) / [Math]::Max(1, $n-1))
    if ($n -eq 1) { $x = $pageW/2 }
    $xs += $x
    $name = [string]$objs[$i]
    $box = Add-Rect $page $doc $x $topY 1.5 0.5 $name 10
    Set-UnderlineText $box
    # lifeline dashed
    $life = $page.DrawLine($x, $topY - 0.28, $x, $bottomY)
    Set-BlackLine $life 0.6
    $life.CellsU("LinePattern").FormulaU = "2"
  }
  $y = $topY - 0.9
  foreach ($m in $msgs) {
    $fi = [int]$m.from; $ti = [int]$m.to
    $x1 = $xs[$fi]; $x2 = $xs[$ti]
    $kind = [string]$m.kind
    $dashed = $false; $arrow = 4  # filled solid
    if ($kind -eq "return") { $dashed = $true; $arrow = 1 } # open/fork-ish
    $line = $page.DrawLine($x1, $y, $x2, $y)
    Set-BlackLine $line 0.9
    if ($dashed) { $line.CellsU("LinePattern").FormulaU = "2" }
    $line.CellsU("EndArrow").FormulaU = "$arrow"
    try { $line.CellsU("EndArrowSize").FormulaU = "2" } catch {}
    # activation bar on receiver
    $bar = $page.DrawRectangle($x2 - 0.06, $y - 0.18, $x2 + 0.06, $y + 0.18)
    Set-WhiteFill $bar; Set-BlackLine $bar 0.6
    # message label
    $mx = ($x1+$x2)/2; $my = $y + 0.16
    $tw = [Math]::Min(3.2, 0.22 * ([string]$m.text).Length + 0.4)
    $lab = $page.DrawRectangle($mx - $tw/2, $my - 0.12, $mx + $tw/2, $my + 0.12)
    $lab.Text = [string]$m.text
    $lab.CellsU("LinePattern").FormulaU = "0"; $lab.CellsU("FillPattern").FormulaU = "0"
    Set-SongTi $lab 8 $doc
    $y -= 0.55
  }
  $base = Join-Path $OutRoot ("seq\" + $seq.fig + "-" + ($seq.title -replace " ","") )
  # title already contains 模块时序图
  $safeTitle = [string]$seq.title
  $base = Join-Path $OutRoot ("seq\" + $seq.fig + "-" + $safeTitle)
  $paths = Save-VisioOutputs $doc $page $base
  Copy-ToBridge $paths.Vsdx
  if (Test-Path $paths.Png) { Copy-ToBridge $paths.Png }
  Close-Doc $doc
  Log ("OK seq " + $seq.fig)
}

function Layout-Flow($flow) {
  $nodes = @{}
  foreach ($n in @($flow.nodes)) { $nodes[$n.id] = $n }
  $order = @($flow.nodes | ForEach-Object { $_.id })
  $edgeList = @($flow.edges)

  $spine = New-Object System.Collections.Generic.List[string]
  if ($flow.PSObject.Properties.Name -contains "spine" -and $flow.spine) {
    foreach ($id in @($flow.spine)) { [void]$spine.Add([string]$id) }
  } else {
    [void]$spine.Add("s")
    if ($nodes.ContainsKey("e")) { [void]$spine.Add("e") }
  }

  $pageW = 13.0
  $pageH = [Math]::Max(13, 1.5 + 1.1 * $spine.Count)
  $pack = New-BlankPage $visio $pageW $pageH $false
  $doc = $pack.Doc; $page = $pack.Page
  $pos = @{}
  $mainX = 4.2
  $y = $pageH - 0.9
  foreach ($id in $spine) {
    $pos[$id] = @{ X = $mainX; Y = $y }
    $y -= 1.1
  }

  # place non-spine nodes to the right of the nearest spine predecessor
  $pred = @{}
  foreach ($e in $edgeList) {
    $arr = @($e)
    $a = [string]$arr[0]; $b = [string]$arr[1]
    if (-not $pred.ContainsKey($b)) { $pred[$b] = $a }
  }
  $sideCount = @{}
  foreach ($id in $order) {
    if ($pos.ContainsKey($id)) { continue }
    $src = $id
    $anchor = $null
    $guard = 0
    while ($guard -lt 20) {
      if ($pos.ContainsKey($src) -and $spine.Contains($src)) { $anchor = $src; break }
      if ($pred.ContainsKey($src)) { $src = $pred[$src] } else { break }
      $guard++
    }
    if (-not $anchor) { $anchor = [string]$spine[0] }
    $slot = 0
    if ($sideCount.ContainsKey($anchor)) { $slot = [int]$sideCount[$anchor] }
    $sideCount[$anchor] = $slot + 1
    $pos[$id] = @{ X = ($mainX + 4.0); Y = ($pos[$anchor].Y - 0.2 - 0.95 * $slot) }
  }

  $shapes = @{}
  foreach ($id in $order) {
    $n = $nodes[$id]
    $x = $pos[$id].X; $yy = $pos[$id].Y
    $text = [string]$n.text
    switch ([string]$n.kind) {
      "start" { $shapes[$id] = Add-Rounded $page $doc $x $yy 1.4 0.5 $text 11 }
      "end" { $shapes[$id] = Add-Rounded $page $doc $x $yy 1.4 0.5 $text 11 }
      "io" { $shapes[$id] = Add-Parallelogram $page $doc $x $yy 2.3 0.5 $text 10 }
      "process" { $shapes[$id] = Add-Rect $page $doc $x $yy 2.5 0.5 $text 10 }
      "decision" { $shapes[$id] = Add-DiamondSafe $page $doc $x $yy 2.2 0.8 $text 9 }
      default { $shapes[$id] = Add-Rect $page $doc $x $yy 2.0 0.5 $text 10 }
    }
  }

  foreach ($e in $edgeList) {
    $arr = @($e)
    $a = [string]$arr[0]; $b = [string]$arr[1]
    $label = $null
    if ($arr.Count -ge 3) { $label = [string]$arr[2] }
    if (-not $shapes.ContainsKey($a) -or -not $shapes.ContainsKey($b)) { continue }
    $sa = $shapes[$a]; $sb = $shapes[$b]
    $x1 = $sa.CellsU("PinX").ResultIU; $y1 = $sa.CellsU("PinY").ResultIU
    $x2 = $sb.CellsU("PinX").ResultIU; $y2 = $sb.CellsU("PinY").ResultIU
    $onSpine = ($spine.Contains($a) -and $spine.Contains($b) -and [Math]::Abs($x1-$x2) -lt 0.3)
    if ($onSpine) {
      Connect-Points $page $x1 ($y1-0.35) $x2 ($y2+0.35) 4 $false $label $doc | Out-Null
    } elseif ([Math]::Abs($x1-$x2) -lt 0.3) {
      Connect-Points $page $x1 ($y1-0.3) $x2 ($y2+0.3) 4 $false $label $doc | Out-Null
    } else {
      # horizontal then vertical, avoid drawing through node centers
      $outX = $x1 + 1.05
      $l1 = $page.DrawLine($outX, $y1, $x2, $y1); Set-BlackLine $l1 0.75
      if ($label) {
        $mx = ($outX + $x2)/2.0
        $tlab = $page.DrawRectangle($mx-0.22, $y1+0.08, $mx+0.22, $y1+0.28)
        $tlab.Text = $label
        $tlab.CellsU("LinePattern").FormulaU = "0"
        $tlab.CellsU("FillPattern").FormulaU = "0"
        Set-SongTi $tlab 8 $doc
      }
      if ([Math]::Abs($y1-$y2) -gt 0.05) {
        $l2 = $page.DrawLine($x2, $y1, $x2, $y2); Set-BlackLine $l2 0.75
        $l2.CellsU("EndArrow").FormulaU = "4"
      } else {
        $l1.CellsU("EndArrow").FormulaU = "4"
      }
    }
  }

  $base = Join-Path $OutRoot ("flow\" + $flow.fig + "-" + ([string]$flow.title))
  $paths = Save-VisioOutputs $doc $page $base
  Copy-ToBridge $paths.Vsdx
  if (Test-Path $paths.Png) { Copy-ToBridge $paths.Png }
  Close-Doc $doc
  Log ("OK flow " + $flow.fig)
}

# ---- run ----
if ($Mode -eq "entity" -or $Mode -eq "all") {
  $ents = @($data.entities)
  $to = [Math]::Min($EntityTo, $ents.Count - 1)
  for ($i=$EntityFrom; $i -le $to; $i++) {
    try { Build-EntityAttr $ents[$i] } catch { Log ("FAIL entity $i : $_") }
  }
}
if ($Mode -eq "er" -or $Mode -eq "all") {
  try { Build-OverallER } catch { Log "FAIL ER: $_" }
}
if ($Mode -eq "seq" -or $Mode -eq "all") {
  foreach ($s in @($data.sequences)) {
    try { Build-Sequence $s } catch { Log ("FAIL seq " + $s.fig + " : $_") }
  }
}
if ($Mode -eq "flow" -or $Mode -eq "all") {
  foreach ($f in @($data.flows)) {
    try { Layout-Flow $f } catch { Log ("FAIL flow " + $f.fig + " : $_") }
  }
}
Log "DONE mode=$Mode"
