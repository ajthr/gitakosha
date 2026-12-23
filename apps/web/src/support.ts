const destinations = new Map<string, string | undefined>([
  ['coffee', import.meta.env.VITE_SUPPORT_COFFEE_URL],
  ['donate', import.meta.env.VITE_SUPPORT_DONATE_URL],
  ['sponsor', import.meta.env.VITE_SUPPORT_SPONSOR_URL],
])

for (const button of document.querySelectorAll<HTMLButtonElement>('button[data-giving]')) {
  const destination = destinations.get(button.dataset.giving ?? '')
  if (!destination) continue

  let url: URL
  try { url = new URL(destination) } catch { continue }
  if (url.protocol !== 'https:' || url.username || url.password) continue

  const link = document.createElement('a')
  link.className = button.className
  link.href = url.href
  link.replaceChildren(...button.childNodes)
  button.replaceWith(link)
}

const status = document.getElementById('giving-status')
if (status && !document.querySelector('button[data-giving]')) status.hidden = true
