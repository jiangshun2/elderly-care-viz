# Rebuild system use-case diagram with standard-like spacing and clear relationships
$ErrorActionPreference = "Stop"
$outDir = "D:\depstop\vue作业\2024010857-蒋顺\docs\visio-drafts"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$logPath = Join-Path $outDir "build-usecase.log"
function Log($m) {
  $line = "$(Get-Date -Format 'HH:mm:ss') $m"
  Add-Content -Path $logPath -Value $line -Encoding UTF8
  Write-Output $line
}

try {
  $visio = [Runtime.InteropServices.Marshal]::GetActiveObject("Visio.Application")
  Log "Attached to running Visio"
} catch {
  $visio = New-Object -ComObject Visio.Application
  $visio.Visible = $true
  Log "Started new Visio instance"
}
$visio.Visible = $true
$visio.AlertResponse = 7

try {

$stencil = $null
foreach ($d in @($visio.Documents)) {
  if ($d.Name -like "UUSEME_M.vssx") { $stencil = $d; break }
}
if (-not $stencil) {
  $stencilPath = "C:\Program Files\Microsoft Office\root\Office16\Visio Content\2052\UUSEME_M.vssx"
  $stencil = $visio.Documents.OpenEx($stencilPath, 6)
  Log "Opened stencil $stencilPath"
} else {
  Log "Using already open stencil $($stencil.Name)"
}

$masterUse  = $stencil.Masters.ItemU("Use Case")
$masterAssoc = $stencil.Masters.ItemU("Association")
$masterInc  = $stencil.Masters.ItemU("Include")
$masterGen  = $stencil.Masters.ItemU("Generalization")

$doc = $null
foreach ($d in @($visio.Documents)) {
  if ($d.Type -eq 1 -and $d.Name -like "*系统总体用例图*") { $doc = $d; break }
}
if (-not $doc) {
  $template = "C:\Program Files\Microsoft Office\root\Office16\Visio Content\2052\UML_USECASE_M.VSTX"
  $doc = $visio.Documents.Add($template)
  Log "Added new document from template"
} else {
  Log "Reusing document $($doc.Name)"
}

$page = $doc.Pages.Item(1)
$toDelete = @()
foreach ($s in @($page.Shapes)) { $toDelete += $s }
foreach ($s in $toDelete) { $s.Delete() }
Log "Cleared page shapes"

# Larger landscape page so associations and include arrows have room
$ps = $page.PageSheet
$ps.CellsU("PageWidth").FormulaU = "19 in"
$ps.CellsU("PageHeight").FormulaU = "13 in"
$ps.CellsU("PrintPageOrientation").FormulaU = "2"
try { $ps.CellsU("LoJumpCode").FormulaU = "1" } catch {}
try { $ps.CellsU("PageShapeSplit").FormulaU = "0" } catch {}
try { $ps.CellsU("PageLockReplace").FormulaU = "0" } catch {}

function Set-BlackLine($shape, $weightPt) {
  $shape.CellsU("LineColor").FormulaU = "RGB(0,0,0)"
  $shape.CellsU("LineWeight").FormulaU = "$weightPt pt"
  try { $shape.CellsU("LineColorTrans").FormulaU = "0" } catch {}
  try { $shape.CellsU("ShdwPattern").FormulaU = "0" } catch {}
}

function Set-SongTi($shape, $sizePt) {
  $shape.CellsU("Char.Color").FormulaU = "RGB(0,0,0)"
  $shape.CellsU("Char.Size").FormulaU = "$sizePt pt"
  try {
    $fontId = $doc.Fonts.Item("宋体").ID
    $shape.CellsU("Char.Font").ResultIU = $fontId
  } catch {}
  try { $shape.CellsU("Para.HorzAlign").FormulaU = "1" } catch {}
}

# System boundary
$bL = 3.15; $bB = 0.55; $bR = 16.55; $bT = 12.45
$boundary = $page.DrawRectangle($bL, $bB, $bR, $bT)
$boundary.Text = "社区养老系统"
Set-SongTi $boundary 16
Set-BlackLine $boundary 1.5
$boundary.CellsU("FillPattern").FormulaU = "1"
$boundary.CellsU("FillForegnd").FormulaU = "RGB(255,255,255)"
try { $boundary.CellsU("VerticalAlign").FormulaU = "0" } catch {}
try { $boundary.CellsU("TopMargin").FormulaU = "0.10 in" } catch {}
try { $boundary.CellsU("BottomMargin").FormulaU = "0" } catch {}
$boundary.SendToBack()

# Classic UML stick-figure actor + side ports so associations do not meet at one pin
function Add-StickActor($name, $x, $y, $portSide) {
  $headR = 0.15
  $headC = $y + 0.58
  $head = $page.DrawOval($x - $headR, $headC - $headR, $x + $headR, $headC + $headR)
  $bodyTop = $headC - $headR
  $hipY = $y + 0.12
  $body = $page.DrawLine($x, $bodyTop, $x, $hipY)
  $arms = $page.DrawLine($x - 0.30, $y + 0.40, $x + 0.30, $y + 0.40)
  $legL = $page.DrawLine($x, $hipY, $x - 0.24, $y - 0.26)
  $legR = $page.DrawLine($x, $hipY, $x + 0.24, $y - 0.26)
  $lbl = $page.DrawRectangle($x - 0.90, $y - 0.72, $x + 0.90, $y - 0.36)
  $lbl.Text = $name
  $lbl.CellsU("LinePattern").FormulaU = "0"
  $lbl.CellsU("FillPattern").FormulaU = "0"
  $lbl.CellsU("LineWeight").FormulaU = "0 pt"
  Set-SongTi $lbl 12

  foreach ($part in @($head, $body, $arms, $legL, $legR)) {
    Set-BlackLine $part 1.15
    try { $part.CellsU("FillPattern").FormulaU = "1" } catch {}
    try { $part.CellsU("FillForegnd").FormulaU = "RGB(255,255,255)" } catch {}
  }

  $win = $visio.ActiveWindow
  $win.Page = $page
  $sel = $win.Selection
  $sel.DeselectAll()
  foreach ($part in @($head, $body, $arms, $legL, $legR, $lbl)) {
    $sel.Select($part, 2)
  }
  $g = $sel.Group()
  $g.CellsU("PinX").FormulaU = "$x in"
  $g.CellsU("PinY").FormulaU = "$y in"
  return @{ Group = $g; X = $x; Y = $y; Side = $portSide }
}

# Tiny invisible glue ports at different heights so lines do not fan from one point
function Add-Port($x, $y) {
  $r = 0.04
  $p = $page.DrawOval($x - $r, $y - $r, $x + $r, $y + $r)
  $p.CellsU("LinePattern").FormulaU = "0"
  $p.CellsU("FillPattern").FormulaU = "0"
  $p.CellsU("LineWeight").FormulaU = "0 pt"
  try { $p.CellsU("FillForegndTrans").FormulaU = "100%" } catch {}
  try { $p.CellsU("LineColorTrans").FormulaU = "100%" } catch {}
  return $p
}

function Add-UseCase($name, $x, $y, $w) {
  $s = $page.Drop($masterUse, $x, $y)
  $s.Text = $name
  $s.CellsU("Width").FormulaU = "$w in"
  $s.CellsU("Height").FormulaU = "0.56 in"
  Set-SongTi $s 11
  Set-BlackLine $s 0.9
  try { $s.CellsU("FillPattern").FormulaU = "1" } catch {}
  try { $s.CellsU("FillForegnd").FormulaU = "RGB(255,255,255)" } catch {}
  try { $s.CellsU("FillBkgnd").FormulaU = "RGB(255,255,255)" } catch {}
  try { $s.CellsU("ShdwPattern").FormulaU = "0" } catch {}
  return $s
}

function Get-ShapeSideCell($shape, $side) {
  $best = $null
  $bestScore = 1e9
  try {
    $n = $shape.RowCount(7)
    for ($i = 0; $i -lt $n; $i++) {
      $xCell = $shape.CellsSRC(7, $i, 0)
      $yCell = $shape.CellsSRC(7, $i, 1)
      $lx = $xCell.ResultIU
      $ly = $yCell.ResultIU
      $score = switch ($side) {
        "left"   { $lx }
        "right"  { -$lx }
        "top"    { -$ly }
        "bottom" { $ly }
        default  { 0 }
      }
      if ($score -lt $bestScore) { $bestScore = $score; $best = $xCell }
    }
  } catch {}
  if ($best) { return $best }
  return $shape.CellsU("PinX")
}

function Connect-Assoc($fromShape, $toShape, $fromSide, $toSide) {
  $cx = ($fromShape.CellsU("PinX").ResultIU + $toShape.CellsU("PinX").ResultIU) / 2
  $cy = ($fromShape.CellsU("PinY").ResultIU + $toShape.CellsU("PinY").ResultIU) / 2
  $c = $page.Drop($masterAssoc, $cx, $cy)
  $c.CellsU("BeginX").GlueTo((Get-ShapeSideCell $fromShape $fromSide))
  $c.CellsU("EndX").GlueTo((Get-ShapeSideCell $toShape $toSide))
  Set-BlackLine $c 0.75
  try { $c.CellsU("BeginArrow").FormulaU = "0" } catch {}
  try { $c.CellsU("EndArrow").FormulaU = "0" } catch {}
  try { $c.CellsU("LinePattern").FormulaU = "1" } catch {}
  try { $c.CellsU("ConLineJumpCode").FormulaU = "1" } catch {}
  # Prefer straight near-horizontal when ports share Y
  try { $c.CellsU("ShapeRouteStyle").FormulaU = "2" } catch {}
  try { $c.CellsU("ConLineRouteExt").FormulaU = "0" } catch {}
  if ($c.Text -and $c.Text.Trim() -ne "") { $c.Text = "" }
  return $c
}

function Connect-Include($from, $to) {
  $cx = ($from.CellsU("PinX").ResultIU + $to.CellsU("PinX").ResultIU) / 2
  $cy = ($from.CellsU("PinY").ResultIU + $to.CellsU("PinY").ResultIU) / 2
  $c = $page.Drop($masterInc, $cx, $cy)
  $c.CellsU("BeginX").GlueTo((Get-ShapeSideCell $from "right"))
  $c.CellsU("EndX").GlueTo((Get-ShapeSideCell $to "left"))
  Set-BlackLine $c 0.95
  try { $c.CellsU("LinePattern").FormulaU = "2" } catch {}
  try { $c.CellsU("BeginArrow").FormulaU = "0" } catch {}
  try { $c.CellsU("EndArrow").FormulaU = "4" } catch {}
  try { $c.CellsU("EndArrowSize").FormulaU = "2" } catch {}
  $c.Text = "<<include>>"
  $c.CellsU("Char.Color").FormulaU = "RGB(0,0,0)"
  $c.CellsU("Char.Size").FormulaU = "10 pt"
  try {
    $fontId = $doc.Fonts.Item("Times New Roman").ID
    $c.CellsU("Char.Font").ResultIU = $fontId
  } catch {}
  try { $c.CellsU("Para.HorzAlign").FormulaU = "1" } catch {}
  try { $c.CellsU("TxtPinY").FormulaU = "Height+0.16 in" } catch {}
  try { $c.CellsU("ConLineJumpCode").FormulaU = "1" } catch {}
  return $c
}

function Connect-Gen($fromSpecial, $toGeneral) {
  $cx = ($fromSpecial.CellsU("PinX").ResultIU + $toGeneral.CellsU("PinX").ResultIU) / 2
  $cy = ($fromSpecial.CellsU("PinY").ResultIU + $toGeneral.CellsU("PinY").ResultIU) / 2
  $c = $page.Drop($masterGen, $cx, $cy)
  $c.CellsU("BeginX").GlueTo($fromSpecial.CellsU("PinX"))
  $c.CellsU("EndX").GlueTo($toGeneral.CellsU("PinX"))
  Set-BlackLine $c 1.2
  try { $c.CellsU("LinePattern").FormulaU = "1" } catch {}
  try { $c.CellsU("BeginArrow").FormulaU = "0" } catch {}
  try { $c.CellsU("EndArrow").FormulaU = "14" } catch {}
  try { $c.CellsU("EndArrowSize").FormulaU = "4" } catch {}
  try { $c.CellsU("EndArrowFont").FormulaU = "0" } catch {}
  if ($c.Text -and $c.Text.Trim() -ne "") { $c.Text = "" }
  return $c
}

# Actors well outside the boundary; org far below user so hollow triangle is obvious
$aGuest = Add-StickActor "访客" 1.35 10.60 "right"
$aUser  = Add-StickActor "个人账号" 1.35 7.20 "right"
$aOrg   = Add-StickActor "养老机构账号" 1.35 2.20 "right"
$aAdmin = Add-StickActor "社区管理员" 17.65 9.00 "left"
Log "Dropped stick-figure actors"

$uc = @{}

# Left column: portal / personal use cases, generous vertical pitch
$lx = 4.70; $lw = 2.05
$uc["浏览养老门户"] = Add-UseCase "浏览养老门户" $lx 11.55 $lw
$uc["提交养老咨询"] = Add-UseCase "提交养老咨询" $lx 10.35 $lw
$uc["购买保健品"]   = Add-UseCase "购买保健品"   $lx  9.15 $lw
$uc["注册账号"]     = Add-UseCase "注册账号"     $lx  7.95 $lw
$uc["登录系统"]     = Add-UseCase "登录系统"     $lx  6.75 $lw
$uc["提交入驻申请"] = Add-UseCase "提交入驻申请" $lx  5.55 $lw
$uc["维护机构资料"] = Add-UseCase "维护机构资料" $lx  4.35 $lw
$uc["申请数据导出"] = Add-UseCase "申请数据导出" $lx  3.15 $lw
$uc["查看个人记录"] = Add-UseCase "查看个人记录" $lx  1.95 $lw

# Center: workbench base use cases
$cx = 8.35; $cw = 2.15
$uc["查看数据驾驶舱"] = Add-UseCase "查看数据驾驶舱" $cx 11.40 $cw
$uc["分析健康指标"]   = Add-UseCase "分析健康指标"   $cx  9.95 $cw
$uc["办理服务工单"]   = Add-UseCase "办理服务工单"   $cx  8.00 $cw
$uc["监测紧急事件"]   = Add-UseCase "监测紧急事件"   $cx  5.70 $cw
$uc["查询老人档案"]   = Add-UseCase "查询老人档案"   $cx  3.70 $cw
$uc["分析人员分布"]   = Add-UseCase "分析人员分布"   $cx  2.45 $cw
$uc["导入业务数据"]   = Add-UseCase "导入业务数据"   $cx  1.20 $cw

# Include pocket: short includes; children offset so admin horizontals have corridors
$ix = 11.55; $iw = 2.05
$uc["办理健康随访"] = Add-UseCase "办理健康随访" $ix  9.05 $iw
$uc["升级超时事件"] = Add-UseCase "升级超时事件" $ix  6.45 $iw
$uc["处置紧急事件"] = Add-UseCase "处置紧急事件" $ix  4.85 $iw

# Far right: admin-only use cases near 社区管理员
$rx = 14.70; $rw = 2.05
$uc["审核入驻申请"] = Add-UseCase "审核入驻申请" $rx 11.40 $rw
$uc["管理社区账号"] = Add-UseCase "管理社区账号" $rx 10.10 $rw
$uc["审批导出申请"] = Add-UseCase "审批导出申请" $rx  8.80 $rw
$uc["维护字段策略"] = Add-UseCase "维护字段策略" $rx  7.50 $rw
$uc["查看审计日志"] = Add-UseCase "查看审计日志" $rx  6.20 $rw

Log "Dropped use cases"

# Generalization between actor groups (org special -> user general)
Connect-Gen $aOrg.Group $aUser.Group | Out-Null
Log "Generalization connected"

# Ports for left actors: one port per association, Y aligned with target UC
function Ports-For($actor, $names) {
  # Ports stay beside the stick figure so associations visibly leave that actor
  $map = @{}
  $sideX = if ($actor.Side -eq "right") { $actor.X + 0.58 } else { $actor.X - 0.58 }
  $n = @($names).Count
  $span = [Math]::Min(2.6, 0.38 * [Math]::Max($n - 1, 1))
  $top = $actor.Y + 0.55 + $span / 2.0
  for ($i = 0; $i -lt $n; $i++) {
    $nm = $names[$i]
    if ($n -eq 1) { $py = $actor.Y + 0.40 } else { $py = $top - $i * ($span / ($n - 1)) }
    $map[$nm] = Add-Port $sideX $py
  }
  return $map
}

$guestNames = @("浏览养老门户","提交养老咨询","购买保健品","注册账号")
$userNames  = @("浏览养老门户","提交养老咨询","购买保健品","登录系统","提交入驻申请","申请数据导出","查看个人记录")
$orgNames   = @("维护机构资料")
$adminRight = @("审核入驻申请","管理社区账号","审批导出申请","维护字段策略","查看审计日志")
$adminMid   = @("查看数据驾驶舱","分析健康指标","办理服务工单","监测紧急事件","查询老人档案","分析人员分布","导入业务数据")
$adminLeft  = @("登录系统","申请数据导出")

$pGuest = Ports-For $aGuest $guestNames
$pUser  = Ports-For $aUser  $userNames
$pOrg   = Ports-For $aOrg   $orgNames
$pAdmin = Ports-For $aAdmin ($adminRight + $adminMid + $adminLeft)
Log "Created glue ports"

foreach ($n in $guestNames) { Connect-Assoc $pGuest[$n] $uc[$n] "right" "left" | Out-Null }
foreach ($n in $userNames)  { Connect-Assoc $pUser[$n]  $uc[$n] "right" "left" | Out-Null }
foreach ($n in $orgNames)   { Connect-Assoc $pOrg[$n]   $uc[$n] "right" "left" | Out-Null }

# Admin to right-column: short near-horizontal lines
foreach ($n in $adminRight) { Connect-Assoc $pAdmin[$n] $uc[$n] "left" "right" | Out-Null }

# Admin to workbench / shared left: attach to right side of target; right-angle route to reduce include crossings
function Connect-AssocRouted($fromShape, $toShape, $fromSide, $toSide) {
  $c = Connect-Assoc $fromShape $toShape $fromSide $toSide
  try { $c.CellsU("ShapeRouteStyle").FormulaU = "1" } catch {}  # right-angle
  try { $c.CellsU("ConLineRouteExt").FormulaU = "2" } catch {}
  try { $c.CellsU("PageRouteStyle").FormulaU = "1" } catch {}
  return $c
}
foreach ($n in $adminMid) { Connect-AssocRouted $pAdmin[$n] $uc[$n] "left" "right" | Out-Null }
foreach ($n in $adminLeft) { Connect-AssocRouted $pAdmin[$n] $uc[$n] "left" "right" | Out-Null }

# Includes: base -> included
Connect-Include $uc["分析健康指标"] $uc["办理健康随访"] | Out-Null
Connect-Include $uc["监测紧急事件"] $uc["升级超时事件"] | Out-Null
Connect-Include $uc["监测紧急事件"] $uc["处置紧急事件"] | Out-Null
Log "Connected associations, generalization and includes"

$boundary.SendToBack()

try {
  $visio.Settings.SetRasterExportResolution(3, 300, 300, 0)
} catch {
  Log "SetRasterExportResolution failed: $($_.Exception.Message)"
}

$vsdx = Join-Path $outDir "图2-1-系统总体用例图.vsdx"
$png  = Join-Path $outDir "图2-1-系统总体用例图.png"
$emf  = Join-Path $outDir "图2-1-系统总体用例图.emf"

if ($doc.FullName -and ($doc.FullName -ieq $vsdx)) {
  $doc.Save()
  Log "Saved existing $vsdx"
} else {
  if (Test-Path $vsdx) {
    try { Remove-Item $vsdx -Force } catch { Log "Could not remove old vsdx (file open): $($_.Exception.Message)" }
  }
  try {
    $doc.SaveAs($vsdx)
    Log "Saved $vsdx"
  } catch {
    $doc.Save()
    Log "SaveAs failed, used Save: $($_.Exception.Message)"
  }
}

$page.Export($png)
$page.Export($emf)
Log "Exported $png and $emf"

Get-Item $vsdx, $png, $emf | ForEach-Object {
  Log ("FILE {0} {1}" -f $_.FullName, $_.Length)
  "FILE`t$($_.FullName)`t$($_.Length)"
}

foreach ($d in @($visio.Documents)) {
  if ($d.Type -eq 1 -and ($d.Name -eq "绘图1" -or $d.Name -like "Drawing1*") -and $d.Name -notlike "*系统总体用例图*") {
    try { $d.Saved = $true; $d.Close(); Log "Closed leftover $($d.Name)" } catch { Log "Could not close $($d.Name): $($_.Exception.Message)" }
  }
}

Log "DONE"
} catch {
  Log "ERROR: $($_.Exception.Message)"
  Log $_.ScriptStackTrace
  throw
}
