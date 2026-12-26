import { Link } from 'react-router-dom'

const pages = {
  features: { title: 'Features', sections: [
    ['For providers', 'Register an API, add versions and endpoints or import an OpenAPI 3 file, create plans and submit it for review.'],
    ['For consumers', 'Browse the marketplace, subscribe to a plan, create and revoke keys, and test calls in the API explorer.'],
    ['Gateway', 'Each call is checked for a valid key, an active subscription, a rate limit and a monthly quota before it is forwarded.']] },
  pricing: { title: 'Pricing', sections: [
    ['Set by each provider', 'Every API has its own plans, with a monthly price, a request quota and a per-minute limit. Open an API in the marketplace to see them.'],
    ['Demonstration billing', 'APIHub does not process payments. Prices and invoices are simulated.']] },
  help: { title: 'Help', sections: [
    ['Get started', 'Create an account, then create an organization under Settings. Subscriptions and APIs belong to organizations.'],
    ['Call an API', 'Send your key in the X-API-Key header to /gateway/{api-name}/{version}/{path}. A key is shown only once.'],
    ['Error codes', '401: missing or invalid key. 403: subscription inactive or wrong API. 404: unknown API or endpoint. 429: rate limit or quota reached. 502 or 504: the upstream API failed or timed out.']] },
} as const

export const infoPages = Object.keys(pages) as (keyof typeof pages)[]

export default function Info({ page }: { page: keyof typeof pages }) {
  const { title, sections } = pages[page]
  return <main className="mx-auto max-w-3xl break-words px-4 py-8">
    <nav className="flex flex-wrap gap-4">{[['/', 'Home'], ['/marketplace', 'Marketplace'], ...infoPages.map(p => [`/${p}`, pages[p].title])].map(([to, label]) =>
      <Link key={to} to={to} className="inline-block py-2 text-accent underline">{label}</Link>)}</nav>
    <h1 className="mt-4 text-3xl font-semibold">{title}</h1>
    {sections.map(([heading, text]) => <section key={heading} className="mt-6"><h2 className="text-xl font-semibold">{heading}</h2><p className="mt-2">{text}</p></section>)}
  </main>
}
