const DANGEROUS_FORMULA_PREFIXES = new Set(['=', '+', '-', '@'])

function startsWithFormulaPrefix(value: string): boolean {
  let index = 0
  while (index < value.length) {
    const code = value.charCodeAt(index)
    if (code <= 0x20 || /\s/.test(value[index])) {
      index += 1
      continue
    }
    return DANGEROUS_FORMULA_PREFIXES.has(value[index])
  }
  return false
}

export function escapeCsvCell(value: string | number | null | undefined): string {
  const text = value === null || value === undefined ? '' : String(value)
  const neutralized = startsWithFormulaPrefix(text) ? `'${text}` : text
  return `"${neutralized.replaceAll('"', '""')}"`
}

export function buildCsvDocument(
  header: string[],
  rows: Array<Array<string | number | null | undefined>>,
): string {
  return [header, ...rows]
    .map((row) => row.map(escapeCsvCell).join(','))
    .join('\n')
}
