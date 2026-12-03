export function formatDate(date) {
  if (!date) return 'N/A'

  return new Intl.DateTimeFormat('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  }).format(new Date(date))
}

export function exportEntryAsText(entry) {
  if (!entry) return ''

  return Object.entries(entry)
    .map(([key, value]) => `${key}: ${value ?? ''}`)
    .join('\n')
}