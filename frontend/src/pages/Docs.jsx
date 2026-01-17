import { Link } from 'react-router-dom';
import { useState, useEffect } from 'react';

export default function Docs() {
    const [activeSection, setActiveSection] = useState('overview');

    const scrollTo = (id) => {
        const element = document.getElementById(id);
        if (element) {
            element.scrollIntoView({ behavior: 'smooth' });
            setActiveSection(id);
        }
    };

    return (
        <div className="dashboard-container">
            <header>
                <h1>Developer Documentation</h1>
                <nav>
                    <Link to="/">Dashboard</Link> | <Link to="/webhooks">Webhooks</Link> 
                </nav>
                <div style={{ marginLeft: 'auto' }}>
                     <button className="logout-btn" onClick={() => { localStorage.clear(); window.location.href='/'; }}>Logout</button>
                </div>
            </header>

            <div className="docs-layout" style={{ display: 'flex', gap: '40px', padding: '40px', maxWidth: '1200px', margin: '0 auto' }}>
                <aside style={{ width: '250px', position: 'sticky', top: '100px', height: 'fit-content' }}>
                    <nav className="docs-nav">
                        <h4>Guide</h4>
                        <ul>
                            <li className={activeSection === 'overview' ? 'active' : ''} onClick={() => scrollTo('overview')}>Overview</li>
                            <li className={activeSection === 'auth' ? 'active' : ''} onClick={() => scrollTo('auth')}>Authentication</li>
                            <li className={activeSection === 'payments' ? 'active' : ''} onClick={() => scrollTo('payments')}>Payments</li>
                            <li className={activeSection === 'idempotency' ? 'active' : ''} onClick={() => scrollTo('idempotency')}>Idempotency</li>
                            <li className={activeSection === 'webhooks' ? 'active' : ''} onClick={() => scrollTo('webhooks')}>Webhooks</li>
                            <li className={activeSection === 'sdk' ? 'active' : ''} onClick={() => scrollTo('sdk')}>SDK / Checkout</li>
                        </ul>
                    </nav>
                </aside>

                <main style={{ flex: 1 }}>
                    <section id="overview" className="docs-section">
                        <h2>Overview</h2>
                        <p>Welcome to the Payment Gateway API. This API allows you to process payments asynchronously, manage refunds, and receive real-time updates via webhooks. The system is designed for high throughput and reliability.</p>
                        <p><strong>Base URL:</strong> <code>http://localhost:8000/api/v1</code></p>
                    </section>

                    <section id="auth" className="docs-section">
                        <h2>Authentication</h2>
                        <p>Authenticate requests using your API Key and Secret in the headers.</p>
                        <CodeBlock>
                            {`X-Api-Key: key_test_abc123
X-Api-Secret: secret_test_xyz789`}
                        </CodeBlock>
                    </section>

                    <section id="payments" className="docs-section">
                        <h2>Payments</h2>
                        <p>The payment processing flow is <strong>asynchronous</strong>. When you create a payment, you will receive a <code>201 Created</code> response with status <code>pending</code>. The final status will be delivered via webhook.</p>
                        
                        <h3>Create Payment</h3>
                        <p><span className="method post">POST</span> <code>/payments</code></p>
                        <CodeBlock language="bash">
                            {`curl -X POST http://localhost:8000/api/v1/payments \\
  -H "X-Api-Key: key_test_abc123" \\
  -H "Content-Type: application/json" \\
  -d '{
    "order_id": "order_12345",
    "amount": 50000,
    "currency": "INR",
    "method": "card",
    "card": {
      "number": "4242424242424242",
      "expiry_month": "12",
      "expiry_year": "2030",
      "cvv": "123"
    }
  }'`}
                        </CodeBlock>
                        
                        <h3>Capture Payment</h3>
                        <p><span className="method post">POST</span> <code>/payments/{'{id}'}/capture</code></p>
                        <p>Explicitly capture a payment that has been authorized.</p>
                    </section>

                    <section id="idempotency" className="docs-section">
                        <h2>Idempotency</h2>
                        <p>To prevent duplicate operations (e.g., charging a customer twice due to network errors), use the <code>Idempotency-Key</code> header. Retrying a request with the same key will return the verified original response.</p>
                        <CodeBlock>
                            {`Idempotency-Key: unique-request-id-uuid`}
                        </CodeBlock>
                    </section>

                    <section id="webhooks" className="docs-section">
                        <h2>Webhooks</h2>
                        <p>Listen for events to update your backend state. We retry delivery with exponential backoff for up to 2 hours.</p>
                        
                        <h3>Events</h3>
                        <ul>
                            <li><code>payment.success</code> - Payment processed successfully.</li>
                            <li><code>payment.failed</code> - Payment failed.</li>
                            <li><code>refund.processed</code> - Refund completed.</li>
                        </ul>

                        <h3>Verification</h3>
                        <p>Verify the signature to ensure the request is from us.</p>
                        <CodeBlock language="javascript">
                            {`const crypto = require('crypto');
const signature = req.headers['x-webhook-signature'];
const secret = 'whsec_test_abc123';

const expected = crypto
  .createHmac('sha256', secret)
  .update(JSON.stringify(req.body))
  .digest('hex');

if (signature === expected) {
  // Verified
}`}
                        </CodeBlock>
                    </section>

                    <section id="sdk" className="docs-section">
                        <h2>Web SDK</h2>
                        <p>Embed our secure checkout widget directly into your frontend.</p>
                        <CodeBlock language="html">
                            {`<script src="http://localhost:3001/checkout.js"></script>
<script>
  const checkout = new PaymentGateway({
    key: 'key_test_abc123',
    orderId: 'order_12345',
    onSuccess: (data) => console.log('Success:', data),
    onFailure: (error) => console.error('Error:', error)
  });
  
  // Open the modal
  checkout.open();
</script>`}
                        </CodeBlock>
                    </section>
                </main>
            </div>
            
            <style>{`
                .docs-layout { font-family: 'Inter', sans-serif; color: #333; line-height: 1.6; }
                .docs-nav ul { list-style: none; padding: 0; }
                .docs-nav li { cursor: pointer; padding: 8px 0; color: #666; border-left: 2px solid transparent; padding-left: 15px; transition: all 0.2s; }
                .docs-nav li:hover, .docs-nav li.active { color: #0070f3; border-left-color: #0070f3; font-weight: 500; }
                .docs-section { margin-bottom: 60px; scroll-margin-top: 100px; }
                .docs-section h2 { border-bottom: 1px solid #eaeaea; padding-bottom: 10px; margin-bottom: 20px; }
                .method { display: inline-block; padding: 2px 6px; border-radius: 4px; font-weight: bold; font-size: 0.8em; text-transform: uppercase; color: white; }
                .method.post { background: #0070f3; }
                .method.get { background: #00ba55; }
                code { background: #f5f5f5; padding: 2px 5px; border-radius: 4px; font-family: monospace; color: #d63384; }
                pre { margin: 0; }
            `}</style>
        </div>
    );
}

function CodeBlock({ children, language }) {
    return (
        <div style={{ background: '#1e1e1e', color: '#d4d4d4', padding: '15px', borderRadius: '6px', overflowX: 'auto', margin: '15px 0', fontSize: '14px', lineHeight: '1.4' }}>
            <pre style={{ fontFamily: '"Fira Code", monospace' }}>
                {children}
            </pre>
        </div>
    );
}
