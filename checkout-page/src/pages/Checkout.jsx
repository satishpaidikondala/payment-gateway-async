import React, { useEffect, useState } from 'react';
import axios from 'axios';

const API_BASE = 'http://localhost:8000/api/v1';

const Checkout = () => {
    const [orderId, setOrderId] = useState('');
    const [order, setOrder] = useState(null);
    const [method, setMethod] = useState(''); // '' | 'upi' | 'card'
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [paymentId, setPaymentId] = useState('');
    const [paymentStatus, setPaymentStatus] = useState(''); // '' | 'processing' | 'success' | 'failed'

    // Form Strings
    const [vpa, setVpa] = useState('');
    const [cardNum, setCardNum] = useState('');
    const [expiry, setExpiry] = useState('');
    const [cvv, setCvv] = useState('');
    const [holder, setHolder] = useState('');

    useEffect(() => {
        const params = new URLSearchParams(window.location.search);
        const oid = params.get('order_id');
        if (oid) {
            setOrderId(oid);
            fetchOrder(oid);
        } else {
            setError('Missing Order ID');
        }
    }, []);

    const fetchOrder = async (oid) => {
        try {
            // Using the PUBLIC endpoint wrapper we created.
            // If we didn't add the /public endpoint, this would fail without auth.
            // Assuming we added /api/v1/orders/{id}/public or we need to try standard Get.
            // Let's try standard get first, if 401, then we rely on backend change.
            // NOTE: I added /public in OrderController.
            const res = await axios.get(`${API_BASE}/orders/${oid}/public`);
            setOrder(res.data);
        } catch (err) {
            console.error(err);
            setError('Invalid Order ID or Order Not Found');
        }
    };

    const handlePayment = async (e) => {
        e.preventDefault();
        setLoading(true);
        setError('');

        const payload = {
            order_id: orderId,
            method: method
        };

        if (method === 'upi') {
            payload.vpa = vpa;
        } else {
            const [mm, yy] = expiry.split('/');
            payload.card = {
                number: cardNum,
                expiry_month: mm,
                expiry_year: yy,
                cvv: cvv,
                holder_name: holder
            };
        }

        try {
            // Making Payment Request
            // Req: "Checkout Page API Authentication: Public Endpoints ... POST /api/v1/payments/public OR relax auth"
            // I implemented logic in PaymentController to handle request if no merchant auth but order is valid.
            const res = await axios.post(`${API_BASE}/payments`, payload);
            setPaymentId(res.data.id);
            setPaymentStatus('processing');
            pollStatus(res.data.id);
        } catch (err) {
            console.error(err);
            setLoading(false);
            setError(err.response?.data?.error?.description || 'Payment Initiation Failed');
        }
    };

    const pollStatus = (pid) => {
        const interval = setInterval(async () => {
            try {
                const res = await axios.get(`${API_BASE}/payments/${pid}`);
                const status = res.data.status;
                if (status === 'success' || status === 'failed') {
                    setPaymentStatus(status);
                    setLoading(false);
                    clearInterval(interval);
                }
            } catch (err) {
                // ignore poll errors
            }
        }, 2000);
    };

    if (!orderId) return <div>Checking URL...</div>;
    if (error && !order) return <div data-test-id="error-state">{error}</div>;
    if (!order) return <div>Loading Order...</div>;

    // View: SUCCESS
    if (paymentStatus === 'success') {
        return (
            <div data-test-id="success-state" className="checkout-card">
                <h2>Payment Successful!</h2>
                <div>
                    <span>Payment ID: </span>
                    <span data-test-id="payment-id">{paymentId}</span>
                </div>
                <span data-test-id="success-message">Your payment has been processed successfully</span>
            </div>
        );
    }

    // View: FAILED
    if (paymentStatus === 'failed') {
         return (
            <div data-test-id="error-state" className="checkout-card">
                <h2>Payment Failed</h2>
                <span data-test-id="error-message">Payment could not be processed</span>
                <button data-test-id="retry-button" onClick={() => window.location.reload()}>Try Again</button>
            </div>
        );
    }

    // View: PROCESSING
    if (loading || paymentStatus === 'processing') {
        return (
            <div data-test-id="processing-state" className="checkout-card" style={{ textAlign: 'center' }}>
                <div className="spinner"></div>
                <span data-test-id="processing-message">Processing payment...</span>
            </div>
        );
    }

    // View: MAIN FORM
    return (
        <div data-test-id="checkout-container" className="checkout-card">
            
            {/* Order Summary */}
            <div data-test-id="order-summary" style={{ marginBottom: '20px' }}>
                <h2>Complete Payment</h2>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span>Amount: </span>
                    <span data-test-id="order-amount">₹{order.amount}</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span>Order ID: </span>
                    <span data-test-id="order-id">{order.id}</span>
                </div>
            </div>

            {/* Error Display */}
            {error && <div style={{ color: 'red', marginBottom: '10px' }}>{error}</div>}

            {/* Method Selection */}
            {!method && (
                <div data-test-id="payment-methods">
                    <button data-test-id="method-upi" data-method="upi" onClick={() => setMethod('upi')}>
                        UPI
                    </button>
                    <button data-test-id="method-card" data-method="card" onClick={() => setMethod('card')}>
                        Card
                    </button>
                </div>
            )}

            {/* UPI Form */}
            {method === 'upi' && (
                <div>
                    <button onClick={() => setMethod('')} style={{ background:'#ccc', marginBottom:'10px' }}>Back</button>
                    <form data-test-id="upi-form" onSubmit={handlePayment}>
                        <input 
                            data-test-id="vpa-input" 
                            placeholder="username@bank" 
                            value={vpa}
                            onChange={e => setVpa(e.target.value)}
                            required
                        />
                        <button data-test-id="pay-button" type="submit">Pay ₹{order.amount}</button>
                    </form>
                </div>
            )}

            {/* Card Form */}
            {method === 'card' && (
                <div>
                    <button onClick={() => setMethod('')} style={{ background:'#ccc', marginBottom:'10px' }}>Back</button>
                    <form data-test-id="card-form" onSubmit={handlePayment}>
                        <input data-test-id="card-number-input" placeholder="Card Number" value={cardNum} onChange={e => setCardNum(e.target.value)} required />
                        <div style={{ display: 'flex', gap: '5px' }}>
                            <input data-test-id="expiry-input" placeholder="MM/YY" value={expiry} onChange={e => setExpiry(e.target.value)} required />
                            <input data-test-id="cvv-input" placeholder="CVV" value={cvv} onChange={e => setCvv(e.target.value)} required />
                        </div>
                        <input data-test-id="cardholder-name-input" placeholder="Name on Card" value={holder} onChange={e => setHolder(e.target.value)} required />
                        <button data-test-id="pay-button" type="submit">Pay ₹{order.amount}</button>
                    </form>
                </div>
            )}
        </div>
    );
};

export default Checkout;
