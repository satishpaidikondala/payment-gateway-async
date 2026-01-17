import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';

export default function Dashboard() {
  const [stats, setStats] = useState({ total_transactions: 0, total_amount: 0, success_rate: 0 });
  const [apiKey, setApiKey] = useState('');
  const [apiSecret, setApiSecret] = useState('');

  useEffect(() => {
      const key = localStorage.getItem('api_key');
      const secret = localStorage.getItem('api_secret');
      setApiKey(key);
      setApiSecret(secret);

      if (key && secret) {
          fetch('/api/v1/analytics', {
              headers: {
                  'X-Api-Key': key,
                  'X-Api-Secret': secret
              }
          })
          .then(res => res.json())
          .then(data => setStats(data))
          .catch(err => console.error(err));
      }
  }, []);

  return (
    <div className="dashboard-container">
      <header>
        <h1>Payment Gateway Dashboard</h1>
        <nav>
           <Link to="/">Overview</Link> | <Link to="/transactions">Transactions</Link> | <Link to="/webhooks">Webhooks</Link> | <Link to="/docs">Docs</Link>
        </nav>
        <button onClick={() => {
            localStorage.clear();
            window.location.reload();
        }}>Logout</button>
      </header>
      
      <main data-test-id="dashboard">
        
        <div className="card" data-test-id="api-credentials">
            <h3>API Credentials</h3>
            <div>
              <label>API Key: </label>
              <span data-test-id="api-key">{apiKey}</span>
            </div>
            <div>
              <label>API Secret: </label>
              <span data-test-id="api-secret">{apiSecret}</span>
            </div>
        </div>

        <div className="stats-grid" data-test-id="stats-container">
           <div className="card stat">
              <h3>Total Transactions</h3>
              <p data-test-id="total-transactions">{stats.total_transactions}</p>
           </div>
           <div className="card stat">
              <h3>Total Volume</h3>
              <p data-test-id="total-amount">₹{stats.total_amount}</p>
           </div>
           <div className="card stat">
              <h3>Success Rate</h3>
              <p data-test-id="success-rate">{stats.success_rate}%</p>
           </div>
        </div>
        
        <div className="card">
            <h3>Quick Actions</h3>
            <p>Use the Checkout Page to test payments.</p>
            <a href="http://localhost:3001" target="_blank" rel="noreferrer">Open Checkout Mock</a>
        </div>
      </main>
    </div>
  );
}
