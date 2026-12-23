import { useEffect, useState } from 'react'

const money = n => '$' + Number(n).toFixed(2)

export default function App() {
  const [user, setUser] = useState(null)
  const [view, setView] = useState('shop')
  const [products, setProducts] = useState([])
  const [orders, setOrders] = useState([])
  const [dash, setDash] = useState(null)
  const [cart, setCart] = useState({})
  const [card, setCard] = useState('pm_card_visa')
  const [message, setMessage] = useState('')

  async function api(path, method = 'GET', body) {
    const res = await fetch('/api' + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(user && { Authorization: 'Bearer ' + user.token }) },
      body: body && JSON.stringify(body),
    })
    const text = await res.text()
    const data = text && JSON.parse(text)
    if (!res.ok) throw new Error(res.status === 401 && user ? 'Session expired. Log in again.' : data?.detail || 'Request failed')
    return data
  }

  async function load() {
    setProducts(await api('/products'))
    if (view === 'orders' && user) setOrders(await api('/orders'))
    if (view === 'admin' && user?.role === 'ADMIN') setDash(await api('/admin/dashboard'))
  }
  const run = async action => {
    try { setMessage(''); await action(); await load() } catch (e) { setMessage(e.message) }
  }
  useEffect(() => { run(async () => {}) }, [view, user])

  function auth(e) {
    e.preventDefault()
    const kind = e.nativeEvent.submitter.value
    const body = Object.fromEntries(new FormData(e.target))
    run(async () => setUser(await api('/auth/' + kind, 'POST', body)))
  }
  function addProduct(e) {
    e.preventDefault()
    const form = e.target
    run(async () => { await api('/admin/products', 'POST', Object.fromEntries(new FormData(form))); form.reset() })
  }
  const lines = Object.entries(cart)
  const placeOrder = () => run(async () => {
    await api('/orders', 'POST', { items: cart })
    setCart({}); setView('orders')
  })

  return <main>
    <header>
      <h1>Order Desk</h1>
      {user && <nav>
        {['shop', 'orders', ...(user.role === 'ADMIN' ? ['admin'] : [])].map(v =>
          <button key={v} aria-current={view === v} onClick={() => setView(v)}>{v[0].toUpperCase() + v.slice(1)}</button>)}
        <button onClick={() => { setUser(null); setView('shop'); setCart({}) }}>Log out</button>
      </nav>}
    </header>
    {message && <p className="error" role="alert">{message}</p>}
    {!user && <form className="row" onSubmit={auth}>
      <input name="email" type="email" placeholder="Email" required />
      <input name="password" type="password" placeholder="Password (8+ characters)" minLength="8" required />
      <button value="login">Log in</button><button value="register">Create account</button>
    </form>}

    {view === 'shop' && <section>
      <h2>Products</h2>
      {!products.length && <p>No products yet. An admin can add them.</p>}
      {products.map(p => <div className="line" key={p.id}>
        <span>{p.name}</span>
        <span className={p.stock < 10 ? 'low' : ''}>{p.stock} in stock</span>
        <b>{money(p.price)}</b>
        {user && <button disabled={(cart[p.id] || 0) >= p.stock} onClick={() => setCart({ ...cart, [p.id]: (cart[p.id] || 0) + 1 })}>Add to cart</button>}
      </div>)}
      {lines.length > 0 && <>
        <h2>Cart</h2>
        {lines.map(([id, qty]) => <p key={id}>{qty} × {products.find(p => p.id === +id)?.name}</p>)}
        <button onClick={placeOrder}>Place order</button> <button onClick={() => setCart({})}>Empty cart</button>
      </>}
    </section>}

    {view === 'orders' && <section>
      <h2>Your orders</h2>
      <label>Test card <select value={card} onChange={e => setCard(e.target.value)}>
        <option value="pm_card_visa">Visa (succeeds)</option>
        <option value="pm_card_chargeDeclined">Declined card</option>
      </select></label>
      {orders.map(o => <div className="line" key={o.id}>
        <span>#{o.id}: {o.items.map(i => `${i.quantity} × ${i.name}`).join(', ')}</span>
        <span>{o.status}</span><b>{money(o.total)}</b>
        {o.status === 'CREATED' && <span>
          <button onClick={() => run(() => api(`/orders/${o.id}/pay`, 'POST', { paymentMethod: card }))}>Pay</button>{' '}
          <button onClick={() => run(() => api(`/orders/${o.id}/cancel`, 'POST'))}>Cancel order</button>
        </span>}
      </div>)}
    </section>}

    {view === 'admin' && dash && <section>
      <h2>Dashboard</h2>
      <p>{dash.orderCount} orders, {money(dash.revenue)} revenue, {dash.lowStock.length} products low on stock</p>
      <h2>Add product</h2>
      <form className="row" onSubmit={addProduct}>
        <input name="name" placeholder="Name" required />
        <input name="price" type="number" step="0.01" min="0.5" placeholder="Price" required />
        <input name="stock" type="number" min="0" placeholder="Stock" required />
        <button>Add product</button>
      </form>
      <h2>Inventory</h2>
      {products.map(p => <div className="line" key={p.id}>
        <span>{p.name}</span><span className={p.stock < 10 ? 'low' : ''}>{p.stock} in stock</span>
        <button onClick={() => run(() => api(`/admin/products/${p.id}/inventory`, 'PATCH', { delta: 10 }))}>Restock 10</button>
        <button onClick={() => run(() => api(`/admin/products/${p.id}`, 'DELETE'))}>Remove</button>
      </div>)}
      <h2>All orders</h2>
      {dash.orders.map(o => <div className="line" key={o.id}>
        <span>#{o.id} {o.customer}</span><span>{o.status}</span><b>{money(o.total)}</b>
        {o.status === 'PAID' && <button onClick={() => run(() => api(`/admin/orders/${o.id}/ship`, 'POST'))}>Mark shipped</button>}
      </div>)}
    </section>}
  </main>
}
