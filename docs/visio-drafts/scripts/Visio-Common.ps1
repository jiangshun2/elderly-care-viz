# Shared Visio helpers for eldercare course diagrams
$ErrorActionPreference = "Stop"

function Get-VisioApp {
  try {
    $visio = [Runtime.InteropServices.Marshal]::GetActiveObject("Visio.Application")
    [Console]::Error.WriteLine("Attached existing Visio")
  } catch {
    $visio = New-Object -ComObject Visio.Application
    [Console]::Error.WriteLine("Started new Visio")
  }
  $visio.Visible = $true
  $visio.AlertResponse = 7
  return ,$visio
}

function Set-BlackLine($shape, $weightPt) {
  $shape.CellsU("LineColor").FormulaU = "RGB(0,0,0)"
  $shape.CellsU("LineWeight").FormulaU = "$weightPt pt"
  try { $shape.CellsU("LineColorTrans").FormulaU = "0" } catch {}
  try { $shape.CellsU("ShdwPattern").FormulaU = "0" } catch {}
}

function Set-WhiteFill($shape) {
  $shape.CellsU("FillPattern").FormulaU = "1"
  $shape.CellsU("FillForegnd").FormulaU = "RGB(255,255,255)"
  try { $shape.CellsU("FillForegndTrans").FormulaU = "0" } catch {}
}

function Set-SongTi($shape, $sizePt, $doc) {
  $shape.CellsU("Char.Color").FormulaU = "RGB(0,0,0)"
  $shape.CellsU("Char.Size").FormulaU = "$sizePt pt"
  try {
    $fontId = $doc.Fonts.Item("宋体").ID
    $shape.CellsU("Char.Font").ResultIU = $fontId
  } catch {}
  try { $shape.CellsU("Para.HorzAlign").FormulaU = "1" } catch {}
  try { $shape.CellsU("VerticalAlign").FormulaU = "1" } catch {}
}

function Set-UnderlineText($shape) {
  try { $shape.CellsU("Char.Style").FormulaU = "4" } catch {}
  try {
    $c = $shape.Characters
    $n = $c.CharCount
    if ($n -gt 0) {
      $c.Begin = 0
      $c.End = $n
      $c.CharProps(2) = 4
    }
  } catch {}
}

function New-BlankPage($visio, $widthIn, $heightIn, $landscape) {
  $doc = $visio.Documents.Add("")
  $page = $doc.Pages.Item(1)
  $ps = $page.PageSheet
  $ps.CellsU("PageWidth").FormulaU = "$widthIn in"
  $ps.CellsU("PageHeight").FormulaU = "$heightIn in"
  if ($landscape) {
    $ps.CellsU("PrintPageOrientation").FormulaU = "2"
  } else {
    $ps.CellsU("PrintPageOrientation").FormulaU = "1"
  }
  return @{ Doc = $doc; Page = $page }
}

function Save-VisioOutputs($doc, $page, $basePathNoExt) {
  $vsdx = "$basePathNoExt.vsdx"
  $png = "$basePathNoExt.png"
  $dir = Split-Path -Parent $vsdx
  if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
  try { $doc.SaveAs($vsdx) } catch { $doc.Save() }
  try { $page.Export($png) } catch { [Console]::Error.WriteLine("PNG export failed for $png") }
  return @{ Vsdx = $vsdx; Png = $png }
}

function Close-Doc($doc) {
  try { $doc.Close() } catch {}
}
