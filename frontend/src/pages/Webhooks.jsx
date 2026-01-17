import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';

export default function Webhooks() {
    const [merchant, setMerchant] = useState(null);
    const [logs, setLogs] = useState([]);
    const [webhookUrl, setWebhookUrl] = useState('');
    const [apiKey, setApiKey] = useState(localStorage.getItem('api_key') || '');
    const [apiSecret, setApiSecret] = useState(localStorage.getItem('api_secret') || '');

    useEffect(() => {
        if(apiKey) {
            fetchMerchant();
            fetchLogs();
            const interval = setInterval(fetchLogs, 5000); // Poll logs
            return () => clearInterval(interval);
        }
    }, [apiKey]);

    const headers = {
        'X-Api-Key': apiKey,
        'X-Api-Secret': apiSecret,
        'Content-Type': 'application/json'
    };

    const fetchMerchant = () => {
        fetch('/api/v1/merchants/me', { headers })
        .then(res => {
            if(res.ok) return res.json();
            throw new Error('Failed');
        })
        .then(data => {
            setMerchant(data);
            setWebhookUrl(data.webhookUrl || data.webhook_url || '');
        })
        .catch(e => console.error(e));
    };

    const fetchLogs = () => {
        fetch('/api/v1/webhooks?limit=20', { headers })
        .then(res => res.json())
        .then(data => setLogs(data.data || []));
    };

    const saveConfig = (e) => {
        e.preventDefault();
        fetch('/api/v1/merchants/me', {
            method: 'PUT',
            headers,
            body: JSON.stringify({ webhook_url: webhookUrl })
        })
        .then(res => res.json())
        .then(data => {
            setMerchant(data);
            alert('Saved');
        });
    };

    const regenerateSecret = () => {
        // eslint-disable-next-line no-restricted-globals
        if(!confirm("Regenerate?")) return;
        fetch('/api/v1/merchants/me/webhook-secret', { method: 'POST', headers })
        .then(res => res.json())
        .then(data => setMerchant(data));
    };

    const retryWebhook = (id) => {
        fetch(`/api/v1/webhooks/${id}/retry`, { method: 'POST', headers })
        .then(res => res.json())
        .then(() => {
            alert('Retrying...');
            fetchLogs();
        });
    };

    return (
        <div className="dashboard-container">
          <header>
            <h1>Webhook Configuration</h1>
            <nav>
               <Link to="/">Overview</Link> | <Link to="/transactions">Transactions</Link> | <Link to="/webhooks">Webhooks</Link> | <Link to="/docs">Docs</Link>
            </nav>
            <button onClick={() => { localStorage.clear(); window.location.href='/'; }}>Logout</button>
          </header>
          
          <main data-test-id="webhook-config">
            <div className="card">
                <h2>Configuration</h2>
                <form data-test-id="webhook-config-form" onSubmit={saveConfig}>
                    <div>
                        <label>Webhook URL</label>
                        <input 
                            data-test-id="webhook-url-input"
                            type="url" 
                            value={webhookUrl}
                            onChange={e => setWebhookUrl(e.target.value)}
                            placeholder="https://..."
                            style={{width: '100%', padding: '8px'}}
                        />
                    </div>
                    <div style={{marginTop: '10px'}}>
                        <label>Webhook Secret: </label>
                        <code data-test-id="webhook-secret">{merchant?.webhookSecret || merchant?.webhook_secret || 'Loading...'}</code>
                        <button type="button" data-test-id="regenerate-secret-button" onClick={regenerateSecret} style={{marginLeft: '10px'}}>Regenerate</button>
                    </div>
                    <button type="submit" data-test-id="save-webhook-button" style={{marginTop: '10px'}}>Save Configuration</button>
                    <button type="button" data-test-id="test-webhook-button" style={{marginTop: '10px', marginLeft: '10px'}} onClick={() => alert('Trigger a payment to test')}>Test Webhook</button>
                </form>
            </div>

            <div className="card">
                <h3>Webhook Logs</h3>
                <table data-test-id="webhook-logs-table" style={{width: '100%', borderCollapse: 'collapse'}}>
                    <thead>
                        <tr>
                            <th>Event</th>
                            <th>Status</th>
                            <th>Attempts</th>
                            <th>Last Attempt</th>
                            <th>Code</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {logs.map(log => (
                            <tr key={log.id} data-test-id="webhook-log-item" data-webhook-id={log.id}>
                                <td data-test-id="webhook-event">{log.event}</td>
                                <td data-test-id="webhook-status">{log.status}</td>
                                <td data-test-id="webhook-attempts">{log.attempts}</td>
                                <td data-test-id="webhook-last-attempt">{log.lastAttemptAt || log.last_attempt_at}</td>
                                <td data-test-id="webhook-response-code">{log.responseCode || log.response_code}</td>
                                <td>
                                    <button data-test-id="retry-webhook-button" data-webhook-id={log.id} onClick={() => retryWebhook(log.id)}>Retry</button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
          </main>
        </div>
    );
}
