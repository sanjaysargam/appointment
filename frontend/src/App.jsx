import { useEffect, useState } from 'react';
import { api } from './api';

const fmt = (d) => new Date(d).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
const range = (s) => `${fmt(s.startTime)} – ${new Date(s.endTime).toLocaleTimeString([], { timeStyle: 'short' })}`;

export default function App() {
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem('user') || 'null'));
  const logout = () => { localStorage.clear(); setUser(null); };
  if (!user) return <Auth onLogin={setUser} />;
  return (
    <div className="container">
      <header>
        <h1>📅 Appointment Booking</h1>
        <span>{user.name} ({user.role.toLowerCase()}) <button className="link" onClick={logout}>Logout</button></span>
      </header>
      {user.role === 'PROVIDER' ? <Provider /> : <Customer />}
    </div>
  );
}

function Auth({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [f, setF] = useState({ name: '', email: '', password: '', role: 'CUSTOMER' });
  const [error, setError] = useState('');
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault(); setError('');
    try {
      const { token, user } = await api(`/auth/${mode}`, { method: 'POST', body: f });
      localStorage.setItem('token', token);
      localStorage.setItem('user', JSON.stringify(user));
      onLogin(user);
    } catch (err) { setError(err.message); }
  };

  return (
    <div className="container narrow">
      <h1>📅 Appointment Booking</h1>
      <form className="card" onSubmit={submit}>
        <h2>{mode === 'login' ? 'Login' : 'Create account'}</h2>
        {mode === 'register' && <input placeholder="Name" value={f.name} onChange={set('name')} required />}
        <input type="email" placeholder="Email" value={f.email} onChange={set('email')} required />
        <input type="password" placeholder="Password (min 6)" value={f.password} onChange={set('password')} required />
        {mode === 'register' && (
          <select value={f.role} onChange={set('role')}>
            <option value="CUSTOMER">I want to book appointments</option>
            <option value="PROVIDER">I provide appointments</option>
          </select>
        )}
        {error && <p className="error">{error}</p>}
        <button>{mode === 'login' ? 'Login' : 'Register'}</button>
        <button type="button" className="link" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'No account? Register' : 'Have an account? Login'}
        </button>
      </form>
    </div>
  );
}

function useMsg() {
  const [msg, setMsg] = useState(null);
  const run = (fn, ok) => async (...a) => {
    try { await fn(...a); setMsg({ ok: true, text: ok }); } catch (e) { setMsg({ ok: false, text: e.message }); }
  };
  const view = msg && <p className={msg.ok ? 'success' : 'error'}>{msg.text}</p>;
  return [run, view];
}

function Reminders({ bookings }) {
  const soon = bookings.filter((b) => b.status === 'BOOKED' &&
    new Date(b.slot.startTime) > new Date() && new Date(b.slot.startTime) - new Date() < 24 * 3600e3);
  if (!soon.length) return null;
  return <div className="reminder">⏰ Reminder: you have {soon.length} appointment(s) in the next 24 hours — {soon.map((b) => range(b.slot)).join(', ')}</div>;
}

function Bookings({ bookings, onCancel, showCustomer }) {
  return (
    <div className="card">
      <h2>{showCustomer ? 'Bookings for my slots' : 'My bookings'}</h2>
      {!bookings.length && <p className="muted">No bookings yet.</p>}
      <table><tbody>
        {bookings.map((b) => (
          <tr key={b.id} className={b.status === 'CANCELLED' ? 'muted' : ''}>
            <td>{range(b.slot)}</td>
            <td>{showCustomer ? b.customer.name : b.slot.provider.name}</td>
            <td><span className={`badge ${b.status}`}>{b.status}</span></td>
            <td>{b.status === 'BOOKED' && <button className="danger" onClick={() => onCancel(b.id)}>Cancel</button>}</td>
          </tr>
        ))}
      </tbody></table>
    </div>
  );
}

