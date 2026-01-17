import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';

export default function Transactions() {
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const key = localStorage.getItem('api_key');
    const secret = localStorage.getItem('api_secret');

    if (key && secret) {
        fetch('/api/v1/payments', {
            headers: {
                'X-Api-Key': key,
                'X-Api-Secret': secret
            }
        })
        .then(res => res.json())
        .then(data => {
            setTransactions(data);
            setLoading(false);
        })
        .catch(err => {
            console.error(err);
            setLoading(false);
        });
    } else {
        setLoading(false);
    }
  }, []);

  return (
    <div className="dashboard-container">
      <header>
        <h1>Transactions</h1>
        <nav>
           <Link to="/">Overview</Link> | <Link to="/transactions">Transactions</Link> | <Link to="/webhooks">Webhooks</Link> | <Link to="/docs">Docs</Link>
        </nav>
      </header>
      
      <main>
        <div className="card">
            <h3>Recent Transactions</h3>
            
            <table data-test-id="transactions-table">
                <thead>
                    <tr>
                        <th>Payment ID</th>
                        <th>Order ID</th>
                        <th>Amount</th>
                        <th>Method</th>
                        <th>Status</th>
                        <th>Created</th>
                    </tr>
                </thead>
                <tbody>
                    {transactions.length === 0 ? (
                        <tr>
                            <td colSpan="6" style={{textAlign:'center'}}>No transactions found</td>
                        </tr>
                    ) : (
                        transactions.map(tx => (
                            <tr key={tx.id} data-test-id="transaction-row" data-payment-id={tx.id}>
                                <td data-test-id="payment-id">{tx.id}</td>
                                <td data-test-id="order-id">{tx.order_id}</td>
                                <td data-test-id="amount">{tx.amount}</td>
                                <td data-test-id="method">{tx.method}</td>
                                <td data-test-id="status">{tx.status}</td>
                                <td data-test-id="created-at">{tx.created_at}</td>
                            </tr>
                        ))
                    )}
                </tbody>
            </table>
        </div>
      </main>
    </div>
  );
}
