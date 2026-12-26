import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { buildCsvDocument, escapeCsvCell } from './csvExport.ts'

function parseCsv(text) {
  const rows = []
  let row = []
  let field = ''
  let inQuotes = false

  for (let i = 0; i < text.length; i += 1) {
    const ch = text[i]
    if (inQuotes) {
      if (ch === '"') {
        if (text[i + 1] === '"') {
          field += '"'
          i += 1
        } else {
          inQuotes = false
        }
      } else {
        field += ch
      }
    } else if (ch === '"') {
      inQuotes = true
    } else if (ch === ',') {
      row.push(field)
      field = ''
    } else if (ch === '\n') {
      row.push(field)
      rows.push(row)
      row = []
      field = ''
    } else if (ch === '\r') {
      if (text[i + 1] === '\n') i += 1
      row.push(field)
      rows.push(row)
      row = []
      field = ''
    } else {
      field += ch
    }
  }

  if (field.length > 0 || row.length > 0) {
    row.push(field)
    rows.push(row)
  }

  return rows
}

describe('csvExport', () => {
  it('neutralizes formula injection prefixes including leading whitespace and control chars', () => {
    assert.equal(escapeCsvCell('=1+1'), `"'=1+1"`)
    assert.equal(escapeCsvCell('+SUM(A1:A2)'), `"'+SUM(A1:A2)"`)
    assert.equal(escapeCsvCell('-2+3'), `"'-2+3"`)
    assert.equal(escapeCsvCell('@cmd'), `"'@cmd"`)
    assert.equal(escapeCsvCell('   =1+1'), `"'   =1+1"`)
    assert.equal(escapeCsvCell('\t+cmd'), `"'\t+cmd"`)
    assert.equal(escapeCsvCell('\r\n@test'), `"'\r\n@test"`)
    assert.equal(escapeCsvCell('\u0000-1+1'), `"'\u0000-1+1"`)
    assert.equal(escapeCsvCell('\u001f=HYPERLINK("http://x")'), `"'\u001f=HYPERLINK(""http://x"")"`)
  })

  it('does not alter legitimate report data or empty cells', () => {
    assert.equal(escapeCsvCell('INC-42'), '"INC-42"')
    assert.equal(escapeCsvCell('VPN gateway dropping remote connections'), '"VPN gateway dropping remote connections"')
    assert.equal(escapeCsvCell('2026-12-26T08:15:00'), '"2026-12-26T08:15:00"')
    assert.equal(escapeCsvCell('Unassigned'), '"Unassigned"')
    assert.equal(escapeCsvCell(''), '""')
    assert.equal(escapeCsvCell(null), '""')
    assert.equal(escapeCsvCell(undefined), '""')
    assert.equal(escapeCsvCell(7), '"7"')
  })

  it('preserves RFC 4180 quoting and escaping for commas, quotes, LF, CRLF, and UTF-8', () => {
    const header = ['Reference', 'Title', 'Priority', 'Status', 'Category', 'Technician', 'Last updated']
    const rows = [
      ['INC-101', 'Error, "timeout" on VPN\nLine 2', 'HIGH', 'OPEN', 'NETWORK', 'Unassigned', '2026-12-26T08:00:00'],
      ['INC-102', 'Double ""quote"" and CRLF\r\nend', 'LOW', 'CLOSED', 'OTHER', 'Tech, Senior', ''],
      ['INC-103', 'Café / résumé — UTF-8 ✓', 'MEDIUM', 'ASSIGNED', 'SOFTWARE', 'Priya Nair', '2026-12-26T08:01:00'],
      ['INC-104', "=CMD|' /C calc'!A0", 'LOW', 'OPEN', 'OTHER', 'Unassigned', ''],
    ]

    const doc = buildCsvDocument(header, rows)
    const parsed = parseCsv(doc)

    assert.equal(parsed.length, 5)
    assert.deepEqual(parsed[0], header)
    assert.equal(parsed[1][1], 'Error, "timeout" on VPN\nLine 2')
    assert.equal(parsed[2][1], 'Double ""quote"" and CRLF\r\nend')
    assert.equal(parsed[2][5], 'Tech, Senior')
    assert.equal(parsed[2][6], '')
    assert.equal(parsed[3][1], 'Café / résumé — UTF-8 ✓')
    assert.equal(parsed[4][1], "'=CMD|' /C calc'!A0")
  })
})
