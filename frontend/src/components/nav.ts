export type Section = { base: string; name: string; pages: [string, string][] }
const make = (base: string, name: string, labels: string[]): Section => ({ base, name,
  pages: labels.map((l, i) => [i ? l.toLowerCase().replace(/ /g, '-') : '', l]) })
export const sections = [
  make('/consumer', 'Consumer', ['Overview', 'API explorer', 'Subscriptions', 'API keys', 'Usage', 'Request history', 'Notifications', 'Settings']),
  make('/provider', 'Provider', ['Overview', 'My APIs', 'Analytics', 'Usage logs', 'Notifications', 'Settings']),
  make('/admin', 'Admin', ['Overview', 'Users', 'Organizations', 'Subscriptions', 'API approval', 'Gateway monitoring', 'Audit logs']),
]