function Provider() {
  const [slots, setSlots] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [f, setF] = useState({ startTime: '', endTime: '' });
  const [run, msg] = useMsg();
  const load = () => { api('/slots/mine').then(setSlots); api('/bookings').then(setBookings); };
  useEffect(load, []);

  const create = run(async (e) => { e.preventDefault(); await api('/slots', { method: 'POST', body: f }); load(); }, 'Slot created');
  const remove = run(async (id) => { await api(`/slots/${id}`, { method: 'DELETE' }); load(); }, 'Slot deleted');
  const cancel = run(async (id) => { await api(`/bookings/${id}/cancel`, { method: 'POST' }); load(); }, 'Booking cancelled');

  return (
    <>
      {msg}
      <Reminders bookings={bookings} />
      <form className="card row" onSubmit={create}>
        <h2>Add time slot</h2>
        <label>Start <input type="datetime-local" value={f.startTime} onChange={(e) => setF({ ...f, startTime: e.target.value })} required /></label>
        <label>End <input type="datetime-local" value={f.endTime} onChange={(e) => setF({ ...f, endTime: e.target.value })} required /></label>
        <button>Add slot</button>
      </form>
      <div className="card">
        <h2>My slots</h2>
        {!slots.length && <p className="muted">No slots yet.</p>}
        <table><tbody>
          {slots.map(({ slot, waitlist }) => (
            <tr key={slot.id}>
              <td>{range(slot)}</td>
              <td><span className={`badge ${slot.booked ? 'BOOKED' : 'FREE'}`}>{slot.booked ? 'BOOKED' : 'FREE'}</span></td>
              <td>{waitlist > 0 && `${waitlist} waiting`}</td>
              <td>{!slot.booked && <button className="danger" onClick={() => remove(slot.id)}>Delete</button>}</td>
            </tr>
          ))}
        </tbody></table>
      </div>
      <Bookings bookings={bookings} onCancel={cancel} showCustomer />
    </>
  );
}

function Customer() {
  const [slots, setSlots] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [waitlist, setWaitlist] = useState([]);
  const [run, msg] = useMsg();
  const load = () => { api('/slots').then(setSlots); api('/bookings').then(setBookings); api('/waitlist').then(setWaitlist); };
  useEffect(load, []);

  const book = run(async (id) => { await api(`/slots/${id}/book`, { method: 'POST' }); load(); }, 'Booked!');
  const join = run(async (id) => { await api(`/slots/${id}/waitlist`, { method: 'POST' }); load(); }, 'Added to waiting list — you will get the slot automatically if it frees up');
  const leave = run(async (id) => { await api(`/waitlist/${id}`, { method: 'DELETE' }); load(); }, 'Left waiting list');
  const cancel = run(async (id) => { await api(`/bookings/${id}/cancel`, { method: 'POST' }); load(); }, 'Booking cancelled');

  const mine = new Set(bookings.filter((b) => b.status === 'BOOKED').map((b) => b.slot.id));
  const waiting = new Set(waitlist.map((w) => w.slot.id));

  return (
    <>
      {msg}
      <Reminders bookings={bookings} />
      <div className="card">
        <h2>Available slots</h2>
        {!slots.length && <p className="muted">No upcoming slots.</p>}
        <table><tbody>
          {slots.map(({ slot, waitlist: n }) => (
            <tr key={slot.id}>
              <td>{range(slot)}</td>
              <td>{slot.provider.name}</td>
              <td>{mine.has(slot.id) ? <span className="badge BOOKED">YOURS</span>
                : !slot.booked ? <button onClick={() => book(slot.id)}>Book</button>
                : waiting.has(slot.id) ? <span className="muted">On waiting list</span>
                : <button className="secondary" onClick={() => join(slot.id)}>Join waitlist ({n})</button>}</td>
            </tr>
          ))}
        </tbody></table>
      </div>
      <Bookings bookings={bookings} onCancel={cancel} />
      {waitlist.length > 0 && (
        <div className="card">
          <h2>My waiting list</h2>
          <table><tbody>
            {waitlist.map((w) => (
              <tr key={w.id}><td>{range(w.slot)}</td><td>{w.slot.provider.name}</td>
                <td><button className="secondary" onClick={() => leave(w.id)}>Leave</button></td></tr>
            ))}
          </tbody></table>
        </div>
      )}
    </>
  );
}
